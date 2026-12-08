# MUSIC STYLE AI — Fase 8: FluidSynth ARM64 y prueba de instrumentos

## Base
Se utilizó el ZIP de Fase 7. Se conservan la arquitectura Kotlin/Compose/Room, el lector y escritor MIDI existentes, el USB-MIDI, el inspector Korg y las dos muestras originales FAVORITE01.STY y FAVORITE01_ADICIONAL.STY.

## Cambios
1. El workflow de GitHub Actions obtiene FluidSynth upstream v2.6.3 y lo compila para Android `arm64-v8a` usando NDK 27.2.12479018 y CMake 3.22.1.
2. Se desactivan drivers y dependencias de escritorio que no se necesitan porque la app entrega PCM mediante Android AudioTrack.
3. Se copian `libfluidsynth.so` y `libc++_shared.so` al directorio `app/src/main/jniLibs/arm64-v8a/` antes de compilar el APK.
4. Se limita la primera APK nativa a ARM64. Las otras ABI se reactivarán cuando se compilen y empaqueten sus bibliotecas correspondientes.
5. El selector SF2 ahora copia el archivo importado al almacenamiento privado de la app, lo inspecciona y permite cargarlo en FluidSynth.
6. Se conectan botones de prueba de piano GM (programa 0, canal 1), batería GM (banco 128, programa 0, canal 10, nota 36) y bajo GM (programa 32, canal 2).
7. Se añade reproducción del proyecto MIDI mediante el motor SF2 y botón de detención.
8. Se conserva la vista previa básica anterior, pero se etiqueta explícitamente como no-SoundFont para evitar confusión.

## Cómo obtener la APK
La compilación que incluye FluidSynth se ejecuta en GitHub Actions porque requiere descargar el código oficial y compilarlo con NDK. En el repositorio del proyecto:
- Subir los cambios a la rama `main`, o
- Ejecutar manualmente el workflow `Construir APK Android - Fase 8`.
El artefacto esperado es `MUSIC-STYLE-AI-FASE8-APK-ARM64`.

## Pruebas y límites
No se ejecutó Android Studio, Gradle, NDK ni el teléfono desde este entorno. Por tanto, esta entrega contiene cambios de código y automatización de compilación, pero no un APK ya compilado ni una prueba de audio real.
El éxito del workflow debe confirmar la compilación nativa y las pruebas unitarias. La reproducción de piano, batería y bajo debe confirmarse en el HONOR MAGIC 8 LITE con un SF2 real importado por el usuario.
La batería GM depende de que el SoundFont tenga un preset de percusión en banco 128. No todos los SF2 contienen todos los presets GM.
La ruta de reproducción MIDI todavía programa eventos Note On/Off; no implementa aún pausa/reanudación, loop, reloj externo ni mezcla aislada por buses para pistas que compartan canal.
El canal 10 queda reservado para la prueba de batería.
