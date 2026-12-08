# Fase 13 — Exportación de bandas de frecuencia de referencia

## Objetivo
Preparar herramientas de inspección y exportación de audio que ayuden a validar el futuro separador instrumental, sin presentar un filtrado de frecuencias como separación de instrumentos.

## Implementado
- El análisis MP3 conserva una copia mono remuestreada a 11,025 Hz para operaciones posteriores.
- `ReferenceBandExporter` genera tres archivos WAV PCM mono de 16 bits:
  - Banda baja: filtro pasa-bajos aproximado hasta 180 Hz.
  - Banda media: diferencia entre pasa-bajos aproximados de 2,500 Hz y 180 Hz.
  - Banda alta: residuo por encima del pasa-bajos aproximado de 2,500 Hz.
- La pantalla Crear estilo permite exportar cada banda mediante el selector de guardado Android.
- Se añadieron pruebas de cabecera RIFF/WAVE, tamaños y diferenciación de bandas.

## Limitación fundamental
Estas tres bandas NO son stems instrumentales. Bajo, bombo, voz, piano y guitarra comparten rangos de frecuencia; por eso no se puede etiquetar la banda baja como “bajo”, la media como “guitarra” ni la alta como “voz”. La separación real de instrumentos requiere un modelo entrenado de source separation y pruebas de calidad sobre el dispositivo objetivo.

## Próximo paso
Integrar un modelo real de separación de fuentes compatible con Android ARM64, con inferencia por bloques, gestión de memoria y exportación de stems independientes. Evaluar primero la viabilidad de Demucs u otro modelo ligero y verificar licencias, tamaño, latencia y calidad antes de incorporarlo.
