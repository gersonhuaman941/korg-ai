# Fase 4 — Editor MIDI táctil

## Implementado en código fuente

- Piano Roll visual con cuadrícula de 4 compases y rango visible de notas MIDI 48 a 84.
- Importación de Standard MIDI tipo 0 y 1 mediante el lector de la Fase 3.
- Selección de pistas.
- Selección de notas tocando su posición en el Piano Roll.
- Creación de notas tocando una celda vacía.
- Edición de altura, inicio, duración y velocidad con controles táctiles.
- Cuantización de inicios de nota a semicorchea.
- Eliminación de notas.
- Ajuste de tempo global.
- Exportación a Standard MIDI tipo 1 con una pista global de tempo y una pista musical por pista editada.
- Pruebas unitarias de escritura tipo 1 y lectura de regreso de notas, canales, velocidad, inicio y duración.

## Alcance y limitaciones

El lector de la Fase 3 recupera notas completas, nombres de pista, canales, PPQ y el primer tempo detectado. El escritor de esta fase reconstruye esos datos a partir de las notas editadas.

No conserva todavía eventos MIDI originales distintos de notas, como controladores (CC), cambios de programa, pitch bend, aftertouch, SysEx, automatizaciones, marcadores y todos los metadatos de pista. Por ello la exportación es una reconstrucción musical de notas y tempo, no una copia íntegra sin pérdida del archivo importado.

El Piano Roll muestra las notas MIDI 48–84 y cuatro compases visibles. Las notas fuera de ese rango siguen presentes en el modelo y en la exportación, pero no se muestran en el área gráfica.

La reproducción sonora interna de notas y el envío MIDI USB al Korg PA300 no se consideran implementados en esta fase.

## Validación

Se añadieron pruebas unitarias, pero la compilación Android debe confirmarse en GitHub Actions. En este entorno no hay Gradle ni Android SDK disponibles, por lo que no se declara APK compilado ni instalación probada.
