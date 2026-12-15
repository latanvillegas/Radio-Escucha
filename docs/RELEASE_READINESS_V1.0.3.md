# OpenRadio v1.0.3 — Release readiness

Fecha: 2026-12-15 (Perú). Estado: CODE READY; CERTIFICATE VERIFIED; RELEASE HOLD. El titular autorizó el fast-forward de dev a main el 2026-12-15; no autorizó todavía compilación de producción ni publicación.

## Identidad y evidencias

- Candidato de código: `ea4412038346efd361242b46bb3ca188742619a0` (dev). Base main: `f715996279c0689c0486d9319d0120b5a6924b90`. Última release oficial: [v1.0.2](https://github.com/latanvillegas/Radio-Escucha/releases/tag/v1.0.2). Tag v1.0.3 no existente al comprobar.
- Versión prevista: 1.0.3 / 1000003; applicationId `studio.latanvillegas.openradio`; minSdk 24, targetSdk 35.
- [CI sin APK](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49496929687): BUILD SUCCESSFUL, 192 pruebas Android y 35 Python aprobadas, 0 fallos, 0 errores Lint, 172 warnings y 5 hints. Auditoría de dependencias y red aprobada en su alcance (no SDK de rastreo conocidos por el auditor; hosts de API e imágenes TLS-only). No equivale a una nueva SCA exhaustiva.
- Dos nuevas advertencias UseKtx en NotificationArtworkEncoding.kt (Bitmap.scale y createBitmap); recomendaciones de estilo, no defectos funcionales demostrados. No modificar el código validado únicamente por ellas.
- [Compilación privada](https://github.com/latanvillegas/Radio-Escucha-private-validation-f282606/actions/runs/49497857162) (acceso privado): un intento, una APK Release con APP_OFFICIAL_RELEASE=false, SHA-256 `77a4482016f1c666f1702be1236cf471dbfd8ddb988a6abf2f4189d406284307`; certificado temporal `3e17b21fd3a65035ac79ff91ce0ba1f04ec835884b770e476ae9aa7b5d83acf3`; ZIP_EXIT=0, ELF_EXIT=0 (arm64-v8a y x86_64). Evidencia R8 separada. No distribuir la APK privada.
- Prueba física: el titular informó que la APK funciona correctamente después de revisar las dos correcciones (Restablecer y carátula de notificaciones). No constituye un informe instrumentado por cada dispositivo, ni una prueba física de páginas de 16 KiB.
- Changelogs ES/EN en Fastlane para 1000003: migración de identidad, novedades acumuladas, búsqueda/filtros, notificaciones y reproductores.

## Firma oficial

La huella SHA-256 del certificado histórico, confirmada en el [log real de firma de v1.0.2](https://github.com/latanvillegas/Radio-Escucha/actions/runs/44788779647/job/136474078700), es:

`92758685b8b37bcf12d40672c9e3e7d4e3c315da867e4b02c8abe2f0e78a783b`

Coincide exactamente con PRODUCTION_CERT_SHA256 de scripts/verify_release_apk.py. El workflow build-apk.yml exige coincidencia del certificado extraído del keystore **antes de assembleRelease**, y verifica posteriormente firma del APK, identidad y alineación ZIP/ELF. El 2026-12-15 la [comprobación aislada del certificado](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49504826736) (run 49504826736, job 152404177198, commit 989c718) terminó SUCCESS: el certificado extraído dentro del runner del keystore actualmente configurado en GitHub Secrets coincide exactamente con la referencia histórica. El runner no generó APK, no publicó y no subió artefactos de secretos; se configuró eliminación de archivos temporales. No se verificó la contraseña de la clave privada ni se realizó una operación de firma. El workflow oficial deberá verificar ambas condiciones durante su ejecución autorizada. La firma temporal privada no demuestra continuidad de producción.

## Condiciones de transición

Android trata el package anterior `com.aistudio.radiosenvivo.pxtrkz` y el nuevo como aplicaciones distintas, incluso con igual certificado. Instalar por separado; exportar e importar favoritos, emisoras y ajustes compatibles antes de retirar la anterior. No garantizar historial completo, credenciales ni restauración de bases de datos. Ver [migración](IDENTITY_MIGRATION.md). No registrar certificado temporal en tiendas ni afirmar aceptación de la nueva identidad.

## Antes de publicar

1. Certificado de producción actual: verificado. Confirmar aceptación de la transición de identidad y cerrar las comprobaciones de migración pendientes según alcance.
2. Código del candidato ea44120 conservado byte a byte; el titular autorizó el fast-forward de dev a main. Verificar el resultado de integración y CI ordinaria de main antes de publicar.
3. Tras validar main, obtener autorización separada para activar un único ref de release v1.0.3. El workflow oficial firma y publica automáticamente; no activarlo como prueba.
4. Verificar APK oficial, identidad, versión, certificado, SHA-256 y alineación; conservar los activos y tags históricos. Comprobar comportamiento real de avisos oficiales y compatibilidad física de 16 KiB cuando haya dispositivo disponible. Distribución por tienda sujeta a aprobación independiente.

Esta actualización documental no modifica código de producción, recursos, tests, dependencias, scripts ni workflows y no requiere repetir la compilación privada.
