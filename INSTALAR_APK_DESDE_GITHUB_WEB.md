# Obtener e instalar la APK de prueba desde GitHub web

Este paquete prepara el flujo de compilación de una APK DEBUG. No contiene una APK ya compilada.

## Subir los archivos desde GitHub web
1. Abre tu repositorio `korg-ai` en github.com.
2. Entra a la rama `main`.
3. Abre la carpeta `.github/workflows/` y reemplaza `main.yml` por el incluido en este paquete. Si GitHub no permite reemplazar directamente, abre `main.yml`, pulsa el lápiz, sustituye todo el contenido y confirma los cambios.
4. Sube/reemplaza los archivos del proyecto incluidos en el ZIP, conservando exactamente sus rutas desde la raíz del repositorio. No subas el ZIP dentro del repositorio como un único archivo.
5. Confirma los cambios en `main`.

## Descargar la APK
1. En GitHub, abre la pestaña **Actions**.
2. Abre el flujo **MUSIC STYLE AI - APK de prueba** más reciente.
3. Espera a que termine el paso **Compilar APK debug**.
4. En la parte inferior de la ejecución, en **Artifacts**, descarga `MUSIC-STYLE-AI-APK-DEBUG`.
5. Descomprime ese ZIP en Windows. Dentro estará `app-debug.apk`.
6. Pasa `app-debug.apk` al teléfono Android, ábrelo y permite instalar aplicaciones desde esa fuente cuando Android lo solicite.

## Qué debes saber antes de probar
- Es una APK DEBUG de evaluación, no una versión final de producción.
- El identificador lleva el sufijo `.debug`, por lo que puede instalarse junto a una versión anterior con otro identificador.
- La compilación puede fallar por errores Kotlin/Gradle/NDK. Si falla **Compilar APK debug**, no habrá APK en Artifacts; comparte el log completo del primer error rojo.
- Las pruebas unitarias se ejecutan después de publicar la APK. Si fallan, la APK se puede descargar para evaluar la interfaz, pero el reporte avisará que no está validada.
- Las funciones que dependen de un modelo ONNX necesitan descargarlo en el teléfono. La exportación nativa Korg `.STY` aún no está implementada; el ZIP de intercambio no es un `.STY`.
- No desinstales tu versión anterior hasta confirmar que la APK nueva se instala y abre correctamente.
