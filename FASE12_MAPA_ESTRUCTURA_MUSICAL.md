# Fase 12 — Mapa preliminar de estructura musical

## Objetivo
Añadir una primera segmentación temporal de la canción para que el generador Korg no trabaje únicamente con BPM y acordes globales. Esta capa crea bloques de compases que después podrán asignarse a intros, variaciones, transiciones y finales.

## Implementado
- `SongStructureAnalyzer`: divide la envolvente de energía del MP3 en bloques configurables de compases.
- Calcula duración aproximada por compás a partir del BPM detectado.
- Resume energía media y relativa de cada bloque.
- Clasifica cada bloque como energía baja, media o alta.
- Integra el resultado en `Mp3AnalysisResult` y lo muestra en la pantalla Crear estilo.
- Añade pruebas unitarias para división por compases, contraste de energía y validación de parámetros.

## Límites conocidos
- El compás se supone 4/4 por defecto; todavía no se detecta automáticamente.
- La fase del primer tiempo (downbeat) no está resuelta. Los límites son aproximados y pueden desplazarse.
- Los bloques de cuatro compases no equivalen automáticamente a verso, coro, puente o intro.
- La energía no separa instrumentos ni reconoce por sí sola patrones de batería.
- El mapa aún no se utiliza para generar notas ni para construir Chord Variations; es una referencia editable de análisis.

## Próxima integración
1. Permitir cambiar el inicio de compás y el tamaño de bloque.
2. Añadir detección de downbeat y compás.
3. Extraer patrones de percusión y bajo como pistas de referencia.
4. Integrar un modelo de separación de fuentes real para Android ARM64 (voz, batería, bajo y otros).
5. Convertir bloques seleccionados en material fuente para las 15 secciones Korg.
