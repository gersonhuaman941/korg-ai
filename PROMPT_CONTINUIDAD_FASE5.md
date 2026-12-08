# PROMPT DE CONTINUIDAD — MUSIC STYLE AI FASE 5

Continúa el proyecto Android MUSIC STYLE AI desde el ZIP actualizado de FASE 4 que contiene el Piano Roll y las dos muestras Korg de referencia.

## Identidad y requisitos
- Dispositivo de pruebas: HONOR MAGIC 8 LITE.
- Teclado de referencia: KORG PA300.
- Idioma de toda la interfaz: español.
- Funcionamiento prioritariamente offline.
- Kotlin, Jetpack Compose y arquitectura modular existentes.
- No reconstruir desde cero ni eliminar funciones de fases anteriores.

## Archivos Korg de referencia
1. `docs/references/FAVORITE01.STY` — 140.834 bytes.
2. `docs/references/FAVORITE01_ADICIONAL.STY` — 4.775 bytes; contiene `KORF` en offset 23 y la etiqueta visible `TALENTO DIVINO`.

Ambos presentan `KORF` en offset 23, pero sus tamaños difieren notablemente. No asumir que son idénticos ni que la firma revela toda su estructura.

## Estado de la Fase 4
- Importación de Standard MIDI tipo 0 y 1.
- Piano Roll táctil.
- Selección y creación de notas.
- Cambio de tono, posición, duración y velocidad.
- Cuantización de inicios.
- Ajuste de tempo.
- Exportación reconstruida Standard MIDI tipo 1.
- Inspector STY preliminar de solo lectura.

La exportación MIDI de la Fase 4 reconstruye notas y tempo; aún no conserva todos los eventos MIDI no relacionados con notas (CC, cambios de programa, pitch bend, SysEx, etc.). No describirla como exportación sin pérdida.

## OBJETIVO A — Fortalecer el editor MIDI
1. Inspeccionar y corregir el código existente.
2. Implementar arrastre táctil real de notas en Piano Roll, no solo botones de desplazamiento.
3. Añadir zoom y desplazamiento horizontal/vertical.
4. Mostrar nombres de notas y números de compás.
5. Añadir edición de duración mediante arrastre del extremo de la nota.
6. Añadir control de velocidad por nota.
7. Mejorar cuantización seleccionable (negra, corchea, semicorchea y tresillo cuando proceda).
8. Implementar reproducción sincronizada del MIDI con un motor real y control de transporte, sin sonidos ficticios.
9. Evaluar una biblioteca/motor compatible con Android y documentar latencia y limitaciones.
10. Añadir pruebas de edición y round-trip MIDI.

## OBJETIVO B — Preservación MIDI
1. Ampliar el modelo para conservar eventos MIDI originales.
2. Conservar nombres de pista, tempo, compás, CC, programa, pitch bend, aftertouch y SysEx cuando el lector pueda interpretarlos.
3. No descartar silenciosamente eventos desconocidos.
4. Si un evento no se puede conservar, informar claramente antes de exportar.
5. Añadir pruebas que comparen eventos antes y después de importar/exportar.

## OBJETIVO C — Investigación de estilos Korg
1. Leer y comparar ambas muestras.
2. Documentar offsets, campos, límites y longitudes con evidencia reproducible.
3. Crear un informe binario que identifique regiones conocidas y desconocidas.
4. Comparar las dos cabeceras y sus posibles campos comunes.
5. No inferir que toda cadena ASCII es un nombre de patrón.
6. No asumir que un archivo pequeño es necesariamente un estilo individual ni que uno grande es necesariamente una colección.
7. Solicitar más muestras solo si son necesarias para resolver una ambigüedad concreta.
8. No escribir archivos `.STY` todavía si no se conoce el formato con suficiente seguridad.

## OBJETIVO D — Comunicación Korg
Investigar compatibilidad USB-MIDI Android y el protocolo MIDI estándar. Separar claramente:
- MIDI por USB.
- MIDI por Bluetooth, si aplica.
- Transferencia de archivos/estilos.
No afirmar que USB-MIDI permite transferir archivos STY: son mecanismos distintos.

## ENTREGA OBLIGATORIA
- Conservar el proyecto completo.
- Ejecutar pruebas unitarias y compilación Android en GitHub Actions.
- Corregir fallos de compilación.
- Entregar ZIP actualizado.
- Entregar APK solo si la compilación termina correctamente.
- Indicar qué se implementó, qué pruebas pasaron y qué falta validar en el HONOR y en el Korg PA300.

Comienza inspeccionando el ZIP de Fase 4 y los dos archivos STY. Prioriza el arrastre táctil y la preservación MIDI, mientras documentas la comparación binaria Korg. No inventes una estructura propietaria ni declares compatibilidad física sin pruebas.
