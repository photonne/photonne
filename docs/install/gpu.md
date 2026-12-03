# Aceleración por GPU (NVIDIA)

Sin GPU, Photonne funciona entero en la CPU. Con una NVIDIA, el ML (caras, objetos, escenas, búsqueda y, opcionalmente, OCR) y las copias de vídeo para reproducir van mucho más rápido, sobre todo al indexar una biblioteca grande por primera vez.

Solo NVIDIA y solo `amd64`. No hay soporte para GPU de AMD ni de Intel, ni para la de Apple Silicon dentro de Docker.

## 1. Prepara el host

Necesitas el driver de NVIDIA y el [NVIDIA Container Toolkit](https://docs.nvidia.com/datacenter/cloud-native/container-toolkit/latest/install-guide.html):

```bash
sudo nvidia-ctk runtime configure && sudo systemctl restart docker
```

La imagen se basa en CUDA 12.8, así que el driver debe exponer **CUDA 12.8 o superior**:

- **GeForce:** rama 570.26 o posterior, sin excepción.
- **Tarjetas profesionales o de centro de datos** (Tesla, Quadro, NVIDIA RTX…): valen también las ramas 470, 535, 550, 560 y 565.

Compruébalo antes de seguir:

```bash
docker run --rm --gpus all nvidia/cuda:12.8.1-base-ubuntu24.04 nvidia-smi
```

Si esto falla con `unsatisfied condition: cuda>=12.8`, el driver es demasiado antiguo y el contenedor de ML con GPU tampoco arrancará.

## 2. Arranca con el overlay de GPU

Descarga `docker-compose.gpu.yml` junto a tu `docker-compose.yml`:

```bash
curl -fsSLO https://raw.githubusercontent.com/photonne/photonne/main/docker-compose.gpu.yml
```

y arranca con los dos ficheros:

```bash
docker compose -f docker-compose.yml -f docker-compose.gpu.yml up -d
```

Usa siempre los dos `-f` en los comandos de Compose (`pull`, `up`, `logs`…). Para no repetirlos, añade a `.env`:

```env
COMPOSE_FILE=docker-compose.yml:docker-compose.gpu.yml
```

(en Windows el separador es `;`). Con eso, `docker compose up -d` ya incluye la GPU.

El overlay:

- cambia la imagen de ML por `ghcr.io/photonne/photonne-ml:latest-gpu` y le pasa la GPU, con CUDA primero y la CPU de reserva;
- deja el **OCR en la CPU**, porque su modelo agota la memoria de vídeo cuando comparte tarjeta con los demás;
- pasa la GPU también a `photonne-api` y pone `VIDEO_ENCODER=nvenc`, para que las copias de vídeo se codifiquen con NVENC. Si la GPU falla en un vídeo, ese vídeo se hace en la CPU. Para dejar los vídeos en la CPU, pon `VIDEO_ENCODER=software` en `.env`.

## 3. Comprueba que se usa

```bash
curl -s localhost:8000/health | jq .providers
```

Debe incluir `CUDAExecutionProvider`. Durante una indexación, `nvidia-smi` en el host muestra el proceso de Python del contenedor de ML usando la GPU.

## Ajustes

- **Dispositivo por tarea.** En el panel de administración, los ajustes de cada capacidad de ML tienen un selector de *Dispositivo de cómputo* (GPU o CPU). Se aplica en caliente, sin reiniciar. Es la forma recomendada, también para pasar el OCR a la GPU si la tarjeta va sobrada de memoria.
- **Por variable de entorno**, en `.env`: `FACE_ONNX_PROVIDERS`, `OBJECT_ONNX_PROVIDERS`, `SCENE_ONNX_PROVIDERS`, `TEXT_ONNX_PROVIDERS` y `EMBEDDING_ONNX_PROVIDERS` (vacías = CUDA + CPU con el overlay; el OCR, CPU), y `CUDA_GPU_MEM_LIMIT_MB`, que limita la memoria que reserva cada modelo en tarjetas justas. Por ejemplo, `TEXT_ONNX_PROVIDERS=CUDAExecutionProvider,CPUExecutionProvider` pasa el OCR a la GPU.

Más detalle técnico en el [README del servicio de ML](../../src/Server.Ml/README.md#gpu-acceleration-nvidiacuda).
