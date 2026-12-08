# Fase 15 — Inferencia HT-Demucs y exportación de stems

## Objetivo
Conectar el modelo ONNX HT-Demucs descargado en la Fase 14 con el audio MP3 importado, producir cuatro stems WAV y permitir exportarlos desde Android.

## Implementado
- Decodificador Android `MediaCodec` para obtener PCM estéreo y remuestrearlo a 44.1 kHz.
- Planificador de segmentos HT-Demucs: ventana fija de 343,980 muestras (7.8 s), salto de 257,985 muestras (75%) y solapamiento de 85,995 muestras (25%).
- Inferencia ONNX con entrada `mix` `[1,2,343980]` y salida `stems` `[1,4,2,343980]`.
- Orden de salida: drums, bass, other, vocals.
- Reconstrucción con crossfade lineal entre segmentos.
- Escritura en streaming de cuatro WAV PCM estéreo de 16 bits, sin mantener los cuatro stems completos en memoria.
- Exportación individual de cada WAV mediante Android Storage Access Framework.
- Verificación SHA-256 del modelo antes de instalarlo: `d05c269d0178d2a72ad484b10b11dd370193fc923201c3b27a99f848745db70a` (véase nota de verificación abajo).

## Modelo y especificación
Modelo: `StemSplitio/htdemucs-onnx`, archivo `htdemucs_fp16weights.onnx`, tamaño publicado 165,612,636 bytes. El modelo declara:
- Entrada `mix`: `[1, 2, 343980]`, float32, estéreo 44.1 kHz.
- Salida `stems`: `[1, 4, 2, 343980]`, float32.
- Fuentes: `[drums, bass, other, vocals]`.

Referencia: ficha del modelo y README de StemSplitio.

## Límites y advertencias
- El modelo requiere RAM significativa. La aplicación comprueba memoria libre antes de iniciar; aun así puede fallar por falta de memoria nativa o por restricciones del dispositivo.
- La primera implementación limita el audio a cinco minutos para controlar memoria.
- `other` es una mezcla residual; no significa stems individuales de piano, guitarra y vientos.
- La separación no se ha validado todavía en el Honor Magic 8 Lite ni en un APK instalado.
- El tiempo de proceso y la temperatura deben medirse en el teléfono real.
- El código ONNX se distribuye bajo MIT según la ficha del repositorio; revisar licencias y atribuciones de HT-Demucs y de los datos de entrenamiento antes de distribuir comercialmente.

## Próximo paso
Probar en el teléfono con una canción corta primero. Medir memoria, duración, temperatura, sincronía y artefactos; luego optimizar inferencia o elegir un modelo más ligero si el dispositivo no puede ejecutarlo con estabilidad.
