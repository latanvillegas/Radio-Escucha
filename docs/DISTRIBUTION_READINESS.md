# Distribution Readiness — OpenRadio

Fecha de corte: 2026-12-15 (Perú). Próxima versión v1.0.3 (versionCode 1000003), no publicada. Base integrada `f715996` con pruebas físicas de exportación/importación y PayPal reportadas por el titular; candidato de código `ea4412038346efd361242b46bb3ca188742619a0` en dev: CI 227/227, APK privada única y prueba física aprobada por el titular. Certificado oficial actual verificado en [comprobación aislada del certificado](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49504826736); firma efectiva del APK oficial pendiente. Consultar [Release Readiness v1.0.3](RELEASE_READINESS_V1.0.3.md). Esta documentación no autoriza publicación ni sustituye las condiciones del portal. Las plantillas son ayudas de llenado, no exportaciones certificadas de consolas autenticadas.

## Estado de referencia

**Migración pendiente de distribución:** la ficha maestra describe el nuevo candidato `studio.latanvillegas.openradio`. No corresponde a la APK oficial v1.0.2, que conserva su identidad anterior. Todas las plantillas quedan retenidas hasta validar y publicar el nuevo paquete con autorización. Consultar [IDENTITY_MIGRATION.md](IDENTITY_MIGRATION.md).

- GitHub Releases: última versión oficial v1.0.2; APK de 3.854.334 bytes; digest SHA-256 declarado por GitHub: `30783eac8755a75b0d235338046873320d65430e710b0ecada2297368fc27091`. La huella histórica del certificado se recuperó del job de firma [136474078700](https://github.com/latanvillegas/Radio-Escucha/actions/runs/44788779647/job/136474078700): `92758685b8b37bcf12d40672c9e3e7d4e3c315da867e4b02c8abe2f0e78a783b`. Descarga independiente no disponible en el entorno de auditoría; no confundir esta huella con el digest del APK. La clave actual y la APK oficial futura deben coincidir con la referencia. El 2026-12-15 se volvió a comprobar la huella en el log histórico de firma y su coincidencia con el verificador actual. El certificado del keystore actualmente configurado en GitHub Secrets se verificó dentro de GitHub Actions (run 49504826736, SUCCESS, coincidencia exacta). El workflow oficial debe comprobarlo nuevamente antes de compilar y verificar la firma resultante.
- Orion Store: [#3187 aprobada y cerrada](https://github.com/RookieEnough/Orion-Data/issues/3187#issuecomment-7073735510) el 2026-11-22. El bot confirma incorporación del paquete anterior; no confirma la nueva identidad. No duplicar solicitud; el catálogo sigue el repositorio GitHub. Comprobar la versión visible antes de afirmar actualización.
- IzzyOnDroid: #930 existente para el paquete anterior; respuesta no accesible. No afirmar que está aprobada ni rechazada.
- No hay nueva versión oficial del candidato técnico. La APK privada v1.0.3 de ea44120 está validada, firmada temporalmente y no es distribuible en tiendas.
- Otras plataformas: presencia de OpenRadio no confirmada; buscar primero por package ID y reclamar si existe.

## Ficha maestra reutilizable

| Campo | Valor |
| --- | --- |
| App title | OpenRadio |
| Android package (candidato, no publicado) | studio.latanvillegas.openradio |
| Developer display name | latanvillegas |
| Source / website | https://github.com/latanvillegas/Radio-Escucha |
| Latest release | https://github.com/latanvillegas/Radio-Escucha/releases/latest |
| APK publicada a la fecha (identidad anterior; no adjuntar a ficha nueva) | https://github.com/latanvillegas/Radio-Escucha/releases/download/v1.0.2/OpenRadio-v1.0.2.apk |
| Licencia | MIT para código original; dependencias y contenido externo aparte |
| Plataforma | Android 7.0+ (minSdk 24), targetSdk 35 en candidato |
| Categoría sugerida | Music & Audio / Multimedia, según catálogo |
| Modelo de distribución propuesto | Gratuito, sin IAP anunciado |
| Privacy policy | https://github.com/latanvillegas/Radio-Escucha/blob/main/docs/PRIVACY.md |
| Iconos | fastlane/metadata/android/{en-US,es-ES}/images/icon.png, 512 × 512 PNG |
| Capturas | fastlane/metadata/android/es-ES/images/phoneScreenshots/1.jpg a 5.jpg, 768 × 1536 JPG |
| Descripciones y changelogs | fastlane/metadata/android/{en-US,es-ES}/ |
| Contacto / identidad / territorios | Pendiente de datos y decisión del titular; no inferir información personal |
| Clasificación por edades | Completar cuestionario real, considerar contenido de emisiones de terceros |

**Short description EN:** Free and open-source internet radio player for Android.

**Descripción corta ES:** Radio por Internet para Android, libre y de código abierto.

**Long description EN:** OpenRadio lets you listen to live internet radio on Android. Search stations by name, country and genre, save favourites, browse your listening history and add custom station URLs. Enjoy background playback, media controls, a sleep timer, equalizer and customizable themes. Song details and artwork depend on station and metadata provider availability. An internet connection is required; some third-party streams use unencrypted HTTP. OpenRadio does not tune hardware FM/AM, record broadcasts or download music for offline playback. Source code is publicly available under the MIT license for original code; broadcaster content and third-party resources retain their respective rights.

**Descripción extensa ES:** OpenRadio permite escuchar radio por Internet en Android, buscar emisoras por nombre, país y género, guardar favoritas, consultar el historial y añadir URLs personalizadas. Ofrece reproducción en segundo plano, controles multimedia, temporizador de apagado, ecualizador y temas configurables. Los datos de canciones y las portadas dependen de las emisoras y proveedores. Requiere conexión a Internet; algunas emisiones de terceros utilizan HTTP sin cifrar. No sintoniza FM/AM por hardware, graba emisoras ni descarga música para escuchar sin conexión. El código original está disponible bajo MIT; los contenidos y recursos de terceros conservan sus propios derechos.

Usar los metadatos Fastlane versionados con cada APK. No mezclar imágenes o funciones de una versión futura con un release anterior sin comprobar correspondencia. No regenerar ni sustituir iconos existentes.

## Registro de seguimiento de las 23 plataformas solicitadas

Los estados PREPARAR, CONDICIONADO y POR VERIFICAR no significan que la app se haya enviado ni que haya sido aceptada. Registrar después de cada acción: enlace de ficha/solicitud, fecha, versión y versionCode visibles, certificado SHA-256 público, resultado de revisión, próximo paso y evidencia. No guardar contraseñas, tokens ni datos de identidad en Git.

| Canal | Estado | Próximo paso |
| --- | --- | --- |
| Uptodown | PREPARAR | Consultar [fuente](https://support.uptodown.com/hc/es/articles/360053260491) y aplicar plantilla de abajo. |
| APKPure | POR VERIFICAR | Consultar [fuente](https://developer.apkpure.com/) y aplicar plantilla de abajo. |
| Samsung Galaxy Store | CONDICIONADO | Consultar [fuente](https://seller.samsungapps.com/) y aplicar plantilla de abajo. |
| IzzyOnDroid | INCIDENCIA EXISTENTE / BLOQUEADO | Consultar [fuente](https://codeberg.org/IzzyOnDroid/repodata/issues/930) y aplicar plantilla de abajo. |
| RepoStore | FUENTE DIRECTA | Consultar [fuente](https://apt.izzysoft.de/ftp/repo/fdroid/index/apk/com.samyak.repostore) y aplicar plantilla de abajo. |
| Obtainium | DIRECTO DISPONIBLE / CATÁLOGO CONDICIONADO | Consultar [fuente](https://github.com/ImranR98/apps.obtainium.imranr.dev/blob/main/CONTRIBUTING.md) y aplicar plantilla de abajo. |
| Huawei AppGallery | CONDICIONADO | Consultar [fuente](https://developer.huawei.com/consumer/en/) y aplicar plantilla de abajo. |
| Appteka | PREPARAR | Consultar [fuente](https://appteka.store/pubinstr) y aplicar plantilla de abajo. |
| F-Droid oficial | CONDICIONADO | Consultar [fuente](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/) y aplicar plantilla de abajo. |
| RuStore | BLOQUEADO SI PERSONA NO RESIDENTE | Consultar [fuente](https://www.rustore.ru/help/en/developers/developer-account/registration-developer) y aplicar plantilla de abajo. |
| Softonic Publishing Center | CONDICIONADO | Consultar [fuente](https://developers.softonic.com/publish-android-app/) y aplicar plantilla de abajo. |
| Appndroid Store | FUENTE DIRECTA | Consultar [fuente](https://github.com/IQ200Y/Appndroid-Store) y aplicar plantilla de abajo. |
| Zapstore | PREPARAR | Consultar [fuente](https://zapstore.dev/help/publish) y aplicar plantilla de abajo. |
| Itch.io | PREPARAR | Consultar [fuente](https://itch.io/docs/creators/quality-guidelines) y aplicar plantilla de abajo. |
| Droid-ify | DEPENDE DE REPOSITORIO | Consultar [fuente](https://f-droid.org/en/packages/com.looker.droidify/) y aplicar plantilla de abajo. |
| Neo Store | DEPENDE DE REPOSITORIO | Consultar [fuente](https://neoapplications.gitlab.io/projects/neo-store/) y aplicar plantilla de abajo. |
| OpenAPK | PREPARAR | Consultar [fuente](https://www.openapk.net/submitapp) y aplicar plantilla de abajo. |
| Xiaomi GetApps | CONDICIONADO | Consultar [fuente](https://global.developer.mi.com/document?doc=quickStart.consolemanagement) y aplicar plantilla de abajo. |
| OPPO App Market | CONDICIONADO | Consultar [fuente](https://developers.oppomobile.com/newservice/capability?pagename=app_store) y aplicar plantilla de abajo. |
| Vivo App Store | CONDICIONADO | Consultar [fuente](https://developer.vivo.com/doc/detail?id=64) y aplicar plantilla de abajo. |
| APKMirror | PREPARAR | Consultar [fuente](https://www.apkmirror.com/apk-upload/) y aplicar plantilla de abajo. |
| Amazon Appstore | NO APLICA A ANDROID GENERAL | Consultar [fuente](https://developer.amazon.com/apps-and-games/blogs/2025/02/upcoming-changes-to-amazon-appstore-for-android-devices-and-coins-program) y aplicar plantilla de abajo. |
| Aptoide | CONDICIONADO | Consultar [fuente](https://docs.connect.aptoide.com/docs/app-submission-overview) y aplicar plantilla de abajo. |

## Plantillas particulares

Todas son borradores para el nuevo paquete y quedan en HOLD; no enviar hasta disponer de APK oficial con ese identificador. Las vías directas a GitHub todavía descargarán la v1.0.2 histórica.

Cada plantilla hereda la ficha maestra. Completar únicamente campos que muestre el portal real, sin inferir valores de campos desconocidos.

### 1. Uptodown

- Fuente: https://support.uptodown.com/hc/es/articles/360053260491
- Estado: PREPARAR.
- Llenado/procedimiento: Consola → Apps → Add new app. Android; archivo APK oficial; nombre OpenRadio; categoría Music/Audio; desarrollador latanvillegas; sitio web del proyecto; licencia MIT del código; descripción ES/EN; icono y capturas; distribución gratuita; países elegidos por el titular. Si ya existe ficha, reclamarla en vez de duplicarla.
- Bloqueador o verificación: Cuenta y contacto del titular; confirmar derechos de distribución y restricciones territoriales; revisión editorial.

### 2. APKPure

- Fuente: https://developer.apkpure.com/
- Estado: POR VERIFICAR.
- Llenado/procedimiento: Developer Console → comprobar ficha por package ID y publicar/reclamar según corresponda. Preparar APK, título, nombre de desarrollador, categoría, descripción, icono, screenshots, contacto y prueba de autoría.
- Bloqueador o verificación: Portal de consola no accesible en esta auditoría; campos, límites y condiciones exactos requieren sesión. Referencia pública: https://apkpure.net/partner-developers-apps-on-apkpure

### 3. Samsung Galaxy Store

- Fuente: https://seller.samsungapps.com/
- Estado: CONDICIONADO.
- Llenado/procedimiento: Seller Portal → registrar vendedor → Add New App. Preparar APK, ficha ES/EN, países, categoría, edad, Data Safety, política de privacidad y datos del vendedor. Vincular package ID y SHA-256 del certificado en Android Developer Console.
- Bloqueador o verificación: Verificación ADV según https://seller.samsungapps.com/notice/getNoticeDetail.as?csNoticeID=0000011990 ; comprobar 16 KB, target SDK vigente, compatibilidad Samsung, tipo de vendedor y derechos. No ceder clave privada.

### 4. IzzyOnDroid

- Fuente: https://codeberg.org/IzzyOnDroid/repodata/issues/930
- Estado: INCIDENCIA EXISTENTE / BLOQUEADO.
- Llenado/procedimiento: Responder en #930, no crear duplicado. Identificar OpenRadio, package ID, repo MIT, APK estable y Fastlane; explicar HTTP para radio, API HTTPS, notificación de nuevas versiones sin instalación automática, dependencias auditadas y uso real de IA. Política: https://izzyondroid.org/docs/general/AppInclusionPolicy/
- Bloqueador o verificación: No se pudo leer la respuesta de #930 por bloqueo de Codeberg. Requiere texto del mantenedor y revisión transparente de procedencia; la política restringe código generado por IA. No afirmar cumplimiento ni aceptación.

### 5. RepoStore

- Fuente: https://apt.izzysoft.de/ftp/repo/fdroid/index/apk/com.samyak.repostore
- Estado: FUENTE DIRECTA.
- Llenado/procedimiento: Buscar el repositorio latanvillegas/Radio-Escucha en el cliente; abrir GitHub Releases; comprobar package ID, versión, enlace oficial y certificado. No preparar APK diferente.
- Bloqueador o verificación: RepoStore consulta repositorios GitHub; no se verificó ficha/indexación ni formulario independiente.

### 6. Obtainium

- Fuente: https://github.com/ImranR98/apps.obtainium.imranr.dev/blob/main/CONTRIBUTING.md
- Estado: DIRECTO DISPONIBLE / CATÁLOGO CONDICIONADO.
- Llenado/procedimiento: Añadir app desde https://github.com/latanvillegas/Radio-Escucha; excluir prereleases. Configuración mínima más abajo. Para catálogo, comprobar solicitudes abiertas/cerradas y exportar configuración real desde el cliente.
- Bloqueador o verificación: El catálogo exige 35 estrellas y antigüedad de 4 meses. A fecha de auditoría el repositorio tiene 3 estrellas y existe desde 2026-06-14; no abrir PR todavía. Uso directo no depende de ese criterio.

### 7. Huawei AppGallery

- Fuente: https://developer.huawei.com/consumer/en/
- Estado: CONDICIONADO.
- Llenado/procedimiento: AppGallery Connect → alta de app Android y selección de APK; completar categoría, icono, descripciones, privacidad, países, clasificación por edades y pruebas de titularidad. Guía: https://developer.huawei.com/consumer/en/doc/app/agc-help-release-app-guide-0000002287176372/
- Bloqueador o verificación: Verificar cuenta, región, formato aceptado para dispositivos Android, firma, compatibilidad real sin GMS y documentación de derechos; no confundir con HarmonyOS nativo.

### 8. Appteka

- Fuente: https://appteka.store/pubinstr
- Estado: PREPARAR.
- Llenado/procedimiento: Cliente Appteka → icono nube → Select Application → APK → categoría Music/Audio, descripción y cinco capturas → Upload to Exchange.
- Bloqueador o verificación: Publicación gratuita según guía; moderación. Confirmar ficha existente y versión oficial antes del envío.

### 9. F-Droid oficial

- Fuente: https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
- Estado: CONDICIONADO.
- Llenado/procedimiento: Revisar https://f-droid.org/en/docs/Inclusion_Policy/ ; preparar metadatos fdroiddata para package ID, licencia MIT, repo Git, commit/tag inmutable, subdir app, Gradle, versionName y versionCode reales, changelog y receta de compilación reproducible. Abrir solicitud/MR solo tras validar receta.
- Bloqueador o verificación: No hay receta verificada ni reproducción binaria demostrada. Requiere procedencia, dependencias FOSS, permisos, servicios externos y revisión de firma. Si F-Droid firma con otra clave, actualización cruzada no compatible por defecto; preferir reproducibilidad con firma upstream.

### 10. RuStore

- Fuente: https://www.rustore.ru/help/en/developers/developer-account/registration-developer
- Estado: BLOQUEADO SI PERSONA NO RESIDENTE.
- Llenado/procedimiento: Consola → cuenta elegible → app gratuita → ficha localizada, APK, derechos, categoría, privacidad y datos de contacto. Ruta empresa extranjera: https://www.rustore.ru/help/en/developers/developer-account/registration-developer/foreign-company-developer-account
- Bloqueador o verificación: Personas físicas no residentes en Rusia no admitidas por la guía. Verificar si el titular tiene entidad/figura jurídica elegible; no crear identidad ficticia ni intermediarios sin autorización.

### 11. Softonic Publishing Center

- Fuente: https://developers.softonic.com/publish-android-app/
- Estado: CONDICIONADO.
- Llenado/procedimiento: Crear cuenta → APK (hasta 1 GB), nombre, icono, capturas, descripción extensa (recomendadas al menos 100 palabras), contacto, ficha de Google Play y certificado correspondiente.
- Bloqueador o verificación: La guía exige publicación previa en Google Play y su firma; OpenRadio no tiene ficha Play confirmada. No usar certificado temporal ni asumir excepción.

### 12. Appndroid Store

- Fuente: https://github.com/IQ200Y/Appndroid-Store
- Estado: FUENTE DIRECTA.
- Llenado/procedimiento: Añadir fuente GitHub latanvillegas/Radio-Escucha desde el cliente, o repositorio F-Droid/Izzy si hay inclusión. Verificar APK oficial y firma.
- Bloqueador o verificación: README del cliente declara soporte GitHub Releases y repositorios; no se verificó un formulario de publicación autónoma.

### 13. Zapstore

- Fuente: https://zapstore.dev/help/publish
- Estado: PREPARAR.
- Llenado/procedimiento: Preparar identidad pública Nostr de publicación, fuente GitHub y APK estable, metadatos e imágenes; revisar configuración de zsp y ejecutar publish/check solo tras autorización.
- Bloqueador o verificación: Cuenta/identidad de publicación y configuración zsp pendientes. No compartir clave Nostr privada, ni inventar sintaxis de versión no verificada.

### 14. Itch.io

- Fuente: https://itch.io/docs/creators/quality-guidelines
- Estado: PREPARAR.
- Llenado/procedimiento: Crear proyecto de software/herramienta para Android en https://itch.io/game/new ; título, resumen, descripción, archivo APK, icono/cover, capturas, licencia y enlace de fuentes; fijar acceso gratuito según decisión del titular.
- Bloqueador o verificación: Cuenta y URL del proyecto pendientes. No clasificarlo como juego; confirmar ficha no duplicada y derechos de recursos.

### 15. Droid-ify

- Fuente: https://f-droid.org/en/packages/com.looker.droidify/
- Estado: DEPENDE DE REPOSITORIO.
- Llenado/procedimiento: Habilitar repositorio F-Droid o IzzyOnDroid que incluya el package ID, sincronizar y comprobar listado y certificado.
- Bloqueador o verificación: No es una tienda de publicación independiente; inclusión en repositorio fuente no confirmada.

### 16. Neo Store

- Fuente: https://neoapplications.gitlab.io/projects/neo-store/
- Estado: DEPENDE DE REPOSITORIO.
- Llenado/procedimiento: Habilitar repositorio F-Droid/Izzy que incluya OpenRadio, refrescar índice y verificar identidad, versión y certificado.
- Bloqueador o verificación: No requiere subir otra APK. Inclusión fuente pendiente.

### 17. OpenAPK

- Fuente: https://www.openapk.net/submitapp
- Estado: PREPARAR.
- Llenado/procedimiento: App Title = OpenRadio; Code Repository = https://github.com/latanvillegas/Radio-Escucha; Your Name = nombre del titular (confirmar); E-mail = correo de contacto autorizado (confirmar).
- Bloqueador o verificación: Cuatro campos oficiales verificados. Revisar listado existente, licencia y releases. No inventar correo ni enviar formulario sin autorización.

### 18. Xiaomi GetApps

- Fuente: https://global.developer.mi.com/document?doc=quickStart.consolemanagement
- Estado: CONDICIONADO.
- Llenado/procedimiento: GetApps Console → cuenta → añadir app → APK, nombre, categoría, descripción, icono, capturas, privacidad, países, contacto y datos de titularidad.
- Bloqueador o verificación: Comprobar ADV, requisitos actuales de la región, target SDK, firma y elegibilidad del titular. No integrar SDK de pagos para app gratuita sin necesidad.

### 19. OPPO App Market

- Fuente: https://developers.oppomobile.com/newservice/capability?pagename=app_store
- Estado: CONDICIONADO.
- Llenado/procedimiento: OPPO Developers → App Market → alta y revisión; APK oficial, metadatos ES/EN, imágenes, privacidad, categoría, países, derechos y contacto.
- Bloqueador o verificación: Confirmar campos tras acceso al portal, ADV, disponibilidad por país y requisitos de SDK/firma. No recompilar por tienda sin necesidad.

### 20. Vivo App Store

- Fuente: https://developer.vivo.com/doc/detail?id=64
- Estado: CONDICIONADO.
- Llenado/procedimiento: Crear app; subir APK y documentación de titularidad, política de privacidad, ficha localizada, imágenes, categoría, datos de contacto y distribución.
- Bloqueador o verificación: La guía admite prueba legal de derechos para desarrolladores extranjeros; comprobar elegibilidad regional, ADV, SDK y requisitos reales de consola.

### 21. APKMirror

- Fuente: https://www.apkmirror.com/apk-upload/
- Estado: PREPARAR.
- Llenado/procedimiento: Formulario Submit an APK: APK estable oficial; Your name (público) = nombre autorizado; Your email (privado) = correo autorizado; What's new = changelog de la versión que se suba.
- Bloqueador o verificación: Revisión manual. Verificar si admiten ficha nueva sin Play, no prometer aceptación. No usar APK privada de pruebas.

### 22. Amazon Appstore

- Fuente: https://developer.amazon.com/apps-and-games/blogs/2025/02/upcoming-changes-to-amazon-appstore-for-android-devices-and-coins-program
- Estado: NO APLICA A ANDROID GENERAL.
- Llenado/procedimiento: Si se decide soportar Fire Tablet/TV: Developer Console → alta específica, APK, ficha, privacidad, clasificación y prueba en hardware Fire.
- Bloqueador o verificación: Distribución Android general finalizada el 20-08-2025. Compatibilidad Fire no probada; no anunciar soporte ni publicar ahora.

### 23. Aptoide

- Fuente: https://docs.connect.aptoide.com/docs/app-submission-overview
- Estado: CONDICIONADO.
- Llenado/procedimiento: Aptoide Connect → Add App → formulario de aplicación gratuita, APK oficial, ficha, certificado público, territorios y selección de canales.
- Bloqueador o verificación: Suscripción documentada de 69 USD/EUR/año para ruta de pago (https://docs.connect.aptoide.com/docs/subscription); excepción de extracción automática de apps gratuitas sin IAP de Play (https://docs.connect.aptoide.com/docs/app-submission-faqs). Confirmar precio aplicable, ausencia de SDK obligatorio y preservación de firma; evitar duplicar envíos a socios.

### Obtainium: configuración mínima propuesta (no enviada)

```json
{
  "id": "studio.latanvillegas.openradio",
  "url": "https://github.com/latanvillegas/Radio-Escucha",
  "author": "latanvillegas",
  "name": "OpenRadio"
}
```

Importar y comprobar en cliente antes de presentar un PR; usar el formato exportado y estructura simple/complex que establezca el repositorio. La configuración no incluye credenciales ni habilita prereleases.

### IzzyOnDroid: borrador de seguimiento (no enviado)

> Hello. Thank you for reviewing OpenRadio in issue #930. We would like to address the specific findings in this existing issue rather than submit a duplicate. The upstream repository is https://github.com/latanvillegas/Radio-Escucha and the latest public signed APK is v1.0.2 with the previous Android identity. We are preparing a package migration to studio.latanvillegas.openradio; please advise how to handle the existing request without creating a duplicate. The integrated source baseline is f715996279c0689c0486d9319d0120b5a6924b90; development candidate ea44120 passed CI and private device testing reported by the maintainer. Neither is a public release. We have documented the use of third-party radio streams (including HTTP where necessary), HTTPS application API endpoints, image and metadata services, and update notices. The recent dependency review found no OSV matches in its enumerated scope; license notices, source provenance and reproducibility still require review. AI-assisted development has been used; we cannot attest that all application code is free from generated contributions. We understand your inclusion policy and will not misrepresent the provenance of the project. Could you confirm the outstanding findings and whether continued review is appropriate?

Leer la respuesta real antes de enviar este borrador; adaptar a la petición concreta y validar la declaración de procedencia con el mantenedor. No ocultar el uso de IA ni afirmar que el código es enteramente humano sin evidencia. No iniciar nueva solicitud ni enviar APK privada.

## Android Developer Console (ADV)

El titular informa que dispone de cuenta limitada para estudiantes. No se ha comprobado su panel ni se ha registrado la nueva identidad. Comprobar primero si existe registro anterior; no eliminarlo automáticamente.

- La [guía limitada](https://developer.android.com/developer-verification/guides/limited-distribution?hl=es) admite 50 dispositivos autorizados, mediante consentimiento explícito y enlace/QR; no es distribución verificada ilimitada.
- [Anuncio 19-11-2026](https://developer.android.com/blog/posts/android-developer-verification-2027): ampliación global gradual desde enero de 2027. Consultar condiciones vigentes por región/canal.
- [Cuenta Full Distribution](https://developer.android.com/developer-verification/guides/full-distribution): identidad oficial y verificación; [FAQ](https://developer.android.com/developer-verification/guides/faq) indica tasa única de USD 25. Confirmar posibilidad de migración desde cuenta limitada en la consola; no crear cuenta ni pagar sin autorización.
- [Registro de aplicaciones open source](https://developer.android.com/developer-verification/guides/open-source-app-registration): la distribución por repositorios abiertos puede continuar sin registro, con flujo avanzado del usuario donde aplique. El registro verificado facilita instalación normal. No implica obligación de publicar en Google Play.
- Comprobar package name en https://android.google.com/ y registrar únicamente la huella SHA-256 del certificado oficial. Si se solicita prueba de titularidad, seguir https://support.google.com/android-developer-console/answer/16640821 ; no usar certificado temporal, no compartir clave privada ni añadir archivos de reto sin autorización de cambio.

## Contrato de distribución y actualización

1. Una única fuente de verdad: release estable oficial, tag inmutable, paquete estable tras la migración y versionCode creciente. El cambio de identidad requiere transición de catálogo. La siguiente versión no está autorizada aún.
2. Validar hash del APK oficial y huella del certificado de la versión anterior; comparar la firma del nuevo release antes de distribuir. No usar digest del archivo APK como huella del certificado.
3. Un solo artefacto upstream para tiendas que admitan APK idéntico. Para F-Droid u otras que recompilan/firman, exigir evaluación de actualización cruzada y aprobación separada; preferir reproducción verificable de firma upstream. No fragmentar el nuevo package ID entre tiendas ni ceder claves.
4. No activar publicación vía tag/rama release sin autorización: el workflow actual firma y publica automáticamente cuando se activa por esos refs.
5. Verificar 16 KiB, ABI, SDK exigido por cada tienda, declaraciones de privacidad y derechos; no actualizar SDK ni agregar SDK propietario solo por anticipación.
6. Tras cada inclusión, registrar versión visible, enlace, fecha, firma y hash si está disponible; conservar evidencia. Para clientes que indexan fuentes, no subir una segunda APK.
7. Gates pendientes: respuesta Izzy, procedencia, licencias/notices completos, derechos de imágenes/emisiones, elegibilidad ADV y por tienda, continuidad de firma real, comprobación binaria ZIP/ELF de 16 KiB, validación dirigida del nuevo candidato, autorización de release y derechos pendientes. Los changelogs ES/EN de 1000003 se preparan en dev; no se han regenerado imágenes. Verificar que las capturas existentes representan la versión antes de distribución.

Complementos: [Licencias y atribuciones](THIRD_PARTY_ATTRIBUTION.md), [Privacidad](PRIVACY.md), [Distribución](DISTRIBUTION.md).

## Actualizaciones de tiendas

Consultar [UPDATE_DISTRIBUTION.md](UPDATE_DISTRIBUTION.md) para la secuencia de publicación, la comprobación de identidad/firma, los canales que siguen la fuente y los que requieren su propia entrega. No se han configurado credenciales ni automatizaciones externas.
