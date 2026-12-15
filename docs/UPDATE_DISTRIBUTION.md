# OpenRadio — avisos y actualización multitienda

## Contrato

- Identidad nueva: studio.latanvillegas.openradio; versiones públicas anteriores conservan su identidad histórica.
- No se utiliza WorkManager, Firebase, Google Play Services, servicio de actualización, alarmas o programación persistente para las comprobaciones de versión. La reproducción en segundo plano es independiente.
- La Activity RESUMED inicia una comprobación si han transcurrido seis horas desde el último intento; puede repetirla cada seis horas mientras siga RESUMED. El temporizador en memoria y la llamada HTTP se cancelan al pausar la Activity. No se despierta el dispositivo para consultar versiones; no es push.
- Los avisos automáticos requieren preferencia habilitada, permiso de notificación (API 33+), notificaciones habilitadas, canal no bloqueado (API 26+), conexión a Internet, modo de ahorro desactivado y batería superior al 15 %; capacidad desconocida se considera no elegible. Se evalúa antes de consultar y antes de mostrar/postear. No hay condición WorkManager BatteryNotLow porque no existe trabajo programado. Desactivar avisos o denegar permiso cancela/evita el aviso automático; la búsqueda manual en primer plano sigue disponible.
- Una comprobación de metadatos HTTPS a GitHub con límites de tamaño/tiempo y sin redirecciones conserva una caché y throttle de seis horas entre sesiones. Los fallos esperan el siguiente intento elegible; la búsqueda manual es explícita y puede saltar el límite. No se realiza ninguna consulta si la Activity no está RESUMED.
- Solo build no Debug con APP_OFFICIAL_RELEASE=true y propiedades de versión coherentes y variables de firma presentes. El workflow de producción establece esta propiedad únicamente en su trabajo de firma; es una convención controlada, no una atestación criptográfica. Las APK privadas no la reciben.
- Solo release publicado y estable, URL y tag canónicos, assets APK y SHA-256 no vacíos, y marcador de paquete exacto en las notas: `<!-- openradio-package:studio.latanvillegas.openradio -->`. El workflow exige firma histórica v1.0.2 antes y después de compilar, verifica package/version y alineación ZIP de 16 KiB y PT_LOAD de bibliotecas ELF64 antes de publicar; las pruebas físicas de 16 KiB son independientes. La aplicación no descarga el APK ni verifica su firma; el usuario abre la página de release.
- Notificación desde la Activity RESUMED como máximo una vez por versionCode, mediante marca persistente antes de publicar el aviso; una cancelación/revocación durante el envío puede perder el aviso, sin duplicados. Omitir cancela el aviso. Los avisos ya publicados pueden permanecer visibles en la bandeja; el indicador visual puede seguir disponible sin volver a emitir notificaciones.
- Los gestores de tienda y gestores nombrados desconocidos quedan delegados, incluido Obtainium. El instalador nulo o instaladores del sistema/ADB se tratan como distribución directa; no prueba origen criptográficamente. No se redirige a otra tienda ni se automatiza instalación.
- No se solicita permiso de instalación, no se distribuyen tokens FCM ni se introducen servicios push, backend propio o claves adicionales.

## Procedimiento de release (HOLD hasta autorización)

Estado al 2026-12-15: CI del candidato `ea44120` aprobado (227/227), APK privada v1.0.3 validada y funcionamiento confirmado por el titular. Estas evidencias no sustituyen las pruebas de actualización positiva, migración de todos los datos, firma oficial ni ejecución física con páginas de 16 KiB. La referencia histórica coincide con el certificado actual de producción: [comprobación aislada del certificado](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49504826736) (SUCCESS). La operación de firma oficial todavía no se ha ejecutado. Véase [Release Readiness v1.0.3](RELEASE_READINESS_V1.0.3.md).

1. Aprobar código, CI y prueba física privada de la nueva identidad, incluidos permisos, cancelación al salir de primer plano, ahorro de batería y recuperación de errores. La APK privada debe demostrar exclusión de consultas de producción. Para pruebas positivas usar tests/entorno controlado, no publicar un release falso.
2. Confirmar migración de Orion/Izzy, continuidad de certificado oficial, licencias y disponibilidad de versión para cada canal. Usar changelogs bilingües de v1.0.3 (1000003) y avisar que el paquete anterior no se actualiza directamente; no confundir la APK de v1.0.2 con la identidad nueva.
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

La sincronización de catálogos es independiente de las comprobaciones locales. No se promete actualización simultánea ni se sube ninguna APK privada a un canal externo.

## Validación requerida

- Tests de parser (draft/prerelease, URL, assets, marcador de paquete y estado publicado), build flags, gestores, throttle y deduplicación persistente.
- CI sin APK, auditoría del grafo runtime y ausencia de androidx.work (incluidas transitivas), revisión de Manifest merger y validación física de avisos positivos/negativos con fixtures. La SCA del candidato anterior con WorkManager (404 coordenadas, cero coincidencias OSV) no acredita el grafo posterior a su retirada.
- Revisar exportación/importación y coexistencia antes de promoción. Validar API 24–37 según disponibilidad, permiso denegado en Android 13+, batería baja/ahorro de energía y que bloquear pantalla, cambiar de app o cerrar la Activity no origina consultas de actualización; verificar cancelación en curso. Las tiendas pueden programar sus propios trabajos fuera de OpenRadio.
