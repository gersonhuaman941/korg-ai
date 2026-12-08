# Fase 9 — Constructor de estilos Korg PA300 (primera implementación)

## Prioridad del producto

La dirección actual de MUSIC STYLE AI prioriza convertir canciones MP3 en estilos completos, editables y utilizables en el Korg PA300. Se conserva la infraestructura Android, FluidSynth, MIDI y C++/JNI de la Fase 8 cuando sea útil, pero las funciones y prioridades anteriores no desplazan este objetivo.

## Implementado en esta entrega

- Nueva pantalla **Crear estilo** dentro de la navegación Android.
- Configuración de nombre, género de referencia, tempo, energía, variación rítmica, complejidad del bajo y adornos.
- Modelo de proyecto con 15 secciones: Intro 1–3, Variation 1–4, Fill 1–4, Break y Ending 1–3.
- Modelo de 46 posiciones CV: seis por variación y dos por cada una de las otras siete secciones.
- Generador determinista de borrador MIDI Standard MIDI File tipo 0, una pista, PPQ 480.
- Marcadores de sección/CV con nombres `i1cv1`, `v1cv1`, `f1cv1`, `brcv1`, `e1cv1`, etc.
- Canales MIDI de referencia: bajo en canal MIDI 9, batería en 10, percusión en 11 y cinco acompañamientos en 12–16 (índices de canal MIDI 8–15 en los bytes).
- Patrones de demostración progresivamente distintos en las cuatro variaciones y fills con distinta densidad.
- Exportación del borrador `.mid` mediante el selector de documentos de Android.
- Pruebas unitarias para cabecera SMF tipo 0, pista única, 46 marcadores y validación de tempo.

## Lo que todavía NO está implementado

- El generador actual crea patrones MIDI procedurales de demostración; todavía no analiza audio ni aprende el arreglo de un MP3.
- No se ha integrado separación IA de stems, transcripción de bajo/piano/vientos ni detección automática de acordes.
- Las CV se representan como familias armónicas de referencia; falta completar la lógica de adaptación de acordes conforme a todas las reglas de acompañamiento del PA300.
- El MIDI exportado es un intermedio para inspección y pruebas. No se declara todavía como estilo nativo `.STY` validado.
- No se ha probado todavía en un PA300 físico.
- Conversión Korg ↔ Yamaha queda para una fase posterior, con perfiles específicos por modelo.

## Próxima secuencia de desarrollo

1. Completar el editor de secciones y pistas, con edición de patrones y regeneración independiente de instrumentos.
2. Validar marcadores, canales, longitudes, compases y reglas CV contra documentación y muestras reales del PA300.
3. Importar MP3 y añadir análisis de tempo, compás, tonalidad, acordes y estructura.
4. Integrar separación de instrumentos y reconstrucción MIDI con modelos compatibles con Android ARM64.
5. Generar intros, variaciones, fills, break y endings basados en el audio de referencia, incluyendo partes nuevas que no existan en la canción.
6. Implementar y validar el escritor nativo `.STY` solo cuando la estructura interna esté suficientemente conocida y probada.

## Validación local de esta entrega

Se compiló con `kotlinc` el núcleo Kotlin puro `KorgStyleProject.kt` y `KorgStyleMidiGenerator.kt`. Se generó un archivo MIDI de prueba de 37 KB; la cabecera se reconoce como Standard MIDI File formato 0, una pista, PPQ 480, y contiene 46 marcadores CV. En este entorno no está disponible Gradle ni Android SDK, por lo que no se pudo ejecutar la compilación Android ni las pruebas JUnit/Compose. GitHub Actions debe completar esa validación.
