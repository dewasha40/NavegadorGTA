# Placas compatibles

[Inicio](../README.md) · [Funciones](features.md)

Selecciona la placa al crear el proyecto. El editor muestra las funciones que admite cada modelo. La tabla resume las funciones que indica el autor.

| Placa | Batería | Sonido | Movimiento | Carga por Wi-Fi | App iPhone | PopkaMaps |
|---|---|---|---|---|---|---|
| AMOLED 1.75C | Sí | Sí | Sí | Sí | Por probar | Por probar |
| AMOLED 1.75, -B, -G | Sí | Sí | Sí | No | Sí | Sí |
| AMOLED 2.06 | Sí | Sí | Sí | Sí | Sí | No |
| AMOLED 1.8 V2 | Sí | Sí | Sí | No | No | No |
| AMOLED 1.43C | Sí | Sí | No | No | No | No |
| LCD 1.83 | Sí | Sí | Sí | No | No | No |
| LCD 1.47 | No | No | No | No | No | No |
| ESP32-S3-GEEK | No | No | No | No | No | No |
| WT32-SC01 Plus | No | No | No | No | No | No |
| LCD 4B | Sí | Sí | Sí | No | No | No |
| GUITION 4848S040 | No | No | No | No | No | No |
| P4 LCD 7B | No | Sí | No | No | No | Sí |

Todas tienen Wi-Fi. La reproducción de vídeo se ofrece en la placa de 7 pulgadas. Las placas aportadas por la comunidad han sido probadas por sus colaboradores.

## Waveshare AMOLED 1.75C

Pantalla redonda de 466 × 466 con altavoz y micrófonos. Tras la primera carga por USB, admite Cargar y En directo por Wi-Fi. El autor aún no había probado PopkaMaps ni la aplicación de iPhone en esta versión.

## Waveshare AMOLED 1.75, 1.75-B y 1.75-G

Pantalla redonda con chip de reloj y microSD. La versión G incluye GPS, que todavía no se utiliza para navegar. La música MP3 y WAV se reproduce desde `/music` en una tarjeta FAT32. La carga del proyecto por Wi-Fi no está disponible.

## Waveshare AMOLED 2.06

Reloj rectangular de 410 × 502 con correa, altavoz, micrófonos, chip de reloj, microSD y vibración. Incluye temporizadores, base de carga y tema de un solo color. Admite orientación vertical y horizontal. Para actualizar por Wi-Fi, abre Sistema → Actualizar en el reloj. El contador de pasos puede permanecer en cero.

## Waveshare AMOLED 1.8 V2

Pantalla rectangular de 368 × 448 con altavoz, micrófono, chip de reloj y microSD. Solo se admite la revisión V2 con panel CO5300 y táctil CST820. Puede reproducir MP3 y WAV desde una tarjeta FAT32. Varias funciones de hardware seguían pendientes de prueba en la documentación original.

## Waveshare AMOLED 1.43C

Pantalla redonda de 466 × 466 con altavoz y dos micrófonos. Carece de sensor de movimiento, chip de reloj y ranura de tarjeta. El porcentaje de batería se estima por voltaje. Si no entra en modo de programación, mantén BOOT y pulsa PWR.

## Waveshare LCD 1.83

Pantalla rectangular de 240 × 284 con altavoz, dos micrófonos, chip de reloj y microSD. Algunos widgets no caben en su tamaño. En Siempre activo permanece encendida la retroiluminación.

## Waveshare LCD 1.47

Pantalla de 172 × 320 sin función táctil, con ESP32-C6. Muestra un reloj grande y puede actuar como puente entre Wi-Fi y Bluetooth.

## Otras placas

ESP32-S3-GEEK ofrece una pantalla USB de 1.14 pulgadas. WT32-SC01 Plus ofrece 3.5 pulgadas. LCD 4B y GUITION ofrecen pantallas cuadradas de 4 pulgadas. P4 LCD 7B ofrece 1024 × 600 píxeles y reproducción de vídeo.

Consulta la [documentación original en inglés](boards.en.md) para los enlaces de hardware y las notas completas de cada placa.
