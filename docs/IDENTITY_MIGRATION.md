# Migración de identidad Android — OpenRadio

Decisión del titular: adoptar el dominio inverso de https://latanvillegas.studio/ como identidad permanente de OpenRadio.

| Concepto | Identidad |
| --- | --- |
| Identificador y namespace del candidato | `studio.latanvillegas.openradio` |
| Identificador anterior (registro histórico únicamente) | `com.aistudio.radiosenvivo.pxtrkz` |
| Fuente oficial | https://github.com/latanvillegas/Radio-Escucha |
| Última release pública al preparar la migración | v1.0.2 |
| Firma | Conservar la clave oficial; referencia SHA-256 del certificado histórico: `92758685b8b37bcf12d40672c9e3e7d4e3c315da867e4b02c8abe2f0e78a783b` |
| Estado | Base f715996 integrada en main; candidato de código `ea4412038346efd361242b46bb3ca188742619a0` en dev, CI 227/227 y prueba física privada aprobada por el titular el 2026-12-15. v1.0.3 aún no publicada; certificado oficial actual verificado mediante [comprobación aislada del certificado](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49504826736); integración fast-forward autorizada, publicación todavía no autorizada. |

## Alcance y conservación

Se trasladan los paquetes Kotlin main, test y androidTest al nuevo namespace, con imports, rutas de scripts, reglas R8 y componentes del Manifest. FileProvider conserva la autoridad dinámica basada en applicationId. No se pretende alterar lógica de reproducción, metadatos, UI, recursos Android, traducciones, versiones de dependencias, SDK ni workflows. Los materiales heredados fuera del árbol Android se conservan byte a byte en `docs/archive/legacy-import/`, incluida la metadata histórica del entorno de origen (no es configuración Android activa). El historial Git y las atribuciones no se reescriben; la migración no cambia la procedencia real del código ni la política de IzzyOnDroid.

## Transición de instalaciones

Android considera ambos identificadores aplicaciones distintas, aun con el mismo certificado. Pueden coexistir; no hay actualización directa ni acceso automático al almacenamiento privado anterior. Antes de retirar la antigua, exportar preferencias y estaciones/favoritos mediante mecanismos soportados, instalar el nuevo paquete e importar y verificar. No prometer transferencia de historial, bases Room, credenciales o backups del sistema sin pruebas específicas. El titular decide cuándo retirar la instalación antigua.

## Transición de distribución

- Conservar v1.0.0–v1.0.2 y sus tags/activos. No usar sus APK como prueba del paquete nuevo.
- Orion #3187 confirma solo la inclusión anterior; coordinar la nueva identidad con el mantenedor y comprobar cómo su catálogo sigue Releases. IzzyOnDroid #930 sigue sin respuesta verificada; no duplicar ni declarar aprobación.
- Antes de publicar un nuevo Release, evaluar cómo reaccionan los clientes de actualización de la identidad anterior y avisar claramente en el changelog. No asumir que la actualización automática instala el nuevo paquete.
- Registrar el nuevo applicationId con el certificado de producción en Android Developer Console cuando corresponda; no registrar una clave temporal ni borrar registros anteriores. Verificar elegibilidad de la cuenta limitada.
- La APK privada v1.0.3 del candidato `ea44120` (run [49497857162](https://github.com/latanvillegas/Radio-Escucha-private-validation-f282606/actions/runs/49497857162), acceso privado) pasó las verificaciones de firma temporal, SHA-256 y alineación ZIP/ELF de 16 KiB; el titular confirmó su funcionamiento. No acredita continuidad de la firma de producción, migración completa del historial ni ejecución en un dispositivo con páginas de 16 KiB. Conservar exportaciones y verificar importación y coexistencia antes de retirar v1.0.2. Consultar [Release Readiness v1.0.3](RELEASE_READINESS_V1.0.3.md). La integración y publicación requieren autorizaciones separadas.
