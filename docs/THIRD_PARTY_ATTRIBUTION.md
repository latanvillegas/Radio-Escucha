# Licencias, atribuciones y procedencia — OpenRadio

Fecha de corte: 2026-12-13. Alcance: documentación, no dictamen legal ni certificación FOSS.

## Código original

[LICENSE](../LICENSE) declara MIT, copyright 2026 OpenRadio contributors. Conservar íntegramente el aviso de copyright y licencia al redistribuir código original o porciones sustanciales. No extender MIT a código, marcas, datos o contenido de terceros.

## Inventario runtime y evidencia

Se revisó el ZIP de auditoría de dependencias del candidato Android `305578a97fe4c0a2f4e2a3df84d597f04ff4c3eb`, cuyo código y dependencias Android son idénticos a `3296f7295f449c4448bcab21c0a6843c3eaf7537` (el siguiente commit solo cambió el instalador de tienda). SHA-256 del ZIP: `fe81a15463784d4900145573d3b098aadc5ad50477dc62a8d3c85735d117b693`; CRC sin error. Fuente: inventory.json, POMs y grafo del informe privado; conservar el informe original fuera de Git.

| Resultado en releaseRuntimeClasspath | Coordenadas |
| --- | ---: |
| Total | 179 |
| Apache-2.0 declarada directamente (variantes de nomenclatura) | 175 |
| BSD-3-Clause declarada directamente | 1 |
| Sin declaración directa en POM | 3 |

El inventario de 398 coordenadas de todos los ámbitos tiene 367 declaraciones directas; no equivale a 398 bibliotecas incorporadas en la APK. Las pruebas, buildscript, KSP y herramientas de tienda no deben confundirse con runtime. El inventario tampoco certifica el conjunto exacto de clases/recursos retenidos por R8.

| Artefacto sin licencia directa en POM | Evidencia de origen relacionada |
| --- | --- |
| com.google.guava:failureaccess:1.0.3 | Parent Android 33.4.0; [POM de código fuente v33.4.0](https://github.com/google/guava/blob/v33.4.0/pom.xml), declara Apache-2.0 |
| com.google.guava:guava:33.7.2-android | Parent Android 33.7.2; [POM de código fuente v33.7.2](https://github.com/google/guava/blob/v33.7.2/pom.xml), declara Apache-2.0 |
| com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava | Parent Android 26.0; [POM de código fuente v26.0](https://github.com/google/guava/blob/v26.0/pom.xml), declara Apache-2.0 |

Se han leído los tres POM fuente upstream, cuyos parent se identifican como variantes JRE. Es evidencia corroborativa, no verificación del POM parent Android publicado ni del contenido binario de cada artefacto. No declarar resuelta la herencia exacta hasta comprobar los parent Android y notices en artefactos distribuidos.

Familias principales: AndroidX (Compose, Lifecycle, Room, Navigation, DataStore, Media3, SQLite y otras); JetBrains Kotlin/kotlinx; Coil; Square Retrofit/OkHttp/Okio/Moshi; Google Guava, Accompanist, Error Prone y J2ObjC; Caverock; JSpecify. Para atribuir cada versión exacta usar inventario de POMs y revisar sus avisos; no deducir la licencia de un artefacto solo por grupo.

Referencias de textos: https://www.apache.org/licenses/LICENSE-2.0 ; https://opensource.org/license/bsd-3-clause . Los enlaces no sustituyen los textos y avisos que deban acompañar la distribución.

## Recursos y servicios externos

| Recurso | Tratamiento y obligación pendiente |
| --- | --- |
| Icono OpenRadio | Vector de launcher y PNG del repositorio; conservar autoría y originales, confirmar procedencia |
| Capturas Fastlane | Capturas de la app; pueden incluir marcas de radios y carátulas; verificar autorización para material promocional |
| RadioBrowser, SomaFM, iHeartRadio, FMStream | Revisar condiciones de API, atribución, marcas, territorios y redistribución de datos; no presumir derecho por acceso técnico |
| URLs y emisiones de terceros | Derechos de emisora, autor y titulares musicales permanecen con ellos; no afirmar propiedad o licencia universal |
| iTunes, MusicBrainz, AzuraCast público | Revisar condiciones y atribuciones aplicables a metadatos/portadas y a cada servicio; no otorgar licencia sobre carátulas |
| wsrv.nl y Google S2 | Servicios auxiliares de imagen; revisar condiciones, privacidad y atribución; no confundir uso de servicio con dependencia FOSS |
| ipapi.co, ipwho.is | Detección IP a petición del usuario; revisar términos y privacidad |
| GitHub y paquetes de idioma | Revisar procedencia de contribuciones y licencia de contenidos; conservar avisos aplicables |

## Gates obligatorios antes de distribución

- Enumerar artefactos exactos retenidos en APK/AAR/JAR/native; obtener LICENSE, NOTICE, copyrights, recursos y versiones desde cada upstream; validar obligaciones Apache-2.0 (incluidos NOTICE cuando existan) y BSD-3-Clause.
- Revisar procedencia de código original, contribuciones, código asistido/generado por IA y cualquier recurso copiado. No afirmar ausencia de IA ni FOSS integral sin evidencia. IzzyOnDroid tiene restricciones explícitas: https://izzyondroid.org/docs/general/AppInclusionPolicy/ .
- Verificar permisos de uso de imágenes, directorios, marcas y emisiones para países y fichas previstos. No publicar datos personales o credenciales.
- Confirmar si hacen falta avisos accesibles dentro del APK o empaquetados junto a la distribución; cualquier cambio de código/recursos requiere aprobación y nueva validación.
- Para F-Droid, preparar receta fuente y verificar reproducibilidad, licencias y política de inclusión: https://f-droid.org/en/docs/Inclusion_Policy/ .
- La consulta OSV sin coincidencias no demuestra cumplimiento de licencias, procedencia o inexistencia de vulnerabilidades.

Estado: inventario documental revisado y brechas identificadas; **atribución integral y autorización de derechos pendientes**, no declarar auditoría legal cerrada. Política de datos: [PRIVACY.md](PRIVACY.md).

## Actualización: evidencia documental del runtime a23e8c5

Se reutilizó el ZIP SCA del commit `a23e8c59377151b1c85d2331fb2abe124fe11e46` (SHA-256 `1d19df6b166f58f4f9e9aa98674ce34f6429f4472211ae23e1f109b9b14e8f7b`). El candidato `b5858d1c83d5bec71298fa81438afce94cd576fd` no cambió las dependencias. La tarea privada de recopilación documental 49137213244, sin Gradle, SCA/OSV ni APK, recuperó 172 binarios convencionales y 171 archivos de fuentes de las 179 coordenadas. Siete POM son metadatos. El artefacto vacío de ListenableFuture no publicó sources.jar. Se confirmaron las tres declaraciones Apache-2.0 por herencia de los POM padre exactos de Guava. No se detectaron errores de lectura de archivos.

El ZIP de evidencia documental tiene SHA-256 `722b4be85266d7c3a79616cafdfa2c285a08283a3c8631aa761340e41fbc2a6a`; sus textos y reportes fueron verificados después de descargarlo. El recolector confundió cinco archivos fuente `Copyright.kt` de iconos Compose con textos legales: se excluyó su código de la distribución de avisos y se conservaron sus encabezados de copyright. Resultado depurado: 116 coordenadas con archivos legales recuperados, 56 publicaciones binarias sin archivo legal independiente identificado; se conservaron los encabezados de fuentes y se añadieron textos upstream exactos de los proyectos indicados en NOTICE.txt. No se encontraron archivos NOTICE en los binarios/fuentes inspeccionados; esto no prueba que no existan otros avisos aplicables en upstream. El NOTICE de Kotlin encontrado está destinado específicamente al compilador y no se ha incluido como licencia runtime.

La fuente única de los avisos accesibles sin conexión es [app/src/main/assets/third_party/](../app/src/main/assets/third_party/), disponible también desde Ajustes → Acerca de → Licencias de software. Incluye inventario de 179 coordenadas, copyrights agrupados por familia, MIT original, Apache-2.0 completo, BSD-3-Clause exacto de DataStore y textos upstream adicionales. El archivo BSD reempaquetado no tiene encabezado de copyright; se incluye además el LICENSE del proyecto Protobuf en un commit identificado como referencia corroborativa, sin certificar su correspondencia con la versión exacta reempaquetada. No se han agregado licencias de herramientas exclusivas de CI ni dependencias nuevas.

**Pendiente de cierre:** comprobar la versión fuente exacta del Protobuf reempaquetado y los avisos adicionales que puedan corresponder a los componentes embebidos o retenidos por R8, incluidos los repositorios upstream declarados en los POM de OkHttp/Okio; confirmar alcance de los avisos de componentes de Kotlin y de otras bibliotecas sin archivos legales separados, procedencia de recursos y derechos de servicios externos. La implementación de acceso offline y la cobertura documental no constituyen autorización de distribución ni certificación legal. Mantener RELEASE HOLD hasta cerrar estos puntos y verificar el empaquetado en la siguiente APK expresamente autorizada.
