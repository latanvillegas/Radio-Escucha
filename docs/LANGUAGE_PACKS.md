# OpenRadio external language packs

OpenRadio includes Spanish, English, Portuguese, French and Italian. External packs are optional local JSON data; no translation provider, APK update, storage permission or Internet access is required.

## Download a ready-made pack

Browse the [public language catalog](../languages/README.md), or open the downloadable catalog from Settings > General > Language packs. Choose an entry to download its JSON directly, check the SHA-256 verification and preview, then install or update. Manual import and template export remain available. Network access is explicit; no automatic downloads, polling or translation services are used. The catalog uses a fixed HTTPS origin with redirects disabled and bounded responses. Installed files are available offline.

## Create and install a pack

1. Open Settings > General > Language packs.
2. Export the template (English source strings).
3. Edit the metadata and translated values in a UTF-8 text editor. Keep all resource keys and positional format arguments unchanged.
4. Import the JSON file, review its name, direction, author and coverage, then choose Install and apply.
5. Export, update, activate or remove installed packs from the same screen. Selecting a built-in language disables the active pack without deleting it.

Example (partial translation):

```json
{
  "schema_version": 1,
  "language_code": "de",
  "language_name": "Deutsch",
  "direction": "ltr",
  "author": "Community",
  "translations": {
    "ui_ajustes": "Einstellungen",
    "ui_inicio": "Startseite",
    "ui_biblioteca": "Bibliothek",
    "favorites_count": "Favoriten (%1$d)"
  }
}
```

## Format contract

- Schema version: integer 1. Language code: valid BCP 47 language tag, e.g. de, zh-Hant, qu-PE, ar.
- direction: ltr or rtl. author is optional; translations must contain at least one known resource key.
- Use the exported template as the current resource catalog. Do not invent keys. Unknown and duplicate keys are rejected.
- Preserve exact positional format arguments (for example %1$d and %2$s); order may change. Use %% for a literal percent in a formatted string.
- Only plain text is rendered. JSON is never executed or loaded as Android resources.
- Files must be UTF-8, at most 256 KiB; at most 100 packs can be installed. Translated values must not exceed 4096 characters.
- Missing keys fall back to the currently selected built-in language; Android handles its normal system-language fallback. The 65 settings-only extension strings use a bundled translation layer for the active pack's locale before native fallback. This layer does not extend the v1 JSON contract or its current 323-key coverage counter.
- Importing the same canonical language code replaces that pack after confirmation. Files are written atomically inside the private app directory.
- The layout direction is applied to Compose UI. OS-owned text (permission dialogs, launcher labels, system notification controls), station names, song metadata and third-party content are not translated by the packs.
- Reset settings disables the active pack and returns to the system language; installed packs, stations, favorites, history and audio profiles remain stored.

## Maintenance

When adding resource strings, update LanguagePackCatalog and its format signature map. The language catalog check in scripts/tests verifies parity against English resources and the built-in locale sets.

## Remote catalog versioning

The v1 JSON transport schema is unchanged. The active resource template contains 323 keys. Existing catalog payloads retain 319 keys for compatibility; the new Perla Rosé and voluntary support labels use built-in fallback until compatible packs are prepared. The first catalog-enabled app supported 319 keys. The previous 310-key template is preserved in `languages/schema-v1-310-template.json`; older builds with manual import only should use `language-packs/` for compatible downloads. The remote index `languages/catalog-v1.json` contains canonical BCP 47 code, display name, filename, byte count, SHA-256 and translated-string count. Run `python3 scripts/generate_language_catalog.py` after adding or modifying a compatible pack. Commit the index and pack together. A compatible new language does not require an APK rebuild. Missing app keys fall back to the built-in language. Do not publish future keys that the installed catalog-enabled app cannot parse; incompatible additions require a new catalog schema. SHA-256 verifies consistency with the HTTPS catalog, not an independent digital signature. Test builds use the dev branch; official non-debug releases use main. Their cached catalogs are isolated by branch. A failed network request or invalid remote catalog may recover the last validated catalog for the same branch. Before publishing a release, promote the compatible catalog to main through the reviewed release process.

## Settings extension translations

The built-in translation layer is keyed by the active pack locale and Android resource IDs. It is offline, has no additional network requests, and leaves the public v1 JSON files and SHA-256 receipts unchanged. All 45 external locales now have 65 non-empty draft extension strings (including Aymara, Quechua Peru and Guarani). Missing entries for unsupported locales still fall back to the built-in language. The five native locales use their existing localized Android resources. These translations require linguistic review before a production release.
