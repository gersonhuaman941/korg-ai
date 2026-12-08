# Fase 5 — Editor MIDI, vista previa offline y análisis Korg

## Cambios incorporados en el código fuente

### Piano Roll
- Arrastre táctil de notas para moverlas en el tiempo y cambiar su altura.
- Arrastre del borde final de una nota para modificar su duración.
- Zoom horizontal mediante control deslizante.
- Desplazamiento horizontal y vertical de la cuadrícula.
- Rango visual ampliado de MIDI 36 a 96.
- Selección múltiple con movimiento conjunto y eliminación de las notas seleccionadas.
- Cuantización seleccionable: negra, corchea, semicorchea y tresillo.
- Se conserva la edición de tono, posición, duración y velocidad con controles.

### Vista previa MIDI offline
- Se añade un reproductor local con AudioTrack.
- Convierte las notas MIDI de todas las pistas a una vista previa polifónica de tonos senoidales.
- Control de volumen y detener reproducción.
- No requiere Internet ni archivos de sonido externos.

**Limitación importante:** es una vista previa sintetizada básica. No es un sintetizador General MIDI, no reproduce los timbres de piano/batería/guitarra del teclado ni implementa aún un banco SoundFont o sampler. La latencia y el comportamiento deben probarse en el teléfono real.

### Preservación de eventos MIDI
El lector y escritor ahora conservan, por pista, eventos MIDI adicionales que el lector reconoce:
- Controladores (CC).
- Cambios de programa.
- Pitch bend.
- Aftertouch y otros mensajes de canal de longitud reconocida.
- SysEx F0/F7.
- Metadatos de pista distintos de nombre y fin de pista, incluidos eventos de compás.

Las notas se reconstruyen como pares note-on/note-off; los nombres de pista se vuelven a escribir.

**Limitaciones:** el tempo se representa actualmente como un único valor global; los mapas de tempo con varios cambios no se conservan íntegramente. No se garantiza preservación de eventos de sistema no reconocidos, mensajes incompletos, notas colgadas o estructuras MIDI malformadas. El formato MIDI tipo 2 y la división SMPTE no están admitidos. Antes de exportar proyectos críticos, conservar el archivo original.

### Comunicación USB-MIDI
- Se añade descubrimiento de dispositivos MIDI USB que ofrecen puertos de entrada.
- Se puede abrir el puerto de entrada del dispositivo y enviar Note On, Note Off y All Notes Off.
- Se incorpora una indicación en pantalla para buscar, seleccionar y conectar un dispositivo.

**Limitación:** no se ha probado físicamente con el HONOR MAGIC 8 LITE ni con el Korg PA300. La detección depende de que Android reconozca el adaptador OTG, el cable y el dispositivo MIDI USB. Esto envía mensajes MIDI; no transfiere archivos `.STY`.

### Investigación Korg
Se amplía el inspector para mostrar observaciones de cabecera:
- Valor big-endian en bytes 4–7.
- Campo observado en bytes 32–35.
- Bytes 52–55.

La comparación de las dos muestras confirma:
- `KORF` aparece en offset 23 en ambas.
- Bytes 0–3 idénticos.
- Bytes 8–31 idénticos.
- Bytes 4–7 equivalen al tamaño total menos 8 en ambas muestras.
- Bytes 32–35 difieren: 672 en la muestra de 140.834 bytes y 48 en la muestra de 4.775 bytes.
- El texto visible de nombre empieza en offset 36.
- Bytes 52–55 coinciden.

Estas son observaciones reproducibles, no una decodificación del formato. El significado de los campos 32–35 y 52–55 sigue desconocido. No se habilita escritura `.STY`.

## Pruebas añadidas
- Prueba de ida y vuelta MIDI con eventos CC, cambio de programa, pitch bend y compás.
- Prueba de observaciones de cabecera Korg.
- Se mantienen las pruebas anteriores de lectura y escritura MIDI.

## Estado de validación
El ZIP se verifica estructuralmente. En el entorno de trabajo no están instalados Gradle, Kotlin Compiler ni Android SDK/ADB, por lo que no se puede declarar que las pruebas JUnit o la compilación Android se hayan ejecutado. El workflow GitHub Actions queda actualizado para compilar y ejecutar `testDebugUnitTest assembleDebug` en un entorno Android.

No hay APK verificado en esta entrega. Falta que GitHub Actions complete la compilación y realizar pruebas físicas en el HONOR MAGIC 8 LITE y con el Korg PA300.
