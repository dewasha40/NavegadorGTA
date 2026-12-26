# NavegadorGTA · PopkaStudio

Editor gratuito y de código abierto para diseñar pantallas de relojes y otros dispositivos pequeños con ESP32. Permite diseñar en el ordenador, previsualizar la pantalla y cargar el diseño en una placa compatible mediante USB.

## ¿Qué hace PopkaMaps?

PopkaMaps muestra un mapa en una pantalla redonda AMOLED de 1,75 pulgadas. La interfaz incluye estilos inspirados en videojuegos como GTA y Need for Speed. La demostración del autor muestra un coche que circula automáticamente por Manhattan. Los datos del mapa proceden de OpenStreetMap. La conducción es una demostración y todavía no ofrece navegación GPS real.

El proyecto utiliza una placa Waveshare ESP32-S3-Touch-AMOLED-1.75 o 1.75C. Consulta la documentación del proyecto para conocer las funciones disponibles en cada placa.

## Editor en español

Esta copia añade español al selector del editor web. El idioma predeterminado es ES. También puedes elegir EN o RU. Los nombres de archivos, comandos y parámetros se mantienen para conservar la compatibilidad.

El firmware del reloj mantiene sus idiomas originales. Para cambiar el idioma de la pantalla física a español haría falta ampliar y compilar el firmware.

## Primeros pasos

1. Consulta la [guía de instalación](docs/install.md).
2. Abre PopkaStudio y entra en la pestaña **YouTube**.
3. Selecciona **PopkaMaps**.
4. Conecta la placa por USB-C y pulsa **Cargar**.

La documentación original indica que las herramientas de ESP32 pueden ocupar unos 7 GB y que su instalación puede tardar entre 5 y 20 minutos.

## Funciones del editor

- Añadir relojes, información meteorológica, temporizadores y mapas.
- Mover, cambiar de tamaño y modificar el color de los elementos.
- Conectar pantallas mediante pulsaciones y gestos.
- Usar **Probar** para ejecutar la vista previa en el navegador.
- Usar **En directo** para ver los cambios en la placa conectada.
- Crear capas o pantallas propias en C++.

El código de la placa genera la vista previa. Según el autor, la pantalla funciona aproximadamente a 60 fotogramas por segundo.

## PopkaWatch

PopkaWatch es otro proyecto incluido en el editor. Ofrece 20 esferas de reloj y una carrera 3D en la que se gira inclinando la mano y se frena tocando la pantalla. Está pensado para la placa AMOLED de 2,06 pulgadas.

La aplicación de iPhone descrita por el autor envía la hora y el tiempo meteorológico por Bluetooth a las placas AMOLED de 2,06 y 1,75 pulgadas. Su compilación requiere Xcode y un identificador de Apple.

## Placas compatibles

| Placa | Pantalla | Microcontrolador |
|---|---|---|
| Waveshare AMOLED 1.75 / 1.75C | Redonda, 466 × 466 | ESP32-S3 |
| Waveshare AMOLED 2.06 | 410 × 502 | ESP32-S3 |
| Waveshare AMOLED 1.8 V2 | 368 × 448 | ESP32-S3 |
| Waveshare AMOLED 1.43C | Redonda, 466 × 466 | ESP32-S3 |
| Waveshare LCD 1.83 | 240 × 284 | ESP32-S3 |
| Waveshare LCD 1.47 | 172 × 320, solo reloj grande | ESP32-C6 |
| Waveshare ESP32-S3-GEEK | 240 × 135 | ESP32-S3 |
| Wireless-Tag WT32-SC01 Plus | 320 × 480 | ESP32-S3 |
| Waveshare LCD 4B | 480 × 480 | ESP32-S3 |
| GUITION ESP32-4848S040 | 480 × 480 | ESP32-S3 |
| Waveshare P4 LCD 7B | 1024 × 600 | ESP32-P4 |

## Licencia y créditos

El repositorio declara la licencia MIT. Los datos cartográficos corresponden a colaboradores de OpenStreetMap. El servicio meteorológico Open-Meteo tiene condiciones propias para su API gratuita. PopkaStudio es un proyecto independiente y las marcas mencionadas pertenecen a sus respectivos titulares.

## Documentación

- [Instalación](docs/install.md)
- [Funciones del editor y PopkaMaps](docs/features.md)
- [Placas compatibles](docs/boards.md)
- [Aplicación para iPhone](docs/iphone-app.md)
- [Desarrollo](DEVELOPMENT.md)
- [Contribuciones](CONTRIBUTING.md)
- [Créditos y privacidad](docs/credits.md)
- [Repositorio NavegadorGTA](https://github.com/dewasha40/NavegadorGTA)

La documentación original en inglés se conserva en los archivos `.en.md`. El código y los avisos de licencia conservan sus identificadores originales.
