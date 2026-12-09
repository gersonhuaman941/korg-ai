# MUSIC STYLE AI — estado de integración ampliada

## Cambios realizados en esta entrega
- Controles por pista para EQ de 3 bandas, mezcla de reverb, delay y chorus, y activación del compresor.
- `DspSettings` se guarda y restaura junto con cada pista.
- `MultiTrackEngine` aplica el procesador DSP al render por bloques usado por reproducción y exportación de mezcla. El procesamiento actual es offline/pre-render de pista antes de reproducir/exportar; no es monitorización DSP de latencia ultrabaja durante la grabación.
- Automatización de volumen y paneo con puntos persistidos; los valores se interpolan por frame y se aplican tanto en reproducción como en exportación.
- Edición de clips/regiones desde la pantalla: crear región, dividir, mover en la línea de tiempo, recortar final, aplicar fades y quitar edición. Las regiones se guardan en preferencias y el motor renderiza las regiones al reproducir/exportar sin modificar el WAV fuente.
- La pantalla de separación IA ya ejecuta `HtdemucsStemSeparator`: el modelo se descarga desde el origen configurado, se verifica por SHA-256, se inspeccionan tensores y se procesan bloques solapados para crear cuatro stems WAV. Se corrigió texto de interfaz que decía erróneamente que la inferencia aún no estaba implementada.

## Pendiente / límites no resueltos
1. Validación real de latencia, glitches, uso de CPU y memoria en el Honor Magic 8 Lite; el DSP de esta integración procesa pistas al preparar reproducción/exportación, no durante la monitorización de entrada.
2. Persistencia robusta de sesión y automatización en Room (actualmente preferencias locales del módulo).
3. Korg STY: el inspector solo ha observado firma KORF y campos de cabecera; no se conoce el esquema completo de bloques, tablas CV, eventos y checksums. El exportador sigue bloqueado intencionalmente. No renombrar MIDI a .STY.
4. HT-Demucs: modelo de 165,612,636 bytes con SHA-256 configurado y validación de forma de tensores; requiere descarga real, inferencia completa y escucha/validación de stems en el dispositivo destino. No se puede afirmar que está certificado en ese teléfono sin esa prueba.
5. Ejecutar Gradle y pruebas Android. Este entorno no dispone de Gradle ni kotlinc, por lo que no se certifica compilación APK.

## Pruebas
Se mantienen pruebas unitarias de DSP, regiones y automatización. Ejecutar en GitHub Actions:
`gradle --no-daemon testDebugUnitTest assembleDebug`

## Incremento adicional de cierre parcial
- Persistencia ampliada de todos los parámetros DSP disponibles (tiempos, feedback, profundidad/velocidad de chorus, sala y parámetros del compresor), no solo las mezclas.
- Automatización por bloques de EQ grave/medio/agudo, envío de reverb y envío de delay, además de volumen y paneo. Los parámetros DSP se interpolan y actualizan cada bloque de 1024 frames durante el pre-render (aprox. 23 ms a 44.1 kHz).
- Edición de regiones: botones para duplicar clips, recortar inicio/final, dividir, mover y aplicar fades.
- Exportación de paquete de intercambio ZIP con `style.mid`, `manifest.json` y `LEEME.txt`. El manifiesto indica explícitamente `nativeKorgSty: false`; no sustituye al archivo .STY nativo.
- Prueba unitaria de estructura ZIP, cabecera MIDI y advertencia de formato no nativo.
