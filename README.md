# MUSIC STYLE AI V4.7

Incluye exportación offline de mezcla multipista a WAV PCM16 estéreo y corrección de normalización PCM16 en el mezclador de reproducción.

En **Estudio Multitrack**, graba pistas, ajusta volumen/paneo/Mute/Solo y pulsa **Exportar mezcla WAV** para crear el archivo final mediante el selector de documentos Android.

Validación pendiente: `./gradlew testDebugUnitTest assembleDebug` y pruebas en dispositivo real. No se declara APK final hasta superar esas comprobaciones.


## V4.8 – Alineación multipista

Se añadió posición temporal por pista, guardado compatible con proyectos V1 y paso del desplazamiento al mezclador y exportador WAV. Ver `docs/CHANGELOG_V48_ALINEACION_PISTAS.md`.


## V4.9 – Transporte multipista

Se incorpora seguimiento de posición y duración de reproducción, indicador visual de progreso y actualización segura del estado de interfaz en el hilo principal. Ver `docs/CHANGELOG_V49_TRANSPORTE_MULTITRACK.md`.


## V5.0 – Transporte multipista

Se añadieron pausa/reanudación y búsqueda interactiva en la reproducción del mezclador. Ver `docs/CHANGELOG_V50_TRANSPORT_CONTROLS.md`.
\n\n## V5.1 – Editor MIDI ampliado\n\n- El piano roll amplía su longitud automáticamente hasta 64 compases según la nota más lejana.\n- Se añadió control deslizante de velocidad de la nota seleccionada.\n- La cuantización ajusta inicio y duración de las notas.\n- Se agregó prueba de exportación/lectura para notas posteriores al compás 4.\n- Pendiente: compilación Android completa y prueba en dispositivo.\n

## V5.2 – Proyectos MIDI

El editor ahora puede guardar y recuperar sesiones editables en archivos `.msa`, conservando notas, canales, tempo, PPQ y eventos adicionales. Ver `docs/CHANGELOG_V52_MIDI_PROJECTS.md`.


## V5.3 – Editor de Chord Variations Korg

Se añadió configuración de 1–6 CV por sección, con validación del límite total de 46 y pruebas del generador. La exportación continúa siendo MIDI tipo 0 de referencia; no equivale todavía a un `.STY` nativo PA300.


## V5.4 – Editor de patrones por instrumento

El Style Builder permite editar pasos, nota MIDI, velocidad y duración de patrones personalizados para cada pista. El generador incorpora esos patrones a cada compás de cada sección/CV. Ver `docs/CHANGELOG_V54_INSTRUMENT_PATTERN_EDITOR.md` para el alcance y las limitaciones.


## V5.5 – Previsualización de patrones Korg

El creador permite cargar un SF2 y escuchar la pista seleccionada o el conjunto de patrones personalizados con tempo, velocidad y duración. Ver `docs/CHANGELOG_V55_STYLE_PATTERN_PREVIEW.md` para limitaciones y validación pendiente.


## V5.6 – Editor independiente por sección

Ahora cada Intro, Variation, Fill, Break y Ending puede mantener sus propios patrones por instrumento. La previsualización escucha los patrones de la sección seleccionada y el generador MIDI aplica esos patrones a su sección correspondiente. Ver `docs/CHANGELOG_V56_SECTION_PATTERN_EDITOR.md` para alcance y limitaciones.


## V5.7 – Editor de patrones por Chord Variation

El creador ahora permite editar patrones por sección, CV e instrumento. Una CV puede heredar el patrón de la sección o tener su propia sobreescritura. Ver `docs/CHANGELOG_V57_CV_PATTERN_EDITOR.md` para alcance y limitaciones.


## V5.8 – Progresión armónica por CV

Se pueden definir hasta ocho acordes por sección y Chord Variation. El generador adapta bajo, acompañamientos y patrones personalizados a la progresión; la batería y percusión no se transpone. Ver `docs/CHANGELOG_V58_HARMONIC_PROGRESSION.md` para alcance y limitaciones.


## V5.9 – Previsualización armónica en tiempo real

El reproductor de patrones acepta la progresión de la CV seleccionada y adapta las pistas melódicas/armónicas por compás; batería y percusión no se transpone. La transposición se comparte con el generador MIDI. Ver `docs/CHANGELOG_V59_LIVE_HARMONIC_PREVIEW.md` para limitaciones.


## V6.0 – Importación de acordes detectados desde MP3

Los acordes estimados del análisis MP3 se pueden transferir a la sección y CV seleccionadas. La asignación a compases es aproximada, asume 4/4 y está limitada a ocho compases; revisar la progresión antes de generar. Ver `docs/CHANGELOG_V60_MP3_CHORD_IMPORT.md`.


## V6.1 – Fiabilidad de separación

Se corrige el cierre de WAV para finalizar cabeceras RIFF, se valida la forma exacta de los tensores ONNX, se descartan resultados previos al importar otro MP3 y se añaden controles para escuchar/exportar cada stem. HT-Demucs produce cuatro fuentes: batería, bajo, otros y voz. Ver `docs/CHANGELOG_V61_STEM_OUTPUT_FIXES.md`.


## V6.2 – Transferencia de patrones de stems al editor

Después de separar y analizar un MP3, selecciona un compás, una sección, una CV y una pista Drum/Bass/Percussion y pulsa «Importar compás analizado al instrumento seleccionado». El mapeo es actividad por semicorcheas; batería y percusión son golpes genéricos, no reconocimiento individual de kick/snare/hi-hat. Ver `docs/CHANGELOG_V62_STEM_TO_STYLE_BRIDGE.md`.


## V6.3 – Herramientas de edición MIDI

El editor permite cuantizar solo la selección, duplicarla una medida 4/4 adelante, transponerla una octava y aumentar su velocidad. Las operaciones están centralizadas en `MidiNoteEditorOps` y tienen pruebas unitarias añadidas. Ver `docs/CHANGELOG_V63_MIDI_EDITING_TOOLS.md`.


## V6.4 – Fiabilidad multipista

El grabador finaliza el WAV solo después de cerrar el hilo de escritura, comunica errores de captura y conserva tomas parciales válidas. El mezclador ahora rechaza RIFF/WAV truncados o con datos incompatibles antes de reproducir. Se añaden pruebas JVM de cabecera WAV. La captura USB explícita sigue pendiente. Ver `docs/CHANGELOG_V64_MULTITRACK_RECORDING_RELIABILITY.md`.


## V6.5 – Efectos básicos por pista

El mezclador y exportador WAV admiten reverb ligera, delay y chorus por pista. Los niveles se guardan en el proyecto V3; los proyectos V1/V2 se cargan con efectos apagados. Ver `docs/CHANGELOG_V65_PER_TRACK_EFFECTS.md`.


## V6.6 – EQ y compresor por pista

Se añaden controles de EQ de tres bandas (-12 a +12 dB) y compresor básico (0–100 %) por pista. Los parámetros se guardan en proyectos V4 y se aplican tanto a reproducción de mezcla como a exportación WAV. Los proyectos V1/V2/V3 se migran con EQ plano y compresor apagado. Ver `docs/CHANGELOG_V66_EQ_COMPRESSOR.md`.


## V6.7 – Importar audio a Multitrack

Desde el estudio multipista se puede seleccionar un archivo `audio/*` del dispositivo. El decodificador Android lo convierte a WAV PCM16 estéreo a 44.1 kHz y lo coloca en la pista seleccionada, reemplazando solo esa pista. Se mantiene el límite de cinco minutos del decodificador actual. Ver `docs/CHANGELOG_V67_AUDIO_IMPORT_MULTITRACK.md`.


## V6.8 – Validación del modelo de separación

El modelo HT-Demucs solo se marca como descargado si el archivo tiene exactamente 165,612,636 bytes; las descargas parciales se pueden reintentar. La descarga verifica SHA-256 y la inspección ONNX se ejecuta en segundo plano. HT-Demucs produce cuatro stems (batería, bajo, otros y voz). Ver `docs/CHANGELOG_V68_STEM_MODEL_VALIDATION.md`.


## V6.9 – Enviar stems al estudio multipista

Tras separar una canción con HT-Demucs, usa «Enviar 4 pistas al estudio multipista». Los WAV se validan y copian a las primeras cuatro pistas libres, sin reemplazar pistas existentes, y se guardan en el proyecto. La aplicación abre el estudio multipista al finalizar. Ver `docs/CHANGELOG_V69_STEMS_TO_MULTITRACK.md`.


## V7.0 – Crear cuatro variaciones desde stems

Después de separar y analizar una canción con al menos cuatro compases completos, «Crear las 4 variaciones desde el análisis» asigna los compases detectados a Variation 1–4 en CV1, con batería y bajo editables. El generador evita duplicar las pistas cuando hay patrones personalizados. Ver `docs/CHANGELOG_V70_FOUR_VARIATIONS_FROM_STEMS.md`.


## V7.1 – Clasificación orientativa de batería

El análisis añade una estimación espectral de bombo, caja, charles y tom, mapeada a notas General MIDI editables. Es una heurística y debe comprobarse escuchando; no equivale a separación por IA ni a reconocimiento perfecto. Ver `docs/CHANGELOG_V71_DRUM_HIT_CLASSIFICATION.md`.


## V7.2 – Altura estimada del bajo

El análisis estima la fundamental del bajo por ventana mediante autocorrelación y la convierte a una nota MIDI aproximada (rango 28–59). Si la señal no es clara, conserva C3 como referencia. Es una estimación monofónica que debe escucharse y corregirse en el editor. Ver `docs/CHANGELOG_V72_BASS_PITCH_ESTIMATION.md`.


## Integración de subsistemas DSP, regiones, automatización, Korg y ONNX
Ver `docs/INTEGRACION_CINCO_MODULOS.md` para el estado exacto, pruebas y límites técnicos.


## Paquete de intercambio de estilos
El Style Builder puede exportar un ZIP con MIDI tipo 0 y manifiesto. Es un formato de intercambio MUSIC STYLE AI, no un archivo Korg PA300 `.STY` nativo. La exportación nativa permanece bloqueada hasta conocer y validar el formato propietario.
