# MUSIC STYLE AI — Arquitectura y plan maestro

## 1. Principios de arquitectura

1. **Android-first:** las primeras versiones se construyen y validan en Android; Windows no es plataforma de entrega inicial.
2. **Offline-first:** proyectos, biblioteca y procesamiento local no dependen de una cuenta ni de un servicio remoto.
3. **Motor de audio separado de la interfaz:** la interfaz no debe ejecutar DSP ni operaciones de audio en el hilo principal.
4. **Un solo motor de mezcla:** las pistas serán canales de un motor compartido, no diez reproductores independientes.
5. **Formatos honestos:** importar, leer, editar, convertir y exportar son capacidades distintas. La interfaz indicará exactamente cuáles están implementadas.
6. **Procesamiento incremental:** IA por fragmentos, cancelación segura, recuperación de tareas y control de temperatura.
7. **Proyectos versionados:** el formato interno de proyecto tendrá versión de esquema y migraciones.

## 2. Arquitectura por capas

### Presentación — Kotlin / Jetpack Compose

Pantallas, navegación, controles táctiles, visualización de pistas, Piano Roll, editor de estilos y biblioteca. La UI se comunica con ViewModels mediante estados observables y eventos; no accede directamente al motor nativo.

### Dominio — casos de uso

Operaciones independientes de Android: crear proyecto, importar archivo, organizar medios, crear sesión, transportar reproducción, cuantizar MIDI, analizar canción, separar fuentes y convertir estructuras de estilo.

### Datos — Room y almacenamiento de medios

Room guarda metadatos, proyectos, pistas, regiones, automatizaciones, tareas y referencias a archivos. El audio original, las mezclas y los resultados de IA se guardan como archivos, con rutas administradas y comprobaciones de integridad.

### Motor de audio — C++ / Oboe / JNI

Un motor compartido administrará reloj de audio, buffer, mezcla, monitorización, entrada/salida, render de pistas, ganancia, paneo, efectos y exportación. La ruta de audio en tiempo real no hará asignaciones de memoria, operaciones de disco ni llamadas de UI dentro del callback.

### IA — adaptadores de modelos

Cada capacidad tendrá una interfaz de modelo independiente: separación de fuentes, análisis musical, transcripción audio-MIDI y generación de patrones. Se seleccionará backend CPU/GPU/NPU únicamente tras comprobar disponibilidad real y precisión. ONNX Runtime Mobile será una opción, no una obligación para todos los modelos.

## 3. Modelo de datos previsto

- `Project`: id, nombre, versión, tempo, compás, sample rate, fecha y configuración.
- `Track`: id, proyecto, tipo, nombre, color, ganancia, paneo, mute, solo, arm y orden.
- `MediaAsset`: id, formato, duración, canales, sample rate, bit depth, hash y ruta.
- `Region`: pista, medio, posición temporal, inicio/fin de fuente, fades y ganancia.
- `MidiClip`: pista, posición, duración y referencia al contenido MIDI.
- `Automation`: pista/master, parámetro, puntos y curva.
- `StyleSection`: tipo de sección, compás, tempo, patrón MIDI y metadatos de destino.
- `AiJob`: tipo, modelo, progreso, estado, entrada, salida y error recuperable.

La Fase 1 solo crea las entidades básicas de biblioteca y proyectos. Las entidades de producción se incorporarán mediante migraciones.

## 4. Plan por fases y criterios de salida

| Fase | Alcance | Criterio para avanzar |
|---|---|---|
| 1 | App, interfaz, biblioteca, proyectos y arquitectura | Importar, listar, reproducir audio compatible, renombrar, eliminar, cerrar y reabrir conservando datos |
| 2 | Motor de audio, grabación y 10 pistas | Grabación y reproducción sincronizadas; pruebas de latencia, cortes, recuperación y exportación de stems |
| 3 | Mezclador, DSP y master | EQ, compresor, reverb, delay, limitador y exportación con medición de picos y clipping |
| 4 | Editor MIDI | Importar/exportar tipo 0 y 1; edición, cuantización, tempo, compás y reproducción validada |
| 5 | Separación IA | Comparación con archivos de referencia, evaluación por fuente, límites declarados y cancelación segura |
| 6 | MP3 a MIDI | Informe de tempo/tonalidad/acordes y transcripción con métricas y corrección manual |
| 7 | Creador/editor de estilos | Secciones, patrones, variaciones y guardado editable interno |
| 8 | MP3 a estilo Korg/Yamaha | MP3 → análisis → stems opcionales → MIDI multipista → secciones/patrones → mapeo de destino → `.STY` validado o MIDI intermedio |
| 9 | Korg PA300 y Yamaha | Especificación documentada por modelo, pruebas en teclados reales y validación de archivos |
| 10 | Optimización y publicación | Matriz de dispositivos, pruebas prolongadas, batería/temperatura, accesibilidad y firma de APK |

## 5. Audio: decisiones técnicas

- Prototipo de biblioteca: Media3/ExoPlayer para reproducción de archivos.
- Producción musical: Oboe sobre AAudio cuando esté disponible; fallback compatible si el dispositivo no ofrece la ruta preferida.
- Audio interno: float32 para mezcla y DSP.
- Frecuencias de sesión iniciales: 44.1 kHz y 48 kHz, según la ruta de hardware y la sesión.
- La exportación WAV de 24-bit se realizará con conversión controlada desde el acumulador float; MP3 requerirá un encoder compatible y licencia revisada.
- La entrada/salida USB se descubrirá en runtime; OTG no garantiza que todas las interfaces USB funcionen con todos sus canales o drivers.
- Bluetooth no se considerará ruta de monitorización de baja latencia. Para grabación se recomendará interfaz USB y audífonos cableados/USB compatibles.

## 6. IA local y límites del dispositivo

Primero se medirán RAM física disponible, memoria máxima del proceso, CPU ABI, GPU, temperatura, espacio libre, aceleradores delegados y rendimiento sostenido. La memoria extendida del fabricante no se contabilizará como RAM física equivalente.

Los modelos se instalarán bajo demanda, con licencia, checksum, tamaño, versión y requisitos documentados. Se ofrecerán perfiles ligero y calidad cuando existan modelos adecuados. No se afirmará que una GPU/NPU acelera un modelo hasta medirlo en el dispositivo real.

## 7. Compatibilidad Korg/Yamaha

No se cambiará una extensión para simular conversión. Se construirá un parser por formato y modelo, respaldado por archivos de prueba propios y documentación verificable. Se conservarán originales, se generará un informe de elementos convertidos/no convertidos y se advertirá sobre sonidos, efectos, samples, asignaciones y parámetros que no tengan equivalencia.

Primera prioridad: Korg PA300. Si no se puede generar un archivo nativo válido, se ofrecerá exportación MIDI por secciones y una guía de importación, identificada como conversión parcial.

## 8. Futuro soporte Windows

La UI Android no se reutiliza directamente. Se mantendrán contratos de dominio, formato de proyecto, algoritmos DSP, parser MIDI y parsers de estilos en módulos portables C++/Kotlin multiplataforma donde sea razonable. El futuro cliente Windows consumirá el mismo formato de proyecto y el motor compartido, sujeto a una capa de dispositivo de audio específica para Windows.

## Avance ejecutado — Fase 2 inicial: secuenciador de batería MIDI

Se añadió una pestaña funcional **Ritmos** con secuenciador de 16 pasos para bombo, caja y charles cerrado. Permite tempo de 40–240 BPM y exporta un Standard MIDI File tipo 0 con percusión General MIDI en canal 10, compás 4/4 y PPQ 480. El escritor MIDI se compiló aisladamente con Kotlin y el archivo generado se validó con un lector MIDI independiente. Falta compilar la aplicación Android completa y probar el flujo de guardado en el teléfono.

Se recibió `docs/references/FAVORITE01.STY` como muestra real del Korg PA300. La cabecera observada contiene la firma `KORF`; el análisis completo del contenedor, la lectura de patrones y la escritura `.STY` todavía no están implementados.

**Siguiente incremento:** guardar patrones dentro de proyectos, añadir más instrumentos/controles de velocidad y comenzar el lector estructural del archivo `.STY` con pruebas no destructivas.


## Fase 3 implementada en código fuente: Editor MIDI e inspector STY

La navegación añade una pestaña Editor. El lector StandardMidiReader analiza SMF tipo 0/1, tempo, pistas, canales y pares note-on/note-off. El inspector KorgStyleInspector localiza la firma KORF y etiquetas ASCII visibles. Este último es deliberadamente conservador: no interpreta aún el contenido binario completo ni escribe estilos. La próxima fase debe centrarse en pruebas Android, validación con muestras adicionales y documentación técnica verificable del formato Korg.
