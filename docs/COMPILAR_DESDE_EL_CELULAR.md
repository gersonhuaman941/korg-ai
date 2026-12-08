# Cómo obtener el APK sin usar Android Studio

Este proyecto incluye un flujo de GitHub Actions que compila el APK en la nube. No hace falta tener Android Studio ni Gradle instalados en la laptop o en el teléfono.

## Requisito

Tener una cuenta de GitHub. El repositorio puede ser privado para mantener el código sin publicar.

## Pasos desde el navegador del teléfono

1. Inicia sesión en GitHub.
2. Crea un repositorio privado llamado `MUSIC-STYLE-AI`.
3. Sube el contenido de esta carpeta del proyecto al repositorio (no subas el ZIP como un único archivo: sube las carpetas y archivos que contiene).
4. Comprueba que el archivo `.github/workflows/build-apk.yml` esté presente en la rama `main`.
5. Abre la pestaña **Actions** del repositorio.
6. Selecciona **Construir APK Android** y pulsa **Run workflow** si no se inició automáticamente al subir el código.
7. Espera a que el trabajo termine con marca verde.
8. Abre la ejecución completada y descarga el artefacto `MUSIC-STYLE-AI-FASE1-APK`.
9. Descomprime el artefacto descargado: dentro estará `app-debug.apk`.
10. Abre el APK en el HONOR Magic8 Lite y autoriza la instalación de esa fuente si Android lo solicita.

## Si la compilación falla

Abre la ejecución fallida, copia el primer bloque rojo de error (incluidas unas 20 líneas anteriores y posteriores) y compártelo para corregir el proyecto. No marques la Fase 1 como validada hasta que el APK compile e instale correctamente y se prueben sus funciones en el teléfono.

## Seguridad

- No compartas tu contraseña ni códigos de verificación.
- No publiques claves privadas ni archivos de firma.
- El APK generado por esta receta es de depuración y sirve para pruebas; no es todavía una versión firmada para distribución pública.
