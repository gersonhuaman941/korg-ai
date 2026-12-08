# Compilar MUSIC STYLE AI en GitHub Actions

Este proyecto no incluye Gradle Wrapper. El workflow `.github/workflows/main.yml` instala Gradle 8.13 y los componentes Android requeridos, ejecuta pruebas y genera `app/build/outputs/apk/debug/app-debug.apk`.

## Pasos
1. Subir el contenido de este ZIP a la raíz del repositorio `gersonhuaman941/korg-ai`, conservando la carpeta `.github`.
2. En GitHub abrir **Actions**.
3. Elegir **MUSIC STYLE AI - Build APK**.
4. Pulsar **Run workflow** sobre la rama `main`.
5. Esperar a que termine el trabajo. Si falla, abrir el paso rojo y revisar el log; no instalar un APK de una ejecución fallida.
6. Si termina correctamente, abrir la ejecución y descargar el artefacto **MUSIC-STYLE-AI-APK**. Dentro estará `app-debug.apk`.

La generación del APK no demuestra por sí sola que el audio funcione en el teléfono. Después de instalarlo hay que probar reproducción MP3, SoundFont, cada instrumento, bucle y exportación MIDI.
