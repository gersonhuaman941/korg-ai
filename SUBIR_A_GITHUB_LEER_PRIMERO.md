# INSTRUCCIONES — ACTUALIZAR EL REPOSITORIO EXISTENTE

Este paquete NO crea otro proyecto ni otro repositorio. Sustituye el contenido del repositorio `korg-ai` por esta estructura del mismo proyecto.

## Estructura que debe quedar en la raíz de GitHub
La raíz del repositorio debe mostrar:
- `app/` (dentro: `build.gradle.kts` y `src/main/...`)
- `gradle.properties`
- `settings.gradle.kts`
- `build.gradle.kts`
- `.github/workflows/main.yml`

No debe mostrar `MainActivity.kt`, `AndroidManifest.xml`, `StyleBuilderScreen.kt` ni los demás `.kt` directamente en la raíz. Esos archivos deben quedar dentro de `app/src/main/...`.

## Cómo subirlo
1. Descarga y descomprime este ZIP.
2. Abre la carpeta `MUSIC_STYLE_AI`.
3. Selecciona TODO lo que está dentro de esa carpeta (incluidas `app` y `.github`), no selecciones solo los archivos Kotlin.
4. En el repositorio `gersonhuaman941/korg-ai`, usa Add file → Upload files.
5. Arrastra la carpeta `app` completa y los archivos/carpetas de configuración de la raíz. Si el navegador no permite arrastrar carpetas, usa GitHub Desktop o la carga web manteniendo las carpetas; no subas archivos Kotlin sueltos.
6. Haz Commit changes.

## Compilación
El workflow comprueba que `app/build.gradle.kts` exista y ejecuta Gradle 8.13 directamente. No requiere `gradlew` en esta configuración.
Luego abre Actions y revisa el nuevo run. Si falla, comparte el primer error real del log.

Este ZIP contiene código fuente, no un APK precompilado. El APK solo existirá si GitHub termina correctamente la compilación.
