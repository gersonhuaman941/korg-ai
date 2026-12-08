# Primer MP3 de referencia — Cerca de ti

## Archivo recibido

`023 cerca de ti_jesus adrian romero+++++++++++++++.mp3`

## Datos técnicos

- Contenedor/códec: MP3 (MPEG Audio Layer III).
- Duración: 280.93 segundos, aproximadamente 4 minutos y 41 segundos.
- Frecuencia de muestreo: 44,100 Hz.
- Canales: 2 (estéreo).
- Bitrate reportado: 128 kbit/s.

## Análisis exploratorio fuera de la aplicación

Se realizó una lectura exploratoria con librosa sobre la señal mono derivada del MP3:

- Beat tracker: aproximadamente 103.36 BPM.
- Mediana de estimaciones del tempograma: aproximadamente 107.67 BPM.
- Valor inicial razonable para configurar el proyecto y escuchar/confirmar: 105 BPM.
- Perfil tonal Krumhansl: A mayor fue el candidato más alto, con correlación aproximada de 0.846.

## Interpretación y cautelas

El tempo es aproximado: el análisis puede confundirse con subdivisiones, síncopas o una interpretación a mitad/doble tempo. El candidato tonal tampoco es una prueba definitiva de tonalidad. No se afirma todavía una secuencia de acordes exacta ni se han separado instrumentos en esta etapa.

Estos datos sirven como punto de partida para el proyecto de prueba, no como resultado de una conversión terminada. El análisis dentro de Android implementado en Fase 10 realiza una estimación de tempo propia y debe contrastarse con el valor de referencia obtenido fuera de la aplicación.
