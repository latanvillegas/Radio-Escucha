# OpenRadio — avisos y actualización multitienda

## Contrato

- Identidad nueva: studio.latanvillegas.openradio; versiones públicas anteriores conservan su identidad histórica.
- WorkManager 2.12.0 estable, minSdk 24, sin integración de Firebase ni Google Play Services. Fuente: https://developer.android.com/jetpack/androidx/releases/work.
- Una tarea única de seis horas con conexión requerida, retraso inicial de seis horas y KEEP; el intervalo no es un reloj exacto. Android controla Doze, restricciones de batería, red, detención forzada y momento de ejecución. No es push y no garantiza latencia máxima.
- Los avisos del sistema requieren permiso (API 33+), notificaciones habilitadas y canal de actualizaciones no bloqueado (API 26+). El canal es independiente de la reproducción. Al desactivar avisos se cancela el trabajo y la notificación; el worker vuelve a comprobar la preferencia y permisos. Los avisos visuales manuales siguen disponibles.
- Una comprobación de metadatos HTTPS a GitHub con límites de tamaño/tiempo, sin redirecciones, comparte caché y throttle de seis horas entre UI y worker. Los fallos esperan el siguiente intervalo; la búsqueda manual es explícita y puede saltar el límite.
- Solo build no Debug con APP_OFFICIAL_RELEASE=true y propiedades de versión coherentes y variables de firma presentes. El workflow de producción establece esta propiedad únicamente en su trabajo de firma; es una convención controlada, no una atestación criptográfica. Las APK privadas no la reciben.
- Solo release publicado y estable, URL y tag canónicos, assets APK y SHA-256 no vacíos, y marcador de paquete exacto en las notas: `<!-- openradio-package:studio.latanvillegas.openradio -->`. El workflow verifica firma y package/version antes de publicar. La aplicación no descarga el APK ni verifica su firma; el usuario abre la página de release.
- Notificación como máximo una vez por versionCode, mediante marca persistente antes de publicar el aviso; si hay cierre/revocación durante el envío puede perderse el aviso, no se reintenta con duplicados. Omitir cancela el aviso y excluye esa versión. El estado visual no es una notificación del sistema y puede seguir indicando disponibilidad.
- Los gestores de tienda y gestores nombrados desconocidos quedan delegados, incluido Obtainium. El instalador nulo o instaladores del sistema/ADB se tratan como distribución directa; no prueba origen criptográficamente. No se redirige a otra tienda ni se automatiza instalación.
- No se solicita permiso de instalación, no se distribuyen tokens FCM ni se introducen servicios push, backend propio o claves adicionales.

## Procedimiento de release (HOLD hasta autorización)

1. Aprobar código, CI y prueba física privada de la nueva identidad, incluidos permisos, segundo plano, ahorro de batería y recuperación de errores. La APK privada debe demostrar exclusión del servicio de producción. Para pruebas positivas usar tests/entorno controlado, no publicar un release falso.
2. Confirmar migración de Orion/Izzy, continuidad de certificado oficial, licencias y disponibilidad de versión para cada canal. Preparar changelog de migración y avisar que el paquete anterior no se actualiza directamente; no confundir la APK de v1.0.2 con la identidad nueva.
3. Autorizar explícitamente un tag o rama release desde main validado; el workflow ya existente compila con versión y firma oficial, verifica package/version y certificado, genera hash y publica el marcador del paquete. Una actualización ordinaria de main solo valida.
4. Verificar el release público, metadata, package, versionCode, APK SHA-256 y huella del certificado contra la referencia aprobada. No cambiar claves ni sustituir tags existentes.
5. Procesar por canal usando la misma APK oficial donde esté permitido. No configurar credenciales, registrar cuentas, enviar APK ni activar API de publicación sin autorización. Mantener un registro por canal (versión, fecha, hash/certificado, enlace, resultado, próxima acción).

| Canales | Acción después de publicar |
| --- | --- |
| GitHub Releases | Fuente canónica; aviso directo solo para instalaciones elegibles. |
| Orion Store | Coordinar nueva identidad primero y verificar actualización del catálogo. No se garantiza indexación inmediata. |
| Obtainium, RepoStore, Appndroid Store | Refrescar fuente GitHub compatible, confirmar package y versión. El catálogo comunitario Obtainium tiene requisitos propios; el uso directo no exige inclusión. |
| IzzyOnDroid | Solicitud #930 y política de inclusión/procedencia pendientes; confirmar tratamiento del nuevo paquete. |
| F-Droid oficial | Receta, licencias y reproducibilidad; evaluar firma y actualizaciones propias. |
| Droid-ify, Neo Store | Consumir repositorio aceptado; no subir APK independiente. |
| Uptodown, APKPure, Appteka, APKMirror, OpenAPK | Subir o solicitar indexación según portal/ficha y aceptación; verificar versión visible. |
| Samsung, Huawei, Xiaomi, OPPO, Vivo | Entrega mediante consola y revisión de requisitos regionales y ADV; automatización solo con API documentada y permisos. |
| Zapstore, Itch.io, Aptoide, RuStore, Softonic, Amazon | Aplicar restricciones y formularios documentados en Distribution Readiness; no publicar de forma indiscriminada. |

La sincronización de catálogos no se controla mediante WorkManager. No se promete actualización simultánea ni se sube ninguna APK privada a un canal externo.

## Validación requerida

- Tests de parser (draft/prerelease, URL, assets, marcador de paquete y estado publicado), build flags, gestores, throttle y deduplicación persistente.
- CI sin APK, auditoría del nuevo grafo runtime (SCA/licencias por separado), revisión de Manifest merger, y validación física de avisos positivos y negativos con fixtures o infraestructura de prueba. WorkManager añade dependencias transitivas; no reutilizar la auditoría SCA anterior como cobertura del grafo nuevo.
- Revisar pruebas de exportación/importación y coexistencia antes de promoción. Validar dispositivos API 24–37 según disponibilidad y Android 13+ con permiso denegado. Confirmar que la tarea sobrevive cierre normal/reinicio y respeta restricciones de batería; no prometer ejecución tras force-stop.
