# OpenRadio — Language catalog / Catálogo de idiomas

Open **Settings → General → Language packs → Downloadable catalog**. Choose a language, verify the preview and install. The app checks the file size and SHA-256 before parsing or installing it. Packages work offline after installation. To install manually, download a JSON file below and choose **Import JSON file**.

Abre **Ajustes → General → Paquetes de idioma → Catálogo descargable**. Selecciona un idioma, revisa la vista previa e instala. También puedes descargar el JSON desde esta tabla e importarlo manualmente.

| Language / Idioma | Coverage (v1) | Download |
| --- | ---: | --- |
| Deutsch (de) — community translation | 310/310 | [JSON](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-de.json) · [View](openradio-de.json) |
| English (en) — built-in reference | 310/310 | [JSON](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-en.json) · [View](openradio-en.json) |
| Español (es) — built-in reference | 310/310 | [JSON](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-es.json) · [View](openradio-es.json) |
| Français (fr) — built-in reference | 310/310 | [JSON](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-fr.json) · [View](openradio-fr.json) |
| Italiano (it) — built-in reference | 310/310 | [JSON](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-it.json) · [View](openradio-it.json) |
| Português (pt) — built-in reference | 310/310 | [JSON](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-pt.json) · [View](openradio-pt.json) |

[Machine-readable catalog](catalog-v1.json) · [Translation template](https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/dev/languages/openradio-language-template.json) · [Contribution guide](../docs/LANGUAGE_PACKS.md)

German is a machine-assisted initial translation without independent linguistic review. The other five packs mirror the built-in languages. Coverage is relative to the v1 frozen resource contract; newer app-only labels fall back to the native language. Android-owned texts and station metadata are not translated. No APK is required for adding another compatible language.

## Maintaining the catalog

Add a UTF-8 pack named `openradio-<lowercase BCP 47 tag>.json`, using only resource keys and format signatures from the v1 template. Partial translations are permitted. Run `python3 scripts/generate_language_catalog.py`, then commit the pack and generated catalog together. The catalog is fetched only when the user opens it. The old `language-packs/` paths remain available for compatibility.

Do not replace the v1 template or add newer app-specific resource keys to v1 packs: use a new catalog version for an incompatible resource schema. SHA-256 detects changed or corrupted bytes against the HTTPS-delivered catalog; it is not a digital signature or proof of authorship.
