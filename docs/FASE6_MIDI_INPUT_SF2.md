# MUSIC STYLE AI — Fase 6 (continuación incremental)

## Base utilizada
Se abrió y verificó el ZIP `MUSIC_STYLE_AI_FASE5_MIDI_ENGINE_USB_KORG_ANALYSIS.zip`. Se trabajó sobre su proyecto Android existente; no se reconstruyó desde cero. Se conservaron las dos muestras Korg y el código de Fase 5.

## Implementado en esta entrega

### 1. Comunicación MIDI USB bidireccional
Se amplió `AndroidUsbMidiController`:
- Enumeración de dispositivos USB MIDI con puertos de entrada o salida.
- Apertura del puerto de entrada del dispositivo para enviar MIDI desde Android al teclado.
- Apertura del puerto de salida del dispositivo para recibir MIDI desde el teclado hacia Android.
- Callback de recepción que entrega bytes y timestamp monotónico.
- Envío de Note On, Note Off y All Notes Off.
- Cierre y liberación de puertos.

El significado de los puertos se interpreta desde la perspectiva del dispositivo USB: `TYPE_INPUT` recibe datos enviados por Android; `TYPE_OUTPUT` emite datos que Android puede recibir.

### 2. Grabación MIDI en tiempo real
Se creó `MidiInputRecorder`:
- Interpreta mensajes de canal MIDI con running status.
- Captura Note On y Note Off y reconstruye notas con canal, altura, velocidad, inicio y duración.
- Captura CC, Program Change, Pitch Bend y aftertouch como eventos adicionales.
- Captura SysEx completo F0...F7 en formato de evento SMF.
- Convierte timestamps de entrada a ticks usando PPQ y tempo definidos al iniciar la toma.
- Crea una pista MIDI que se puede añadir al proyecto y exportar con el escritor existente.
- Cierra notas que queden abiertas al detener, usando el último tick observado.

La interfaz del editor ahora permite buscar/conectar USB-MIDI, iniciar grabación, detener y guardar la toma como una nueva pista, mostrar mensajes recibidos y activar cuantización posterior de notas con la división seleccionada.

**Límites:** la grabación usa un tempo fijo capturado al iniciar. Todavía no registra mapa de tempo variable, reloj MIDI externo ni mensajes realtime de transporte/clock. Los mensajes MIDI de sistema común distintos de SysEx no están implementados completamente. No se ha probado el enlace físico con el PA300.

### 3. Inspección e importación inicial de SoundFont SF2
Se creó `SoundFontInspector` para validar contenedores RIFF `sfbk`, leer versión SF2, enumerar nombres/bancos/programas del bloque `phdr` y medir datos `smpl`. Se añadió una opción en español para seleccionar e inspeccionar un archivo SF2 y mostrar sus presets.

El lector valida límites de chunks y tamaños antes de acceder a datos. La importación de inspección tiene un límite de 128 MB para evitar cargar archivos excesivamente grandes en memoria.

**Límite crítico:** esto todavía NO reproduce muestras SF2. El motor FluidSynth no está integrado y la vista previa existente de tonos senoidales sigue siendo una herramienta de comprobación, no un sintetizador General MIDI. No se presenta como sonido real.

### 4. Pruebas añadidas
- `MidiInputRecorderTest`: comprueba recepción de Note On, CC y Note Off, canal, velocidad y duración calculada.
- `SoundFontInspectorTest`: construye un SoundFont RIFF de prueba y comprueba versión, listas y preset.

Las pruebas están escritas, pero no se han ejecutado en este entorno.

## Investigación técnica para el motor SF2 real
La ruta seleccionada para el sintetizador es integrar FluidSynth mediante NDK/JNI. La documentación oficial de FluidSynth dispone de una guía específica de compilación Android y advierte que se requieren bibliotecas nativas por ABI, además de atender las obligaciones LGPL y las licencias de dependencias. La aplicación no debe declarar síntesis SF2 real hasta incorporar los binarios `.so` necesarios, compilar JNI y probar reproducción de presets en el dispositivo.

ABI objetivo inicial recomendado: `arm64-v8a`, sujeto a confirmar la arquitectura real del teléfono. Se podrán añadir otras ABI después.

## Pendientes
- Integrar FluidSynth nativo y probar SF2 real.
- Cargar un SoundFont desde URI persistente o almacenamiento privado sin leer archivos grandes completos en RAM.
- Enrutar MIDI de cada pista al sintetizador.
- Implementar volumen, paneo, mute y solo por pista en el mezclador de audio real.
- Implementar pausa/reanudación y reloj de transporte.
- Mejorar la recepción de mensajes de sistema MIDI.
- Probar conexión física HONOR + OTG + KORG PA300.
- Mantener la investigación Korg sin asignar significados no demostrados.

## Estado de compilación
No se ha generado APK en esta entrega. El entorno de trabajo no dispone de Gradle/Android SDK/ADB. Se han actualizado las fuentes, documentación y pruebas unitarias; es necesario ejecutar `testDebugUnitTest` y `assembleDebug` en GitHub Actions o en Android Studio antes de declarar compilación correcta.
