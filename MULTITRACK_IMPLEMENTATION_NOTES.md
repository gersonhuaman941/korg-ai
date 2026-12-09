# MUSIC STYLE AI — trabajo de integración (primer módulo)

## Incluido en este paquete

- Nueva pestaña **Multitrack** integrada en la navegación principal.
- Diez pistas locales independientes.
- Grabación de micrófono a WAV PCM mono, 16-bit / 44.1 kHz.
- Reproducción sincronizada de las pistas en una mezcla estéreo.
- Controles por pista: volumen, paneo, mute y solo.
- Persistencia local de rutas de audio y controles al salir y volver a abrir el módulo.
- Permiso Android `RECORD_AUDIO` solicitado en tiempo de ejecución.

## Límites conocidos de esta primera integración

Este módulo es una primera estación multipista utilizable, no una DAW terminada. Aún no incluye importación/decodificación de archivos externos, edición visual de clips y regiones, automatización, efectos DSP por pista, exportación de mezcla WAV, grabación simultánea de varias entradas ni monitorización de baja latencia. Esas funciones no deben anunciarse como terminadas.

## Validación

El entorno de trabajo donde se preparó este cambio no dispone de Gradle ni de Android SDK, y el ZIP original no contiene Gradle Wrapper. Por ello, el código requiere validación de compilación en GitHub Actions antes de instalarlo en el teléfono.
