# Fase 10 — Importación de MP3 y análisis inicial de pulso

## Objetivo

Iniciar el flujo real de trabajo basado en una canción de referencia, sin confundir el análisis inicial con una conversión completa a estilo Korg.

## Implementado

- Selector Android `OpenDocument` para importar archivos de audio desde el almacenamiento del usuario.
- Solicitud de permiso persistente de lectura para conservar el acceso al URI seleccionado.
- Decodificación con `MediaExtractor` y `MediaCodec` del dispositivo.
- Lectura de duración aproximada, frecuencia de muestreo y canales a partir del audio decodificado.
- Envolvente de energía a 100 cuadros por segundo.
- Estimación inicial de BPM mediante autocorrelación de cambios positivos de energía.
- Incorporación del BPM estimado al control de tempo del constructor, editable manualmente por el usuario.
- Mensajes explícitos cuando no se detecta un pulso estable.
- Pruebas unitarias del estimador con un pulso sintético de 120 BPM y un audio demasiado corto.

## Límites actuales

Este módulo todavía NO:

- separa voz, bajo, batería, piano, guitarra o vientos;
- detecta acordes ni tonalidad dentro de la aplicación Android;
- transcribe notas polifónicas a MIDI;
- identifica automáticamente la estructura de versos, coros o puentes;
- genera arreglos derivados del MP3;
- produce un archivo nativo `.STY` validado en el PA300.

El BPM estimado es una referencia automática y debe confirmarse escuchando la canción. La autocorrelación puede confundir el pulso principal con subdivisiones o múltiplos del tempo.

## Canción de referencia recibida en esta conversación

Archivo: `023 cerca de ti_jesus adrian romero+++++++++++++++.mp3`

- Duración reportada por ffprobe: aproximadamente 280.93 segundos (4:41).
- Audio MP3 estéreo, 44.1 kHz, 128 kbit/s.
- Análisis exploratorio externo con librosa: estimación de tempo de 103.36 BPM por beat tracker y 107.67 BPM por mediana de tempograma.
- Tempo inicial sugerido para escuchar y confirmar: aproximadamente 105 BPM.
- Perfil tonal exploratorio: A mayor fue el mejor candidato (correlación aproximada 0.846); esto no constituye una transcripción armónica definitiva.
- No se declara una progresión de acordes definitiva ni separación de stems en esta fase.

## Próximo trabajo

1. Mejorar la detección de tempo con manejo de ambigüedad mitad/doble tempo y evaluación por segmentos.
2. Implementar análisis de tonalidad y acordes sobre ventanas temporales.
3. Incorporar visualización de forma de onda y selección de regiones de la canción.
4. Integrar separación de fuentes de audio mediante un modelo compatible con Android ARM64.
5. Convertir los resultados en patrones MIDI editables y generar secciones nuevas coherentes con la canción.
