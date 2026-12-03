# Proxy inverso y HTTPS

Para usar Photonne fuera de casa, ponlo detrás de un proxy inverso que termine HTTPS: nginx, Nginx Proxy Manager, Caddy, Traefik o el proxy inverso de Synology. El proxy reenvía todo a `http://<servidor>:1107` (o al contenedor `photonne-api:8080`, si comparten red de Docker).

No expongas el puerto 1107 directamente a internet sin HTTPS: las contraseñas y las sesiones viajarían en claro.

## Lo que hay que tener en cuenta en cualquier proxy

1. **Tamaño de subida.** Los vídeos del móvil pesan varios GB. Photonne no limita el tamaño (salvo que lo fijes en Admin → Ajustes del servidor), pero muchos proxies sí: nginx corta en **1 MB** por defecto.
2. **Tiempo de espera.** Subir un vídeo grande por una conexión lenta tarda minutos. Sube los timeouts del proxy.
3. **Eventos en tiempo real.** La web recibe el progreso de las tareas por *Server-Sent Events*. Photonne ya envía `X-Accel-Buffering: no`, que basta para nginx; no hace falta configurar nada más.
4. **`HTTPS_REDIRECT=false`.** El TLS lo hace el proxy: no hace falta que Photonne redirija.
5. **`X-Forwarded-For` y `X-Forwarded-Proto`.** El proxy debe enviarlos (los ejemplos de abajo lo hacen) para que Photonne sepa la IP real del cliente y que la conexión es HTTPS: lo usa para las cookies seguras, los enlaces para compartir y la URI de redirección de OIDC. Photonne cree esas cabeceras si vienen de una dirección privada (otro contenedor, la red local, Tailscale). Si el proxy está en una IP pública, o quieres limitarlo a tu proxy, pon sus IP o rangos en `TRUSTED_PROXIES` (p. ej. `TRUSTED_PROXIES=172.18.0.0/16`).
6. **OpenID Connect.** Si lo usas, pon también `OIDC_PUBLIC_URL=https://fotos.example.com` en `.env`: así la URI de redirección no depende de las cabeceras del proxy.

## nginx

```nginx
server {
    listen 443 ssl;
    http2 on;
    server_name fotos.example.com;

    ssl_certificate     /etc/letsencrypt/live/fotos.example.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/fotos.example.com/privkey.pem;

    client_max_body_size 0;          # sin límite (o p. ej. 20G)
    proxy_request_buffering off;     # pasa el archivo a Photonne según llega
    proxy_read_timeout 3600s;
    proxy_send_timeout 3600s;

    location / {
        proxy_pass http://127.0.0.1:1107;
        proxy_set_header Host              $host;
        proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

## Nginx Proxy Manager

Crea un *Proxy Host* hacia `http://<ip-del-servidor>:1107`, con certificado SSL y *Force SSL*. En **Advanced → Custom Nginx Configuration**:

```nginx
client_max_body_size 0;
proxy_request_buffering off;
proxy_read_timeout 3600s;
proxy_send_timeout 3600s;
```

## Caddy

Caddy obtiene el certificado solo y no limita el tamaño de las peticiones:

```caddy
fotos.example.com {
    reverse_proxy 127.0.0.1:1107
}
```

## Traefik

Etiquetas para el servicio `photonne-api`, añadiéndolas en tu `docker-compose.yml` (ajusta el *entrypoint* y el *certresolver* a los tuyos):

```yaml
services:
  photonne-api:
    labels:
      - traefik.enable=true
      - traefik.http.routers.photonne.rule=Host(`fotos.example.com`)
      - traefik.http.routers.photonne.entrypoints=websecure
      - traefik.http.routers.photonne.tls.certresolver=letsencrypt
      - traefik.http.services.photonne.loadbalancer.server.port=8080
```

Desde Traefik v3, los *entrypoints* cortan cualquier petición que tarde más de **60 s** en leerse, lo que rompe las subidas grandes. Súbelo en la configuración estática de Traefik:

```yaml
entryPoints:
  websecure:
    address: ":443"
    transport:
      respondingTimeouts:
        readTimeout: 0   # sin límite
```

## Synology (proxy inverso de DSM)

En Panel de control → Portal de inicio de sesión → Avanzado → Proxy inverso, crea una regla de `HTTPS fotos.example.com:443` a `HTTP localhost:1107`. El proxy de DSM es nginx: si las subidas grandes fallan con 413, el límite es su `client_max_body_size`, y para cambiarlo hay que entrar por SSH, porque la interfaz no lo ofrece.

## Cloudflare

Con el proxy de Cloudflare activado (nube naranja), el plan gratuito corta las subidas en **100 MB** y ningún ajuste del servidor lo evita. Pon el registro en «solo DNS» o sube los vídeos grandes desde la red local. Lo mismo aplica a Cloudflare Tunnel.

## Si las subidas fallan con 413

La app distingue quién rechaza el archivo:

- **«Supera el tamaño máximo de Photonne»**: es el límite de Admin → Ajustes del servidor (`0` = sin límite).
- **«Rechazado por tamaño en un proxy»**: es el proxy. Se confirma subiendo por la red local (`http://<ip>:1107`): si así funciona, el problema está en el proxy.

Más casos en [Copia de seguridad móvil → Troubleshooting](../mobile-backup.md#troubleshooting).

## Puertos expuestos

| Puerto | Servicio | Dónde escucha |
|---|---|---|
| `1107` | API y web | Todas las interfaces del host |
| `8000` | Servicio de ML | Solo `127.0.0.1`: la API le habla por la red interna de Docker |
| `5432` | PostgreSQL | Solo `127.0.0.1`, para `psql` o un cliente en el propio servidor |
| `5050` | PgAdmin, si lo activas | Solo `127.0.0.1` |

Para conectarte a Postgres desde otro equipo, usa un túnel SSH (`ssh -L 5432:127.0.0.1:5432 servidor`) en lugar de abrir el puerto.

Con el proxy en la misma máquina, puedes publicar también el `1107` solo en `127.0.0.1`, para que únicamente se entre por HTTPS:

```yaml
services:
  photonne-api:
    ports:
      - "127.0.0.1:${API_PORT:-1107}:8080"
```
