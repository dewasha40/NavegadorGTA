# Funciones de PopkaStudio

[Inicio](../README.md) · [Placas compatibles](boards.md)

El editor muestra las funciones disponibles para la placa elegida. Cada proyecto está vinculado a una placa.

## Editor

- **Capas.** Cada elemento de la pantalla es una capa. Puedes moverla, cambiar su tamaño y color o duplicarla.
- **Conexiones.** Une pantallas con pulsaciones y gestos. **Mapa** muestra las pantallas y sus conexiones.
- **Probar.** Ejecuta el reloj en el navegador. El ratón actúa como un dedo.
- **En directo.** Refleja los cambios en la placa conectada.
- **Cargar.** Genera el firmware del proyecto y lo escribe en la placa. Los elementos que no utilizas quedan fuera del firmware.
- **Por Wi-Fi.** Algunas placas permiten cargar y usar En directo sin cable tras la primera carga por USB.
- **Estado de la placa.** El indicador junto al nombre señala si está instalado este proyecto, otro proyecto de PopkaStudio u otro firmware. **Guardar su firmware** conserva una copia del firmware anterior.
- **Idioma.** El selector ES, EN y RU cambia el idioma del editor. El ajuste Sistema → Idioma del proyecto controla las palabras del reloj según las opciones disponibles en el firmware original.

## Esferas

- Dieciséis estilos de reloj y un reloj de puntos.
- Fecha, semana, pasos, batería y tiempo alrededor del reloj. Fondos de estrellas y meteoros, y el loro pixelado Popka.
- Widgets meteorológicos con temperatura, previsión de doce horas, barómetro, recomendaciones de ropa y previsión de varios días.
- Veinte esferas preparadas para la AMOLED 2.06 en horizontal. Cada parte es una capa.
- En la galería del reloj puedes deslizar y tocar una esfera para cambiarla.
- El agente muestra una cara animada con doce estados. Un programa externo puede cambiarlos mediante el comando `agent` por USB.

## Aplicaciones

- **Galería.** Lista de aplicaciones accesible con un gesto hacia arriba o desde un lado.
- **Tiempo.** Previsión para hasta seis ciudades.
- **Temporizador.** Temporizadores guardados y aviso por vibración en la AMOLED 2.06.
- **Pomodoro.** Intervalos de concentración y descanso.
- **Música y Grabadora.** Disponibles en placas con sonido.
- **Pasos, Batería, Encendido, Brillo e Información.** Datos del dispositivo en directo.
- **Carrera 3D.** En la AMOLED 2.06 en horizontal, inclina la mano para girar y toca la pantalla para frenar.
- **Serpientes.** Tres juegos automáticos.
- **Aspiradora.** Pantalla de demostración, sin conexión a una aspiradora real.
- **Vídeo.** En la placa de 7 pulgadas, reproduce archivos de microSD o recibe vídeos del ordenador por Wi-Fi. La conversión requiere ffmpeg.
- **Radio.** En placas con altavoz, utiliza el catálogo de Radio Browser.

## PopkaMaps

Disponible según la documentación original para las AMOLED 1.75 y 1.75C y la placa de 7 pulgadas en horizontal. La demostración muestra un coche que circula automáticamente por el centro de Manhattan. La navegación GPS real todavía no está implementada.

- Tres vistas con velocidad, calle y próximo giro.
- Modo NFS, que muestra calles y ruta.
- Ocho temas visuales, incluidos GTA 6 de día y de noche.
- Tres niveles de ampliación al tocar el mapa.
- Cada parte, como la flecha, la ruta y la velocidad, es una capa editable.

## Ajustes rápidos

Desliza hacia abajo desde inicio para abrir brillo, volumen, Wi-Fi, pantalla siempre activa, bloqueo y apagado de pantalla. En placas compatibles puedes diseñar el panel, colocar botones y controles, definir sus acciones y crear varias páginas.

## Pantalla y botones

Puedes configurar la pantalla siempre activa, la forma de activarla y los botones laterales. En la AMOLED 2.06 también se ofrecen opciones de reposo, carga y tema de un solo color.

## Teléfono y casa

La aplicación PopkaWatch para iPhone envía la hora y el tiempo por Bluetooth. La función Presencia permite que dispositivos compatibles detecten el reloj para mostrar quién está en casa.

## Código propio

Puedes crear capas o pantallas completas en C++ dentro de una carpeta propia. Consulta [Desarrollo](../DEVELOPMENT.md) para el formato y las herramientas. El proyecto conserva estas piezas al actualizar.
