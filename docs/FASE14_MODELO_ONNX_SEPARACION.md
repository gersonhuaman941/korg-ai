# Fase 14 — Preparación del modelo real de separación ONNX

## Objetivo
Incorporar el runtime de inferencia y la descarga opcional de un modelo de separación de fuentes para preparar la separación real de la canción en el dispositivo Android.

## Implementado
- Dependencia `com.microsoft.onnxruntime:onnxruntime-android:1.32.0`.
- Permiso de Internet para descargar el modelo bajo petición.
- `StemModelManager`: descarga reanudable por archivo temporal, progreso, comprobación básica de tamaño y sustitución atómica del archivo final.
- Modelo seleccionado: HT-Demucs ONNX FP16 de cuatro salidas, publicado en Hugging Face por StemSplitio.
- `OnnxStemModelInspector`: abre el archivo ONNX con ONNX Runtime, inspecciona nombres y dimensiones de entrada/salida y cierra recursos.
- Tarjeta de interfaz para descargar y validar el modelo desde Crear estilo.
- El modelo (~166 MB según la ficha publicada) no se incluye en el APK ni en el ZIP del código fuente.

## Salidas previstas del modelo
- Drums
- Bass
- Other
- Vocals

`Other` es una mezcla residual que puede contener piano, guitarra, vientos y otros elementos; no los separa individualmente. En esta primera implementación priorizamos batería y bajo porque son los elementos más útiles para reconstruir el acompañamiento del PA300.

## Límites de esta fase
- Esta fase NO ejecuta aún la separación de audio: descarga y valida la estructura del modelo.
- Falta implementar decodificación estéreo PCM a 44.1 kHz, inferencia por segmentos de 343,980 muestras, solapamiento y reconstrucción overlap-add.
- No se garantiza rendimiento en el teléfono hasta medir memoria, tiempo y temperatura en el dispositivo real.
- La descarga requiere conexión a Internet y espacio libre suficiente. El modelo se instala en el almacenamiento privado de la aplicación.
- La ficha del modelo declara licencia MIT; se debe conservar atribución y revisar la licencia y procedencia de pesos antes de cualquier distribución comercial.

## Próxima fase
Implementar la tubería de inferencia de cuatro stems, exportar cada salida a WAV estéreo y medir calidad, memoria y tiempo en el Honor Magic 8 Lite.
