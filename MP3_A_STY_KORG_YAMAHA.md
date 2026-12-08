# MUSIC STYLE AI — Conversión de canción MP3 a estilo Korg PA300 y Yamaha

## Objetivo

Incluir un flujo de trabajo que permita importar una canción MP3 y producir un borrador de estilo de acompañamiento exportable para el teclado seleccionado. Para Korg PA300, el formato de destino esperado es un archivo de estilo **`.STY`** (no `.STI`). En Yamaha también se utilizará el formato de estilo que corresponda al modelo y generación del teclado.

La extensión por sí sola no convierte un archivo: cada salida debe construirse con la estructura interna correcta y validarse.

## Flujo de conversión

1. **Importación y análisis:** cargar MP3/WAV y conservar el original; detectar tempo, compás, tonalidad estimada, secciones y cambios armónicos; permitir corregir los datos antes de continuar.
2. **Separación de fuentes (opcional, local):** separar batería, bajo, voz y otros instrumentos mediante un modelo IA descargado. Procesar por fragmentos, con progreso, cancelación y control de memoria. Los stems ayudan al análisis, pero no garantizan una transcripción MIDI perfecta.
3. **Transcripción y extracción musical:** estimar acordes, línea de bajo, ritmo de batería y motivos melódicos; convertir material seleccionado a MIDI multipista; mostrar confianza por sección y permitir corregir notas, acordes y cuantización en Piano Roll.
4. **Construcción del estilo:** dividir la canción en Intro, Variations, Fills, Break y Endings; crear patrones repetibles y adaptables a acordes; asignar pistas a Drum, Percussion, Bass y acompañamientos; ajustar notas, rangos, canales, compases y comportamiento de cambio de acorde.
5. **Mapeo al teclado de destino:** elegir Korg PA300 o un modelo Yamaha concreto; aplicar mapeo de instrumentos, kits, canales, controladores y parámetros cuando exista equivalencia; marcar sonidos, efectos, samples o parámetros sin correspondencia.
6. **Previsualización y exportación:** escuchar cada sección; editar patrones; exportar `.STY` cuando el generador del formato esté implementado y validado. Si la conversión nativa no está disponible o no puede validarse, exportar MIDI por secciones y un informe de importación, identificado como conversión parcial.

## Resultado esperado en Korg PA300

El usuario podrá seleccionar **“MP3 → Estilo Korg PA300 (.STY)”**. La aplicación preparará un estilo inicial con secciones y patrones de acompañamiento, para revisión y edición antes de exportar.

La salida debe probarse en el PA300. La conversión puede requerir asignar sonidos internos del teclado, revisar kits de batería, ajustar parámetros de acompañamiento y corregir patrones. Un MP3 mezclado no contiene necesariamente información separada de cada instrumento ni datos suficientes para reconstruir un estilo de arranger perfecto.

## Resultado esperado en Yamaha

La opción **“MP3 → Estilo Yamaha”** requerirá seleccionar el modelo Yamaha de destino. Los formatos, límites y estructuras pueden variar por familia y generación; por eso no se debe prometer un único archivo universal compatible con todos los Yamaha.

## Requisitos de interfaz

- Botón: `Convertir canción a estilo`.
- Selector: `Korg PA300 (.STY)` / `Yamaha (seleccionar modelo)`.
- Parámetros editables: tempo, compás, tonalidad y duración de secciones.
- Opciones: separación IA activada/desactivada; generar estilo sencillo/avanzado.
- Pantalla de análisis: acordes, tempo, secciones y nivel de confianza.
- Editor posterior: pistas, patrones, Piano Roll y asignación de sonidos.
- Estado de salida: `Nativo validado`, `MIDI intermedio` o `Conversión parcial`.

## Criterios de aceptación

- Procesa localmente sin conexión una vez instalados los modelos y componentes requeridos.
- No sobrescribe el archivo fuente.
- Permite revisar y corregir tempo, acordes, compás y secciones.
- Genera MIDI intermedio reproducible y editable.
- La exportación `.STY` solo se habilita para perfiles de destino cuyo parser/escritor haya pasado pruebas.
- Prueba de carga, guardado, reapertura y reproducción en Korg PA300 físico.
- Para Yamaha, pruebas independientes por modelo declarado.
- Muestra advertencias de elementos no convertibles y no oculta errores.

## Límites que deben comunicarse

No existe una conversión universal y perfecta de MP3 a estilo arranger con un solo clic. Una canción MP3 es audio mezclado; el estilo requiere patrones instrumentales separados, armonía adaptable, secciones y metadatos específicos del teclado. MUSIC STYLE AI automatizará el análisis y la creación de un borrador, pero debe permitir edición humana y validación en el instrumento.
