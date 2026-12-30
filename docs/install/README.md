# Instalación y operación

Guías para quien aloja Photonne en su propio servidor. El inicio rápido está en el [README](../../README.md#instalación-con-docker-compose); aquí está todo lo demás.

| Guía | Qué cubre |
|---|---|
| [Docker Compose](docker-compose.md) | Instalación paso a paso, qué contenedores se levantan, plataformas e imágenes |
| [Configuración](configuration.md) | Todas las variables de `.env`, el administrador inicial e inicio de sesión con OpenID Connect |
| [Almacenamiento](storage.md) | Rutas en el host, cómo se organiza el disco, permisos y bibliotecas externas |
| [GPU](gpu.md) | Aceleración NVIDIA para el ML y las copias de vídeo |
| [Proxy inverso y HTTPS](reverse-proxy.md) | nginx, Nginx Proxy Manager, Caddy, Traefik; límites de subida y puertos expuestos |
| [Actualizar](upgrading.md) | Etiquetas de imagen, fijar versión, volver atrás |
| [Copias de seguridad](backup-restore.md) | Qué hay que guardar y cómo restaurarlo |
| [PostgreSQL](postgres.md) | El contenedor de Postgres, migraciones, índices vectoriales, pasar a PostgreSQL 18, diagnóstico |
| [Copia de seguridad móvil](mobile-backup.md) | Cómo sube el móvil, el enriquecimiento en segundo plano y la resolución de problemas |
| [TonneOS](tonneos.md) | Photonne como la sección «Fotos» de TonneOS: cuentas, entrada sin contraseña y carpetas |
