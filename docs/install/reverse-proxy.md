# Proxy inverso y HTTPS

Para usar Photonne fuera de casa, ponlo detrás de un proxy inverso que termine HTTPS: nginx, Nginx Proxy Manager, Caddy, Traefik o el proxy inverso de Synology. El proxy reenvía todo a `http://<servidor>:1107` (o al contenedor `photonne-api:8080`, si comparten red de Docker).

No expongas el puerto 1107 directamente a internet sin HTTPS: las contraseñas y las sesiones viajarían en claro.

## Lo que hay que tener en cuenta en cualquier proxy

1. **Tamaño de subida.** Los vídeos del móvil pesan varios GB. Photonne no limita el tamaño (salvo que lo fijes en Admin → Ajustes del servidor), pero muchos proxies sí: nginx corta en **1 MB** por defecto.
2. **Tiempo de espera.** Subir un vídeo grande por una conexión lenta tarda minutos. Sube los timeouts del proxy.
3. **Eventos en tiempo real.** La web recibe el progreso de las tareas por *Server-Sent Events*. Photonne ya envía `X-Accel-Buffering: no`, que basta para nginx; no hace falta configurar nada más.
4. **`HTTPS_REDIRECT=false`.** El TLS lo hace el proxy; si activas la redirección en Photonne, entras en un bucle.
5. **OpenID Connect.** Si lo usas, pon `OIDC_PUBLIC_URL=https://fotos.example.com` en `.env`. Photonne solo se fía de las cabeceras `X-Forwarded-*` de un proxy en la misma máquina (loopback); con el proxy en otro contenedor o en otro equipo, sin esa variable construiría la URI de redirección con `http://`.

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

El `docker-compose.yml` publica tres puertos en todas las interfaces del host:

| Puerto | Servicio | ¿Hace falta desde fuera? |
|---|---|---|
| `1107` | API y web | Sí, o solo para el proxy |
| `8000` | Servicio de ML | No: la API le habla por la red interna de Docker |
| `5432` | PostgreSQL | No, salvo que quieras conectarte con un cliente |

Si el servidor es accesible desde fuera de tu red, o tu router redirige puertos a él, cierra los que no necesites. Lo más sencillo es publicarlos solo en `127.0.0.1` en tu `docker-compose.yml`:

```yaml
services:
  photonne-ml:
    ports:
      - "127.0.0.1:${ML_PORT:-8000}:8000"
  postgresql:
    ports:
      - "127.0.0.1:${POSTGRES_PORT:-5432}:5432"
```

Con el proxy en la misma máquina, puedes hacer lo mismo con el `1107` para que solo se entre por HTTPS.
