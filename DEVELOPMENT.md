# Capas y pantallas propias

[Inicio](README.md) · [Contribuciones](CONTRIBUTING.md)

Los archivos propios se guardan en `PopkaStudio-mine`, junto a la carpeta de PopkaStudio. Las actualizaciones del editor dejan esa carpeta intacta.

## Tipos de proyecto

| Archivo principal | Uso |
|---|---|
| `piece.h` | Capa de reloj, widget o decoración que puedes mover y ajustar |
| `<nombre>.ino` | Pantalla completa con firmware propio, como un mapa o juego |
| `project.json` | Proyecto preparado que se abre como copia |

## Crear una pieza

1. En Inicio → Desarrollo, pulsa **Nueva pieza**. Para una pantalla completa, utiliza **Nuevo** en la ventana de placas.
2. Abre su carpeta para editar los archivos. También puedes copiar los ejemplos `development/_starter` o `development/_screen` a tu carpeta de desarrollo.
3. Usa nombres de carpeta con letras minúsculas, dígitos y guiones.
4. Guarda los cambios y consulta la vista previa. Para compilar código personalizado en el navegador se necesita Emscripten.

También puedes usar estos comandos desde una instalación configurada.

```text
popkastudio check tea-timer
popkastudio check tea-timer amoled206
popkastudio check tea-timer all
popkastudio load maze
```

Los tres primeros comprueban una pieza. El último carga una pantalla completa por USB.

## Archivo piece.json

Es la descripción de una pieza. Puede incluir `name`, `about`, `author`, `stage`, `boards`, `made_for`, `fonts`, `images` y `fields`. Un objeto vacío también es válido.

```json
{
  "name": "Tea timer",
  "about": "The minute as a ring, the time in the middle",
  "author": "you",
  "stage": "mine",
  "boards": "all",
  "made_for": 466,
  "fonts": {"big": "84 digits \":\"", "small": "24 latin"},
  "fields": {
    "line": {"color": "#FF8A80", "name": "Ring"},
    "thick": {"number": 16, "min": 2, "max": 40, "step": 1, "unit": "px"},
    "ticks": {"switch": true},
    "shows": {"choice": "minute", "of": ["minute", "hour"]},
    "title": {"text": "tea"}
  }
}
```

- `boards` acepta `all`, `round`, `rect` o una lista de identificadores de placa.
- `made_for` indica el lado corto de la pantalla en píxeles.
- `stage` puede ser `mine`, `trial` o `ready`.
- `fonts` define las fuentes y tamaños. `images` describe las imágenes de la carpeta.
- `fields` define colores, textos, números, interruptores y opciones editables.

Los identificadores y las cadenas de los ejemplos deben conservar su formato técnico. Consulta [la guía original](DEVELOPMENT.en.md) para la referencia completa de formatos, dibujo, eventos y publicación.
