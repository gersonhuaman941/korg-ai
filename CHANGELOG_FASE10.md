# MUSIC STYLE AI — Fase 10

- Añadido selector de canciones MP3 en el módulo Crear estilo.
- Añadido decodificador de audio Android basado en MediaExtractor y MediaCodec.
- Añadida estimación inicial de tempo por autocorrelación de energía.
- El BPM estimado actualiza el control de tempo, que sigue siendo editable.
- Añadidas pruebas unitarias del estimador de tempo.
- Actualizada la compilación de GitHub Actions y la versión Android a 0.10.0-alpha01.
- Documentado el primer MP3 de referencia y sus estimaciones exploratorias.

## Validación realizada en este entorno

- Núcleo Kotlin puro compilado con kotlinc.
- Prueba sintética de tempo: 120 BPM detectados.
- Generador MIDI de estilo: SMF tipo 0, 37,273 bytes, 46 marcadores CV.

## Pendiente de validar

- Compilación Android completa y ejecución de pruebas JUnit/Compose en GitHub Actions.
- Importación/decodificación real en el Honor Magic 8 Lite.
- Comparación del BPM del decodificador Android con medición manual y herramientas externas.

# Fase 11 — Análisis armónico inicial

- Añadido análisis FFT de cromas de 12 notas sobre PCM mono remuestreado.
- Añadida estimación candidata de tonalidad mayor/menor.
- Añadida secuencia exploratoria de acordes mayores/menores con marcas de tiempo.
- Mostradas tonalidad y primeras regiones de acordes en el constructor de estilos.
- Añadida prueba sintética del analizador armónico.
- No se afirma separación de instrumentos ni transcripción polifónica completa.

## Fase 11 — Editor de armonía y validación

- Añadido un editor de línea de tiempo para corregir cada acorde detectado mediante una lista de tríadas mayores y menores.
- Las correcciones se mantienen en el análisis activo de la sesión; todavía no se persisten como proyecto ni modifican directamente las CV exportadas.
- Probado el analizador con un acorde sintético C mayor: identificó C mayor y devolvió una región de acorde.
- Ejecutada una prueba exploratoria sobre el MP3 de referencia: tonalidad candidata A mayor y 76 regiones resumidas; los resultados incluyen falsos positivos y requieren revisión.
- Compilados los módulos Kotlin puros de análisis armónico y generador Korg; generado MIDI SMF tipo 0 con 46 marcadores.
- La compilación Android completa queda pendiente de GitHub Actions.

## Drum Studio V2 – mezcla básica por instrumento
- Se incorporó nivel de velocidad MIDI independiente (1–127) para cada voz de batería.
- Se agregó silencio por instrumento en la interfaz del secuenciador.
- La reproducción FluidSynth respeta el silencio y la velocidad de cada instrumento.
- La exportación MIDI respeta los mismos niveles y silencios.
- Se añadió prueba de regresión para velocidad y mute por instrumento.
- Pendiente: ejecutar compilación Android y pruebas JUnit en un entorno con Android SDK/Gradle; probar audio real en dispositivo con un SF2 GM.

## Continuación V3 – Reproducción en bucle del Drum Studio

- Se añadió la opción de repetición continua del patrón de batería.
- El bucle respeta la duración completa seleccionada (1–16 compases) y el tempo del patrón.
- El hilo de secuencia comprueba interrupciones y libera las notas activas al finalizar cada vuelta.
- La pantalla Drum Studio incorpora el control «Repetir en bucle», activado inicialmente.
- La reproducción de una sola vuelta sigue disponible desactivando el control.

Nota de validación: el cambio está integrado en el código fuente. Esta entrega no incluye una compilación Android ni prueba de audio en dispositivo; requiere validación en Android Studio/CI y con un SoundFont SF2 cargado.
