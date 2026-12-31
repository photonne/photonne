# Photonne en TonneOS

Dentro de TonneOS, Photonne es su sección «Fotos». TonneOS lo instala y lo configura solo; esta página explica qué cambia en ese modo.

El modo se activa con una variable, un secreto de 32 caracteres o más que solo conocen los dos:

```yaml
environment:
  - Tonneos__Key=<secreto>
```

Con ella:

- **Las cuentas son las de TonneOS.** TonneOS dice qué personas hay y quién administra. Quien deja de tener acceso se queda sin sesión, y sus fotos y álbumes se conservan por si vuelve. No se crea el administrador inicial de `AdminUser__*`.
- **No hay contraseñas en Photonne.** Cada persona entra con un pase de un solo uso que pide TonneOS. La entrada con usuario y contraseña, el segundo paso y los cambios de cuenta responden 403.
- **Cada persona guarda sus fotos en su carpeta.** El nombre de usuario es el identificador de TonneOS, así que basta con montar su carpeta en `/data/assets/users/<id>`.
- **La web lleva el menú, los colores, el tema y el idioma de TonneOS.** TonneOS la sirve en su misma dirección, en `/fotos`.

Un Photonne que ya tiene cuentas propias las desactiva al pasar a este modo. No se borran, pero sus fotos no pasan solas a las cuentas de TonneOS.

## Lo que pide TonneOS

Todas las peticiones llevan el secreto en la cabecera `X-Tonneos-Key`.

| Petición | Qué hace |
|---|---|
| `GET /api/tonneos/status` | Devuelve `{"base": "/fotos"}` si la imagen trae la web para servirla ahí |
| `PUT /api/tonneos/people` con `{"people": [{"id", "name", "admin"}]}` | Deja las cuentas como la lista, que lleva a todas las personas con acceso |
| `POST /api/tonneos/ticket` con `{"id", "name", "admin"}` | Devuelve `{"ticket"}`, que vale dos minutos y una vez |
| `POST /api/tonneos/people/{id}/sign-out` | Cierra las sesiones de esa persona en todos sus dispositivos |

El navegador entra en `/fotos/login?oidc_ticket=<pase>&theme=<light\|dark\|system>&lang=<es\|en>`.

TonneOS pasa a Photonne lo que llega a `/fotos` sin quitar ese principio. Las cookies valen solo ahí. Lo que no es de Photonne (`/archivos`, `/apps`…) es de TonneOS, y para volver a pedir un pase la web va a `/fotos?entrar`. Photonne sigue respondiendo también en su puerto, sin `/fotos`.

Una sesión ya abierta deja de renovarse al momento, pero el permiso que tenga en curso dura lo que diga «Duración de la sesión» en Administración.
