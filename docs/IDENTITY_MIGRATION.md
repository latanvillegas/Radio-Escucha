# Migración de identidad Android — OpenRadio

Decisión del titular: adoptar el dominio inverso de https://latanvillegas.studio/ como identidad permanente de OpenRadio.

| Concepto | Identidad |
| --- | --- |
| Identificador y namespace del candidato | `studio.latanvillegas.openradio` |
| Identificador anterior (registro histórico únicamente) | `com.aistudio.radiosenvivo.pxtrkz` |
| Fuente oficial | https://github.com/latanvillegas/Radio-Escucha |
| Última release pública al preparar la migración | v1.0.2 |
| Firma | Conservar la clave oficial; no se ha firmado una nueva APK |
| Estado | dev, validación pendiente; no publicado |

## Alcance y conservación

Se trasladan los paquetes Kotlin main, test y androidTest al nuevo namespace, con imports, rutas de scripts, reglas R8 y componentes del Manifest. FileProvider conserva la autoridad dinámica basada en applicationId. No se pretende alterar lógica de reproducción, metadatos, UI, recursos Android, traducciones, versiones de dependencias, SDK ni workflows. Los materiales heredados fuera del árbol Android se conservan byte a byte en `docs/archive/legacy-import/`, incluida la metadata histórica del entorno de origen (no es configuración Android activa). El historial Git y las atribuciones no se reescriben; la migración no cambia la procedencia real del código ni la política de IzzyOnDroid.

## Transición de instalaciones

Android considera ambos identificadores aplicaciones distintas, aun con el mismo certificado. Pueden coexistir; no hay actualización directa ni acceso automático al almacenamiento privado anterior. Antes de retirar la antigua, exportar preferencias y estaciones/favoritos mediante mecanismos soportados, instalar el nuevo paquete e importar y verificar. No prometer transferencia de historial, bases Room, credenciales o backups del sistema sin pruebas específicas. El titular decide cuándo retirar la instalación antigua.

## Transición de distribución

- Conservar v1.0.0–v1.0.2 y sus tags/activos. No usar sus APK como prueba del paquete nuevo.
- Orion #3187 confirma solo la inclusión anterior; coordinar la nueva identidad con el mantenedor y comprobar cómo su catálogo sigue Releases. IzzyOnDroid #930 sigue sin respuesta verificada; no duplicar ni declarar aprobación.
- Antes de publicar un nuevo Release, evaluar cómo reaccionan los clientes de actualización de la identidad anterior y avisar claramente en el changelog. No asumir que la actualización automática instala el nuevo paquete.
- Registrar el nuevo applicationId con el certificado de producción en Android Developer Console cuando corresponda; no registrar una clave temporal ni borrar registros anteriores. Verificar elegibilidad de la cuenta limitada.
- No distribuir ni registrar hasta verificar CI, nueva APK privada autorizada, instalación en paralelo, exportación/importación, compatibilidad y firma de producción. La compilación privada requiere autorización aparte.
