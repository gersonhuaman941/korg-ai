# MUSIC STYLE AI V7.7 — Multitrack: importación y exportación WAV

## Incluido
- Importación de WAV PCM 16-bit, 44.1 kHz, mono o estéreo (estéreo se convierte a mono) en una pista libre.
- Exportación de las pistas audibles a una mezcla WAV estéreo PCM 16-bit/44.1 kHz.
- Respeta volumen, paneo, Mute y Solo durante la exportación.
- Las operaciones de lectura/escritura se ejecutan fuera del hilo principal.
- Se corrige la actualización del estado de reproducción para volver al hilo principal.

## Limitaciones explícitas
- La importación actual acepta WAV PCM 16-bit a 44.1 kHz; no importa MP3/AAC/FLAC ni WAV de otras frecuencias o profundidades.
- No hay todavía edición de clips, desplazamiento temporal, recorte, fades, automatización ni grabación simultánea.
- La mezcla suma y limita muestras; todavía no incluye DSP de EQ, reverb, delay, chorus o compresor.
- La grabación se realiza una pista por vez desde el micrófono del dispositivo.

## Validación
La modificación está preparada en código fuente, pero debe compilarse y probarse en GitHub Actions y en un dispositivo Android antes de considerarse validada. No se declara APK compilada en este paquete.
