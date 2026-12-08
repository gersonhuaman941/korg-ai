# Comparación binaria de muestras Korg STY — Fase 5

## Archivos inspeccionados

| Muestra | Tamaño | SHA-256 | Firma KORF |
|---|---:|---|---:|
| `FAVORITE01.STY` | 140,834 bytes | `3d4e4e327ef6d03b3c382fde48688166a02d06ca7114b364377f6b5cd2e4e91c` | offset 23 |
| `FAVORITE01_ADICIONAL.STY` | 4,775 bytes | `28b276a279b4b813b2c232de9060bacd7cebe91c2479c58e9d98285efccb5492` | offset 23 |

## Observaciones comparativas reproducibles

- Ambas muestras tienen los mismos primeros 4 bytes: `01 00 01 14`.
- Ambas contienen `KORF` en el offset 23.
- Los bytes 8–31 son idénticos: `02 00 00 18 00 00 00 0C 0B 00 00 00 00 00 00 4B 4F 52 46 00 05 00 00 18`.
- En ambas, el entero sin signo big-endian situado en offset 4–7 coincide con el tamaño del archivo menos 8:
  - Muestra A: `140826` = `140834 − 8`.
  - Muestra B: `4767` = `4775 − 8`.
- En offset 32–35 los valores son distintos:
  - Muestra A: `00 00 02 A0` = 672.
  - Muestra B: `00 00 00 30` = 48.
- El texto visible empieza en offset 36:
  - Muestra A: `APOCALIPSIS`.
  - Muestra B: `TALENTO DIVINO`.
- Los bytes 52–55 coinciden: `00 00 02 14`.

## Interpretación permitida

El valor del offset 4–7 se correlaciona exactamente con `tamaño − 8` en estas dos muestras. Es una observación consistente en ambas, pero hacen falta más archivos para confirmar si es una regla general del contenedor.

El valor de offset 32–35 cambia entre las muestras. No se asigna un significado a ese campo todavía.

Los bytes 52–55 coinciden, pero tampoco se les asigna una función sin más evidencia.

Las cadenas de texto visibles permiten identificar nombres, pero no prueban dónde empiezan o terminan los datos musicales ni cómo se codifican los patrones.

## Límites actuales

No se han identificado de manera demostrable los límites completos de bloques, pistas, variaciones, intros, fills, endings, batería, bajo ni acompañamientos. No se ha decodificado el formato Korg completo y no se debe generar ni modificar un `.STY` basándose únicamente en estas coincidencias.

## Siguiente evidencia útil

Para avanzar de forma controlada, sería útil recibir dos estilos exportados desde el mismo PA300 con una sola diferencia deliberada entre ellos (por ejemplo, una nota cambiada en un patrón), conservando los archivos originales y anotando exactamente qué se cambió. Eso permitiría comparar bytes modificados con una causa conocida.
