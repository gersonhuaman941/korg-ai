# Drum Studio — primera implementación musical

## Qué hace

La pestaña **Ritmos** ofrece un secuenciador por pasos de un compás 4/4 con 16 semicorcheas. El usuario puede activar o desactivar tres instrumentos de percusión General MIDI:

| Instrumento | Nota GM |
|---|---:|
| Bombo acústico | 36 |
| Caja acústica | 38 |
| Charles cerrado | 42 |
| Charles abierto | 46 |
| Tom grave | 45 |
| Tom medio | 47 |
| Tom agudo | 50 |
| Crash | 49 |
| Ride | 51 |
| Pandereta / percusión | 54 |

El tempo es ajustable entre 40 y 240 BPM. Las voces adicionales se pueden activar por paso y se incluyen en la reproducción FluidSynth y en la exportación MIDI.

## Exportación

La exportación crea un Standard MIDI File tipo 0 (una pista), PPQ 480, tempo expresado en microsegundos por negra, compás 4/4 y eventos de batería en canal MIDI 10 (índice de canal 9). Cada nota tiene duración corta para evitar solapamientos entre pasos. Android muestra el selector de destino y guarda el archivo `.mid` solicitado.

## Alcance y límites

- Es un archivo MIDI real, no una simulación.
- El MIDI contiene eventos de batería, no audio renderizado. Para escuchar el sonido se necesita un reproductor MIDI con banco de sonidos o enviar el archivo a un instrumento compatible.
- Esta función no genera un estilo Korg `.STY` ni un estilo Yamaha.
- El editor todavía no guarda patrones dentro de proyectos; eso será una tarea posterior.
- Los controles independientes de volumen/paneo por voz, piano roll, velocity por nota y grabación multipista aún no están implementados.
- La compilación Android y la validación física en el HONOR MAGIC 8 LITE siguen pendientes.

## Prueba técnica realizada

Se compiló de forma independiente el escritor MIDI Kotlin con `kotlinc`, se generó un archivo de prueba y se abrió con un lector MIDI independiente. La prueba confirmó: cabecera `MThd`, formato 0, una pista, PPQ 480, evento de tempo, eventos de nota en canal 10 y evento `end_of_track`. Esta prueba valida el generador MIDI aislado, no la aplicación Android completa.
