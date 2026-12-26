# Instalar PopkaStudio en español

[Inicio](../README.md) · [Funciones](features.md)

## Windows 10 y 11

1. Extrae todo el ZIP en una carpeta, por ejemplo `NavegadorGTA`.
2. Abre PowerShell en esa carpeta. Necesitarás Git instalado.
3. Ejecuta el instalador local si deseas instalar las herramientas de ESP32:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\install.ps1
   ```

El instalador descarga Python y herramientas de Arduino y ESP32. La documentación original estima unos 7 GB y entre 5 y 20 minutos para la instalación completa.

Para abrir el editor, ejecuta `bin\popkastudio.cmd` desde la carpeta del proyecto después de instalar las dependencias, o usa el acceso directo que cree el instalador. El editor se abre en el navegador en [http://localhost:8466](http://localhost:8466).

## macOS y Linux

Desde la carpeta del proyecto:

```bash
./install.sh
```

Después, abre `popkastudio`. En Linux puede ser necesario cerrar y volver a iniciar sesión para acceder al puerto USB.

## Primer proyecto

1. Selecciona la placa en la ventana de inicio y pulsa **Nuevo**.
2. Añade elementos desde **Inicio** o **Aplicación**. Arrástralos para moverlos y cambia sus propiedades.
3. Conecta la placa por USB-C y pulsa **Cargar**. La primera compilación puede tardar varios minutos.
4. Para PopkaMaps, abre el proyecto correspondiente desde la sección de proyectos de PopaSpinka y selecciona la placa compatible.

La demostración de PopkaMaps utiliza un recorrido automático por Manhattan. La navegación GPS real aún no está implementada.

## Si algo falla

- Si la placa no aparece, prueba un cable USB que transmita datos y cierra otros monitores serie.
- Si no entra en modo de programación, mantén BOOT, desconecta y conecta el cable, suelta BOOT y pulsa Cargar otra vez.
- Consulta el registro bajo el botón Cargar para ver el error.
- Guarda el firmware anterior desde **Comprobar la placa → Guardar su firmware** antes de sustituirlo.

## Actualizaciones

Esta copia contiene cambios de traducción. El actualizador original consulta PopkaStudio y una actualización podría sustituirlos. Conserva una copia del ZIP antes de actualizar y revisa los cambios de Git si trabajas con un clon.
