# Plan de integración FluidSynth Android — MUSIC STYLE AI

## Motivo
FluidSynth es un sintetizador por software basado en especificación SoundFont 2. Es una ruta adecuada para implementar reproducción SF2/General MIDI offline, pero requiere integración nativa real; no basta con que el proyecto pueda leer los metadatos SF2.

## Ruta técnica
1. Compilar FluidSynth para Android con Android NDK y CMake.
2. Empezar con ABI `arm64-v8a` y añadir otras ABI cuando se conozca la matriz de dispositivos objetivo.
3. Incluir `libfluidsynth.so` y sus dependencias compartidas en `app/src/main/jniLibs/<abi>/`.
4. Añadir un módulo C++ JNI que cree settings, synth, cargue SoundFont, envíe eventos MIDI y renderice PCM.
5. Conectar PCM al motor de audio Android de baja latencia (preferencia Oboe/AAudio, tras verificar soporte).
6. Ejecutar pruebas de presets, polifonía, latencia, uso de RAM y estabilidad térmica en el HONOR.
7. Implementar mezcla por pista (gain, pan, mute, solo) antes del bus de salida.

## Licencias y distribución
FluidSynth está bajo LGPL-2.1. Antes de distribuir MUSIC STYLE AI se debe revisar cómo se enlaza la biblioteca, cómo se facilita el reemplazo de la biblioteca y qué avisos/licencias se deben incluir. Las dependencias opcionales pueden tener licencias distintas; no activar dependencias GPL sin evaluar el impacto.

## No declarar todavía
Hasta que los binarios Android estén integrados y el sintetizador se haya probado en un dispositivo:
- No afirmar que hay reproducción SF2.
- No afirmar que los sonidos son General MIDI reales.
- No sustituir el motor pendiente por osciladores senoidales y presentarlos como instrumentos.

## Fuentes técnicas
- Documentación oficial FluidSynth: https://www.fluidsynth.org/documentation/
- Guía oficial de compilación Android: https://github.com/FluidSynth/fluidsynth/blob/master/doc/wiki/BuildingForAndroid.md
- Descargas y builds oficiales: https://www.fluidsynth.org/download/
