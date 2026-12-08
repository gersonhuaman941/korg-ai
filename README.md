# MUSIC STYLE AI — Android / Fase 16

**Versión:** 0.16.0-alpha01  
**Plataforma objetivo:** Android 8.0 o superior (primera validación en HONOR Magic8 Lite)  
**Idioma:** Español  
**Estado:** prototipo Android en desarrollo. Incluye importación y análisis preliminar MP3, constructor Korg, modelo ONNX descargable, pipeline experimental de separación en cuatro stems y exportación WAV. Requiere compilación y pruebas en dispositivo; no es una versión de producción.

## Prioridad actual del proyecto

La prioridad vigente es convertir canciones MP3 en estilos completos y editables para Korg PA300: 3 intros, 4 variaciones progresivamente distintas también en sus patrones rítmicos, 4 fills, break y 3 endings. El usuario debe poder generar nuevas secciones que no existan en el audio, editar instrumentos por separado y exportar un intermedio MIDI validable. Posteriormente se desarrollará la conversión Korg ↔ Yamaha. Se conserva de la Fase 8 la infraestructura útil (Android, MIDI, FluidSynth, C++/JNI y biblioteca), pero la dirección funcional se rige por este alcance actual.

## Novedades de Fase 16

- Lector WAV PCM16 para los stems de batería y bajo.
- Extracción de actividad por semicorcheas con el BPM del proyecto.
- Visualización de la rejilla de hasta cuatro compases en Crear estilo.
- El análisis es una guía de energía; todavía no identifica bombo/caja/charles ni notas del bajo.
- Ver `docs/FASE16_EXTRACCION_PATRONES.md`.

## Novedades de Fase 15

- Decodificación MP3 a PCM estéreo y remuestreo a 44.1 kHz.
- Inferencia experimental HT-Demucs ONNX por bloques de 7.8 segundos con solapamiento del 25%.
- Reconstrucción de cuatro stems: drums, bass, other y vocals.
- Escritura WAV estéreo PCM 16-bit y exportación individual desde Android.
- Verificación SHA-256 del modelo descargado y comprobación de memoria disponible.
- El modelo requiere descarga aparte (~166 MB) y mucha RAM; todavía no está validado en el HONOR Magic 8 Lite.
- Ver `docs/FASE15_INFERENCIA_HTDEMUCS.md`.

## Novedades de Fase 9

- Nueva pestaña **Crear estilo** con configuración de género, tempo y complejidad de arreglos.
- Modelo de las 15 secciones del PA300 y sus 46 posiciones CV.
- Generador inicial de patrones MIDI procedurales, con diferencias progresivas entre las cuatro variaciones.
- Exportación de borrador Standard MIDI File formato 0.
- Consulta `docs/FASE9_GENERADOR_ESTILOS_KORG_PA300.md` para alcance, límites y pruebas.

**Limitación:** esta primera entrega todavía no convierte MP3 mediante IA ni escribe un `.STY` nativo validado. El MIDI exportado es un borrador intermedio para pruebas.

## Qué incluye esta entrega

- Interfaz Android oscura con navegación Inicio / Biblioteca / Ajustes.
- Registro local de proyectos: crear, listar, renombrar y eliminar.
- Biblioteca local: importar varios archivos desde el selector de Android, buscar, filtrar, renombrar y eliminar.
- Reproducción básica de archivos de audio compatibles con Media3/ExoPlayer.
- Primer secuenciador funcional de batería de 16 pasos: bombo, caja y charles.
- Exportación real de un archivo Standard MIDI File tipo 0, con tempo, compás 4/4 y percusión General MIDI en canal 10.
- Clasificación de biblioteca para audio, MIDI y archivos de estilo.
- Base de datos Room y archivos copiados al almacenamiento privado de la aplicación.
- Tarjetas de los módulos futuros identificadas como “Próxima fase”; no simulan funciones que todavía no existen.

## Lo que sigue pendiente

- Validar la separación HT-Demucs en el HONOR Magic 8 Lite; la ejecución puede fallar si no hay RAM libre suficiente.
- Separar individualmente piano, guitarra y vientos: HT-Demucs entrega `other` como mezcla residual, no pistas individuales.
- Integrar los patrones detectados con el generador de 15 secciones / 46 CV y permitir edición manual.
- Mejorar la detección de tempo, downbeat, compás y progresiones armónicas.
- Generar arreglos musicales reales derivados del MP3, no solo patrones MIDI procedurales.
- Crear un exportador `.STY` nativo Korg validado y el convertidor Korg ↔ Yamaha.
- Implementar conversión MP3 → MIDI polifónico con transcripción fiable.
- Compilar APK y completar pruebas funcionales en el teléfono.

El MIDI de estilo actual sigue siendo un borrador intermedio; todavía no equivale a un estilo `.STY` listo para escenario. Consulta los documentos de cada fase para sus límites concretos.

Los archivos `.STY`, `.SET` o `.ZIP` que se importen se guardan como archivos de biblioteca. **No se analizan ni se convierten todavía.** Un paquete Korg `.SET` suele ser una estructura de carpetas y no debe tratarse como un simple archivo intercambiando su extensión.

## Requisitos de desarrollo

- Android Studio estable compatible con Android Gradle Plugin 8.13.0.
- JDK 17.
- Android SDK Platform 36.
- Conexión a internet durante la primera sincronización de Gradle para descargar dependencias.
- Un teléfono Android para pruebas reales; el primer objetivo es el HONOR Magic8 Lite.

El proyecto contiene `settings.gradle.kts`, `build.gradle.kts` y `app/build.gradle.kts`. Para evitar problemas si esta entrega no contiene el binario del Gradle Wrapper, la ruta más sencilla es crear primero un proyecto vacío desde Android Studio y conservar los archivos `gradlew`, `gradlew.bat` y `gradle/wrapper/gradle-wrapper.jar` que Android Studio genere.

## Instalación de prueba

1. En Android Studio, crea un proyecto **Empty Activity** llamado `MusicStyleAI`, con paquete `com.musicstyleai.app`, Kotlin y Kotlin DSL.
2. Selecciona Minimum SDK 26 y configura JDK 17 / Android SDK 36.
3. Cierra el proyecto recién creado.
4. Copia la carpeta `app/src/main` de esta entrega sobre la carpeta equivalente del proyecto nuevo.
5. Reemplaza `app/build.gradle.kts`, `settings.gradle.kts`, `build.gradle.kts` y `gradle.properties` con los de esta entrega. Conserva los archivos del Gradle Wrapper que generó Android Studio.
6. Abre nuevamente el proyecto y pulsa **Sync Project with Gradle Files**. Si Android Studio indica que falta Gradle 8.13, acepta su descarga.
7. Conecta el HONOR por USB y activa Opciones de desarrollador / Depuración USB, o usa un emulador.
8. Ejecuta la configuración `app` en modo `debug`.
9. En el teléfono, abre Biblioteca → Importar y selecciona archivos de audio o MIDI.

El selector de documentos de Android concede acceso solo a los archivos elegidos; no se solicitan permisos generales de almacenamiento. La app copia los archivos a su carpeta privada `files/music_library`. Por ello, esos duplicados internos se eliminan si se desinstala la aplicación. Conserva siempre los originales fuera de la app.

## Estructura

```text
MusicStyleAI/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/musicstyleai/app/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   ├── LibraryItemEntity.kt
│   │   │   │   ├── MusicProjectEntity.kt
│   │   │   │   ├── MusicDao.kt
│   │   │   │   ├── MusicDatabase.kt
│   │   │   │   └── MusicRepository.kt
│   │   │   ├── playback/PlaybackController.kt
│   │   │   └── ui/
│   │   │       ├── MainViewModel.kt
│   │   │       ├── MusicStyleAIApp.kt
│   │   │       └── theme/
│   │   └── res/values/
│   └── build.gradle.kts
├── docs/
│   ├── ARQUITECTURA_Y_PLAN.md
│   └── PRUEBAS_FASE1.md
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Formatos aceptados por la biblioteca en esta fase

- Audio: MP3, WAV, M4A, AAC, FLAC, OGG, OPUS y AMR.
- MIDI: MID y MIDI (se almacenan, no se reproducen todavía).
- Estilos/paquetes: STY, SET y ZIP (se almacenan, no se interpretan todavía).

La reproducción depende de los decodificadores disponibles en Media3/Android y del contenido real del archivo. Un archivo que se pueda importar no necesariamente se puede reproducir.

## Versiones de dependencias principales

- Android Gradle Plugin 8.13.0
- Kotlin 2.2.20
- Jetpack Compose BOM 2026.09.00
- Room 2.8.5
- Media3 / ExoPlayer 1.11.1

Revisar las versiones estables antes de cada actualización del proyecto. No actualizar dependencias automáticamente sin compilar y probar.

## Obtener el APK sin Android Studio (compilación en la nube)

Se añadió `.github/workflows/build-apk.yml`. Al subir el contenido del proyecto a un repositorio GitHub, GitHub Actions prepara Java 17, Android SDK 36 y Gradle 8.13, y ejecuta `assembleDebug`. El APK se publica como artefacto `MUSIC-STYLE-AI-FASE1-APK` durante 14 días.

La guía paso a paso desde el navegador del teléfono está en `docs/COMPILAR_DESDE_EL_CELULAR.md`. El flujo requiere una cuenta GitHub y conexión a internet durante la compilación. La primera compilación aún debe ejecutarse y revisarse; incluir el flujo no significa que el APK ya esté generado o probado.

## Primer módulo musical implementado: Drum Studio

Abrir la pestaña **Ritmos**. Se puede modificar un compás 4/4 de 16 pasos para bombo (nota GM 36), caja (38) y charles cerrado (42), ajustar el tempo de 40 a 240 BPM y exportar un `.mid` mediante el selector de guardado de Android. El archivo se genera como Standard MIDI File tipo 0, con PPQ 480 y percusión en canal MIDI 10. La generación del archivo se ha comprobado con un lector MIDI independiente; la compilación Android y la prueba en el teléfono todavía están pendientes.

## Archivo Korg de referencia recibido

Se recibió `FAVORITE01.STY` como muestra de referencia. Su cabecera contiene la firma `KORF` y cadenas de nombres de estilos legibles. Esto no basta para afirmar que se haya implementado el parser o escritor del formato; esa ingeniería inversa y validación en un PA300 siguen pendientes.


## Fase 3 — Editor MIDI y lector de referencia Korg

Esta actualización incorpora una pestaña **Editor** en español.

### Lector MIDI
- Lee Standard MIDI Files tipo 0 y 1.
- Informa formato, pistas, PPQ, tempo, canales y eventos de nota completos.
- Muestra una vista textual de las primeras notas de cada pista.
- No modifica ni sobrescribe el archivo importado.

### Inspector Korg STY
- Abre archivos `.STY` desde el selector de documentos de Android.
- Busca la firma `KORF`, registra su posición, tamaño, cabecera hexadecimal y etiquetas de texto visibles.
- Es una inspección inicial de estructura, no un decodificador completo del formato propietario.
- No genera ni modifica archivos `.STY`.

### Pruebas añadidas
Se agregan pruebas unitarias para leer el MIDI generado por el secuenciador y para localizar la firma KORF en un archivo de prueba. Deben ejecutarse en CI con `testDebugUnitTest`.

### Pendiente
- Compilar la aplicación Android completa en GitHub Actions.
- Instalar y probar en el HONOR MAGIC 8 LITE.
- Validar el inspector con el archivo FAVORITE01.STY en el dispositivo.
- Investigar bloques y estructuras internas Korg con más muestras documentadas antes de implementar escritura `.STY`.


## Fase 4 — Editor MIDI táctil

Se incorpora Piano Roll con selección y creación de notas, controles para modificar tono, posición, duración y velocidad, cuantización y exportación Standard MIDI tipo 1. La exportación reconstruye notas y tempo; no conserva todavía todos los eventos MIDI originales no relacionados con notas. Ver `docs/FASE4_EDITOR_MIDI.md` y `docs/INSPECCION_FAVORITE01_STY.md`.


## Fase 5 — Piano Roll avanzado y vista previa offline

Se añade arrastre táctil, ajuste de duración arrastrando el borde, zoom, desplazamiento, selección múltiple, cuantización seleccionable y vista previa polifónica básica con AudioTrack. Se amplía la preservación de eventos MIDI por pista para controladores, programas, pitch bend, SysEx y metadatos reconocidos. La vista previa es de tonos senoidales, no General MIDI. El mapa de tempo múltiple no se conserva aún. El inspector Korg expone observaciones binarias sin atribuir significados no demostrados. Ver `docs/FASE5_EDITOR_MIDI_Y_KORG.md` y `docs/COMPARACION_MUESTRAS_KORG_STY.md`.

Se incorpora una primera integración Android MIDI USB para buscar dispositivos, abrir un puerto de entrada y enviar Note On/Off/All Notes Off. Requiere pruebas físicas con cable OTG y teclado; no transfiere archivos de estilos.


## Fase 6 — MIDI USB bidireccional y grabación en vivo

Se amplía USB-MIDI para recibir y enviar mensajes, se añade grabación de notas y eventos MIDI como nuevas pistas, cuantización opcional al guardar e inspección de metadatos de SoundFont SF2. La inspección SF2 no es síntesis: FluidSynth nativo aún debe integrarse. Ver `docs/FASE6_MIDI_INPUT_SF2.md` y `docs/PLAN_FLUIDSYNTH_ANDROID.md`.


## Fase 7 — Motor FluidSynth y mezclador inicial

Se añadió el puente C++/JNI, motor Kotlin con salida AudioTrack PCM flotante, programación de notas MIDI, controles por canal y controles iniciales de mezclador. El puente requiere los binarios Android `libfluidsynth.so` y sus dependencias por ABI; no están incluidos aún, así que la síntesis real no se puede probar en esta entrega. Ver `docs/FASE7_FLUIDSYNTH_ENGINE.md`.


## Fase 8 — Compilación FluidSynth ARM64 y prueba GM

El workflow construye FluidSynth upstream v2.6.3 para Android arm64-v8a y lo empaqueta junto al puente JNI. La pantalla del editor permite importar un SF2, cargarlo en FluidSynth y probar piano, batería GM y bajo, además de reproducir el MIDI con SF2. La compilación y las pruebas en el teléfono deben ejecutarse; esta entrega no contiene un APK precompilado. Ver `docs/FASE8_FLUIDSYNTH_ARM64_TESTS.md`.


## IMPORTANTE: estructura para GitHub (Fase 8)

Este ZIP ya está preparado para que su contenido quede directamente en la raíz del repositorio.
Al subirlo a GitHub, debes ver `.github/workflows/build-apk.yml` en la raíz del repositorio, no dentro de `MusicStyleAI-Phase1/`.

Estructura principal:
- `.github/workflows/build-apk.yml`
- `app/`
- `gradle.properties`
- `build.gradle.kts`
- `settings.gradle.kts`

Si GitHub muestra solamente una carpeta `MusicStyleAI-Phase1`, entra en ella y sube su CONTENIDO a la raíz del repositorio. GitHub Actions solo detecta workflows dentro de `.github/workflows/` en la raíz.


## Fase 10 — Importación y análisis inicial de MP3

La pantalla Crear estilo ya incorpora un selector de MP3 y un primer analizador local basado en MediaExtractor/MediaCodec para estimar el pulso. Consulta `docs/FASE10_IMPORTACION_ANALISIS_MP3.md` para el alcance y sus límites. Esta fase no implementa todavía separación de instrumentos, reconocimiento de acordes ni conversión automática MP3→STYLE.
