# Changelog

## [1.201.5](https://github.com/photonne/photonne/compare/ml-v1.201.4...ml-v1.201.5) (2026-12-03)


### Correcciones

* **server:** cree las cabeceras de un proxy en red privada y cierra los puertos de ML y Postgres ([537314d](https://github.com/photonne/photonne/commit/537314d722c8e917e12ef52b782335c81569ffd1))

## [1.201.4](https://github.com/photonne/photonne/compare/ml-v1.201.3...ml-v1.201.4) (2026-12-03)


### Dependencias

* **ml:** bump the pip-minor group in /src/Server.Ml with 5 updates ([97d7044](https://github.com/photonne/photonne/commit/97d7044d2430e668df4b8583364e5f8f87a64802))

## [1.201.3](https://github.com/photonne/photonne/compare/ml-v1.201.2...ml-v1.201.3) (2026-11-13)


### Dependencias

* **ml:** bump the pip-minor group across 1 directory with 2 updates ([a2280c1](https://github.com/photonne/photonne/commit/a2280c107050cd823b0243e2be83ec74105aaad4))

## [1.201.2](https://github.com/photonne/photonne/compare/ml-v1.201.1...ml-v1.201.2) (2026-11-12)


### Dependencias

* **docker:** bump python from 3.12-slim to 3.15-slim in /src/Server.Ml ([6bef495](https://github.com/photonne/photonne/commit/6bef495fd771875e18060fd765af863c72c61cb4))
* **ml:** Vuelve a Python 3.12 en la imagen ML ([8004ccc](https://github.com/photonne/photonne/commit/8004ccc149dac40fa0abff0570ba65958dfd95c8))

## [1.201.1](https://github.com/photonne/photonne/compare/ml-v1.201.0...ml-v1.201.1) (2026-10-28)


### Dependencias

* **ml:** bump pillow from 12.3.0 to 13.0.0 in /src/Server.Ml ([#131](https://github.com/photonne/photonne/issues/131)) ([26c4113](https://github.com/photonne/photonne/commit/26c4113e4370bd66489b8cafee50a3df9b4a325a))
* **ml:** bump the pip-minor group in /src/Server.Ml with 6 updates ([#130](https://github.com/photonne/photonne/issues/130)) ([7b9c9a8](https://github.com/photonne/photonne/commit/7b9c9a855cfdc485e718f7a92196e6a094f80010))

## [1.201.0](https://github.com/photonne/photonne/compare/ml-v1.200.1...ml-v1.201.0) (2026-10-20)


### Novedades

* **ml:** Detección de voz con Silero VAD ([9dc13e2](https://github.com/photonne/photonne/commit/9dc13e2b49f967e92c6136c3e1baedd387c7838c))


### Correcciones

* **ml:** La detección de voz no bloquea el healthcheck si falta su modelo ([909cb23](https://github.com/photonne/photonne/commit/909cb232a1a2c2c83693cd1cbadf8c9301d8b531))
