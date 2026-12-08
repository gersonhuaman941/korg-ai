# Fase 11 — Primer análisis armónico de MP3

## Objetivo

Ampliar el análisis del audio importado para obtener una referencia tonal y una primera secuencia temporal de acordes que luego pueda alimentar la reconstrucción del acompañamiento Korg.

## Implementado

- El decodificador MP3 genera una señal mono de análisis remuestreada aproximadamente a 11,025 Hz, sin modificar el archivo original.
- Se añadió `HarmonicAnalyzer`, basado en FFT radix-2, ventana Hann y energía cromática de 12 clases de altura.
- Se calcula una tonalidad candidata mediante perfiles tonales mayor/menor.
- Se estiman acordes mayores y menores por ventanas de aproximadamente un segundo, con suavizado de repeticiones consecutivas.
- La pantalla de creación de estilos muestra tonalidad candidata, confianza estimada y los primeros cambios de acordes con su tiempo aproximado.
- Se añadió una prueba sintética para verificar que el analizador devuelve una tonalidad y una secuencia de acordes ante contenido armónico conocido.

## Limitaciones importantes

- Es análisis espectral exploratorio, no una transcripción musical certificada.
- Los acordes se limitan inicialmente a tríadas mayores y menores; todavía no se modelan séptimas, suspensiones, inversiones, acordes extendidos ni armonías ambiguas.
- La mezcla completa puede confundir fundamental, armónicos, bajo, voz y reverberación.
- La confianza es una puntuación relativa del algoritmo, no una probabilidad estadística calibrada.
- Todavía no hay separación de stems, detección robusta de compás, segmentación formal de canción ni reconstrucción de notas de instrumentos.
- La secuencia de acordes debe revisarse antes de usarla para generar las Chord Variations del PA300.

## Próximo paso

Crear un editor de armonía con línea de tiempo: corregir raíz/calidad de acorde, dividir o unir regiones, definir compás y asignar progresiones por sección. Después integrar un modelo de separación de fuentes compatible con Android ARM64 para extraer pistas de referencia.

## Prueba exploratoria con la canción de referencia

Se ejecutó el analizador espectral sobre una copia mono remuestreada a 11,025 Hz del MP3 `023 cerca de ti_jesus adrian romero+++++++++++++++.mp3`:

- Tonalidad candidata: **A mayor**.
- Separación relativa entre los dos mejores perfiles tonales: **0.32** en la escala interna del algoritmo; no debe interpretarse como 32% de probabilidad.
- Regiones de acordes resumidas: **76**.
- Acordes más frecuentes en la estimación: E (17), A (12), D (11), F#m (10), Bm (6).
- También aparecen estimaciones aisladas como F, Gm, C y Am, lo que muestra que hay falsos positivos y cambios breves que requieren corrección auditiva.

Este resultado sirve para iniciar la edición armónica, no para afirmar que ya se obtuvo una transcripción exacta de la canción.
