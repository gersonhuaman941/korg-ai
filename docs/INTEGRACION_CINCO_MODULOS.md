# MUSIC STYLE AI — integración de cinco subsistemas

Esta entrega añade código fuente en el proyecto Android existente, no una APK ya validada.

## Añadido
- `audio/StereoDspProcessor.kt`: procesador estéreo por bloques con EQ de tres bandas, reverb algorítmica, delay, chorus y compresor. Es una clase DSP de procesamiento offline/bloques; aún debe conectarse al motor de reproducción/mezcla por pista y medirse la latencia en Android.
- `multitrack/AudioRegion.kt`: modelo no destructivo de región y operaciones move, trim, split, duplicate y fades.
- `multitrack/AutomationLane.kt`: puntos de automatización con interpolación lineal y límites por parámetro.
- `korg/KorgNativeStyleExporter.kt`: frontera segura de exportación. Rechaza crear archivos `.STY` falsos porque el proyecto no decodifica/reconstruye aún los bloques propietarios KORF, mapas CV, eventos y metadatos del PA300.
- `ai/StemModelValidator.kt`: validación de archivo y SHA-256 previa a la inferencia. La inferencia existente comprueba dimensiones ONNX; no se declara modelo validado sin un archivo ONNX concreto, licencia, hash y prueba en dispositivo.
- Pruebas unitarias para DSP, edición de regiones y automatización.

## Pendiente de integración/validación
1. Conectar `StereoDspProcessor` al render/mixer real de cada pista y exponer controles Compose por pista.
2. Persistir `AudioRegion` y `AutomationLane` en Room y conectarlos a timeline/transport.
3. Ejecutar pruebas de latencia, audio discontinuo, clipping, consumo de CPU y memoria en el Honor Magic 8 Lite.
4. Completar reverse engineering/documentación de KORF con muestras legales de PA300 y validar escritura/lectura en el teclado antes de habilitar STY.
5. Incorporar un modelo HT-Demucs concreto con licencia y SHA-256 verificado; ejecutar validación de input/output y pruebas de separación A/B en dispositivo.

## Estado
El código añadido no equivale a cinco módulos de producto terminados. No generar ni instalar APK como final hasta que GitHub Actions pase y se complete la integración y prueba de dispositivo. No se debe cambiar la extensión de MIDI a `.STY`.
