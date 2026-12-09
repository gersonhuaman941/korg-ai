# MUSIC STYLE AI V7.5 — Integración para evaluación

## Qué se integra en esta compilación
- Navegación desde Inicio a los módulos que existen en la aplicación: Crear estilo desde MP3, Separación IA (requiere modelo compatible), Drum Studio, Editor MIDI/SF2/USB MIDI y Biblioteca.
- Se elimina el rótulo engañoso `PRÓXIMA FASE` y la descripción que indicaba que todas las funciones se habilitarían después.
- Se integra en el source-set Android el generador Korg MIDI V7.5, el modelo de proyecto V7.5 y sus pruebas.
- El generador contiene las secciones Intro 1–3, Variación 1–4, Fill 1–4, Break, Ending 1–3 y soporte de patrones por instrumento/CV, además de los cuatro grooves procedurales de cumbia.
- Se actualiza el versionado Android a versionCode 75 / versionName 0.75.0-beta01.

## Cómo generar APK en GitHub
1. Extraer este ZIP directamente en la raíz del repositorio GitHub, de modo que `app/`, `settings.gradle.kts`, `build.gradle.kts` y `.github/` queden en la raíz.
2. Subir/confirmar todos los archivos en la rama `main`.
3. Abrir la pestaña Actions y ejecutar `MUSIC STYLE AI - Build APK` (también se ejecuta al hacer push).
4. Esperar a que terminen `testDebugUnitTest` y `assembleDebug`.
5. Descargar el artefacto `MUSIC-STYLE-AI-APK` de la ejecución completada.

## Limitaciones explícitas de esta compilación
- El generador exporta Standard MIDI tipo 0; todavía no genera un archivo nativo Korg `.STY`.
- El proyecto de origen no contiene una pantalla de estudio de audio multipista de 10 pistas; no se anuncia como disponible.
- El separador IA necesita descargar y validar el modelo ONNX compatible antes de separar stems.
- La navegación abre pantallas reales existentes; esto no significa que todos los flujos avanzados estén completamente validados en un dispositivo.
- Esta entrega es un paquete listo para que GitHub Actions compile y ejecute pruebas. No se declara APK compilada ni pruebas aprobadas hasta ver un resultado exitoso de Actions.
