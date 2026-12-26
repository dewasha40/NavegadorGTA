# Cómo contribuir

[Inicio](README.md) · [Desarrollo](DEVELOPMENT.md)

PopkaStudio se distribuye bajo la licencia [MIT](LICENSE). Las contribuciones se publican con esa misma licencia.

- Para comunicar errores, abre una incidencia indicando qué hiciste, qué esperabas y qué ocurrió. Una captura o el registro de Cargar ayudan a reproducirlo.
- Las capas y pantallas propias se guardan en carpetas independientes. Consulta la guía de desarrollo para crearlas y compartirlas.
- Para proponer cambios al editor, envía una solicitud de cambios e indica cómo los probaste en la vista previa y en el dispositivo.
- Para añadir una placa, incluye su implementación en `lib/Halo/src/ports/<board>/` y su descripción en `boards/<board>/board.json`.

Las placas de la comunidad las prueban sus colaboradores. Si no dispones del hardware, indica qué pruebas quedaron pendientes.

## Estructura

| Ruta | Función |
|---|---|
| `studio/studio.py` | Servicio local, proyectos, compilación, carga y actualizaciones |
| `studio/web/` | Editor web en JavaScript |
| `firmware/PopkaWatch/` | Firmware de los dispositivos |
| `lib/Halo/` | Gráficos, interacción y código específico de cada placa |
| `boards/` | Descripciones de las placas |
| `studio/engine/` | Motor de vista previa WebAssembly |
| `development/` | Capas y pantallas de ejemplo |

## Criterios de desarrollo

- Los cambios de una placa deben permanecer en su implementación y descripción.
- Incluye en el firmware solo las funciones utilizadas por el proyecto.
- Evita alterar el reposo, Bluetooth o el consumo de batería sin medirlos.
- Mantén eficiente el dibujo de cada fotograma y evita redibujar elementos sin cambios.
- No sobrescribas ni elimines archivos del usuario sin avisar.

Consulta la [guía original en inglés](CONTRIBUTING.en.md) para los detalles del proceso de contribución.
