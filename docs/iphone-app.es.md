# PopkaWatch para iPhone

[Inicio](../README.md) · [Instalación](install.md)

La aplicación envía la hora y el tiempo de tus ciudades al reloj por Bluetooth y muestra su batería en el teléfono. El reloj no necesita Wi-Fi para esta función.

Según la documentación original, funciona con AMOLED 2.06 y AMOLED 1.75, 1.75-B y 1.75-G. La 1.75C aún no se había probado.

## Requisitos

- Un Mac con Xcode 16 o posterior y PopkaStudio.
- Un iPhone con iOS 18 o posterior.
- Un identificador de Apple. Puede ser gratuito.

## Instalación

1. Abre `ios/PopkaWatch.xcodeproj` en Xcode.
2. En el destino PopkaWatch, entra en **Signing & Capabilities → Team** y selecciona tu cuenta de Apple.
3. Conecta el iPhone, selecciónalo y pulsa **Run**.
4. Si el iPhone lo solicita, revisa **Ajustes → General → VPN y gestión de dispositivos** y el modo de desarrollador.

Con una cuenta gratuita, la aplicación puede caducar a los siete días. Vuelve a pulsar Run para instalarla de nuevo.

## Vinculación

1. En el proyecto del reloj activa **Sistema → App** y pulsa Cargar.
2. En el reloj abre **Teléfono → Vincular**.
3. Abre la aplicación del iPhone y déjala en segundo plano.

El reloj activa Bluetooth brevemente al despertarse, cada 15 minutos en modo Siempre activo y cada hora mientras permanece apagado. Toca el reloj para solicitar datos nuevos.

## Voz experimental

En la AMOLED 2.06 se puede mantener un dedo en la esfera para preguntar al agente. La aplicación original usa Soniox para transcribir y un modelo de Ollama en el ordenador para responder. Requiere una clave propia de Soniox y Ollama accesible en la misma red Wi-Fi. Consulta `ios/PopkaWatch/Model/Voice.swift` para la configuración de `soniox.key` y `agent.json`.
