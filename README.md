<div align="center">

<img src="fastlane/metadata/android/es-ES/images/icon.png" alt="Icono de OpenRadio" width="112" height="112">

# OpenRadio

**Radio por Internet para Android · Kotlin · Jetpack Compose · Media3**

[![Android CI](https://github.com/latanvillegas/Radio-Escucha/actions/workflows/build-apk.yml/badge.svg?branch=main)](https://github.com/latanvillegas/Radio-Escucha/actions/workflows/build-apk.yml)
[![Latest release](https://img.shields.io/github/v/release/latanvillegas/Radio-Escucha?label=Release)](https://github.com/latanvillegas/Radio-Escucha/releases/latest)
[![MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Android 7+](https://img.shields.io/badge/Android-7.0%2B-blue.svg)](app/build.gradle.kts)

[**Descargar APK firmado**](https://github.com/latanvillegas/Radio-Escucha/releases/latest) · [**Ver código**](app/src/main/java/studio/latanvillegas/openradio/) · [**Reportar un problema**](https://github.com/latanvillegas/Radio-Escucha/issues)

</div>

OpenRadio permite descubrir y escuchar **emisoras de radio por Internet** de todo el mundo, guardar favoritas, consultar el historial de reproducción y añadir emisoras mediante URL. Incluye reproducción en segundo plano, ecualizador, temporizador de apagado, una interfaz 3D configurable y una sesión multimedia compatible con Android Auto.

> **Conexión necesaria:** el audio se transmite desde servidores de emisoras; OpenRadio **no** sintoniza FM/AM mediante hardware ni ofrece descargas de música sin conexión. La caché local sirve para datos de emisoras y preferencias, no para reproducir emisiones desconectado.

## Capturas de pantalla

Capturas reales en español, tomadas de la aplicación, normalizadas a 768 × 1536 para los metadatos Fastlane.

<p align="center">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/1.jpg" width="155" alt="Inicio y listado de emisoras" />
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/2.jpg" width="155" alt="Descubrir emisoras RadioBrowser" />
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/3.jpg" width="155" alt="Reproductor 3D de pantalla completa" />
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/4.jpg" width="155" alt="Biblioteca de favoritos e historial" />
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/5.jpg" width="155" alt="Ajustes y temas 3D" />
</p>

## Características verificadas

- **Radio en vivo:** reproducción de URLs de emisoras con Media3/ExoPlayer, incluyendo formatos compatibles como MP3, AAC y HLS; la disponibilidad y los formatos dependen del servidor.
- **Exploración y búsqueda:** RadioBrowser y otros directorios integrados; selector de proveedores, filtros por emisora, país y género, con opción Restablecer.
- **Biblioteca local:** favoritas, historial de reproducción y emisoras personalizadas persistidas con Room.
- **Segundo plano y controles multimedia:** servicio `MediaLibraryService`, reproductores mejorados, notificaciones de medios con carátula de la canción actual cuando está disponible, controles externos y estructura de navegación para Android Auto (pendiente de pruebas en todos los vehículos).
- **Audio:** ecualizador y ajustes DSP en `RadioAudioDspEngine`, además de temporizador de apagado.
- **Personalización:** once variantes predefinidas —Cósmico 3D, Medianoche Azul 3D, Ámbar Cálido 3D, Esmeralda 3D, AMOLED Negro Puro, Violeta Eléctrico 3D, Papel Sepia Suave, Papel Sepia Ámbar, Papel Moderno y Perla Rosé (Claro y Oscuro)—, paletas personalizadas, horarios y escalado de tipografía e iconos.
- **Ubicación opcional:** país inicial basado en la configuración regional del dispositivo. La consulta de país por IP se realiza solamente si el usuario la solicita y emplea HTTPS.
- **Herramientas adicionales:** accesibilidad, diagnóstico, importación/exportación compatible de emisoras y ajustes, soporte JSON/M3U y apoyo voluntario. Todas las funciones siguen siendo gratuitas.

No se anuncian funciones de **grabación de emisoras** ni **alarma despertador**: no están implementadas como características disponibles en la versión actual.

## Instalar OpenRadio

**Versión estable: [v1.0.3](https://github.com/latanvillegas/Radio-Escucha/releases/tag/v1.0.3)** · Publicada el 15 de diciembre de 2026.

| Activo | Descarga |
| --- | --- |
| APK oficial firmada (5,20 MB) | [OpenRadio-v1.0.3.apk](https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.3/OpenRadio-v1.0.3.apk) |
| Comprobación de integridad | [OpenRadio-v1.0.3.apk.sha256](https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.3/OpenRadio-v1.0.3.apk.sha256) |
| Nuevas versiones | [Última Release estable](https://github.com/latanvillegas/Radio-Escucha/releases/latest) |

- Identificador: `studio.latanvillegas.openradio`.
- VersionCode: `1000003`; Android 7.0 o superior (minSdk 24), targetSdk 35.
- SHA-256: `aa2831efd80096c9bcff451af06a35c57bb5cd2524661a6f4c981004ee3e272c`.
- Firma de producción y alineación ZIP/ELF de 16 KiB verificadas en [la compilación oficial](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49594808397). La compatibilidad de ejecución en dispositivos con páginas de 16 KiB todavía requiere prueba física.

Descarga el APK y, si deseas comprobar su integridad, coloca el archivo SHA-256 en el mismo directorio y ejecuta `sha256sum -c OpenRadio-v1.0.3.apk.sha256` en Linux o Termux. Instala el APK; Android puede solicitar que permitas instalaciones desde tu navegador o gestor de archivos.

**Migración de identidad:** desde v1.0.3, la Release oficial utiliza `studio.latanvillegas.openradio`, basado en el dominio `latanvillegas.studio`. v1.0.2 y anteriores conservan el identificador anterior. Aunque la firma oficial es la misma, Android trata ambas identidades como aplicaciones distintas. Exporta los datos compatibles, instala la nueva app junto a la anterior e importa y verifica antes de desinstalar la antigua. No se garantiza la migración del historial ni de los datos privados. Consulta [Migración de identidad](docs/IDENTITY_MIGRATION.md).

**Actualizaciones:** utiliza los APK Release firmados con la misma clave y el mismo identificador. Un APK Debug con firma diferente no se actualiza directamente sobre un APK Release; haz una copia de tus datos antes de desinstalar una versión con firma distinta.

## Compilar desde el código fuente

**Entorno:** Android SDK con plataforma 37.1, JDK 17 y Android Studio compatible con Android Gradle Plugin 9.3.1. El proyecto utiliza **Gradle 9.9.4**. Se mantienen minSdk 24 y targetSdk 35.

```bash
git clone https://github.com/latanvillegas/Radio-Escucha.git
cd Radio-Escucha

# Linux/macOS: descargar Gradle 9.9.4 con el Wrapper y compilar.
./gradlew :app:assembleDebug --no-daemon

# Ejecutar pruebas unitarias JVM/Robolectric.
./gradlew :app:testDebugUnitTest --no-daemon
```

En Windows utiliza `gradlew.bat` con los mismos argumentos. El APK de depuración resultante se encuentra en `app/build/outputs/apk/debug/app-debug.apk`.

Para comprobar localmente la variante minificada sin publicar:

```bash
./gradlew :app:assembleRelease --no-daemon
```

> **Firma:** la compilación Release de distribución requiere el keystore privado del mantenedor; un `assembleRelease` local sin secretos de firma no sustituye al APK oficial firmado. El workflow de GitHub Actions gestiona la firma sin subir el keystore al repositorio.

## Arquitectura y stack

```text
app/src/main/java/studio/latanvillegas/openradio/
├── MainActivity.kt              Entrada Android y UI
├── ui/
│   ├── RadioApp.kt               Navegación y pantallas Compose
│   ├── RadioViewModel.kt         Estado de interfaz y casos de uso
│   ├── SettingsScreen.kt         Opciones de personalización
│   ├── components/               Componentes visuales reutilizables
│   └── theme/                    Temas y estilos
├── data/
│   ├── RadioRepository.kt        Repositorio de emisoras
│   ├── RadioBrowserApi.kt        Directorio externo
│   ├── MultiSourceRadioApi.kt    Proveedores de radio y metadatos
│   ├── RadioDatabase.kt          Room
│   ├── PlaybackHistory.kt        Historial local
│   └── ThemePreferences.kt       Preferencias DataStore
├── service/
│   └── PlaybackService.kt        Reproducción Media3/MediaLibraryService
└── util/
    ├── StreamFormatHelper.kt     Configuración de streams
    ├── RadioAudioDspEngine.kt    Ecualización y procesamiento de audio
    └── LogoImageLoader.kt        Carga de logotipos
```

Las versiones se declaran en [`gradle/libs.versions.toml`](gradle/libs.versions.toml), que es la fuente de verdad para el stack. Principales versiones del código actual:

| Componente | Versión declarada |
| --- | --- |
| Kotlin | `2.4.21` |
| Android Gradle Plugin | `9.3.1` |
| Compose BOM | `2026.12.00` |
| Media3 | `1.11.1` |
| Room | `2.8.5` |
| Retrofit | `3.0.0` |
| OkHttp | `5.5.1` |
| DataStore Preferences | `1.3.0` |
| Coil | `2.7.0` |
| Robolectric / Roborazzi | `4.18.1` / `1.81.0` |

La arquitectura utiliza Compose, `StateFlow`, un ViewModel, un repositorio, persistencia Room/DataStore y un servicio Media3. **No** se presume cumplimiento integral de Clean Architecture ni reproducibilidad binaria sin una evaluación independiente.

## Calidad y CI/CD

[GitHub Actions](.github/workflows/build-apk.yml) valida los cambios en main y las solicitudes de cambio sin generar APK, AAB ni APKS:

- Pruebas unitarias Android y Python, incluidas regresiones del verificador de publicación, y Release Lint.
- Auditoría automatizada de `releaseRuntimeClasspath` contra familias conocidas de SDK propietarios, junto con comprobaciones de política de red.

La validación del commit de producción de v1.0.3 en dev aprobó [239 pruebas (192 Android y 47 Python)](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49559260567), sin fallos y con 0 errores de Lint. La [validación de main](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49561930246) también fue satisfactoria.

Los lanzamientos desde las referencias de publicación autorizadas generan una única APK de producción con optimización R8. Antes de publicar se comprueban el certificado oficial, la firma con `apksigner`, la alineación ZIP y ELF de 16 KiB, los metadatos Android, los changelogs bilingües y el SHA-256. Los dos activos se verifican en una Release en borrador antes de convertirla en estable y Latest. **Una auditoría automática aprobada no acredita por sí sola todas las licencias de dependencias ni la reproducibilidad de la compilación.**

## Privacidad y seguridad

- El país inicial se obtiene localmente de la configuración regional. La detección por IP es **opcional** y se realiza por HTTPS.
- Las API configuradas y las rutas auxiliares de imágenes usan HTTPS; los logotipos sin HTTPS pueden sustituirse por un marcador.
- Algunos streams de terceros solo ofrecen HTTP. Por compatibilidad, el reproductor permite conexiones HTTP de emisoras arbitrarias. **La aplicación no es 100 % HTTPS.**
- Consultar directorios, carátulas y emisoras externas implica conexiones a servidores de terceros que pueden observar la IP y metadatos de solicitud.

Lee [la política de privacidad y red](docs/PRIVACY.md) y [la auditoría técnica y sus limitaciones](docs/SECURITY_PRIVACY_AUDIT.md).

## Avisos de actualizaciones

Las compilaciones oficiales de distribución directa consultan versiones estables de GitHub exclusivamente mientras OpenRadio está en primer plano (`RESUMED`). El intervalo mínimo automático es de seis horas; al volver a la aplicación se comprueba si corresponde y, si permanece activa, puede volver a consultar tras el intervalo. No se usa WorkManager, Firebase, alarmas ni trabajos de actualización en segundo plano. Si los avisos están desactivados, las notificaciones no están permitidas, hay ahorro de batería, batería al 15 % o menos (o desconocida), o falta conexión, se omite la consulta automática. La búsqueda manual sigue disponible en primer plano. Las tiendas gestionan sus propias actualizaciones. [Política y procedimiento de distribución](docs/UPDATE_DISTRIBUTION.md).

## Distribución

| Canal | Situación |
| --- | --- |
| [GitHub Releases](https://github.com/latanvillegas/Radio-Escucha/releases/latest) | v1.0.3 estable publicada; APK oficial firmada y SHA-256 disponibles |
| [Orion Store](https://github.com/RookieEnough/Orion-Data/issues/3187) | Inclusión del paquete anterior aprobada el 22-11-2026; la nueva identidad requiere confirmación del catálogo; [confirmación](https://github.com/RookieEnough/Orion-Data/issues/3187#issuecomment-7073735510) |
| [IzzyOnDroid](https://codeberg.org/IzzyOnDroid/repodata/issues/930) | Solicitud de inclusión `#930` del paquete anterior; respuesta y migración pendientes de verificar (la nota anterior «pendiente de aceptación» no acredita su estado actual) |
| F-Droid | No incorporado; requiere evaluación de dependencias, licencias y procedimiento de construcción |

Los metadatos para las tiendas se encuentran en [`fastlane/metadata/android/`](fastlane/metadata/android/). También puedes seguir los Releases con [Obtainium](https://github.com/ImranR98/Obtainium), usando la URL de este repositorio.

Seguimiento y plantillas: [Distribution Readiness — 23 plataformas](docs/DISTRIBUTION_READINESS.md) · [Licencias, atribuciones y procedencia](docs/THIRD_PARTY_ATTRIBUTION.md).

Documentación complementaria: [Distribución y firma](docs/DISTRIBUTION.md) · [Recursos para las tiendas](docs/STORE_ASSETS_AND_RELEASE.md) · [Auditoría y privacidad](docs/SECURITY_PRIVACY_AUDIT.md).

## Contribuir y licencia

Se aceptan incidencias y contribuciones mediante [Issues](https://github.com/latanvillegas/Radio-Escucha/issues) y Pull Requests. Antes de proponer cambios, revisa las pruebas, los efectos sobre emisoras HTTP y las limitaciones documentadas para las tiendas.

El **código original** del proyecto se distribuye bajo [licencia MIT](LICENSE). Los logotipos de emisoras, nombres comerciales, emisiones y otros recursos de terceros conservan sus respectivas titularidades y condiciones.

## Copia de seguridad y privacidad

Auto Backup de Android (API 24–30) y las reglas de nube y transferencia entre dispositivos (API 31+) usan una lista de inclusión explícita: únicamente la preferencia local de idioma anterior a Android 13. El respaldo en nube moderno requiere capacidad de cifrado. No se incluyen la base Room (emisoras, URLs e historial), el DataStore mixto de preferencias, los metadatos de actualizaciones, cachés ni otros archivos privados. Los mecanismos existentes de exportación manual de ajustes y emisoras siguen disponibles; el restablecimiento automático no recupera esos datos. No se configura transferencia hacia iOS.

Las comprobaciones automáticas de actualizaciones siguen limitadas al primer plano. Un intento completado o fallido conserva el intervalo de seis horas; una cancelación cooperativa restaura el intento anterior y permite reintentar tras 60 segundos únicamente mientras la aplicación está en primer plano. Las consultas manuales conservan su política explícita; no se programa trabajo en segundo plano.
