# Changelog

## [2.22.1](https://github.com/tonnelab/photonne/compare/server-v2.22.0...server-v2.22.1) (2027-01-01)


### Correcciones

* **spa:** dejar en el menú de Fotos dentro de TonneOS solo lo suyo ([f5fe55f](https://github.com/tonnelab/photonne/commit/f5fe55f5a44a13570e0584b0f6f7296ae48a9249))

## [2.22.0](https://github.com/tonnelab/photonne/compare/server-v2.21.0...server-v2.22.0) (2026-12-31)


### Novedades

* **server:** servir la web en /fotos de la dirección de TonneOS ([e6f4674](https://github.com/tonnelab/photonne/commit/e6f4674446a418d9c948fa5d4699136ffe0569ac))

## [2.21.0](https://github.com/tonnelab/photonne/compare/server-v2.20.1...server-v2.21.0) (2026-12-31)


### Novedades

* **api:** Photonne como las Fotos de TonneOS, con sus cuentas y sin contraseña ([131413f](https://github.com/tonnelab/photonne/commit/131413fd32e1717e79b39a7fe02d26a0241680b8))
* **spa:** Fotos se ve y se usa como una sección más de TonneOS ([d42150f](https://github.com/tonnelab/photonne/commit/d42150f3ca0d4ed1b1e7c70673a1ae1b2bf6a419))


### Correcciones

* **api:** la primera foto de una biblioteca nueva sale al momento ([8c17ea1](https://github.com/tonnelab/photonne/commit/8c17ea1ed9525c4d3c2e66cae49d2cecac36e316))

## [2.20.1](https://github.com/photonne/photonne/compare/server-v2.20.0...server-v2.20.1) (2026-12-03)


### Correcciones

* **server:** cree las cabeceras de un proxy en red privada y cierra los puertos de ML y Postgres ([537314d](https://github.com/photonne/photonne/commit/537314d722c8e917e12ef52b782335c81569ffd1))

## [2.20.0](https://github.com/photonne/photonne/compare/server-v2.19.0...server-v2.20.0) (2026-12-03)


### Novedades

* elegir a mano la portada de una carpeta ([ec40110](https://github.com/photonne/photonne/commit/ec401104cb735fb8b0f737ff4968ad61f8b542a6))
* **native:** el aviso de la copia mira la red real también en iOS ([9d0537f](https://github.com/photonne/photonne/commit/9d0537f6866f11eabae76c165a262576be0ed543))
* **native:** teselas [@2x](https://github.com/2x) en el mapa con pantallas de alta densidad ([0d55796](https://github.com/photonne/photonne/commit/0d55796e6d474197b1ce8fa5bc8acef7303883e5))
* ver las fotos que ha subido cada invitado ([87a4445](https://github.com/photonne/photonne/commit/87a44454d37fa989b5bcb5eb8cd5bcc5b41a0a39))


### Correcciones

* **native:** todo lo que se toca dice qué es al lector de pantalla ([052a0b0](https://github.com/photonne/photonne/commit/052a0b02628ad7c8a962f901a541178de5d2c22d))


### Otros cambios

* **native:** tamaños de icono del tema y clase de ancho de ventana ([3ca7489](https://github.com/photonne/photonne/commit/3ca7489751a0e2319e7ab19ef61f2553c666ba87))


### Dependencias

* **server:** Bump the nuget-minor group with 4 updates ([e02dc97](https://github.com/photonne/photonne/commit/e02dc979c64da2cbb950126cd90d566bb9d401e7))
* **spa:** bump vitest in /src/Client.SPA in the vitest group ([d137d64](https://github.com/photonne/photonne/commit/d137d648fd7d0fc7ca6bb4599ee4b301115db4d6))
* **spa:** sube 17 dependencias menores y reformatea con Prettier 3.10 ([1b515c4](https://github.com/photonne/photonne/commit/1b515c4620e80c253fb72881eafbb9d8d5920e14))

## [2.19.0](https://github.com/photonne/photonne/compare/server-v2.18.0...server-v2.19.0) (2026-11-30)


### Novedades

* insignias de Live Photo y favorito en el mapa ([7ab4051](https://github.com/photonne/photonne/commit/7ab40511554b6d5d1035f3c39544cd6922ca49bd))
* **native:** criba en el visor con Deshacer y atajos de teclado ([2e50d79](https://github.com/photonne/photonne/commit/2e50d7953e0f374e18f20c2a545766621c17b6bf))
* **native:** cromo flotante en Subir y en la vista previa del dispositivo ([155b255](https://github.com/photonne/photonne/commit/155b2555a0b7aa482d5df83f1f5892cac529dde5))
* **native:** portadas en carpetas y orden y scrubber en el detalle ([ef192a0](https://github.com/photonne/photonne/commit/ef192a0e496a80a9fb330c66b6bcdd51f3214e69))
* **native:** una sola píldora para las operaciones en curso ([732a783](https://github.com/photonne/photonne/commit/732a783ab3e5328ba3b53ff8386585022d8a5612))
* **native:** vídeos en el mapa, días en la línea de tiempo y reintentar todos los fallidos ([8889781](https://github.com/photonne/photonne/commit/888978105ada03ded1f64a279fdbc27452a8dfe4))

## [2.18.0](https://github.com/photonne/photonne/compare/server-v2.17.0...server-v2.18.0) (2026-11-30)


### Novedades

* **server:** borrar, salir y mover en lote álbumes, carpetas y fotos de una persona ([5b7f80e](https://github.com/photonne/photonne/commit/5b7f80e209b22e9d0490688fc5e2f4ed0445721c))
* **server:** compartir fotos con un enlace en una sola petición ([a9806ff](https://github.com/photonne/photonne/commit/a9806ffeb4a67a1c8cdbbde4904cb182461ac704))
* **server:** el contrato dice qué valores admite format en las descargas ([092d874](https://github.com/photonne/photonne/commit/092d874b9ce63f5804a4dbc4b533d85d4d53f54c))
* **server:** la papelera compartida trae la fecha de captura y lo que pinta la rejilla ([678e27f](https://github.com/photonne/photonne/commit/678e27f2a194846751f7b7cc970b4ed05d1702b8))
* **server:** los meses del timeline pueden traer sus días ([cec3fdf](https://github.com/photonne/photonne/commit/cec3fdf4a51ced1a499d8c0e93b650a5bcdf97b2))
* **server:** nombres de operación en los endpoints de caras ([ad1ee4c](https://github.com/photonne/photonne/commit/ad1ee4c29acd0adc61d89a9599d8a14a7d504fba))
* **server:** subida reanudable por trozos ([14ab59d](https://github.com/photonne/photonne/commit/14ab59d1355f2a5cd1bf780026d145268255b386))
* **spa:** «Mis enlaces» enseña los caducados y agotados, y los borra de una vez ([e46ae8e](https://github.com/photonne/photonne/commit/e46ae8e8b1367d767851f349153a486120bb1421))
* **spa:** compartir fotos con un enlace hace una sola petición ([b1a0306](https://github.com/photonne/photonne/commit/b1a03064f557d4a13ec732a6e3452167c09ca77a))
* **spa:** la papelera compartida con la forma y el color de cada foto ([e92cdf0](https://github.com/photonne/photonne/commit/e92cdf069db7c0a313fc8f4ee0a6ead42637450b))
* **spa:** las acciones de selección de álbumes, carpetas y personas van en una sola petición ([e61cdc0](https://github.com/photonne/photonne/commit/e61cdc00160a6a127838a8bd4d297839b51fbb24))
* **spa:** los archivos grandes se suben por trozos y sobreviven a un corte ([d8dd6ab](https://github.com/photonne/photonne/commit/d8dd6ab6226bea686e61be1d47811e13efeded98))


### Correcciones

* **server:** descargar una selección de la papelera ya no da un ZIP vacío ([dd7b674](https://github.com/photonne/photonne/commit/dd7b6741082db46cb3a7b4c5ca59f1d3e4c54266))
* **spa:** agrupando por días, los meses sin cargar ya no hacen saltar la página ([1a6447e](https://github.com/photonne/photonne/commit/1a6447e076bf1c0681c0fa26ec2175c79c7605eb))
* **spa:** un menú ya no se cierra solo justo después de abrirlo ([6e051df](https://github.com/photonne/photonne/commit/6e051df1be0dec566fa1a46d4546cfd27504bd69))


### Otros cambios

* **spa:** usa los nombres nuevos de las operaciones de caras ([539e8d3](https://github.com/photonne/photonne/commit/539e8d3025b116463ad3aa14e07253f307da04e5))

## [2.17.0](https://github.com/photonne/photonne/compare/server-v2.16.1...server-v2.17.0) (2026-11-29)


### Novedades

* **server:** el detalle de una foto dice de dónde sale su fecha y si se puede escribir en el archivo ([60b56b2](https://github.com/photonne/photonne/commit/60b56b27e12c5feb7f777165972217bfc28545ef))
* **server:** enlaces caducados o agotados en «Mis enlaces», y borrarlos de una vez ([628e9f0](https://github.com/photonne/photonne/commit/628e9f039402df09539b40dc55d9abcb3772ce29))
* **server:** las caras de una foto traen el nombre de su persona ([1e9753a](https://github.com/photonne/photonne/commit/1e9753abf20d9f9237ffd029ba4208e231a6d11b))
* **server:** las fotos de una persona y las del mismo día traen la versión de su miniatura ([be40fbc](https://github.com/photonne/photonne/commit/be40fbc5443e60ee91090d5fc6dbf379be741a84))
* **server:** los puntos del mapa dicen si son vídeo y su proporción ([b09479f](https://github.com/photonne/photonne/commit/b09479f0c95a8befbe8dee815710fd2276a942df))
* **server:** reintentar de una vez todos mis análisis fallidos ([da09348](https://github.com/photonne/photonne/commit/da09348429c0f4d5b2200a7072e4cd5d4a8a225c))
* **spa:** «Reintentar todo lo fallido» reintenta también lo que no está cargado ([33ad62f](https://github.com/photonne/photonne/commit/33ad62f23be48c5a369f6c653987114cc4908cd2))
* **spa:** el editor de fecha usa lo que dice el servidor sobre la fecha ([6d78e34](https://github.com/photonne/photonne/commit/6d78e349a9e8d58bacb3cf2a04c064c4d56c0bc5))
* **spa:** el visor nombra las caras sin pedir cada persona ([7359517](https://github.com/photonne/photonne/commit/7359517e9406322d997c02b8a3d98b65831521b5))
* **spa:** la rejilla de un grupo del mapa con la forma de cada foto y sus vídeos ([80827a7](https://github.com/photonne/photonne/commit/80827a7b01c5f13f9d3c7181aae205a33e1c92fa))
* **spa:** la vista por años llena sus filas en pantallas anchas ([6b252d3](https://github.com/photonne/photonne/commit/6b252d3fc4f3825d4652b511903a6ad0c455c7c5))
* **spa:** las tiras del visor piden la miniatura con su versión ([a41b2b5](https://github.com/photonne/photonne/commit/a41b2b5da23a07184e9631c9bf0be8e68d8ddb18))


### Correcciones

* **server:** la vista por años trae todas las fotos de muestra que se piden, hasta 240 ([1443fe3](https://github.com/photonne/photonne/commit/1443fe3c33779b34c47463d2d74e42892702e5c1))

## [2.16.1](https://github.com/photonne/photonne/compare/server-v2.16.0...server-v2.16.1) (2026-11-28)


### Correcciones

* **server:** las fotos de Android ya no son ráfagas ni los vídeos 1080p capturas ([13b2933](https://github.com/photonne/photonne/commit/13b29331dc9c09ba2da3819f3450e9be248bb85a))

## [2.16.0](https://github.com/photonne/photonne/compare/server-v2.15.0...server-v2.16.0) (2026-11-15)


### Novedades

* **spa:** las ramas de la constelación van en pack ([ca17ddb](https://github.com/photonne/photonne/commit/ca17ddb10c829f926048cb8a6a35c7554ca55677))

## [2.15.0](https://github.com/photonne/photonne/compare/server-v2.14.0...server-v2.15.0) (2026-11-14)


### Novedades

* **server:** «soy yo», la persona que es el propio usuario ([24e249b](https://github.com/photonne/photonne/commit/24e249b2a5c487a193cf88663ccd3e63b6e8fd94))
* **spa:** «soy yo» en la ficha de una persona ([074ab61](https://github.com/photonne/photonne/commit/074ab61c7e60f40dceb2b7a3e45d20dbe0f40703))

## [2.14.0](https://github.com/photonne/photonne/compare/server-v2.13.0...server-v2.14.0) (2026-11-13)


### Novedades

* **server:** ramas de la constelación, de quién nace cada persona ([e500450](https://github.com/photonne/photonne/commit/e500450c78554fe7d7af51db90e3e13393b1ca90))
* **spa:** la constelación ocupa toda la ventana, con cápsulas flotantes ([bb40d31](https://github.com/photonne/photonne/commit/bb40d31b8a5533c9f3290a2b5f11dc813526de89))
* **spa:** más parentescos sugeridos al elegir la relación ([2a60b2a](https://github.com/photonne/photonne/commit/2a60b2a75d2eb6b4e50ded4653887a2700ddf949))
* **spa:** ramas en la constelación, una persona nace de la estela de otra ([81974a7](https://github.com/photonne/photonne/commit/81974a7780ff80cbcecf03cf767f3a9379a87b16))

## [2.13.0](https://github.com/photonne/photonne/compare/server-v2.12.2...server-v2.13.0) (2026-11-13)


### Novedades

* **server:** relación de cada persona y datos para la constelación ([1f156a2](https://github.com/photonne/photonne/commit/1f156a2db30ed01b1c91ef9faf2276a79c855183))
* **spa:** constelación de personas a lo largo del tiempo ([7cdfa94](https://github.com/photonne/photonne/commit/7cdfa9451f27e6ae0b80603c5eb6c58622ead9fd))
* **spa:** relación de cada persona desde su ficha ([dec05d8](https://github.com/photonne/photonne/commit/dec05d886ec9fd09ca975e646134392ee542cece))

## [2.12.2](https://github.com/photonne/photonne/compare/server-v2.12.1...server-v2.12.2) (2026-11-13)


### Correcciones

* **ci:** ignorar en dependabot las mayores de .NET para subirlas a mano ([1aebc52](https://github.com/photonne/photonne/commit/1aebc526574c8a986753cb062a28862eb77bcc1e))


### Dependencias

* **server:** Bump Magick.NET-Q8-AnyCPU and 9 others ([d4b3f69](https://github.com/photonne/photonne/commit/d4b3f69f391372c5343673f765c99727ab0514e0))
* **spa:** bump @inlang/paraglide-js in /src/Client.SPA ([ac77f0d](https://github.com/photonne/photonne/commit/ac77f0d719dae5604ea0dc76bc354c5b46d12476))
* **spa:** bump the npm-minor group across 1 directory with 15 updates ([a4d0a4b](https://github.com/photonne/photonne/commit/a4d0a4bd77410da7e6fb8b2b8433e8552fdf9224))

## [2.12.1](https://github.com/photonne/photonne/compare/server-v2.12.0...server-v2.12.1) (2026-11-12)


### Correcciones

* **server:** El agrupamiento de caras deja de repetir el filtro de visibilidad en cada vecino ([a041bed](https://github.com/photonne/photonne/commit/a041bedfaa1778334224a0a05289bad5692df6c1))
* **server:** El log del contenedor deja de crecer sin límite ([2ac14bc](https://github.com/photonne/photonne/commit/2ac14bc1f68deb7da8afc300520ffd27094641ed))
* **server:** Las variables de configuración con puntos llegan al servidor ([74a672d](https://github.com/photonne/photonne/commit/74a672ddd0f60ae14bd0ee432515315b064e78cc))
* **server:** Los mensajes por fichero pasan a ILogger en nivel Debug ([abf3a60](https://github.com/photonne/photonne/commit/abf3a603c0ee787a6383ae86f9cf5bec0f79b6fc))


### Dependencias

* **ml:** Vuelve a Python 3.12 en la imagen ML ([8004ccc](https://github.com/photonne/photonne/commit/8004ccc149dac40fa0abff0570ba65958dfd95c8))
* **server:** Bump the nuget-minor group with 1 update ([6132a27](https://github.com/photonne/photonne/commit/6132a2724ddcb4cd6fc99041abe50304c22ec513))
* **spa:** bump the npm-minor group in /src/Client.SPA with 5 updates ([e946d72](https://github.com/photonne/photonne/commit/e946d7244ef9db3dd2da315d6317906a3f6df126))

## [2.12.0](https://github.com/photonne/photonne/compare/server-v2.11.1...server-v2.12.0) (2026-10-31)


### Novedades

* **server:** Las carpetas del servidor en el volumen de miniaturas dejan de estar ocultas ([f946b13](https://github.com/photonne/photonne/commit/f946b137113ea484a1507c3291cf9772c230ad05))
* **server:** Las copias de vídeo respetan el espacio libre y pueden ir a otro disco ([d9f75fe](https://github.com/photonne/photonne/commit/d9f75fe3502f3050a2c8d08d8cf5d114674226d6))

## [2.11.1](https://github.com/photonne/photonne/compare/server-v2.11.0...server-v2.11.1) (2026-10-30)


### Correcciones

* **spa:** no mostrar un error 500 al salir de los ajustes del servidor ([9dab57a](https://github.com/photonne/photonne/commit/9dab57a6111d604c4530346ad2c6f9f2ab5932cc))

## [2.11.0](https://github.com/photonne/photonne/compare/server-v2.10.1...server-v2.11.0) (2026-10-29)


### Novedades

* **server:** Copias de vídeo con NVENC y límite de hilos de ffmpeg ([6b223c5](https://github.com/photonne/photonne/commit/6b223c51c599123d7d449de2ab22efb30b04a93e))
* **spa:** interruptores de recuerdos, ubicaciones, lugares y viajes en las tareas nocturnas ([6b0eac0](https://github.com/photonne/photonne/commit/6b0eac0bfe69e18e7321d187d76067af53e50321))


### Correcciones

* **api:** agrupar duplicados en la base de datos para no agotar el timeout del cliente ([040480b](https://github.com/photonne/photonne/commit/040480b63533768f289b6e1b337c2af7e6bff186))
* **api:** contar y elegir las portadas de las carpetas en la base de datos ([03a0a98](https://github.com/photonne/photonne/commit/03a0a98ceef57be88a4509ccdc89282ba081c6b8))
* **api:** proyectar en SQL los puntos del mapa en vez de cargar cada foto con su EXIF y miniaturas ([8340560](https://github.com/photonne/photonne/commit/8340560de3bbc0bacae010cc7e6682c44a387f82))
* **api:** regenerar los recuerdos al cambiar el día y no servir «Un día como hoy» de otra fecha ([d230598](https://github.com/photonne/photonne/commit/d2305988f23cfe01a648b059c357bf5d5b8da79e))

## [2.10.1](https://github.com/photonne/photonne/compare/server-v2.10.0...server-v2.10.1) (2026-10-28)


### Dependencias

* **docker:** bump node from 22-alpine to 26-alpine in /src/Server.Api ([#127](https://github.com/photonne/photonne/issues/127)) ([58a5d37](https://github.com/photonne/photonne/commit/58a5d37e4b8297f2386b31ddd6742a2ecde0a31a))
* **server:** Bump Magick.NET-Q8-AnyCPU from 14.17.1 to 15.0.0 ([#139](https://github.com/photonne/photonne/issues/139)) ([16a4a48](https://github.com/photonne/photonne/commit/16a4a484bf0c23d556e2fb552e38787383dbbb57))
* **server:** Bump the nuget-minor group with 14 updates ([#138](https://github.com/photonne/photonne/issues/138)) ([d38c08e](https://github.com/photonne/photonne/commit/d38c08e05e2753d11d885f946192409197b0f07e))
* **spa:** bump @types/node from 22.20.5 to 26.6.5 in /src/Client.SPA ([#135](https://github.com/photonne/photonne/issues/135)) ([3a58abf](https://github.com/photonne/photonne/commit/3a58abf8c4598514a5ad9911556e9eed8122367f))
* **spa:** bump the npm-minor group in /src/Client.SPA with 13 updates ([#132](https://github.com/photonne/photonne/issues/132)) ([902666c](https://github.com/photonne/photonne/commit/902666cd97747d68fe6d33761781f3c1f8537651))
* **spa:** Sube vitest, @vitest/browser-playwright y vitest-browser-svelte juntos a vitest 5 ([#142](https://github.com/photonne/photonne/issues/142)) ([2538cf0](https://github.com/photonne/photonne/commit/2538cf0846653fdcb11ba4e437f9ba43d4163e1b))

## [2.10.0](https://github.com/photonne/photonne/compare/server-v2.9.0...server-v2.10.0) (2026-10-27)


### Novedades

* Conectar la app móvil al servidor con un QR desde la web ([800a918](https://github.com/photonne/photonne/commit/800a918a906fc040c08fd5641bd080097bf1f46f))
* Duplicados: conservar la mejor copia, «solo esta» y la carpeta que distingue cada copia ([2fd94fc](https://github.com/photonne/photonne/commit/2fd94fcad8be5376ece6831006270ffc4e66f4e7))
* Guardar un recuerdo (un viaje, un año…) como álbum ([a5328fa](https://github.com/photonne/photonne/commit/a5328fa0bdd0f30d904bfddc224bcd8664d0c2ea))
* **server:** Buscar por etiqueta, cámara y lugar ([7e302ab](https://github.com/photonne/photonne/commit/7e302ab2f43098a22a6497feb364d03f7c6f758b))
* **server:** Cola de «¿Quién es?» con las sugerencias de caras de todas las personas ([267e27a](https://github.com/photonne/photonne/commit/267e27a1ef77bf73249221d3af6494768f342eeb))
* **server:** Convertir un álbum inteligente en normal, y reglas de fecha móvil ([6838aca](https://github.com/photonne/photonne/commit/6838acafcb886fd219824917352f8db83b858ccc))
* **server:** Copias H.264 de los vídeos que no se reproducen en todas partes ([5ea4f3b](https://github.com/photonne/photonne/commit/5ea4f3b2a3b29d9fe6a89fe8388d9bd90b6b8a4e))
* **server:** El detalle de una foto dice el id de su lugar ([e37e5a6](https://github.com/photonne/photonne/commit/e37e5a65e6576237d9f433bb288800afc68ea4f3))
* **server:** Entrar con un proveedor OpenID Connect ([bdac6e7](https://github.com/photonne/photonne/commit/bdac6e7029a3646e43dba1868ba677ad3b0996cb))
* **server:** Flujo de eventos (SSE) para que los clientes recarguen solos ([767ccc5](https://github.com/photonne/photonne/commit/767ccc583e102c083f4bc6b2c2966b87883fb27e))
* **server:** Lista de los lugares de mis fotos, con recuento y portada ([67f1547](https://github.com/photonne/photonne/commit/67f1547ae3e26d4724f1b7aebe417a4b04eb0627))
* **server:** ThumbHash de cada miniatura para pintar un boceto mientras carga ([1477420](https://github.com/photonne/photonne/commit/1477420611bdf627722991b0de8d131acbde4c5e))
* **server:** Verificación en dos pasos (TOTP) con códigos de recuperación ([79385c1](https://github.com/photonne/photonne/commit/79385c1fdd90f8426e82ea3f65009676b0044b4c))
* **spa:** Al deshacer en el visor se vuelve a la foto recuperada ([6433f8a](https://github.com/photonne/photonne/commit/6433f8a7ef532cf84b0764581c7147b8665cd614))
* **spa:** Añadir fotos desde dentro de un álbum o una carpeta ([8fc3eb4](https://github.com/photonne/photonne/commit/8fc3eb4dc87de5fd209b008703073400064b2165))
* **spa:** Botón «Entrar con …» cuando el servidor tiene un proveedor OpenID ([21bc7cd](https://github.com/photonne/photonne/commit/21bc7cd0b19a5a25fe7a71054c21e220a37cff08))
* **spa:** Cada año de «Ir a una fecha» dice cuántas fotos tiene ([3751694](https://github.com/photonne/photonne/commit/37516943a4777f259befda46eff31605cb7f2741))
* **spa:** Cada foto de la papelera dice cuántos días le quedan ([aca16d1](https://github.com/photonne/photonne/commit/aca16d12ffe9d8ff510b6e7a58aaba9504aee588))
* **spa:** Cola «¿Quién es?» y fusionar al dar un nombre que ya existe ([f66913f](https://github.com/photonne/photonne/commit/f66913f7d6292fb56cbc71b7bd18e4f1852332df))
* **spa:** El visor y las historias reproducen los vídeos desde /playback ([a5abf2c](https://github.com/photonne/photonne/commit/a5abf2ce128f8a7177115e8e8ae340b896a4e2b1))
* **spa:** La búsqueda empieza con las búsquedas recientes y los lugares ([e2cd51d](https://github.com/photonne/photonne/commit/e2cd51d3930a640c1c42064f6469a8d88f9b0ec1))
* **spa:** La rejilla pinta el boceto ThumbHash de cada foto hasta que carga ([4ecd897](https://github.com/photonne/photonne/commit/4ecd8970da7118642b69ecbd9e76fd029e6b09da))
* **spa:** La selección dice qué fechas abarca y cuánto ocupa ([c90a3b8](https://github.com/photonne/photonne/commit/c90a3b8946bbe29bf9d13fb7e7ba7eaf89e5a952))
* **spa:** La web escucha el flujo de eventos y recarga lo que ha cambiado ([67056f7](https://github.com/photonne/photonne/commit/67056f79c9558d16c672c1faf15de568b47454b8))
* **spa:** Los metadatos del visor llevan a sus fotos ([6829656](https://github.com/photonne/photonne/commit/6829656d8cff52bc14e4a5d90bb4731be8009de0))
* **spa:** Reglas a un toque, convertir en álbum normal y fechas móviles en los álbumes inteligentes ([52eeb38](https://github.com/photonne/photonne/commit/52eeb3842fe1178375fe9aa1b3af9c4f703d7b0c))
* **spa:** Verificación en dos pasos: entrar con código, activarla y quitarla ([af1cf74](https://github.com/photonne/photonne/commit/af1cf74625f7a4f7570d24b023e44c16f3eaf543))


### Correcciones

* **server:** Contraseñas de usuario con PBKDF2 y sal en lugar de SHA-256 sin sal ([9123f68](https://github.com/photonne/photonne/commit/9123f68dc371e1ef830effa9ab0229c4b88606f4))
* **server:** La papelera dice cuándo se borró cada elemento ([dd2fed1](https://github.com/photonne/photonne/commit/dd2fed1fcc674f9b239e9e7af7b95f2c19731b47))
* **server:** Sin clave JWT ni contraseña de admin de ejemplo, y pgAdmin solo bajo demanda ([74d4d2b](https://github.com/photonne/photonne/commit/74d4d2b8b5bfb07f39a13e0f4054a80864d42104))
* **spa:** Los fijados con nombre largo no ensanchan el menú lateral ([315b364](https://github.com/photonne/photonne/commit/315b3645d5fb17844ead9a595e00007fda295e0f))

## [2.9.0](https://github.com/photonne/photonne/compare/server-v2.8.0...server-v2.9.0) (2026-10-25)


### Novedades

* **native:** Fijados en el orden que el usuario elige en la web ([a6e96cd](https://github.com/photonne/photonne/commit/a6e96cdc93242a1bffebb7c9797ddc19f492bd68))
* **server:** Guardar las fotos quitadas de un álbum para poder listarlas y devolverlas ([cfed530](https://github.com/photonne/photonne/commit/cfed5300dead6d59dbcd4da9593645f97a393c99))
* **server:** Quitar fotos de un álbum por lotes, listar las quitadas y restaurarlas ([2a0d5ef](https://github.com/photonne/photonne/commit/2a0d5efb1a5f9007f1d9206c636ea65c66a1d493))
* **spa:** Asa de arrastre en los fijados del menú lateral para saber que se pueden reordenar ([#120](https://github.com/photonne/photonne/issues/120)) ([015a3f8](https://github.com/photonne/photonne/commit/015a3f892ca38b5c1ea23ecdb2240080bb138c7c))
* **spa:** Los fijados del menú lateral se reordenan arrastrándolos o con Alt + ↑/↓ ([d6abd15](https://github.com/photonne/photonne/commit/d6abd155188ddd51b542e4495efa861d24ccf209))
* **spa:** Quitadas recientemente en los álbumes, y confirmar al quitar muchas fotos ([4e4f5b0](https://github.com/photonne/photonne/commit/4e4f5b05090cf24f8375d4f4b0dd301cfd77292d))


### Correcciones

* **server:** compartir un álbum inteligente da acceso a sus fotos ([b786b53](https://github.com/photonne/photonne/commit/b786b53e929a4d15f142e511c1ad305a6210cbc8))
* **spa:** Los estados vacíos de las colecciones a tamaño completo y con icono propio ([904b48e](https://github.com/photonne/photonne/commit/904b48e3497a757abc6189e1988344d79046ea5e))
* **spa:** Todos los estados vacíos con icono, título y subtítulo ([455b022](https://github.com/photonne/photonne/commit/455b0221462eb4c09b544cad646013eb67f23607))

## [2.8.0](https://github.com/photonne/photonne/compare/server-v2.7.0...server-v2.8.0) (2026-10-21)


### Novedades

* **spa:** Cuadrícula con proporción 1:1 u original, en las opciones de visualización y en Ajustes ([76f10ac](https://github.com/photonne/photonne/commit/76f10acf45b62d156ef13037d4264b1e578fe94a))
* **spa:** El mapa ocupa toda la ventana, con el título y el panel flotando ([6ec26a5](https://github.com/photonne/photonne/commit/6ec26a53c1384f0ae4f96d6c8d993dd6af91eae9))
* **spa:** El visor deja ver la rejilla borrosa detrás, sobre un gris translúcido ([348cb06](https://github.com/photonne/photonne/commit/348cb06427b266063a647b52f83a843dcf876328))
* **spa:** Fondo del visor más claro, para que destaquen el panel y las cápsulas ([3f7cfbe](https://github.com/photonne/photonne/commit/3f7cfbe3409f539a5fa85163815e73f6c0391939))
* **spa:** Fotos y colecciones a pantalla completa, con menús de filtros y de vista ([09b5e85](https://github.com/photonne/photonne/commit/09b5e8571d1a34b15700681c475606b0958da7ad))
* **spa:** Las subcarpetas y las fotos de una carpeta comparten un solo scroll ([229d2a3](https://github.com/photonne/photonne/commit/229d2a3b8b2168c3d2fa6318054b4a452e5f7573))
* **spa:** Navegación de tres pestañas en móvil y selección en cápsulas ([bb9f66c](https://github.com/photonne/photonne/commit/bb9f66c10fbb14e6be2b1c230c78ff6a131650b2))
* **spa:** Navegador con la foto entera y el recuadro de lo que se ve al hacer zoom en el visor ([6184256](https://github.com/photonne/photonne/commit/6184256a1e03ce7a0b5170f2edbb513fc67b0172))
* **spa:** Páginas a pantalla completa y botones de página en el cromo ([f9f3af4](https://github.com/photonne/photonne/commit/f9f3af4d2fe2cda62681762b795cd36949a62663))
* **spa:** Paleta de comandos, apertura del visor y tarjetas redondeadas ([4fb6a88](https://github.com/photonne/photonne/commit/4fb6a88284ae0380587686122ff86ae1a60255c6))
* **spa:** Shell flotante de cristal en escritorio ([c4f5c1c](https://github.com/photonne/photonne/commit/c4f5c1cfa2388b5a8f4589159c497156b78c18c2))
* **spa:** Timeline con píldoras flotantes y scrubber de cristal ([2aa2721](https://github.com/photonne/photonne/commit/2aa2721ca48b93d1f4b107a3f15e364396e249e5))
* **spa:** Tokens y controles del rediseño de cristal ([6435a41](https://github.com/photonne/photonne/commit/6435a41dd3718ccfc1422e78ca91d1cf28e42888))
* **spa:** Visor con cápsulas de cristal flotantes ([07f45ef](https://github.com/photonne/photonne/commit/07f45ef0c38bdbd9a5046ab4fb0cffee4c03f0a1))


### Correcciones

* **spa:** El árbol de carpetas se separa del menú lateral flotante ([36ca67d](https://github.com/photonne/photonne/commit/36ca67d33bced91ba4499854adae3c2029444ffd))
* **spa:** El cristal no descoloca los menús que se abren desde una cápsula ([f9ed66c](https://github.com/photonne/photonne/commit/f9ed66c9b1c098f32ca80845241c2fa254186fed))
* **spa:** El mapa llega bajo el menú lateral y el visor abierto desde él se puede cerrar ([a33c360](https://github.com/photonne/photonne/commit/a33c360b3bcc1254d09b4f64fea85412638df855))
* **spa:** El mapa mantiene el lugar exacto de la URL al cambiar de tamaño ([6f7eb65](https://github.com/photonne/photonne/commit/6f7eb65380af392d63b849364655d385848bab7d))
* **spa:** En el móvil las fotos ocupan la pantalla al bajar y el cromo vuelve al parar ([aa8b47d](https://github.com/photonne/photonne/commit/aa8b47d3f21ea35d4f6e2e162548ba8cca69b9e9))
* **spa:** Isla de navegación a su medida, foto bajo el panel de información y fondo del visor más claro ([20fa3be](https://github.com/photonne/photonne/commit/20fa3beb121ef6071ca4d2d2065065cf29dafaac))
* **spa:** La papelera ya no falla cuando un mes vuelve tras otro ([4a48547](https://github.com/photonne/photonne/commit/4a485479409f4e4c3ba0d9f7b993dead745d6d0a))
* **spa:** Las acciones de cada página flotan en el cromo y no quedan tapadas por la rejilla ([7515acf](https://github.com/photonne/photonne/commit/7515acf5b3ff6dc94bf8135e7db89ce6027568e0))
* **spa:** Las cabeceras no se salen de la pantalla en el móvil ([91afadc](https://github.com/photonne/photonne/commit/91afadc953061b0c3a7b7c81548c1027c25581bb))
* **spa:** Las colecciones incrustadas no toman la ventana entera ([848c57a](https://github.com/photonne/photonne/commit/848c57a9ca36ef8992c3ee0b0be228d17baec809))
* **spa:** Más contraste en el cristal y pestañas en cápsula flotante ([57185aa](https://github.com/photonne/photonne/commit/57185aa7038657b729eda2a692fef03d9f9f8ccb))
* **spa:** Saltar a una fecha deja su cabecera arriba con cualquier ancho ([0663f85](https://github.com/photonne/photonne/commit/0663f8524008a2c0ee6de14374604b2dbe425a4a))
* **spa:** Sin línea entre la foto y el panel de información flotante ([5e018bb](https://github.com/photonne/photonne/commit/5e018bb2484c0f511bae4f4a56a00bfc91b1f0b5))

## [2.7.0](https://github.com/photonne/photonne/compare/server-v2.6.1...server-v2.7.0) (2026-10-20)


### Novedades

* **native:** Diálogo del vídeo resumen en Android e iOS ([#109](https://github.com/photonne/photonne/issues/109)) ([c5dcf9c](https://github.com/photonne/photonne/commit/c5dcf9cda52e5bbd5550971bda5f520e5fb051d4))
* **server:** Los vídeos resumen eligen los mejores momentos de cada vídeo ([dd2a7d7](https://github.com/photonne/photonne/commit/dd2a7d761b655082f21d1df1d86d162ec47b2d50))
* **server:** Los vídeos resumen usan el ML para caras, voz, calidad y repetidos ([bb0ad9b](https://github.com/photonne/photonne/commit/bb0ad9b898544431936692bab1a5d8b6083d2128))
* **server:** Resumen automático del año a final de diciembre ([4b03e74](https://github.com/photonne/photonne/commit/4b03e7401b82e2086fd26ae531481cedf35ecab8))
* **server:** Revisar los fragmentos del vídeo resumen antes de montarlo ([5333b9a](https://github.com/photonne/photonne/commit/5333b9adef9d004d20ddde09d584df565954d3d5))
* **server:** Transiciones, títulos y música en los vídeos resumen ([c442b74](https://github.com/photonne/photonne/commit/c442b749b471246b1b6166d0e6b7a596d29baf21))
* **spa:** Página para revisar los fragmentos del vídeo resumen ([11790a7](https://github.com/photonne/photonne/commit/11790a73081cfaaa439bd7834674204ba33dab82))
* **spa:** Resumen del año cada diciembre y fila de vídeos resumen en Recuerdos ([4909ae4](https://github.com/photonne/photonne/commit/4909ae48f50c344699249b1c999f888946e751ad))
* **spa:** Títulos y música en el vídeo resumen ([f9b1092](https://github.com/photonne/photonne/commit/f9b109297480d59df25d063b7d08502f91c1037f))

## [2.6.1](https://github.com/photonne/photonne/compare/server-v2.6.0...server-v2.6.1) (2026-10-19)


### Correcciones

* **spa:** controles del vídeo accesibles y X para cerrar el panel de información ([6e83be2](https://github.com/photonne/photonne/commit/6e83be26205c7b29c18746aa92dd3448d3f4c0c2))

## [2.6.0](https://github.com/photonne/photonne/compare/server-v2.5.0...server-v2.6.0) (2026-10-18)


### Novedades

* **server:** Duración y orientación a elegir en los vídeos resumen ([6101ea6](https://github.com/photonne/photonne/commit/6101ea642583be1e115fdaafa08fb97d27c3687b))
* **server:** Vídeos resumen bajo demanda de un año o de un álbum ([692becd](https://github.com/photonne/photonne/commit/692becdd2a7b076d7bf273bbc393152e15b7c21c))
* **spa:** Crear un vídeo resumen del año o de un álbum ([70c8714](https://github.com/photonne/photonne/commit/70c8714e757c03b119a3c5eeb0b014ba786b3b91))
* **spa:** Elegir duración y orientación del vídeo resumen ([aa86277](https://github.com/photonne/photonne/commit/aa8627715be733ca061eb370c7f87f137bfc24c6))

## [2.5.0](https://github.com/photonne/photonne/compare/server-v2.4.0...server-v2.5.0) (2026-10-18)


### Novedades

* **server:** Las fotos pendientes de un lote propuesto de Organizar ([6a1ca56](https://github.com/photonne/photonne/commit/6a1ca562bb0fae2fa590fd22c6b1aaa4d9a49d98))
* **spa:** Un lote propuesto se abre solo y deja añadirle fotos de la bandeja ([dd15bc8](https://github.com/photonne/photonne/commit/dd15bc815498134de456b255cc8c8175d5597f34))

## [2.4.0](https://github.com/photonne/photonne/compare/server-v2.3.0...server-v2.4.0) (2026-10-17)


### Novedades

* **server:** Lista de vídeos y filtro por tipo en la búsqueda ([f20d335](https://github.com/photonne/photonne/commit/f20d3355322921025520c8ec5cab90d4c0b898e6))
* **spa:** Colección Vídeos en el menú y filtro de tipo en la búsqueda ([de477e0](https://github.com/photonne/photonne/commit/de477e022b1e3df5b7d6ff6ad28237d2826cabac))
* **spa:** Mover a una carpeta muestra un árbol plegable y deja crear la carpeta destino en el momento ([ee55b98](https://github.com/photonne/photonne/commit/ee55b98905e0cf478832b5f0832dd52907a90149))

## [2.3.0](https://github.com/photonne/photonne/compare/server-v2.2.0...server-v2.3.0) (2026-10-17)


### Novedades

* **spa:** En una carpeta con subcarpetas, el tamaño de las fotos va en su sección ([64f119c](https://github.com/photonne/photonne/commit/64f119c1a58ca2b6da623b76d2283b8143767296))


### Correcciones

* **spa:** La foto enfocada no pierde el foco cuando la cuadrícula se reagrupa ([982937b](https://github.com/photonne/photonne/commit/982937bbe96dceda4035f37ed002ee1eb5e7f2a7))

## [2.2.0](https://github.com/photonne/photonne/compare/server-v2.1.0...server-v2.2.0) (2026-10-16)


### Novedades

* **spa:** Las etiquetas de una tarjeta de álbum pequeña quedan en icono ([595b228](https://github.com/photonne/photonne/commit/595b2284e6c94e589ef0b60c3c8ef0f64ee3ad0f))


### Correcciones

* **spa:** Tamaño de las subcarpetas dentro de una carpeta y Fotos plegada a la vista ([e6fa29e](https://github.com/photonne/photonne/commit/e6fa29ea6912d8b264cc0b2467ef3f0e5918524e))

## [2.1.0](https://github.com/photonne/photonne/compare/server-v2.0.0...server-v2.1.0) (2026-10-16)


### Novedades

* **spa:** Slider para el tamaño de las miniaturas en Fotos, colecciones y tarjetas ([0acf7d0](https://github.com/photonne/photonne/commit/0acf7d01dbe50132bd060d323a4f3d979487d647))

## [2.0.0](https://github.com/photonne/photonne/compare/server-v1.200.2...server-v2.0.0) (2026-10-15)


### ⚠ BREAKING CHANGES

* **native:** ya no se publican instaladores de escritorio (DMG/MSI/DEB).

### Otros cambios

* **native:** retirar la app de escritorio ([8d0ca8e](https://github.com/photonne/photonne/commit/8d0ca8e998020af29e276c335b338d98d3a91109))

## [1.200.2](https://github.com/photonne/photonne/compare/server-v1.200.1...server-v1.200.2) (2026-10-15)


### Correcciones

* **api:** el aviso de actualización compara con la release de su componente ([f89a408](https://github.com/photonne/photonne/commit/f89a40872822c05a45c74cfffe86a2a7c5a4293e))
* **spa:** Los filtros de personas y carpetas de Organizar se pueden elegir pulsando el nombre ([719dfca](https://github.com/photonne/photonne/commit/719dfca8d5bfea096eafc315df81737adaaaf389))

## [1.200.1](https://github.com/photonne/photonne/compare/v1.200.0...v1.200.1) (2026-10-15)


### Correcciones

* **spa:** álbumes y carpetas: margen, años en el scrubber, fijados por sección, vista y pliegue en carpetas, barras de scroll ([5e24eaf](https://github.com/photonne/photonne/commit/5e24eaf47dc252a504d1b75f4522c1b8cb6c2144))

## [1.200.0](https://github.com/photonne/photonne/compare/v1.199.0...v1.200.0) (2026-10-14)


### Novedades

* **spa:** elegir entre mosaico y filas para las fotos ([fd4153f](https://github.com/photonne/photonne/commit/fd4153f941157b3ecfad94e05e95b9ce797739c4))
* **spa:** Explorar en barajas de tarjetas y colecciones en mosaico ([631aee3](https://github.com/photonne/photonne/commit/631aee38a7c8b3dfcc113a76b36067ff356a4e99))
* **spa:** filas de Explorar sin barra de scroll, con arrastre y flechas, y tarjetas grandes ([fc1a720](https://github.com/photonne/photonne/commit/fc1a720809e5b43149078101671b72c84f47559a))


### Correcciones

* **spa:** abrir las tarjetas de Explorar al pulsarlas y cargar el mosaico sin demora ([dfd0e3d](https://github.com/photonne/photonne/commit/dfd0e3d7418dd1a03ce5a889c0b98996f394078c))


### Reversiones

* **spa:** volver a la tira horizontal en Explorar ([680b63b](https://github.com/photonne/photonne/commit/680b63b01f050982ccfc945f763afd2865dec345))

## [1.199.0](https://github.com/photonne/photonne/compare/v1.198.0...v1.199.0) (2026-10-14)


### Novedades

* **api:** El espacio de carpetas compartidas y bibliotecas externas se mide aparte y no cuenta para la cuota ([a473800](https://github.com/photonne/photonne/commit/a4738000ceb4c59c65a98f6adec289e43b08b0c4))
* **native:** Activar la copia, la copia automática o Subir ahora pide el permiso de fotos si falta ([57d1aab](https://github.com/photonne/photonne/commit/57d1aab9aa8200c3c4010408b2aa8805636dd9fb))
* **native:** Almacenamiento y Panel separan lo personal de las carpetas compartidas y las bibliotecas externas ([1ce116e](https://github.com/photonne/photonne/commit/1ce116e08951d6d69eff78c2fc5b13a473ec6983))
* **spa:** Almacenamiento y Panel separan lo personal de las carpetas compartidas y las bibliotecas externas ([4bc41ad](https://github.com/photonne/photonne/commit/4bc41adac0e452b6cffb357f938d14ae05d741be))


### Correcciones

* **api:** Cerrar sesión en la web vuelve a revocar el refresh token en lugar de dar 404 ([b93358d](https://github.com/photonne/photonne/commit/b93358d304e6d35cf23c6ab46f415d1806869bfe))
* **native:** Arregla las tareas de admin sin progreso, el renombrado de carpetas compartidas, los favoritos en bloque y el vídeo en negro ([d3e76c3](https://github.com/photonne/photonne/commit/d3e76c396d075a67e650f15bea0c23001f46a479))
* **native:** Cierra los fallos de datos y sesión de la auditoría de Client.Native ([4efb2ac](https://github.com/photonne/photonne/commit/4efb2ac8c572fd35e273111984db3b48e64bbcf8))
* **native:** Cierra los pendientes menores de la auditoría y deja el lint de Android en verde ([272e405](https://github.com/photonne/photonne/commit/272e40542af216996426a14e35192e00bba13ee7))
* **native:** Copia de seguridad y subidas: fallos que no se recuperaban, reintentos eternos y permisos perdidos ([1258401](https://github.com/photonne/photonne/commit/12584014750eb2c760fd5dd3c4d447a9288ea757))
* **native:** Corrige las regresiones que encontró la revisión de los arreglos de la auditoría ([a4ee598](https://github.com/photonne/photonne/commit/a4ee598f243b0994b6407f8cc4ff520260ee2575))
* **native:** Detener para la copia en marcha pero conserva las fotos elegidas que esperaban detrás ([602b254](https://github.com/photonne/photonne/commit/602b254e5741c1d67fc55fc9ffde194468f89b9b))
* **native:** El timeline deja de recargar meses en bucle y recoge las fotos del dispositivo al conceder el permiso ([edd829c](https://github.com/photonne/photonne/commit/edd829ca5512dc28f33a8ae6c5be49eb3291ac94))
* **native:** iOS deja de volver a comprobar una foto, y de bajarla de iCloud, cuando solo cambia su fecha ([9d4b309](https://github.com/photonne/photonne/commit/9d4b309e2aee2fd595f0250e1ffdd0dada0470d8))
* **native:** La copia conserva lo omitido y lo ya copiado cuando iOS cambia la fecha de una foto, y no pierde selecciones ([f517a0b](https://github.com/photonne/photonne/commit/f517a0bfe6977ff389560a55e46b2864f5f7a229))
* **native:** Las cargas canceladas ya no se pintan como error ni las respuestas tardías caen en otra entidad ([86643c3](https://github.com/photonne/photonne/commit/86643c37340813ec59946b7ce4f492f113dd12b4))
* **native:** Listas que se quedaban desactualizadas tras favoritos, mover, borrar o renombrar ([ba283b7](https://github.com/photonne/photonne/commit/ba283b748956bbe73fa608521e9889c7058de342))
* **native:** Sin permiso de fotos, Copia muestra un aviso con Dar acceso en lugar de un error ([f05021b](https://github.com/photonne/photonne/commit/f05021b63418f7b42c9e32f295483d41c26e5673))
* **spa:** Compartido pasa a verde para no confundirse con los vídeos azules de la app nativa ([416fcf7](https://github.com/photonne/photonne/commit/416fcf79c749280ac511967a5e828ef4c951b39e))

## [1.198.0](https://github.com/photonne/photonne/compare/v1.197.0...v1.198.0) (2026-10-12)


### Novedades

* **api:** Crear un usuario con -1 lo deja sin cuota aunque haya una por defecto ([8041c2f](https://github.com/photonne/photonne/commit/8041c2f8d893fc875259e8adbba93e9e1cfe7ba0))
* **api:** La subida de invitados devuelve la foto como la lista la página del enlace ([89583c6](https://github.com/photonne/photonne/commit/89583c61db7ba759045fa8bec0321a314e374598))
* **api:** Un endpoint fija el favorito en vez de alternarlo ([5148dc4](https://github.com/photonne/photonne/commit/5148dc4f824477fc865f5f9b5ca8989e8c9a71d1))
* **native:** El bus de mutaciones tiene un evento para los assets movidos de carpeta ([0ad50e3](https://github.com/photonne/photonne/commit/0ad50e3159b73062d09df504bcaddfcdfce1e28a))
* **native:** El favorito se fija con PUT y cae al toggle en servidores antiguos ([613a94a](https://github.com/photonne/photonne/commit/613a94ab43e74efa537f7050130a14cbd2d25239))
* **native:** Las notas de versión del servidor se leen formateadas y sus enlaces se abren ([9d97104](https://github.com/photonne/photonne/commit/9d97104e8b01c65e063195ca54dd1127ef3f02e5))
* **native:** Las subidas manuales se ven y se anuncian desde cualquier pantalla ([c58ef63](https://github.com/photonne/photonne/commit/c58ef6300700a77e74c98e2f91bcd4aa47ff212a))
* **spa:** El panel de información del visor se puede ensanchar o estrechar arrastrando su borde ([d8ff230](https://github.com/photonne/photonne/commit/d8ff23022e8242d2581e8f927edfd416899f2b2f))
* **spa:** El visor y la acción en lote fijan el favorito en vez de alternarlo ([54231f9](https://github.com/photonne/photonne/commit/54231f9b39132d77d787811c70ce06bf1e712e35))
* **spa:** La tira de sugerencias de la bandeja de Organizar se puede plegar ([2c641f1](https://github.com/photonne/photonne/commit/2c641f17afa86b089b4caf0d64eca675a43812c6))
* **spa:** Las fotos de un invitado aparecen en el álbum sin volver a abrir el enlace ([66b9433](https://github.com/photonne/photonne/commit/66b94334940e20646ec5dfaa3e5c3b73fbc1902b))


### Correcciones

* **api:** El toggle de favorito exige poder leer la foto ([dc82684](https://github.com/photonne/photonne/commit/dc8268436601c690698e8adc9acd55ef79a82e1d))
* **api:** En la demo, una subida que supera los 25 MB responde 413 con el ApiError de Photonne ([604fee5](https://github.com/photonne/photonne/commit/604fee503ca05cecbd008d76275c05a77e8b60b6))
* **api:** La sincronización usa los mismos límites y mensajes que la subida ([86d8be9](https://github.com/photonne/photonne/commit/86d8be9975ac261d2033da27edde5aec7377255f))
* **native:** «Archivos grandes» atiende el cambio de cantidad aunque esté cargando ([f564343](https://github.com/photonne/photonne/commit/f56434356406ea739ff667eb29ba8986e92eb139))
* **native:** «Mis enlaces» y los enlaces del álbum se recargan al abrirse ([8c97add](https://github.com/photonne/photonne/commit/8c97add9133ef0437a12532c4e0d35fc6de56280))
* **native:** Aceptar o descartar una sugerencia de cara avisa si falla ([e0bc8d7](https://github.com/photonne/photonne/commit/e0bc8d7f934f09d3c9d61fd8cde6c90acde68646))
* **native:** Añadir fotos a un álbum recarga su recuento real y su portada ([2ca9057](https://github.com/photonne/photonne/commit/2ca9057ee346f2da057fc8115ee29d3e6367cae5))
* **native:** Borrar duplicados avisa al resto de la app ([5d4e85b](https://github.com/photonne/photonne/commit/5d4e85b89b244d82164c6965fbc3d4a7ea58d788))
* **native:** Cambiar el nombre de usuario recarga Carpetas ([4572717](https://github.com/photonne/photonne/commit/4572717c213f60ff1170cfb34b209fdf39ff27f0))
* **native:** Cancelar el escaneo de una biblioteca lo detiene en el servidor ([4ed7cb6](https://github.com/photonne/photonne/commit/4ed7cb60b3d91be7f9028749b6835a931a567e2d))
* **native:** Cancelar una subida manual la cancela de verdad ([9be8d77](https://github.com/photonne/photonne/commit/9be8d7712f8b53dc4a510427466951b4d5edaf15))
* **native:** Cerrar sesión avisa de las subidas manuales en curso ([5a76a9c](https://github.com/photonne/photonne/commit/5a76a9c6ec14318290b823a413b5ea34ae5c1637))
* **native:** Crear un usuario con la cuota vaciada lo deja sin cuota ([9f55c5e](https://github.com/photonne/photonne/commit/9f55c5eb6ea6a457d0ba1ead982ed93a4215527e))
* **native:** Crear un usuario respeta los valores por defecto del servidor ([c0b9e13](https://github.com/photonne/photonne/commit/c0b9e13a5376a9ea9ce455460ec366d81d4f3ef6))
* **native:** Descargar una foto y Compartir escriben el original en un fichero mientras llega ([eb65059](https://github.com/photonne/photonne/commit/eb650596f748a63358ec2b99fc279bb2ba910ee8))
* **native:** Deshacer en Fotos recarga solo los meses afectados y deja de parpadear ([c566669](https://github.com/photonne/photonne/commit/c566669ba614acf8cc630b00502da7a722dceff1))
* **native:** Desvincular fotos de una persona deja todo coherente ([571792d](https://github.com/photonne/photonne/commit/571792d75b585b24bb868b9e9c0bd80fb108aa88))
* **native:** Editar un usuario permite quitarle la cuota ([0376349](https://github.com/photonne/photonne/commit/03763498f94a994ec08120a879fee1f7c1b9fd9c))
* **native:** El destino de Mover por condiciones distingue carga y error de una lista vacía ([782dbcc](https://github.com/photonne/photonne/commit/782dbcc5a69a3a70e0568a99edb6c2e7c6c5786c))
* **native:** El mapa se entera de lo que se archiva, se borra o se restaura ([c1cedfc](https://github.com/photonne/photonne/commit/c1cedfc7837edc89d65c461139132dcc9408e8e8))
* **native:** El Shift+clic del timeline ya no se salta los meses sin cargar ([0424a58](https://github.com/photonne/photonne/commit/0424a585fff8518f3d31051c941912c8bfcbaa5d))
* **native:** El snackbar respeta los tiempos de accesibilidad, se pausa al tocarlo y no tumba un Deshacer ([43ff028](https://github.com/photonne/photonne/commit/43ff028f8f1ac8f4f941672c67223bbd9a1857c4))
* **native:** El visor de Fotos carga el mes anterior al ir hacia atrás ([658c1b8](https://github.com/photonne/photonne/commit/658c1b8f4633e8c38e08cd509247a553ee9b668e))
* **native:** El visor y el mapa atienden el evento de assets movidos de carpeta ([a77a2a2](https://github.com/photonne/photonne/commit/a77a2a236fdd03f3d027dba05153a96065adc4bf))
* **native:** El visor ya no invierte el corazón de una foto marcada desde la rejilla ([835ddbb](https://github.com/photonne/photonne/commit/835ddbb261a49c8403dcd4ceab40614a6c00c037))
* **native:** En iOS, Descargar abre la hoja para guardar el archivo y borra el temporal al cerrarla ([8d64330](https://github.com/photonne/photonne/commit/8d6433035e920360c94589b2e9cba1d3cbca3d10))
* **native:** Explorar enseña lo que sí carga cuando algo falla ([6f5224a](https://github.com/photonne/photonne/commit/6f5224a33d4ae26ae259d762774036463c4a4b5a))
* **native:** La administración avisa de lo que la demo no deja hacer ([90f2baf](https://github.com/photonne/photonne/commit/90f2bafcde944bb40a1beebd033e77dfb92f0687))
* **native:** La cuota avisa cuando está casi llena o superada ([610af98](https://github.com/photonne/photonne/commit/610af985dce00f2d8094cacedc2fb83cd11ad325))
* **native:** La descarga masiva escribe el ZIP en un fichero mientras llega, sin cargarlo en memoria ([b55d74b](https://github.com/photonne/photonne/commit/b55d74b0a9c20389094bb05670b078cce1904cf6))
* **native:** La subida manual manda los archivos en streaming sin cargarlos en memoria ([9399c0c](https://github.com/photonne/photonne/commit/9399c0c709f2b9fcd4e0fd25d3ed2e1945334c0b))
* **native:** La subida manual mira el tamaño antes de leer y avisa de lo que se queda fuera ([ac79aca](https://github.com/photonne/photonne/commit/ac79aca39dda075e98f67356cb998d2204d29604))
* **native:** Las fotos borradas ya no reaparecen en el timeline al llegar un mes rezagado ([1c9457c](https://github.com/photonne/photonne/commit/1c9457cf0d0fa01684fbcc51d06c0b50944d2d22))
* **native:** Las listas paginadas avisan cuando falla la página siguiente ([f8cc570](https://github.com/photonne/photonne/commit/f8cc570b24cbabff0dd936c4dcc74c7d5c7d4bd0))
* **native:** Las listas paginadas no vuelven a la primera página tras borrar o deshacer ([f46bdfe](https://github.com/photonne/photonne/commit/f46bdfe7e4ebf53a61aff7e208a9cbd9279e3653))
* **native:** Las notificaciones no mezclan filtros, se refrescan desde el principio y deshacen el marcado fallido ([274bf2d](https://github.com/photonne/photonne/commit/274bf2d731959502923642cc04329bbb40ee5506))
* **native:** Las tareas de mantenimiento refrescan la biblioteca y el historial dice cuándo no lo sabe ([28e97a9](https://github.com/photonne/photonne/commit/28e97a9cbcda9aa700ae51d08afdc56cfa1045d6))
* **native:** Los permisos de biblioteca no se aplican a otra biblioteca ni pierden errores ([e3124a6](https://github.com/photonne/photonne/commit/e3124a6c078af2034688fd5e83c1bc2cc9678a3c))
* **native:** Los selectores de álbum y carpeta distinguen carga y error de una lista vacía ([abb4276](https://github.com/photonne/photonne/commit/abb4276f3cba268517b13e89fc3e0f15aaccaf24))
* **native:** Los selectores de condiciones muestran el error de carga con Reintentar ([6057ffb](https://github.com/photonne/photonne/commit/6057ffb2587c5cb19495840e133409d05ce68e01))
* **native:** Los streams de progreso de administración funcionan en iOS ([cc05e11](https://github.com/photonne/photonne/commit/cc05e1189a48ba4f5fedfb5792b09051015d2934))
* **native:** Mover a carpeta cuenta lo que el servidor movió de verdad y refresca Carpetas ([ceba5cd](https://github.com/photonne/photonne/commit/ceba5cdebdda3b411d6be8579bb2c9aa824adf23))
* **native:** Parar la verificación de la copia ya no marca archivos como ilegibles ([21ae770](https://github.com/photonne/photonne/commit/21ae7709aa58097c3cfe7607c2049aa8fb0de5a6))
* **native:** Quitar y volver a poner el corazón en el visor ya no hace desaparecer la foto de Favoritos ([1d80cf3](https://github.com/photonne/photonne/commit/1d80cf3f49bec1bdc3c543b785df812c0f90e51e))
* **native:** Recargar la papelera compartida no mezcla páginas de la lista anterior ([9aa0869](https://github.com/photonne/photonne/commit/9aa0869d3e4a18c6070a0a019b5769e98ffb7c00))
* **native:** Restaurar fechas pide confirmación antes de escribir en los originales ([c8a7ec9](https://github.com/photonne/photonne/commit/c8a7ec91df07f496715bc178c319ee70d5f7bc37))
* **native:** Sin IA en el servidor, la búsqueda pasa a texto y lo avisa ([847a594](https://github.com/photonne/photonne/commit/847a5949009f6dfcb30ceef64dccf3a250c2d510))
* **native:** Un 413 de un proxy ya no se presenta como el límite de subida de Photonne ([9cec110](https://github.com/photonne/photonne/commit/9cec11050e49f05e9fff4b2339ffd89a42362cfd))
* **native:** Un fallo al desarchivar ya no pisa lo que ha cambiado en Archivo mientras tanto ([8adbcb7](https://github.com/photonne/photonne/commit/8adbcb7b3e2d27d43422e8f1dd477619a0e7119c))
* **native:** Un segundo Supr seguido en escritorio ya no se pierde ([4cc2c33](https://github.com/photonne/photonne/commit/4cc2c335a5276b0d61447d98b9a7afaec63d8da4))
* **native:** Una búsqueda que falla ya no deja los resultados de la anterior ([78ebee5](https://github.com/photonne/photonne/commit/78ebee5f49b9613af4966677e995bb2974bca4b5))
* **server:** Fijar un álbum o una carpeta responde la misma fecha que se guarda ([338388e](https://github.com/photonne/photonne/commit/338388ec77f7d17ec9c74ec6eecb78eb8ce973a3))
* **server:** La descarga en ZIP se escribe en la respuesta mientras se monta, sin cargarla en memoria ([733bb64](https://github.com/photonne/photonne/commit/733bb64dc3e4dbee59b7af7fcc1a01e6d6a323c4))
* **server:** La sincronización solo deduplica contra la biblioteca del propio usuario ([228ef83](https://github.com/photonne/photonne/commit/228ef836fc9c2e69f083a90ee2eb9466fc889300))
* **server:** La subida con sesión y la consulta por checksum solo miran la biblioteca del propio usuario ([89366ff](https://github.com/photonne/photonne/commit/89366ff9475ba357204520fa43c7a00e17065299))
* **server:** La subida conserva la fecha de modificación del archivo en Linux ([068e519](https://github.com/photonne/photonne/commit/068e519152640de6b502447e7ca45fb0edbd6fa6))
* **server:** La subida de invitados solo descarta duplicados de las fotos del dueño del enlace ([209c477](https://github.com/photonne/photonne/commit/209c477f45aecfca06b5a6edd86080ffb98802fc))
* **server:** Leer las cajas de un MP4 o HEIC ya no puede desbordar la pila ([0bd9103](https://github.com/photonne/photonne/commit/0bd91034b372066750fa395f00f33f3fc4f902c5))
* **server:** Sube ImageSharp a 4.1.3, que corrige las vulnerabilidades conocidas de la 4.1.1 ([93778f6](https://github.com/photonne/photonne/commit/93778f6a33e563a3947e09e6eca3c19e6c0c1f67))
* **spa:** Crear un usuario con «Sin límite» ya no le pone la cuota por defecto ([2c7e715](https://github.com/photonne/photonne/commit/2c7e715eba8dd2cdfdd01d6fe0f43838a729d542))
* **spa:** Un 413 de un proxy ya no se presenta como el límite de subida del servidor ([8c4ed34](https://github.com/photonne/photonne/commit/8c4ed34c80389fdb3d7a356a1162e2e626dd5d6f))

## [1.197.0](https://github.com/photonne/photonne/compare/v1.196.0...v1.197.0) (2026-10-11)


### Novedades

* **spa:** El buscador busca con IA por defecto y ocupa todo el ancho ([261bdcc](https://github.com/photonne/photonne/commit/261bdccc83eb8db2ee20dc303a88fd4d930ea4c7))
* **spa:** El menú de usuario muestra quién eres y deja el idioma en Ajustes ([a60353f](https://github.com/photonne/photonne/commit/a60353f53c5dea4195893a0460ecea1b531eebb5))
* **spa:** El visor acepta Retroceso, A, Espacio/K y ? con una ayuda de atajos ([db96f94](https://github.com/photonne/photonne/commit/db96f94f42f0d19c58b3ff8d53072a18909263ed))
* **spa:** En el móvil, el árbol de Carpetas se abre como un cajón ([a94619c](https://github.com/photonne/photonne/commit/a94619c1629b3379647cb3b82097eacc3e4d90dc))
* **spa:** En pantallas estrechas la barra lateral es un cajón superpuesto ([496757e](https://github.com/photonne/photonne/commit/496757e1da0acf34694fa720a41f9e14309023bf))
* **spa:** En pantallas táctiles una pulsación larga selecciona y el check siempre se ve ([1bfce76](https://github.com/photonne/photonne/commit/1bfce7678a921015765b25957acf727ce02044dd))
* **spa:** Explorar carga cada fila por su cuenta, con su propio esqueleto y error ([5af0e78](https://github.com/photonne/photonne/commit/5af0e7844471409bfd957e1fd1b46fbe625ebd85))
* **spa:** Gestos táctiles en el visor: deslizar para cambiar de foto o cerrar y pellizcar para ampliar ([693ad25](https://github.com/photonne/photonne/commit/693ad25b7b50667645ff6f9be4a53c48a54ecd6d))
* **spa:** La cabecera muestra un indicador de las subidas en curso ([0e5292b](https://github.com/photonne/photonne/commit/0e5292b2be2d30722e64241ac9462e7217f877a7))
* **spa:** Los avisos de error se anuncian al momento, se pausan al pasar por encima y Ctrl/Cmd+Z deshace ([0973df1](https://github.com/photonne/photonne/commit/0973df151f61d50d9ac58e697b2bdb554222868d))
* **spa:** Usuarios, Bibliotecas y Copia de seguridad avisan del modo demo y desactivan lo que el servidor rechaza ([d652abb](https://github.com/photonne/photonne/commit/d652abb36972fb8695683fc04ab2eea818a32631))


### Correcciones

* **spa:** «Reintentar todo lo fallido» en Análisis dice cuántas fotos reintenta de cuántas ([51937ad](https://github.com/photonne/photonne/commit/51937ade03e03b5cd9bfee2faa483abb3e0585a5))
* **spa:** «Restaurar fechas» pide confirmación antes de escribir en los archivos ([7119e99](https://github.com/photonne/photonne/commit/7119e9902a925fc0402cad293a2b806c12af8413))
* **spa:** /settings redirige a Perfil desde load en vez de desde el componente ([979364b](https://github.com/photonne/photonne/commit/979364b83edba6be23a53908bc782332844b2d38))
* **spa:** Al terminar una tarea de Mantenimiento se refrescan las estadísticas y la biblioteca ([27373a6](https://github.com/photonne/photonne/commit/27373a6335a61533cd1236e0555d0d25bb23f9d7))
* **spa:** Álbumes y carpetas distinguen «no existe» de un fallo de carga y permiten reintentar ([cc4e5d7](https://github.com/photonne/photonne/commit/cc4e5d7515e96c647a9be3b33a797b4cf8e9592f))
* **spa:** Álbumes y Carpetas recuerdan la búsqueda y el ámbito al volver con Atrás ([7011fa8](https://github.com/photonne/photonne/commit/7011fa80f9575816b57f5c861957fe0d8b6f068d))
* **spa:** Archivos grandes pide confirmación antes de mandar a la papelera y refresca todas sus listas ([1858540](https://github.com/photonne/photonne/commit/1858540b6c7a9f31d8c89bb9f7a0a55b70e8c050))
* **spa:** Cambiar el nombre de usuario refresca las carpetas ([51a382d](https://github.com/photonne/photonne/commit/51a382d247596a1290551d30370283620029273d))
* **spa:** Cancelar todo detiene el cálculo de huellas y el precheck carga menos en memoria ([6e8e1cb](https://github.com/photonne/photonne/commit/6e8e1cbb62617169442d181d0100b3a8860f205e))
* **spa:** Cerrar el visor con Atrás devuelve el foco a la foto de la rejilla ([4146495](https://github.com/photonne/photonne/commit/414649535d7813bf5806a010708cac6a2bb9431d))
* **spa:** Cerrar sesión vacía la caché y cancela las subidas pendientes ([fb2f79d](https://github.com/photonne/photonne/commit/fb2f79dd6cf3e61c9aa030742587b38f20f65a01))
* **spa:** Con la barra plegada, el logo ya no se sale de la cabecera ([f5c99dc](https://github.com/photonne/photonne/commit/f5c99dcc6ca1e1f3e60731f9991248ccf252ad6c))
* **spa:** Crear, editar o revocar un enlace desde el álbum actualiza «Mis enlaces» ([3278099](https://github.com/photonne/photonne/commit/32780990baf2630c6a910e6aa154497e0087af31))
* **spa:** Deshacer quitar el acceso a una biblioteca funciona con el diálogo cerrado ([edb24dc](https://github.com/photonne/photonne/commit/edb24dcdc616f18f887e149564e11651ee1b295c))
* **spa:** Detener un escaneo antes de que arranque y los rechazos del servidor ya no bloquean Bibliotecas ([0581510](https://github.com/photonne/photonne/commit/0581510ac953950cd996707c4e4605ee62003263))
* **spa:** Duplicados avisa antes de salir con un análisis en curso o archivos marcados para borrar ([c1a9f0a](https://github.com/photonne/photonne/commit/c1a9f0a3cebcd25d1b15ae34e88b91247fa73873))
* **spa:** Editar la fecha, la descripción o las etiquetas no se reinicia al refrescarse la foto ([f6316bd](https://github.com/photonne/photonne/commit/f6316bdf24e0dc75a105146177004adad8e46a72))
* **spa:** Editar un álbum inteligente carga siempre su regla actual ([5115610](https://github.com/photonne/photonne/commit/51156109ac2ced2745192ca4c96fba14d668e1ce))
* **spa:** El árbol de carpetas no reabre las ramas que el usuario ha cerrado ([3341af1](https://github.com/photonne/photonne/commit/3341af186fb290c96a2a47dfd3611831912e2133))
* **spa:** El corazón del visor avisa si falla y no admite pulsaciones en paralelo ([94d32eb](https://github.com/photonne/photonne/commit/94d32eb91c09c04ffd53f2a9242fe009656ec30b))
* **spa:** El diálogo «Nuevo usuario» vuelve a abrirse en lugar de romper la página de Usuarios ([feb6816](https://github.com/photonne/photonne/commit/feb6816d2baf812162075e16c0911029bfa5358a))
* **spa:** El diálogo de borrar la cuenta no se cierra mientras borra y muestra «Eliminando…» ([313780b](https://github.com/photonne/photonne/commit/313780b97577a2603afee61d788d65df1881a01b))
* **spa:** El editor de condiciones del álbum dice que está cargando las condiciones ([a0854c0](https://github.com/photonne/photonne/commit/a0854c0da5a0ca15a6b3d0bb6c495a9ae0b4a80e))
* **spa:** El menú de cuenta se cierra al hacer clic fuera, con Escape y al navegar ([8d76213](https://github.com/photonne/photonne/commit/8d762131b2eb809430db1110632b4d7c2b092657))
* **spa:** El nivel de acceso vuelve a su valor si no se puede guardar ([e1cb17b](https://github.com/photonne/photonne/commit/e1cb17b44d3a02f49ea6e19dfba50e9355efa940))
* **spa:** El pase de un recuerdo no repite la fecha y empieza en la foto elegida ([8614cba](https://github.com/photonne/photonne/commit/8614cbaa798036410b1edd1c81e9df5361aa41d9))
* **spa:** El scroll infinito no se salta fotos ni sugerencias tras quitar algunas ([49b8b53](https://github.com/photonne/photonne/commit/49b8b53550b9d90ed5d3b8fdf3872e1f02f49b03))
* **spa:** El visor de la línea de tiempo carga el mes anterior y el de una foto enlazada ([3a6233f](https://github.com/photonne/photonne/commit/3a6233f527007ccf640880132a42947dafcb7736))
* **spa:** En /search solo queda un buscador y el de la cabecera no guarda texto desfasado ([8e1c9b7](https://github.com/photonne/photonne/commit/8e1c9b76d880820099a6028015c77555fd709fed))
* **spa:** En pantallas táctiles, la casilla para elegir personas está siempre visible ([122727a](https://github.com/photonne/photonne/commit/122727aa7c196f30e732ec503ff02a9dfa62149c))
* **spa:** Escape limpia la selección aunque el foco no esté en la rejilla ([f81aed8](https://github.com/photonne/photonne/commit/f81aed83741c5fd43531a9ed98bcf679787e5433))
* **spa:** La barra del navegador (theme-color) sigue el tema elegido en Apariencia ([48fb763](https://github.com/photonne/photonne/commit/48fb763eb97df56b71bd1a48d4595f74cebfff7e))
* **spa:** La barra lateral se pliega y despliega al cambiar el ancho de la ventana mientras no se haya elegido ([2aacfc0](https://github.com/photonne/photonne/commit/2aacfc0126a8285502b16806953941361f983211))
* **spa:** La papelera compartida indica cuando sus totales son parciales y no mezcla listas al recargar ([4565735](https://github.com/photonne/photonne/commit/4565735f61f3999a642fdd5ae429a67dd2d59468))
* **spa:** La tarjeta de Papelera del Panel lleva a los ajustes de la papelera ([6501db3](https://github.com/photonne/photonne/commit/6501db341c6ea17d877d76635f4e72ca68ccd930))
* **spa:** La última ejecución de las tareas nocturnas se muestra como fecha legible ([d5bc1cb](https://github.com/photonne/photonne/commit/d5bc1cbada042e40e4778c5d8f4d4be9ce390a06))
* **spa:** Las acciones sobre fotos refrescan todas las vistas de la biblioteca ([90ce0a0](https://github.com/photonne/photonne/commit/90ce0a008c2d684c3b4b3d6334080e2891484e82))
* **spa:** Las acciones sobre fotos se encolan y marcar favoritas en lote refleja lo que cambió ([39a0282](https://github.com/photonne/photonne/commit/39a028201ad76c7596dd8a2be42cc2da9c35be62))
* **spa:** Las notificaciones paginan sin parpadeo, no se quedan en una página vacía y su hora avanza ([b0a19bc](https://github.com/photonne/photonne/commit/b0a19bc4f78722d4148cf6587489efa322974322))
* **spa:** Las tarjetas de álbumes y carpetas anuncian la selección como casilla ([ded9222](https://github.com/photonne/photonne/commit/ded922284a907afaa22da270f36aec1ac3051b49))
* **spa:** Los avisos no desaparecen cuando el diálogo que los acogía se desmonta ([573b392](https://github.com/photonne/photonne/commit/573b392ce497fa7552dde56adeb995584142afb6))
* **spa:** Los avisos quedan por encima de los diálogos y se pueden pulsar ([90c3274](https://github.com/photonne/photonne/commit/90c3274ff19430237d4a70d2ebdc3d369b87e6a2))
* **spa:** Los chips de opciones en Tareas usan nombres legibles y no muestran ids ([a3255e3](https://github.com/photonne/photonne/commit/a3255e399e2633ef6f01ba0765f0fee74de0de17))
* **spa:** Los diálogos solo se cierran al pulsar y soltar sobre el fondo ([0b8cf0d](https://github.com/photonne/photonne/commit/0b8cf0df52fc1f904b8549cdb12d2172363f54a1))
* **spa:** Los selectores de carpeta y álbum empiezan de cero, muestran la carga y los errores y tienen un ARIA correcto ([510270f](https://github.com/photonne/photonne/commit/510270fde2bc4e895c91ee75489760c2d6fc4063))
* **spa:** Los valores por defecto de un usuario nuevo ya no pisan lo que eligió el administrador ([794597a](https://github.com/photonne/photonne/commit/794597adce568cc94c1c1fa6e97a85b8547bca03))
* **spa:** Mayús+clic y Seleccionar todo incluyen los meses aún sin cargar ([bfa1e10](https://github.com/photonne/photonne/commit/bfa1e10bc3485994e753bf84af5246e1bb89f3bb))
* **spa:** Personas ofrece «Reintentar» si no se puede cargar la página siguiente ([e578036](https://github.com/photonne/photonne/commit/e578036b84b5ec696c6e5419e1ae42cd38eb5dbe))
* **spa:** Pulsar el recuadro de una cara vuelve a abrirla en el panel del visor ([1a9d15f](https://github.com/photonne/photonne/commit/1a9d15ffdb181d0e8871cfb1345c033fba7a9920))
* **spa:** Quitar el corazón en el visor de Favoritos no deja el visor sin flechas ([4b8d99f](https://github.com/photonne/photonne/commit/4b8d99fa73a778cda3a3377e1282443bbc068033))
* **spa:** Quitar fotos de una carpeta pide confirmación ([b1e443d](https://github.com/photonne/photonne/commit/b1e443de04b706f377ae630a7b917c13b6eec39d))
* **spa:** Quitar todas las caras de una persona vuelve a Personas en lugar de ofrecer Deshacer ([63179c5](https://github.com/photonne/photonne/commit/63179c5e4941620ee54b02dcd103c0bd392be565))
* **spa:** Refrescar una lista paginada no desmonta la rejilla ni pierde páginas ([34549c3](https://github.com/photonne/photonne/commit/34549c3e4bb854e0d47724ffdc3cb1e77d09ba4a))
* **spa:** Reintentar o silenciar en bloque en Assets con problemas ya no lanza todas las peticiones a la vez ([d415d68](https://github.com/photonne/photonne/commit/d415d6862d86a5905a52073a51c515ca613b0fb9))
* **spa:** Restaurar una copia de seguridad refresca todos los datos en caché ([150a43a](https://github.com/photonne/photonne/commit/150a43a0f5ac0d33c84b06319b93eee0534eca0b))
* **spa:** Sin IA, el buscador habilita los filtros y apaga el interruptor semántico ([f5e3d26](https://github.com/photonne/photonne/commit/f5e3d26c1ce228526c8c1d83d7a0ebd96dcaa08a))
* **spa:** Sistema muestra las notas de versión con formato y la dirección pública del servidor ([6b00f1c](https://github.com/photonne/photonne/commit/6b00f1cd6f6a24bf58cf10813067e57bb60ba110))
* **spa:** Solo el enlace de la página abierta lleva aria-current="page" en la barra lateral ([2df83fb](https://github.com/photonne/photonne/commit/2df83fb8e0f96606b7bbca766a88cbe510db5746))
* **spa:** Subir fotos a un enlace compartido ya no suma visitas por su cuenta ([a2153a5](https://github.com/photonne/photonne/commit/a2153a5b4f262d30f7adc35151e4f50b8b4acb82))
* **spa:** Tareas muestra un esqueleto mientras cargan las colas en vez de ceros ([1cbb891](https://github.com/photonne/photonne/commit/1cbb891bb6505dc35fbe9a459dffc1f7ac0c5824))
* **spa:** Un enlace público ya no se queda cargando al no haber sesión ([2838aac](https://github.com/photonne/photonne/commit/2838aac3f4c2011a0f27c67788d0c6614daab9b2))
* **spa:** Un vídeo que no carga ya no congela el pase de un recuerdo ([2f8fe8a](https://github.com/photonne/photonne/commit/2f8fe8ae9e039b9cfa960508252641d6d27438ff))
* **spa:** Usuarios y Almacenamiento avisan de la cuota con el mismo umbral y distinguen la cuota superada ([cef0a2a](https://github.com/photonne/photonne/commit/cef0a2afe52371074b3ca12bd233b723f4f4f201))
* **spa:** Volver con Atrás a Fotos recupera el punto de la línea de tiempo ([bf72be9](https://github.com/photonne/photonne/commit/bf72be951e0e2e77e6800c3eb659251b6f6f5954))


### Otros cambios

* **spa:** Un solo módulo de formato para administración, con porcentajes de escala explícita ([bb14be4](https://github.com/photonne/photonne/commit/bb14be4fce998e94fa655b79ce8f1890071a3552))
* **spa:** Un único lector de progreso en streaming para administración ([4f7a199](https://github.com/photonne/photonne/commit/4f7a1997e65ebfa22d61b732313c9b3a2f7c8ae4))

## [1.196.0](https://github.com/photonne/photonne/compare/v1.195.0...v1.196.0) (2026-10-10)


### Novedades

* **spa:** Carpetas muestra Personal, Compartido y Bibliotecas en vez del árbol de disco ([76bf783](https://github.com/photonne/photonne/commit/76bf7833f5a74197be8143bdbdb7a17998152e81))
* **spa:** Estado vacío más grande en las páginas ([ea02e67](https://github.com/photonne/photonne/commit/ea02e67fcbb3212c36d27a7a0fa792694ab3506a))
* **spa:** Las páginas de columna limitada ocupan todo el ancho ([fe6cbb4](https://github.com/photonne/photonne/commit/fe6cbb48c3cb6667304663a38e1b4adb63034312))


### Correcciones

* **api:** La cookie de medios autentica los fotogramas de "Elegir fotograma" ([f248060](https://github.com/photonne/photonne/commit/f248060fbb1d0935a1f041a539b8cc091eae84e9))


### Otros cambios

* Normaliza la estructura de carpetas de la solución ([f906f5c](https://github.com/photonne/photonne/commit/f906f5c9d8b517e14e3c97ec0922c6d8c733d8bb))

## [1.195.0](https://github.com/photonne/photonne/compare/v1.194.0...v1.195.0) (2026-10-10)


### Novedades

* **native:** El vídeo de las Live Photos se ve en el progreso de la copia y su recuperación es una fase propia ([ede559d](https://github.com/photonne/photonne/commit/ede559d2bc19cd5b51f59992863f254fd67d6087))
* **native:** La subida manual de iOS sube también el vídeo de las Live Photos ([51e88db](https://github.com/photonne/photonne/commit/51e88db685fe4cbf6791b4a0e7a0d84ea9cba5b2))
* **spa:** El mapa abre en la foto más reciente y agrupa las fotos en el navegador ([072ddc6](https://github.com/photonne/photonne/commit/072ddc62807454f023b245b5af2d7ad80d936171))
* **spa:** Fijados reúne álbumes, también los inteligentes, y carpetas en el menú, Álbumes y Carpetas ([bb1c238](https://github.com/photonne/photonne/commit/bb1c2385ff478d577432c26e2839920acff29129))
* **spa:** Fijados usa mergePinned en el menú, Álbumes y Carpetas ([bd37e21](https://github.com/photonne/photonne/commit/bd37e21e8251ae9f5f81162a27a7f7b7b69d8fb6))


### Otros cambios

* **api:** Fuera GET /api/assets/map, el agrupado del mapa en el servidor ([ec7ac3c](https://github.com/photonne/photonne/commit/ec7ac3c0d211059438730b3b93f858e5150bed45))

## [1.194.0](https://github.com/photonne/photonne/compare/v1.193.0...v1.194.0) (2026-10-09)


### Novedades

* **spa:** Duplicados muestra cada copia en una fila con su ruta completa y lo que la distingue resaltado ([a67e0e5](https://github.com/photonne/photonne/commit/a67e0e58fc239d9cb712f1b364aca93ff0d783c2))


### Correcciones

* **native:** Archivar y mover a la papelera ya no se deshacen solos al irse el aviso ([b13b25b](https://github.com/photonne/photonne/commit/b13b25b035545bd26053f0bccd1162999da5d438))

## [1.193.0](https://github.com/photonne/photonne/compare/v1.192.1...v1.193.0) (2026-10-09)


### Novedades

* **api:** El contrato marca como obligatorios los campos que siempre llegan en las respuestas ([68b36a3](https://github.com/photonne/photonne/commit/68b36a3e049b34aa403db435ade29a2809752f4a))
* **api:** El contrato OpenAPI se versiona en el repo y empieza a estar tipado ([16f52f7](https://github.com/photonne/photonne/commit/16f52f7e0dc8d9f637a0e30f2a77015cfa604740))
* **api:** El timeline expone aspectRatio con la orientación EXIF aplicada ([1314fbe](https://github.com/photonne/photonne/commit/1314fbed8213a3258891474e9cb8f054fddfb639))
* **api:** Favoritos, archivo, papelera, álbumes, carpetas y búsqueda traen forma y color de la miniatura ([b9340ea](https://github.com/photonne/photonne/commit/b9340ead203958064b44553c93659630122ac2ce))
* **api:** La media se cachea con ETag y con URLs versionadas inmutables ([5c7bcbd](https://github.com/photonne/photonne/commit/5c7bcbd20674b7d919e22fe536d85bbd378e6756))
* **api:** Los clientes web pueden guardar el refresh token en una cookie HttpOnly ([076bc6f](https://github.com/photonne/photonne/commit/076bc6fcff444df883a4c3b87494d7d42c036a1a))
* **native:** Ajustes del servidor por secciones, pantalla de Rendimiento y nombres como en la web ([0b268fe](https://github.com/photonne/photonne/commit/0b268fede6f3c928f18295ce157d5347ed63c7b6))
* **native:** La hoja "Fotos del dispositivo" llega a iOS con Todo, Solo biblioteca y Nada del dispositivo ([dba145c](https://github.com/photonne/photonne/commit/dba145c4159ea393c6e5bc5fd4f6317ce29a36ec))
* **server:** El servidor sirve el SPA y se retira Client.Web ([d673cb9](https://github.com/photonne/photonne/commit/d673cb966f5952f50352cd07620c334001a0ba4d))
* **spa:** Acciones en lote, arrastrar a álbumes y carpetas, y navegación completa ([6da698d](https://github.com/photonne/photonne/commit/6da698d2b7906e39f0baba5d0351b437b2cd2df9))
* **spa:** Administración con el sistema de diseño: pestañas, cabecera común, tarjetas unificadas y menú de acciones ([e969b16](https://github.com/photonne/photonne/commit/e969b16754fed7503d12e2332f6207264d42b0c6))
* **spa:** Administración: panel, usuarios, bibliotecas externas, copia de seguridad, papelera compartida y sistema ([3fcfa1f](https://github.com/photonne/photonne/commit/3fcfa1ff41729e82aa49d797055aaf1c5b9a86f0))
* **spa:** Administración: tareas y colas, mantenimiento y ajustes del servidor ([59613f8](https://github.com/photonne/photonne/commit/59613f88675474c7239898a979cfa30ff42387ee))
* **spa:** Álbumes y carpetas: lista, detalle, álbumes inteligentes, compartición y árbol de carpetas ([5dbedd3](https://github.com/photonne/photonne/commit/5dbedd311210d3a4cf275e7651d89cb348bc20c1))
* **spa:** Álbumes, carpetas, cuenta y enlace público con el sistema de diseño: cabeceras, controles comunes, esqueletos y estados vacíos ([28d984a](https://github.com/photonne/photonne/commit/28d984aa15471f7d4ed0eeb45979859d8bbac7b1))
* **spa:** Archivo, papelera, recuerdos y explorar ([f83aa54](https://github.com/photonne/photonne/commit/f83aa54e1ab1bafaddad662614ac60d28b0e3666))
* **spa:** Barra lateral plegable a una columna de iconos, que recuerda cómo se dejó ([006aa84](https://github.com/photonne/photonne/commit/006aa848e64efb0fe77e2897a949b905ec628acd))
* **spa:** Base compartida para las vistas de colecciones y la administración, y Favoritos ([3520d74](https://github.com/photonne/photonne/commit/3520d749dcb310f32400a0bf45a56891192f731b))
* **spa:** Base de diseño común: tokens, controles, cabecera de página, estados vacíos, esqueletos y pestañas ([d909fb3](https://github.com/photonne/photonne/commit/d909fb3f522d22f807b91f21fd59350fc2dd3ea8))
* **spa:** Base del nuevo cliente web: sesión, cliente de la API, i18n y shell ([a8a0fde](https://github.com/photonne/photonne/commit/a8a0fde38d3a8a2cc7469744447037d0c62fa8e0))
* **spa:** Búsqueda con filtros y semántica, organizar (bandeja, reglas y apartadas) y utilidades ([2b6d266](https://github.com/photonne/photonne/commit/2b6d266ab510e6359687bc8caf7ae2dd03ee97d8))
* **spa:** Colecciones, personas, búsqueda y organizar con el sistema de diseño: cabeceras comunes, controles compartidos, esqueletos y estados vacíos ([2ec712b](https://github.com/photonne/photonne/commit/2ec712b305ee1f4e30cd236abcc1571b07810e57))
* **spa:** Compartir con un enlace también desde álbumes, carpetas, archivo y organizar ([73e1e91](https://github.com/photonne/photonne/commit/73e1e9129021e88101a2ae4353a133d135f3f2e6))
* **spa:** Compartir la selección como enlace, mis enlaces y formato de descarga ([aa61e49](https://github.com/photonne/photonne/commit/aa61e4994837cb19d0333adfedb0cbfdff9649c4))
* **spa:** El menú lateral se organiza como la app nativa: Fotos, Colecciones, Fijados y Acciones ([f22f825](https://github.com/photonne/photonne/commit/f22f82530a646a653f3072a45adef02e7148bf4b))
* **spa:** El visor comparte con un enlace y descarga eligiendo formato; un fotograma guardado aparece en la rejilla ([48408c3](https://github.com/photonne/photonne/commit/48408c324c87ce33561ffede043127189c12f6c7))
* **spa:** Instalable como PWA, abre sin conexión y sustituye al service worker de la web anterior ([e20214f](https://github.com/photonne/photonne/commit/e20214f4ce52c776cfcbe317269dce89cb016e4f))
* **spa:** Las direcciones de la web anterior llevan a su página y una página propia para lo que no existe ([f079059](https://github.com/photonne/photonne/commit/f079059e5d21ae84a7bc844414570bb4d53ec664))
* **spa:** Los recuentos separan los miles según el idioma (12.345 fotos) ([e43e11c](https://github.com/photonne/photonne/commit/e43e11cbbf012a8e077fc6a0168aab5e37e66ce7))
* **spa:** Marca de la app nativa, administración a todo el ancho, árbol de carpetas redimensionable, portada en los álbumes y enlaces compartidos dentro de la app ([26b2189](https://github.com/photonne/photonne/commit/26b21894efb394468efb4c06f90496b1773ab30f))
* **spa:** Personas y mapa: rejilla, ficha, caras, sugerencias, fusión y mapa con grupos ([e52660c](https://github.com/photonne/photonne/commit/e52660cebbfdefac8537c302c9e56a756a6172b1))
* **spa:** Rejilla, visor y mapa con el sistema de diseño: selección legible, menú «⋮» en el visor y controles de Leaflet con los tokens ([51b75d6](https://github.com/photonne/photonne/commit/51b75d60f2ab261bc910d0771cb110351945c7da))
* **spa:** Subida, notificaciones, ajustes y enlaces públicos ([279ba9a](https://github.com/photonne/photonne/commit/279ba9a49e7fb92e0f3c696ddaf7b1feebe07356))
* **spa:** Subir en la navegación, notificaciones sin leer y soltar archivos en toda la app ([9ad1565](https://github.com/photonne/photonne/commit/9ad1565470a0e74be68fdfa4a75326a8c3924254))
* **spa:** Tema claro, oscuro o del sistema elegido por el usuario ([7218bf3](https://github.com/photonne/photonne/commit/7218bf38b39bc8534959321e585e86d76a5f13ef))
* **spa:** Timeline con rejilla justificada, virtualizada y selección de escritorio ([dd176c2](https://github.com/photonne/photonne/commit/dd176c2f7d17f14365e7e4a60f557526f6fb820e))
* **spa:** Visor de fotos y vídeos con zoom, Live Photo y panel de información editable ([962e645](https://github.com/photonne/photonne/commit/962e645e1d4147404517dee170a2c96627bd46af))
* **spa:** Visor: caras, análisis con IA, presentación, texto reconocido, fecha sugerida y fotograma de Live Photo ([e0503dd](https://github.com/photonne/photonne/commit/e0503dd58b38f5c1bd09f73da073a5a6e7b15f5c))
* **spa:** Zoom y salto a fecha en la línea de tiempo, selección múltiple de álbumes y carpetas, compañeros de una persona y estado del análisis ([828aad9](https://github.com/photonne/photonne/commit/828aad92fd66d6781c945f05adb0876cc9b4aeeb))


### Correcciones

* **api:** La media y el detalle de un asset exigen sesión y permiso de lectura ([5a30963](https://github.com/photonne/photonne/commit/5a30963a3c356b5213fd24ad20c16f0ec648035e))
* **api:** Los enlaces públicos a álbumes inteligentes muestran sus fotos y nunca las de la papelera ([2222640](https://github.com/photonne/photonne/commit/2222640338e69da913e08eb7e765f55853fcaea8))
* **native:** La lista de ajustes por secciones tiene nombre propio para no chocar en la JVM con la de entradas sueltas ([8c7a21a](https://github.com/photonne/photonne/commit/8c7a21aec72d54231f49939450211ed047816afc))
* **spa:** Botón de peligro deshabilitado legible en oscuro, ancho de tarjeta en los esqueletos y contador en las pestañas ([0b1ec32](https://github.com/photonne/photonne/commit/0b1ec32373d8ad4605db5fee931aced0b4b3036b))
* **spa:** El mapa sigue el tema elegido por el usuario además del del sistema ([4bf0adf](https://github.com/photonne/photonne/commit/4bf0adff21d9ad34f3729dd245baed9d5d03208b))
* **spa:** Foco visible en las pestañas y esqueletos dentro de tarjetas y para cifras ([b10d29b](https://github.com/photonne/photonne/commit/b10d29b3ae820ea306bdf9f9d02802bb55be8a3f))
* **spa:** La web abre por http en la red local (ip o nombre sin https) ([dfbfd56](https://github.com/photonne/photonne/commit/dfbfd56b5a7c65eff763c91e66dda768dc82a34c))
* **spa:** Los controles nativos toman el tamaño común, pastillas de estado y botón de peligro sin relleno ([46d4573](https://github.com/photonne/photonne/commit/46d4573505e47a6c813556c1b82c0bf5490c3828))
* **spa:** Rejillas sin cabeceras, acciones propias en el visor y e2e en paralelo ([3c107b4](https://github.com/photonne/photonne/commit/3c107b49d187a69c2522917200f834d7898ad7e3))
* **spa:** Una zona de subida no duplica los archivos soltados y los ajustes de papelera no se pisan en los fakes ([6bfce99](https://github.com/photonne/photonne/commit/6bfce99a5296b3558dcc2d73a73033bd336605e9))
* **web:** La rejilla del workspace compila con el SDK 10.0.1xx actual ([faeb11d](https://github.com/photonne/photonne/commit/faeb11dd0fa6bb08e187befafc74557e5c441bdd))


### Otros cambios

* **api:** Admin, enriquecimiento, bibliotecas externas, mantenimiento, tareas y backup responden con resultados tipados ([1427c26](https://github.com/photonne/photonne/commit/1427c26b294695462345db6f1e5f6104ed0b4a4f))
* **api:** Albums, Folders, Share, Tags, Organize, Texts, Objects y Scenes responden con resultados tipados ([7d0ba94](https://github.com/photonne/photonne/commit/7d0ba94a27883db6b81a0c457435c98ab0cd6baa))
* **api:** Detalle, assets, subida, sync, dispositivo, archivo, favoritos, mapa, búsqueda y recuerdos responden con resultados tipados ([73d24da](https://github.com/photonne/photonne/commit/73d24da37b4ce4a660fbf4a1b032d05433332c1e))
* **api:** El backfill de caras por usuario usa el runner de ML tipado ([a95c7c2](https://github.com/photonne/photonne/commit/a95c7c262936aa611322b46920025d6fde03b63f))
* **api:** People, Users, Notifications, Settings, Utilities, Duplicates y UnsupportedFiles responden con resultados tipados ([9082a69](https://github.com/photonne/photonne/commit/9082a698f5029e7ac61b3517941e4dda4c5274a8))
* **spa:** Los botones propios de archivo y papelera en el visor usan viewerExtra ([ca246f0](https://github.com/photonne/photonne/commit/ca246f044699bda464ab48dcd0b83d5440c51bdc))
* **spa:** Un solo menú desplegable para toda la app y prueba del visor del archivo sobre el menú «⋮» ([af8f2f4](https://github.com/photonne/photonne/commit/af8f2f4b7e7eb47044a265791472b2af5d29b390))
* **spa:** Un único diálogo de confirmación, la selección suelta lo que sale de la vista y fakes con rol de administrador ([46f64a5](https://github.com/photonne/photonne/commit/46f64a5986b88586065096fcf81ccdc094b57149))
