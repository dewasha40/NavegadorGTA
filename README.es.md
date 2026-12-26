<h1 align="center">NavegadorGTA · PopkaStudio</h1>

<p align="center">Diseña pantallas para tu placa ESP32, pruébalas en el navegador y cárgalas en tu dispositivo.</p>

<p align="center"><a href="#primeros-pasos">Instalación</a> · <a href="https://www.youtube.com/@PopaSpinka">YouTube</a> · <a href="#placas-compatibles">Placas</a> · <a href="#apoyar-el-proyecto">Apoyar el proyecto</a> · <a href="README.en.md">English</a> · <a href="README.ru.md">Русский</a></p>

![PopkaMaps en una pantalla redonda con estilos NFS, GTA y Roadster](docs/screenshots/maps.webp)

<p align="center"><sub>PopkaMaps en una pantalla redonda de 1,75″. El coche recorre Manhattan automáticamente. Datos del mapa © <a href="https://www.openstreetmap.org/copyright">colaboradores de OpenStreetMap</a>.</sub></p>

Editor gratuito y de código abierto para diseñar pantallas de relojes y otros dispositivos pequeños con ESP32. Permite diseñar en el ordenador, previsualizar la pantalla y cargar el diseño en una placa compatible mediante USB.

## GPS Android con mapa de Asturias

Esta versión añade una aplicación Android que envía la ubicación, el mapa y las indicaciones a una pantalla AMOLED 1.75 B/G de 16 MB mediante Bluetooth. Una vez descargados los datos, el mapa y el cálculo de rutas entre coordenadas funcionan sin internet; la búsqueda de direcciones por nombre puede necesitar conexión. El proyecto es experimental y las pruebas de navegación continúan.

[Instalar la aplicación y preparar el firmware GPS](android/README.md) · [Descargar el APK de prueba](android/GPS-PopkaMaps.apk)

## ¿Qué hace PopkaMaps?

PopkaMaps muestra un mapa en una pantalla redonda AMOLED de 1,75 pulgadas. La interfaz incluye estilos inspirados en videojuegos como GTA y Need for Speed. La demostración del autor muestra un coche que circula automáticamente por Manhattan. Los datos del mapa proceden de OpenStreetMap. El proyecto original incluía una demostración; esta versión añade el enlace GPS con Android descrito arriba.

El proyecto utiliza una placa Waveshare ESP32-S3-Touch-AMOLED-1.75 o 1.75C. Consulta la documentación del proyecto para conocer las funciones disponibles en cada placa.

## Editor en español

Esta copia añade español al selector del editor web. El idioma predeterminado es ES. También puedes elegir EN o RU. Los nombres de archivos, comandos y parámetros se mantienen para conservar la compatibilidad.

Las pantallas originales del reloj mantienen sus idiomas; la pantalla GPS añadida muestra sus indicaciones en español.

## Primeros pasos

1. Consulta la [guía de instalación](docs/install.md).
2. Abre PopkaStudio y entra en la pestaña **YouTube**.
3. Selecciona **PopkaMaps**.
4. Conecta la placa por USB-C y pulsa **Cargar**.

La documentación original indica que las herramientas de ESP32 pueden ocupar unos 7 GB y que su instalación puede tardar entre 5 y 20 minutos.

![La pestaña de proyectos de YouTube](docs/screenshots/youtube.webp)

| ![PopkaMaps](docs/screenshots/popkamaps.webp) | ![PopkaWatch](docs/screenshots/popkawatch.webp) |
| --- | --- |
| **PopkaMaps** para AMOLED 1.75<br>[Vídeo](https://www.youtube.com/shorts/8k8irdwMmoA) · Placas [1.75](https://www.waveshare.com/esp32-s3-touch-amoled-1.75.htm?&aff_id=115935) o [1.75C](https://www.waveshare.com/esp32-s3-touch-amoled-1.75c.htm?&aff_id=115935) · [Soporte para bicicleta](https://makerworld.com/en/models/3907343) | **PopkaWatch** para AMOLED 2.06<br>[Vídeo](https://www.youtube.com/watch?v=w9fAmMABi1w) · [Placa](https://www.waveshare.com/esp32-s3-touch-amoled-2.06.htm?&aff_id=115935) · [Carcasa](https://makerworld.com/en/models/3784951-popkawatch#profileId-4360903) · [Soporte de pared](https://makerworld.com/en/models/3784904-popkawatch-ikea-scadis-stand) · [Cargador](https://www.amazon.com/dp/B0FF1TRLVW?th=1) |

<sub>Los enlaces de placas de esta tabla son enlaces de afiliación. Parte de la venta ayuda a PopkaStudio.</sub>

## Funciones del editor

![Editor con el mapa y las opciones de posición, tamaño y color](docs/screenshots/editor.webp)

- Añadir relojes, información meteorológica, temporizadores y mapas.
- Mover, cambiar de tamaño y modificar el color de los elementos.
- Conectar pantallas mediante pulsaciones y gestos.
- Usar **Probar** para ejecutar la vista previa en el navegador.
- Usar **En directo** para ver los cambios en la placa conectada.
- Crear capas o pantallas propias en C++.

El código de la placa genera la vista previa. Según el autor, la pantalla funciona aproximadamente a 60 fotogramas por segundo.

## PopkaWatch

PopkaWatch es otro proyecto incluido en el editor. Ofrece 20 esferas de reloj y una carrera 3D en la que se gira inclinando la mano y se frena tocando la pantalla. Está pensado para la placa AMOLED de 2,06 pulgadas.

![Las 20 esferas de PopkaWatch](docs/screenshots/faces.webp)

Incluye también una carrera 3D. Inclina la mano para girar y toca la pantalla para frenar.

<img src="docs/screenshots/race.webp" width="420" alt="Carrera 3D en la AMOLED 2.06">

La aplicación de iPhone descrita por el autor envía la hora y el tiempo meteorológico por Bluetooth a las placas AMOLED de 2,06 y 1,75 pulgadas. Su compilación requiere Xcode y un identificador de Apple.

## Placas compatibles

![Ventana inicial con las placas y los proyectos](docs/screenshots/boards.webp)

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

Las placas 1.8, 1.43C y 1.83 fueron añadidas por [khromov](https://github.com/khromov), la WT32-SC01 Plus por [dimonmontana](https://github.com/dimonmontana) y la GUITION por [megane999](https://github.com/megane999).

[Consulta qué funciones admite cada placa](docs/boards.md) · [Cómo añadir una placa](CONTRIBUTING.md)

## Apoyar el proyecto

Puedes apoyar al autor mediante [GitHub Sponsors](https://github.com/sponsors/PopaSpinka), [Buy Me a Coffee](https://buymeacoffee.com/popaspinka) o [Boosty](https://boosty.to/popaspinka). También puedes [suscribirte a su canal de YouTube](https://www.youtube.com/@PopaSpinka?sub_confirmation=1).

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
