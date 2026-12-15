<div align="center">

<img src="docs/assets/openradio-logo.svg" alt="OpenRadio" width="120" height="120">

# OpenRadio

**Tu radio favorita, estés donde estés.**

Explora emisoras de todo el mundo, guarda tus favoritas y escucha en segundo plano desde Android.

[![Android 7.0 o superior](https://img.shields.io/badge/Android-7.0%2B-176B49?logo=android&logoColor=white)](app/build.gradle.kts)
[![Versión estable](https://img.shields.io/github/v/release/latanvillegas/Radio-Escucha?label=Versi%C3%B3n&color=2563EB)](https://github.com/latanvillegas/Radio-Escucha/releases/latest)
[![Licencia MIT](https://img.shields.io/badge/Licencia-MIT-7048B8)](LICENSE)

[![Descargar APK v1.0.3 de 5,20 MB](https://img.shields.io/badge/Descargar_APK-v1.0.3_%C2%B7_5%2C20_MB-147650?style=for-the-badge&logo=android&logoColor=white)](https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.3/OpenRadio-v1.0.3.apk)

[Instalación y migración](#instalar-openradio) · [Última versión](https://github.com/latanvillegas/Radio-Escucha/releases/latest) · [Código fuente](app/src/main/java/studio/latanvillegas/openradio/) · [Reportar un problema](https://github.com/latanvillegas/Radio-Escucha/issues)

</div>

> [!IMPORTANT]
> **¿Usas la versión 1.0.2 o una anterior?** Android instala la v1.0.3 como una aplicación independiente porque cambió el identificador. Exporta tus favoritos, emisoras y ajustes compatibles. Instala la nueva versión, importa la copia y comprueba los datos **antes de desinstalar la anterior**. El historial y otros datos privados podrían perderse. [Guía de migración](docs/IDENTITY_MIGRATION.md)

## Capturas de pantalla

| Inicio | Descubrir | Reproductor 3D |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/1.jpg" width="230" alt="Inicio y listado de emisoras" /> | <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/2.jpg" width="230" alt="Descubrir emisoras RadioBrowser" /> | <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/3.jpg" width="230" alt="Reproductor 3D de pantalla completa" /> |

<details>
<summary><strong>Ver la biblioteca y los ajustes</strong></summary>

| Favoritos e historial | Temas y ajustes |
| :---: | :---: |
| <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/4.jpg" width="230" alt="Biblioteca de favoritos e historial" /> | <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/5.jpg" width="230" alt="Ajustes y temas 3D" /> |

</details>

## Novedades de la versión 1.0.3

- **Reproducción.** Estrena temas y controles renovados. Cuando está disponible, la carátula de la canción aparece en la notificación.
- **Búsqueda.** Elige el proveedor de emisoras y usa **Restablecer** para borrar los filtros de una vez.
- **Accesibilidad y diagnóstico.** Personaliza el tamaño del texto y de los iconos. Consulta las herramientas de diagnóstico si falla la reproducción.

Todas las funciones son gratuitas. El apoyo al proyecto es voluntario. [Ver las notas de la versión](https://github.com/latanvillegas/Radio-Escucha/releases/tag/v1.0.3)

## Características

| Función | Qué puedes hacer |
| --- | --- |
| 🌍 Radio en directo | Busca por país, género o nombre en RadioBrowser y otros directorios, o añade una emisora por URL. |
| ⭐ Biblioteca | Guarda favoritas y vuelve a las emisoras que escuchaste desde el historial. |
| 🎨 Personalización | Elige entre 11 temas, crea tus propias paletas y programa cambios de tema. |
| 🎚️ Audio | Ajusta el ecualizador y el procesamiento de sonido con los controles de OpenRadio. |
| 🌙 Temporizador | Elige cuándo se detendrá la reproducción. |
| 🚗 Android Auto | Navega por las emisoras desde el coche. La compatibilidad puede variar según el vehículo. |
| 💾 Copias manuales | Exporta e importa emisoras y ajustes compatibles. Se admiten JSON y M3U según el tipo de datos. |

**Necesitas conexión a Internet.** OpenRadio reproduce emisiones en MP3, AAC y HLS según lo que ofrezca cada servidor. La caché guarda datos de emisoras y preferencias. La aplicación no sintoniza FM/AM por hardware ni permite escuchar sin conexión, grabar emisiones o configurar una alarma despertador.

## Instalar OpenRadio

1. [Descarga el APK firmado de OpenRadio v1.0.3](https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.3/OpenRadio-v1.0.3.apk) en un dispositivo con Android 7.0 o superior.
2. Si quieres verificar la descarga, comprueba el SHA-256 antes de abrir el archivo.
3. Abre el APK y pulsa **Instalar**. Si Android lo solicita, permite la instalación desde el navegador o gestor de archivos que estés usando.

<details>
<summary><strong>Archivos oficiales, firma y comprobación SHA-256</strong></summary>

**Versión estable [v1.0.3](https://github.com/latanvillegas/Radio-Escucha/releases/tag/v1.0.3)** · Publicada el 15 de diciembre de 2026.

| Activo | Descarga |
| --- | --- |
| APK oficial firmada (5,20 MB) | [OpenRadio-v1.0.3.apk](https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.3/OpenRadio-v1.0.3.apk) |
| Comprobación de integridad | [OpenRadio-v1.0.3.apk.sha256](https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.3/OpenRadio-v1.0.3.apk.sha256) |
| Nuevas versiones | [Última Release estable](https://github.com/latanvillegas/Radio-Escucha/releases/latest) |

- Identificador: `studio.latanvillegas.openradio`.
- VersionCode: `1000003`; Android 7.0 o superior (minSdk 24), targetSdk 35.
- SHA-256: `aa2831efd80096c9bcff451af06a35c57bb5cd2524661a6f4c981004ee3e272c`.
- Firma de producción y alineación ZIP/ELF de 16 KiB verificadas en [la compilación oficial](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49594808397). La compatibilidad de ejecución en dispositivos con páginas de 16 KiB todavía requiere prueba física.

Guarda ambos archivos en la misma carpeta y ejecuta este comando desde ella en Linux o Termux.

```bash
sha256sum -c OpenRadio-v1.0.3.apk.sha256
```

Si la comprobación falla, descarta el APK y vuelve a descargarlo desde GitHub Releases.

</details>

Para actualizar directamente, Android requiere el mismo identificador y la misma clave de firma. Si instalaste una compilación de depuración con otra firma, exporta tus datos antes de desinstalarla.

<details>
<summary><strong>Cómo funcionan los avisos de actualización</strong></summary>

Las compilaciones oficiales de distribución directa consultan versiones estables de GitHub exclusivamente mientras OpenRadio está en primer plano (`RESUMED`). El intervalo mínimo automático es de seis horas. Al volver a la aplicación se comprueba si corresponde y, si permanece activa, puede volver a consultar tras el intervalo. No se usa WorkManager, Firebase, alarmas ni trabajos de actualización en segundo plano. Si los avisos están desactivados, las notificaciones no están permitidas, hay ahorro de batería, batería al 15 % o menos (o desconocida), o falta conexión, se omite la consulta automática. La búsqueda manual sigue disponible en primer plano. Las tiendas gestionan sus propias actualizaciones. [Política y procedimiento de distribución](docs/UPDATE_DISTRIBUTION.md).

Una consulta fallida también cuenta para el intervalo de seis horas. Si la consulta se cancela de forma cooperativa, se restaura el intento anterior y se permite reintentar tras 60 segundos en primer plano.

</details>

## Privacidad y copias de seguridad

**Para conservar tus emisoras y ajustes, utiliza la exportación manual.** La copia automática de Android solo incluye la preferencia local de idioma en versiones anteriores a Android 13. Excluye emisoras, URL, historial, preferencias de DataStore, metadatos de actualización, cachés y otros archivos privados.

- El país inicial se obtiene localmente de la configuración regional. La detección por IP es **opcional** y se realiza por HTTPS.
- Las API configuradas y las rutas auxiliares de imágenes usan HTTPS. Los logotipos sin HTTPS pueden sustituirse por un marcador.
- Algunos streams de terceros solo ofrecen HTTP. Por compatibilidad, el reproductor permite conexiones HTTP de emisoras arbitrarias. **La aplicación no es 100 % HTTPS.**
- Consultar directorios, carátulas y emisoras externas implica conexiones a servidores de terceros que pueden observar la IP y metadatos de solicitud.

Lee [la política de privacidad y red](docs/PRIVACY.md) y [la auditoría técnica y sus limitaciones](docs/SECURITY_PRIVACY_AUDIT.md).

<details>
<summary><strong>Reglas de copia y transferencia de Android</strong></summary>

Android Auto Backup (API 24–30) y las reglas de nube y transferencia entre dispositivos (API 31+) usan una lista explícita de datos permitidos. En las versiones modernas, la copia en la nube requiere capacidad de cifrado. No hay transferencia configurada hacia iOS.

</details>

## Desarrollo

![Kotlin](https://img.shields.io/badge/Kotlin-7048B8?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-245CB4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material_3-6750A4?logo=materialdesign&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-176B49)
[![Android CI](https://github.com/latanvillegas/Radio-Escucha/actions/workflows/build-apk.yml/badge.svg?branch=main)](https://github.com/latanvillegas/Radio-Escucha/actions/workflows/build-apk.yml)

<details>
<summary><strong>Compilar desde el código fuente y ejecutar las pruebas</strong></summary>

Para compilar necesitas Android SDK con plataforma 37.1, JDK 17 y Android Studio compatible con Android Gradle Plugin 9.3.1. El proyecto utiliza **Gradle 9.9.4**. Se mantienen minSdk 24 y targetSdk 35.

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

> La compilación Release de distribución requiere el keystore privado del mantenedor. Un `assembleRelease` local sin secretos de firma no sustituye al APK oficial firmado. El workflow de GitHub Actions gestiona la firma sin subir el keystore al repositorio.

</details>

<details>
<summary><strong>Arquitectura y dependencias</strong></summary>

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

Las versiones se declaran en [`gradle/libs.versions.toml`](gradle/libs.versions.toml), donde puedes consultar las dependencias del proyecto.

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

</details>

<details>
<summary><strong>Pruebas, integración continua y publicación</strong></summary>

[GitHub Actions](.github/workflows/build-apk.yml) valida los cambios en main y las solicitudes de cambio sin generar APK, AAB ni APKS:

- Pruebas unitarias Android y Python, incluidas regresiones del verificador de publicación, y Release Lint.
- Auditoría automatizada de `releaseRuntimeClasspath` contra familias conocidas de SDK propietarios, junto con comprobaciones de política de red.

La validación del commit de producción de v1.0.3 en dev aprobó [239 pruebas (192 Android y 47 Python)](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49559260567), sin fallos y con 0 errores de Lint. La [validación de main](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49561930246) también fue satisfactoria.

Los lanzamientos desde las referencias de publicación autorizadas generan una única APK de producción con optimización R8. Antes de publicar se comprueban el certificado oficial, la firma con `apksigner`, la alineación ZIP y ELF de 16 KiB, los metadatos Android, los changelogs bilingües y el SHA-256. Los dos activos se verifican en una Release en borrador antes de convertirla en estable y Latest. **Una auditoría automática aprobada no acredita por sí sola todas las licencias de dependencias ni la reproducibilidad de la compilación.**

</details>

<details>
<summary><strong>Canales de distribución y documentación para tiendas</strong></summary>

| Canal | Situación |
| --- | --- |
| [GitHub Releases](https://github.com/latanvillegas/Radio-Escucha/releases/latest) | v1.0.3 estable publicada. APK oficial firmada y SHA-256 disponibles |
| [Orion Store](https://github.com/RookieEnough/Orion-Data/issues/3187) | Inclusión del paquete anterior aprobada el 22-11-2026. La nueva identidad requiere confirmación del catálogo. [confirmación](https://github.com/RookieEnough/Orion-Data/issues/3187#issuecomment-7073735510) |
| [IzzyOnDroid](https://codeberg.org/IzzyOnDroid/repodata/issues/930) | Solicitud de inclusión `#930` del paquete anterior. Respuesta y migración pendientes de verificar (la nota anterior «pendiente de aceptación» no acredita su estado actual) |
| F-Droid | No incorporado. Requiere evaluación de dependencias, licencias y procedimiento de construcción |

Los metadatos para las tiendas se encuentran en [`fastlane/metadata/android/`](fastlane/metadata/android/). También puedes seguir los Releases con [Obtainium](https://github.com/ImranR98/Obtainium), usando la URL de este repositorio.

Seguimiento y plantillas: [Distribution Readiness — 23 plataformas](docs/DISTRIBUTION_READINESS.md) · [Licencias, atribuciones y procedencia](docs/THIRD_PARTY_ATTRIBUTION.md).

Documentación complementaria: [Distribución y firma](docs/DISTRIBUTION.md) · [Recursos para las tiendas](docs/STORE_ASSETS_AND_RELEASE.md) · [Auditoría y privacidad](docs/SECURITY_PRIVACY_AUDIT.md).

</details>

## Contribuir y licencia

Se aceptan incidencias y contribuciones mediante [Issues](https://github.com/latanvillegas/Radio-Escucha/issues) y Pull Requests. Antes de proponer cambios, revisa las pruebas, los efectos sobre emisoras HTTP y las limitaciones documentadas para las tiendas.

El **código original** del proyecto se distribuye bajo [licencia MIT](LICENSE). Los logotipos de emisoras, nombres comerciales, emisiones y otros recursos de terceros conservan sus respectivas titularidades y condiciones.

---

<div align="center">

**OpenRadio** · [Avelino Latan Villegas](https://github.com/latanvillegas) · [Licencia MIT](LICENSE) · [Volver arriba](#openradio)

</div>
