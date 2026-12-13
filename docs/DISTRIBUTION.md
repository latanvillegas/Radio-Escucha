# Distribución de OpenRadio

El nuevo candidato en `dev` utiliza `studio.latanvillegas.openradio`, basado en latanvillegas.studio. La versión pública v1.0.2 conserva su identidad anterior; no se puede actualizar directamente entre paquetes distintos. Conservar la clave oficial. Consultar [migración de identidad](IDENTITY_MIGRATION.md).

- APK oficial más reciente: https://github.com/latanvillegas/Radio-Escucha/releases/latest
- Automatización: [GitHub Actions](../.github/workflows/build-apk.yml)
- Metadatos Fastlane: [`fastlane/metadata/android/`](../fastlane/metadata/android/)
- Auditoría: [`SECURITY_PRIVACY_AUDIT.md`](SECURITY_PRIVACY_AUDIT.md)

## Compilación local

Requisitos: JDK 17 y Android SDK API 37.1. Desde un clon nuevo del repositorio, usa el Gradle Wrapper **9.9.4** versionado junto al proyecto:

```bash
git clone https://github.com/latanvillegas/Radio-Escucha.git
cd Radio-Escucha
./gradlew :app:assembleDebug --no-daemon
./gradlew :app:testDebugUnitTest --no-daemon
```

En Windows ejecuta `gradlew.bat` en lugar de `./gradlew`. El APK Debug está en `app/build/outputs/apk/debug/app-debug.apk`. Un APK Debug no sustituye a una versión Release firmada.

## Firma permanente

Los **cuatro secretos ya utilizados por el workflow de producción** son:

| Secreto de GitHub Actions | Valor |
| --- | --- |
| `KEYSTORE_BASE64` | Contenido Base64 del keystore privado de producción |
| `STORE_PASSWORD` | Contraseña del keystore |
| `KEY_ALIAS` | Alias de la clave de firma |
| `KEY_PASSWORD` | Contraseña de la clave privada |

Configúralos en **Settings → Secrets and variables → Actions**. El workflow transforma los valores en `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD` al compilar.

**No** publiques el fichero `.jks`, el Base64 ni las contraseñas. Mantén una copia de seguridad cifrada del keystore original: perder la clave puede impedir actualizaciones compatibles con las instalaciones existentes. Los APK Debug previamente instalados pueden estar firmados con otra clave; respalda los datos antes de cambiarlos por Release.

## Preparar una versión nueva

1. Confirma que el último commit de `main` pasó la auditoría de dependencias, tests y Release Lint sin generar APK. Verifica una Release privada del candidato antes de autorizar su publicación.
2. Comprueba el icono en `fastlane/metadata/android/en-US/images/icon.png` y `es-ES/images/icon.png`, y las cinco capturas reales en `fastlane/metadata/android/es-ES/images/phoneScreenshots/1.jpg` a `5.jpg`.
3. Crea los changelogs `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` y `es-ES/changelogs/<versionCode>.txt`, según corresponda.
4. Publica una **etiqueta nueva** `vMAJOR.MINOR.PATCH` (sin modificar etiquetas ya existentes) o crea una rama `release/vMAJOR.MINOR.PATCH` desde el commit aprobado. Ejemplo:

```bash
git switch main
git pull --ff-only origin main
git tag v1.0.3
git push origin v1.0.3
```

**Nota:** el ejemplo requiere que el changelog de `v1.0.3` exista; no ejecutes esos comandos sin preparar la siguiente versión. Las versiones `v1.0.0`, `v1.0.1` y `v1.0.2` ya se publicaron y no deben volver a etiquetarse.

El workflow genera `OpenRadio-vX.Y.Z.apk`, valida su firma con `apksigner` y publica el archivo `.sha256` en GitHub Releases. La versión `vMAJOR.MINOR.PATCH` se traduce a `versionCode = MAJOR * 1000000 + MINOR * 1000 + PATCH` (cada componente entre 0 y 999, y MAJOR mayor que cero). Mantén el número estrictamente creciente.

## Recursos de tienda

- El icono oficial se genera desde el vector del launcher (PNG de 512 × 512). El workflow `store-assets.yml` se ejecuta manualmente y entrega recursos para revisión; nunca hace push a `main`.
- Las capturas originales se preparan para la relación 2:1 sin recortar contenido; el directorio en español contiene cinco imágenes de 768 × 1536.
- La presencia de imágenes, iconos y metadatos no garantiza que una tienda apruebe la aplicación.

Consulta [la preparación de recursos](STORE_ASSETS_AND_RELEASE.md) y [la guía de capturas](STORE_SCREENSHOTS.md).

## Seguimiento de tiendas

| Canal | Estado de referencia |
| --- | --- |
| GitHub Releases | APK Release firmado disponible |
| Orion Store | [Incidencia oficial generada desde la app #3187](https://github.com/RookieEnough/Orion-Data/issues/3187); inclusión del paquete anterior aprobada el 22-11-2026 ([respuesta](https://github.com/RookieEnough/Orion-Data/issues/3187#issuecomment-7073735510)) |
| IzzyOnDroid | [Solicitud #930](https://codeberg.org/IzzyOnDroid/repodata/issues/930); solicitud del paquete anterior, respuesta y estado no verificados |
| F-Droid | No incorporado: requiere auditoría de licencias, fuentes, dependencias y receta de compilación |
| Obtainium | Permite seguir Releases de https://github.com/latanvillegas/Radio-Escucha |

La incidencia antigua de Orion Store `#3159` se rechazó por **formato de solicitud** y fue reemplazada por `#3187`, generado desde su propia aplicación.

## Seguridad, privacidad y compatibilidad

- La detección inicial del país usa la configuración regional del sistema; la geolocalización basada en IP solo se consulta si el usuario la solicita.
- Las API y servicios auxiliares identificados utilizan HTTPS.
- **No se ha prohibido HTTP globalmente**: ciertas radios de terceros y URLs agregadas manualmente solo admiten HTTP. Android permite esos streams para no interrumpir la reproducción.
- Valida en teléfonos reales la reproducción HTTP/HTTPS/HLS, las redirecciones, el segundo plano, Android Auto, la biblioteca y las actualizaciones firmadas.
- Revisa por separado las licencias de dependencias, imágenes, marcas de emisoras y recursos de terceros; la licencia MIT cubre el código original de OpenRadio.
- La aceptación en IzzyOnDroid y F-Droid está condicionada también a las políticas de procedencia de código, compilación y transparencia del proyecto.

Más detalles: [Privacidad](PRIVACY.md) y [Auditoría técnica](SECURITY_PRIVACY_AUDIT.md).

## Plan multicanal y verificación de desarrollador

Consultar [Distribution Readiness](DISTRIBUTION_READINESS.md) para las 23 plataformas, estados y formularios, y [Licencias y atribuciones](THIRD_PARTY_ATTRIBUTION.md). Mantener paquete, versión y certificado upstream únicos; no activar etiquetas ni ramas release sin autorización. La cuenta limitada de Android Developer Console no equivale a distribución pública verificada ilimitada. No registrar claves temporales.

No presentar la APK v1.0.2 como el nuevo package ID ni registrar la clave temporal en Android Developer Console. Las fichas y los feeds existentes deben coordinar la transición antes de publicar.

## Avisos y actualización multitienda

La fuente oficial se mantiene en GitHub Releases. El mecanismo directo consulta exclusivamente en primer plano, sin WorkManager, y utiliza una marca de identidad del paquete en las notas del Release; no publica ni actualiza tiendas automáticamente. Consultar [UPDATE_DISTRIBUTION.md](UPDATE_DISTRIBUTION.md) antes de autorizar una nueva versión. No registrar ni distribuir la APK privada.
