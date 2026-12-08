# PROMPT DE CONTINUIDAD — MUSIC STYLE AI FASE 4

Continúa el desarrollo del proyecto Android existente MUSIC STYLE AI a partir del ZIP `MUSIC_STYLE_AI_FASE3_EDITOR_MIDI_KORG_READER.zip`.

## Reglas
- Inspecciona primero todo el proyecto y conserva el código existente.
- No recrees el proyecto desde cero.
- No declares funciones completas sin pruebas.
- La aplicación y todos los textos visibles deben permanecer en español.
- Prioriza funcionamiento offline en HONOR MAGIC 8 LITE.
- No afirmes que un archivo Korg STY está decodificado o que se genera correctamente si no se ha validado en un Korg PA300 real.

## Estado de partida
- Android Kotlin + Jetpack Compose.
- Room, Media3 y secuenciador de batería.
- Generador de MIDI estándar.
- Lector de archivos MIDI tipo 0 y 1.
- Inspector inicial de archivos Korg STY que detecta firma `KORF`, tamaño, cabecera y etiquetas de texto visibles.
- Archivo de referencia del usuario `FAVORITE01.STY` incluido en `docs/references/`.
- La inspección `KORF` es preliminar; todavía no es un decodificador completo del formato de estilos.

## Objetivo de la Fase 4
Convertir el Editor MIDI en un editor táctil básico y funcional, y reforzar la inspección Korg sin inventar el formato.

### A. Editor MIDI
1. Mostrar pistas y notas en una cuadrícula tipo Piano Roll.
2. Eje horizontal: tiempo/compases; eje vertical: altura de nota.
3. Seleccionar una nota y editar tono, inicio, duración y velocidad.
4. Añadir y eliminar notas.
5. Permitir cambiar tempo y PPQ cuando corresponda, conservando la temporización.
6. Exportar un Standard MIDI File tipo 1 con pistas separadas.
7. Mantener la importación de MIDI tipo 0 y 1.
8. Probar ida y vuelta: importar → editar → exportar → volver a importar y comparar eventos.

### B. Inspector Korg
1. Mantener intacto el archivo original.
2. Documentar offsets, bloques y campos únicamente cuando estén respaldados por muestras y pruebas.
3. Añadir informes legibles de bloques identificados y desconocidos.
4. Comparar al menos dos archivos STY legítimos del mismo modelo cuando estén disponibles.
5. No escribir `.STY` todavía hasta comprender y validar la estructura completa.
6. Si falta evidencia, solicitar otro archivo STY/SET o marcar el campo como desconocido.

### C. Pruebas y entrega
- Añadir pruebas unitarias para edición de notas, conversión de ticks y escritura MIDI tipo 1.
- Ejecutar `testDebugUnitTest assembleDebug` en GitHub Actions.
- Corregir errores de compilación.
- Entregar ZIP completo y APK únicamente si la compilación termina correctamente.
- Informar claramente qué está implementado, qué está probado y qué falta probar físicamente.

Empieza inspeccionando el ZIP y ejecutando las pruebas existentes. Después implementa la edición MIDI funcional. No empieces todavía el generador de estilos Korg si no existe documentación técnica suficiente.
