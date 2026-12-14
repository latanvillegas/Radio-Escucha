# OpenRadio — Registro de servicios externos, fuentes y derechos

Fecha de revisión: 2026-12-13. Código de referencia: `bd5a8f353567e4d3506b5c16341d8864fd26e9b2`.
Alcance: inventario documental de integraciones existentes, no autorización de uso ni dictamen legal. Las integraciones se conservan sin cambios por decisión del mantenedor. Las restricciones identificadas permanecen abiertas; documentarlas no equivale a subsanarlas. Los términos pueden variar y deben contrastarse antes de distribuir una versión oficial. La licencia MIT de OpenRadio no se extiende a datos, marcas, carátulas, emisiones o servicios de terceros.

## Directorios y reproducción

| Proveedor / endpoint | Finalidad y datos enviados | Condiciones y fuentes públicas | Derechos / estado de revisión |
| --- | --- | --- | --- |
| RadioBrowser — de1/fi1/at1.api.radio-browser.info | Búsqueda de emisoras, filtros, popularidad, recuperación de logos por nombre público; IP y parámetros de búsqueda | [API](https://api.radio-browser.info/), [licencia de datos](https://www.radio-browser.info/) | Datos del directorio en dominio público según el proveedor; User-Agent identificable existente. No transfiere derechos sobre emisiones, marcas ni imágenes. |
| SomaFM — api.somafm.com/channels.json e ice1.somafm.com | Catálogo y reproducción; IP y solicitudes | [Términos](https://somafm.com/legal/tos.html), [privacidad](https://somafm.com/legal/privacy.html) | Términos actualizados 2026-09-04 limitan integraciones independientes de terceros incluso no comerciales. No se ha acreditado excepción o autorización para OpenRadio. Restricción abierta. |
| iHeartRadio — api.iheart.com/api/v2/content/liveStations | Búsqueda, logos y URLs de emisoras; IP y palabras clave | [Términos](https://www.iheart.com/content/terms-of-use/) | No se ha acreditado permiso específico para la integración directa ni la construcción de URLs de reproducción. Restricciones territoriales y derechos de operadores pendientes. |
| FMStream — fmstream.org/index.php | Búsqueda JSON; IP y palabras clave | [API y condiciones](https://fmstream.org/api.htm) | La documentación exige identificar fmstream.org como fuente y enlazarlo visiblemente desde la pantalla principal. Cumplimiento de esa obligación no acreditado; condiciones completas pendientes. Este registro no sustituye la atribución visible solicitada. |
| Catálogo local y Curadas | Registros incluidos en el código; sin consulta remota para la selección del catálogo; conexión al reproducir o cargar imágenes | [RadioRepository.kt](../app/src/main/java/studio/latanvillegas/openradio/data/RadioRepository.kt), [MultiSourceRadioApi.kt](../app/src/main/java/studio/latanvillegas/openradio/data/MultiSourceRadioApi.kt), [DiscoverSearchSource.kt](../app/src/main/java/studio/latanvillegas/openradio/data/DiscoverSearchSource.kt) | 74 registros del catálogo base y 24 adicionales en dos listas estáticas. El nombre de una lista no acredita su procedencia; autorización de cada URL, logo y recopilación pendiente. No asumir que GitHub o FMStream licencian los registros estáticos por su nombre. |
| Operadores de emisoras y CDN de audio | Conexión directa de reproducción, incluidas URLs añadidas por usuarios; IP y metadatos de conexión | Sitio y condiciones de cada operador de la emisora | Derechos de emisión, música, publicidad, marcas y territorios corresponden a sus titulares. Una URL pública no demuestra permiso de redistribución. Se detectó una URL firmada temporal en el catálogo, sin reproducir su token aquí. |

## Metadatos y carátulas

| Proveedor / endpoint | Finalidad y datos enviados | Condiciones y fuentes públicas | Derechos / estado de revisión |
| --- | --- | --- | --- |
| Apple iTunes Search — itunes.apple.com/search | Artista/título, álbum y carátula; IP y término de búsqueda | [Documentación y condiciones promocionales](https://developer.apple.com/library/archive/documentation/AudioVideo/Conceptual/iTuneSearchAPI/) | Las carátulas promocionales están sujetas a finalidad promocional y enlace/badge correspondiente. No se ha acreditado que la presentación actual satisfaga las condiciones. La API y las imágenes no son una licencia de redistribución universal. |
| MusicBrainz — musicbrainz.org/ws/2/recording | Consulta de artista y título para álbum; IP | [API](https://musicbrainz.org/doc/MusicBrainz_API), [rate limiting](https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting), [licencias](https://musicbrainz.org/doc/About/Data_License) | Datos principales CC0; suplementarios CC BY-NC-SA 3.0. API gratuita para uso no comercial, uso comercial sujeto a plan/permiso. Código con User-Agent, intervalo de 1100 ms y espera de 60 s para 429/503. No confundir la licencia del dato con acceso al servicio. |
| AzuraCast — host público de la emisora /api/nowplaying/{station} | Enriquecimiento de información de canción en emisoras compatibles; IP y identificador de estación | [Now Playing API](https://azuracast.com/docs/developers/now-playing-data/), [API](https://azuracast.com/docs/developers/apis/) | API pública documentada; términos de cada operador y derechos de metadatos/artwork independientes. No acredita autorización para cada servidor. |

## Imágenes y logos

| Proveedor / origen | Finalidad y datos enviados | Condiciones y fuentes públicas | Derechos / estado de revisión |
| --- | --- | --- | --- |
| wsrv.nl | Transformación/caché de URL pública de imagen elegible; IP y URL, parámetros permitidos | [Documentación](https://wsrv.nl/docs/), [FAQ](https://wsrv.nl/faq/), [privacidad](https://github.com/weserv/images/blob/5.x/Privacy-Policy.md) | Servicio ofrecido para uso de terceros; no concede licencia sobre imágenes de origen. Retención exacta de cada solicitud no controlada por OpenRadio. |
| Google S2 — www.google.com/s2/favicons | Recuperación de favicon por dominio público; IP y dominio | [Servicio en uso](https://www.google.com/s2/favicons), [privacidad de Google](https://policies.google.com/privacy) | No se identificó contrato público específico para este endpoint. Permiso de uso, disponibilidad y derechos de iconos pendientes. |
| Hosts de logos y carátulas | Descarga directa de imágenes explícitas; IP y URL | Sitios de los respectivos operadores; referencias en el catálogo y metadatos del proveedor | No hay permiso general acreditado. El cliente actualmente añade User-Agent/Referer y reintenta ante 403/406; su compatibilidad con las políticas de cada host queda abierta. |

En el catálogo base de 74 emisoras, se identificaron 41 URLs de www.estacionesfm.com, 12 de myTuner (static.mytuner.mobi y static2.mytuner.mobi), 4 de cdn.instant.audio, 3 de play.emisorasperu.com, 2 de cdn.radoxo.com y 12 de otros hosts. Son conteos de referencias en código, no imágenes descargadas ni licencias verificadas. Los nombres y logos permanecen bajo los derechos de sus titulares. La procedencia individual y las capturas promocionales requieren evidencia separada.

## Geolocalización y servicios del proyecto

| Proveedor / endpoint | Finalidad y datos enviados | Condiciones y fuentes públicas | Derechos / estado de revisión |
| --- | --- | --- | --- |
| ipapi.co — /json/ | Detección IP solicitada por el usuario; IP pública, respuesta de ubicación aproximada | [Condiciones](https://ipapi.co/terms/), [planes](https://ipapi.co/pricing/), [FAQ](https://ipapi.co/faq/) | El plan gratuito se ofrece para prueba/evaluación, no para despliegue productivo. No se ha acreditado plan de producción. Integración permanece sin cambios. |
| ipwho.is — / | Alternativa ante fallo o país vacío del proveedor primario; IP pública y ubicación aproximada | [Condiciones](https://ipwhois.io/terms), [privacidad](https://ipwhois.io/privacy), [planes](https://ipwhois.io/pricing), [documentación](https://ipwhois.io/documentation) | El proveedor anuncia uso comercial en Free, con 1000 solicitudes por día por IP cliente. Revisar restricciones de datos y términos aplicables; no se certifica autorización universal. |
| GitHub — raw.githubusercontent.com | Catálogo/descarga de idiomas por acción explícita; IP y ruta del archivo | [Términos](https://docs.github.com/en/site-policy/github-terms/github-terms-of-service), [privacidad](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement), [repositorio OpenRadio](https://github.com/latanvillegas/Radio-Escucha) | Licencia y procedencia de cada contribución de idioma separadas de las condiciones de hosting. |
| GitHub — api.github.com y navegador de GitHub | Consulta de releases solo para builds oficiales elegibles en primer plano; borradores de incidencias por acción del usuario | [Términos](https://docs.github.com/en/site-policy/github-terms/github-terms-of-service), [privacidad](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement) | No enviar incidencias automáticamente ni publicar datos privados; condiciones y límites del servicio aplicables. Builds privadas excluidas de comprobaciones oficiales. |

| PayPal — www.paypal.com (navegador externo) | Apoyo voluntario de importe elegido por el usuario; enlace estático y apertura explícita, sin datos de emisoras ni pagos procesados por OpenRadio | [Botón de contribución](https://www.paypal.com/donate/buttons), [privacidad](https://www.paypal.com/privacy), [política de pagos de Google Play](https://support.google.com/googleplay/android-developer/answer/10281818) | Sin beneficios digitales, sin SDK. Confirmar que la cuenta receptora admite contribuciones y las condiciones/comisiones y reglas de cada canal antes de publicar. No se afirma cumplimiento universal de tiendas. |

## Mantenimiento y criterios pendientes

- Registrar por proveedor el titular, URL oficial de términos, fecha de revisión, finalidad, datos compartidos, licencia de datos, obligaciones de atribución, alcance territorial, restricciones y evidencia de permiso cuando exista.
- Diferenciar permiso de API, licencia de datos, marcas, imágenes y derechos de emisión. No clasificar como autorizado un servicio únicamente por su accesibilidad.
- Revisar cambios de condiciones antes de una release, sin consultas automáticas nuevas desde la aplicación.
- Conservar evidencias de permisos y términos por versión sin incluir credenciales, tokens ni datos personales.
- Los pendientes de SomaFM, iHeartRadio, FMStream, Apple, ipapi.co, Google S2, imágenes de terceros y URLs temporales no quedan resueltos por este documento. No se han aplicado cambios funcionales para abordarlos.
- Contacto privado del responsable, declaraciones específicas de tiendas y autorización integral de derechos pendientes de revisión del mantenedor.

Véanse [política de privacidad](PRIVACY.md) y [atribución de software](THIRD_PARTY_ATTRIBUTION.md). Estado: registro documental incorporado; revisión de derechos abierta.
