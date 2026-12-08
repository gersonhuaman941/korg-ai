# Fase 16 — Extracción preliminar de patrones rítmicos

## Objetivo
Convertir las pistas WAV separadas de batería y bajo en una representación temporal que pueda servir de base al constructor de estilos Korg PA300.

## Implementado
- Lector de WAV RIFF/PCM de 16 bits, mono o estéreo.
- Análisis de energía RMS en ventanas alineadas a semicorcheas según el BPM elegido.
- Resumen de actividad de batería y bajo por paso, en hasta cuatro compases.
- Visualización de 16 pasos por compás en la pantalla Crear estilo:
  - indicador superior: actividad de batería;
  - indicador inferior: actividad del bajo.
- Mensajes cuando la señal tiene poca energía o el audio no completa un compás.
- Pruebas unitarias con WAV sintético para comprobar pasos activos y tempo no válido.

## Qué significa el resultado
Es una rejilla de actividad basada en energía RMS. No identifica todavía golpes concretos de bombo, caja o charles, ni extrae alturas/notas del bajo. Tampoco convierte automáticamente el patrón detectado en las 46 Chord Variations del Korg. Es una primera representación cuantitativa para revisar el groove y preparar la reconstrucción.

## Límites
- Se supone compás 4/4 y el BPM seleccionado en el constructor.
- No hay detección automática de downbeat ni cambios de tempo.
- El umbral de actividad se calcula respecto al pico de la pista y un mínimo fijo; puede requerir ajuste manual.
- La precisión depende de la calidad de los stems producidos por HT-Demucs.
- La inferencia y el análisis aún deben probarse en el HONOR Magic 8 Lite.

## Próximo paso
Clasificar transitorios de batería (bombo/caja/charles/toms/cymbals), estimar ataques y duración de notas del bajo, permitir corrección manual y convertir los eventos revisados en patrones MIDI por sección y CV.
