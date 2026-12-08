# Lista de pruebas — Fase 1

## Estado inicial

Estas pruebas son el plan de aceptación. No se deben marcar como aprobadas hasta ejecutarlas en un emulador y, especialmente, en el HONOR Magic8 Lite real.

| ID | Prueba | Resultado esperado | Estado |
|---|---|---|---|
| F1-01 | Instalar APK debug | Instala y abre sin cierre inesperado | Pendiente |
| F1-02 | Abrir Inicio / Biblioteca / Ajustes | Navegación estable | Pendiente |
| F1-03 | Crear proyecto con nombre válido | Aparece en recientes y persiste tras reinicio | Pendiente |
| F1-04 | Crear proyecto con nombre vacío | No se guarda | Pendiente |
| F1-05 | Renombrar y eliminar proyecto | Cambios reflejados en Room | Pendiente |
| F1-06 | Importar MP3 y WAV | Se copian y aparecen en biblioteca | Pendiente |
| F1-07 | Importar MIDI | Se guarda y clasifica como MIDI | Pendiente |
| F1-08 | Importar extensión no admitida | Mensaje claro; no se crea registro parcial | Pendiente |
| F1-09 | Reproducir audio compatible | Suena por salida seleccionada por Android | Pendiente |
| F1-10 | Pausar / continuar / detener | Transporte responde correctamente | Pendiente |
| F1-11 | Renombrar archivo | Cambia el nombre visible, conserva extensión y contenido | Pendiente |
| F1-12 | Eliminar archivo | Se elimina la copia privada y su registro | Pendiente |
| F1-13 | Forzar cierre y volver a abrir | Biblioteca y proyectos siguen registrados | Pendiente |
| F1-14 | Importar archivo grande | No bloquea la interfaz; se comprueba espacio y memoria | Pendiente |
| F1-15 | Sin conexión a internet | Biblioteca y proyectos siguen funcionando | Pendiente |

## Datos de prueba recomendados

- MP3 estéreo de 44.1 kHz.
- WAV PCM de 16-bit y 24-bit.
- WAV mono y estéreo.
- FLAC y M4A.
- MIDI tipo 0 y tipo 1.
- Archivo con nombre largo, tildes y espacios.
- Archivo de audio de más de 100 MB.
- Archivo dañado o con extensión incorrecta.

## Registro de validación del teléfono

Completar al probar el HONOR Magic8 Lite:

- Modelo exacto mostrado en Ajustes:
- Versión MagicOS / Android:
- RAM física declarada:
- Almacenamiento libre:
- ABI / arquitectura:
- Interfaz USB probada:
- Audífonos/interfaz probados:
- Resultado de reproducción MP3/WAV:
- Temperatura y consumo en prueba prolongada:
- Errores / logs:

No marcar la Fase 1 como terminada hasta completar las pruebas críticas y corregir los errores importantes.
