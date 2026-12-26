# GPS Android y mapas sin conexión

Esta versión de prueba conecta un móvil Android a PopkaMaps por Bluetooth. El móvil obtiene la ubicación, calcula la ruta con BRouter y envía el mapa y las indicaciones a la pantalla ESP32. Puede seguir enviando la ubicación con el móvil bloqueado mediante una notificación activa.

## Lo que necesitas

- Pantalla AMOLED 1.75 B/G con ESP32-S3 y 16 MB de memoria flash. No uses este firmware en la 1.75C de 32 MB sin adaptarlo.
- Un teléfono Android 8 o posterior con Bluetooth y ubicación precisa.
- Internet para la instalación inicial y para descargar los datos. El mapa y el cálculo de rutas pueden usarse sin conexión después de la descarga.
- Aproximadamente 220 MB libres para el mapa de Asturias y las dos zonas de rutas; el tamaño puede cambiar.

## Instalar la aplicación

Descarga [GPS-PopkaMaps.apk](GPS-PopkaMaps.apk) desde GitHub y ábrelo en el móvil. Es un APK de prueba firmado con una clave de desarrollo. Permite la instalación desde el origen elegido si Android lo solicita. Para conservar los mapas al actualizar, instala encima de una versión firmada con la misma clave; no desinstales ni borres los datos.

Abre la app y pulsa **Descargar Asturias sin conexión**. Mantén la aplicación abierta hasta que indique que la descarga ha terminado. Activa Bluetooth y ubicación precisa, pulsa **Conectar con la pantalla** y acepta la vinculación. La notificación permite mantener el envío de GPS en segundo plano y detenerlo.

El mapa y las rutas se guardan en la aplicación del móvil. La ubicación se envía por Bluetooth; no necesitas datos móviles para ver el mapa ni para calcular una ruta entre coordenadas cubiertas por los datos descargados. **Buscar una dirección por su nombre puede necesitar internet**; sin conexión puedes introducir coordenadas como `43.5322, -5.6611`. El mapa que se envía a la pantalla muestra la zona cercana a tu posición; la línea de la ruta puede tardar en aparecer mientras se transmite.

La aplicación muestra estado de conexión, señal Bluetooth y batería de la placa cuando está disponible. El porcentaje de batería de la pantalla es una estimación; `--%` indica que no hay una lectura disponible. El funcionamiento en segundo plano puede depender de los ajustes de ahorro de batería del teléfono.

## Preparar el firmware desde PowerShell

Primero instala el proyecto con [la guía de instalación](../docs/install.md), incluidas las herramientas de ESP32 y las fuentes. Conecta la pantalla y selecciona su puerto. El ejemplo no incluye datos de dispositivos personales.

Desde la carpeta del repositorio, compila el firmware:

```powershell
.\.venv\Scripts\python.exe .\tools\compilar_gps.py --puerto COM5
```

Para compilarlo y cargarlo, cambia `COM5` por tu puerto si es diferente:

```powershell
.\.venv\Scripts\python.exe .\tools\compilar_gps.py --puerto COM5 --cargar
```

Si la carga se queda en `Connecting...`, pon la placa en modo BOOT y repite el comando. Al terminar, reinicia la pantalla si es necesario. El firmware GPS usa Bluetooth y desactiva Wi-Fi en este proyecto para reducir el uso de memoria.

## Compilar la app en Windows

Necesitas Android Studio con Android SDK, una plataforma Android de API 35 o superior, Android SDK Build Tools 36.0.0 y Java 11 o superior. Con Android Studio en su ruta predeterminada:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\android\build.ps1
```

El resultado estará en `android/build/GPS-PopkaMaps.apk`. La compilación crea una clave de desarrollo local en `android/build/`; esa clave no se publica. Un APK firmado con otra clave no puede instalarse como actualización sobre el APK publicado sin desinstalar la versión previa, lo que elimina sus datos locales.

## Datos y licencias

Los datos son © [colaboradores de OpenStreetMap](https://www.openstreetmap.org/copyright), disponibles bajo ODbL. El paquete del mapa lo proporciona Geofabrik y los datos de rutas, BRouter. BRouter se incluye bajo su [licencia MIT](third_party/brouter/LICENSE).

El sistema es experimental: comprueba las indicaciones y la señalización real. La búsqueda de direcciones sin internet y la navegación en todos los trayectos todavía no están verificadas.
