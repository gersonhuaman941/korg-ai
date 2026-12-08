# MUSIC STYLE AI — Fase 7: motor nativo FluidSynth y mezclador inicial

## Base y conservación
Se inspeccionó el ZIP Fase 6 y se trabajó incrementalmente sobre el proyecto existente. Se conservaron los módulos MIDI, grabación, inspector Korg y las muestras originales `FAVORITE01.STY` y `FAVORITE01_ADICIONAL.STY`.

## Cambios de esta fase

### 1. Capa nativa Android (C++ / JNI)
Se añadió:
- `app/src/main/cpp/CMakeLists.txt`
- `app/src/main/cpp/fluidsynth_jni.cpp`
- `FluidSynthNative.kt`

El puente JNI resuelve dinámicamente la API C de FluidSynth y contempla:
- Crear settings y sintetizador.
- Configurar frecuencia de muestreo, ganancia, polifonía, chorus y reverb.
- Cargar SoundFont SF2.
- Seleccionar bancos y programas.
- Note On / Note Off.
- Control Change.
- Renderizado PCM flotante estéreo.
- Reset y liberación de recursos.

El puente se compila como `libmusicstyleaudio.so` con Android NDK/CMake. Se configura para `arm64-v8a`, `armeabi-v7a` y `x86_64`.

### 2. Motor de audio Kotlin
Se añadió `FluidSynthAudioEngine.kt`:
- Salida estéreo PCM_FLOAT mediante Android AudioTrack.
- Hilo de renderizado con prioridad de audio.
- Carga del archivo SF2 desde almacenamiento privado.
- Program Change, Note On y Note Off.
- Programación de notas MIDI usando BPM y PPQ.
- Control por canal de volumen CC7, paneo CC10 y mute.
- Detención de secuencia y All Notes Off.

Si falta `libfluidsynth.so`, el motor informa el error y no sustituye el sintetizador por tonos falsos.

### 3. Mezclador por pista (primera implementación)
Se añadió `TrackMixerSettings` y `TrackMixerRouting`:
- Volumen.
- Paneo.
- Mute.
- Solo.
- Banco y programa.
- Cálculo de volumen efectivo al aplicar Solo/Mute.

La interfaz incorpora controles para la pista seleccionada y selección de presets detectados en el SF2.

**Limitación:** el mezclador envía CC7 y CC10 por canal MIDI. Si varias pistas comparten el mismo canal, el estándar MIDI no permite separar su volumen/paneo como si fueran buses independientes; hace falta reasignación de canales o mezcla por buses de audio para independencia total. La UI actual aplica estado por pista a los canales declarados en esa pista.

### 4. Piano Roll
- Al seleccionar o crear una nota, intenta reproducirla mediante FluidSynth cuando el motor está listo.
- El botón principal reproduce las notas del proyecto mediante el motor SF2.
- La reproducción SF2 queda deshabilitada hasta cargar un SoundFont y disponer de la biblioteca FluidSynth.

### 5. Importación SF2
- El archivo seleccionado se copia al almacenamiento privado de la aplicación.
- Se inspeccionan los metadatos SF2.
- Se puede solicitar la carga en el motor.
- Se muestran los presets detectados y se permite aplicarlos a los canales de la pista seleccionada.

## Dependencia nativa pendiente de empaquetar

Este ZIP contiene el puente JNI y el motor Android, pero **no incluye todavía los binarios precompilados `libfluidsynth.so`**. La ausencia de ese binario provoca un mensaje explícito de biblioteca no encontrada; por tanto, no se puede afirmar aún que los presets SF2 ya suenen en el teléfono.

Para habilitar la síntesis real, añadir el binario oficial y sus dependencias compartidas correspondientes a cada ABI en:

- `app/src/main/jniLibs/arm64-v8a/libfluidsynth.so`
- `app/src/main/jniLibs/armeabi-v7a/libfluidsynth.so`
- `app/src/main/jniLibs/x86_64/libfluidsynth.so`

Se recomienda comenzar con `arm64-v8a`, confirmar las dependencias transitivas y ejecutar pruebas en el HONOR MAGIC 8 LITE. No basta con copiar un binario de escritorio ni uno de otra arquitectura.

Fuentes oficiales:
- Descargas y builds Android: https://www.fluidsynth.org/download/
- Guía Android: https://github.com/FluidSynth/fluidsynth/blob/master/doc/wiki/BuildingForAndroid.md
- CMake / NDK de Android: https://developer.android.com/ndk/guides/cmake

FluidSynth se distribuye bajo LGPL-2.1. Antes de distribuir la aplicación, revisar los avisos, el modo de enlazado y las obligaciones de permitir el reemplazo de la biblioteca. No integrar dependencias GPL opcionales sin revisar su efecto en la licencia del producto.

## Estado de funciones solicitadas

| Función | Estado |
|---|---|
| Puente C++/JNI | Código añadido; compilación pendiente |
| Motor FluidSynth Kotlin | Código añadido; depende de binario nativo |
| Renderizado PCM estéreo | Implementado en puente; no probado |
| Carga SF2 | Integrada en flujo; requiere binario |
| Program Change / Note On / Off | Implementados en puente |
| Volumen/paneo/mute/solo inicial | Implementado por canal MIDI |
| Piano Roll con audition SF2 | Conectado condicionalmente |
| Grabación MIDI USB | Se conserva de Fase 6 |
| Transporte Play/Stop SF2 | Implementado |
| Pause/Resume y loop | Pendientes |
| Sincronización MIDI externa | Pendiente |
| Conversión y exportación STY | No implementadas; investigación continúa |

## Pruebas
Se añadió `TrackMixerRoutingTest` para verificar la lógica de Solo/Mute y volumen efectivo.

No se pudieron ejecutar las pruebas ni compilar Android en este entorno: no hay Gradle, Kotlin Compiler ni Android SDK/NDK instalados. Se actualizó el workflow GitHub Actions para instalar Android NDK y CMake y ejecutar `testDebugUnitTest assembleDebug`.

No hay APK verificado en esta entrega. El siguiente paso obligatorio es ejecutar GitHub Actions y corregir cualquier error real de CMake/Kotlin/Gradle antes de instalar en el teléfono.
