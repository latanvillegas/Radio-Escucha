# OpenRadio external language packs

OpenRadio includes Spanish, English, Portuguese, French and Italian. External packs are optional local JSON data; no translation provider, APK update, storage permission or Internet access is required.

## Download a ready-made pack

Browse the [public language catalog](../language-packs/README.md) or choose Download languages in the app. Save the JSON file and import it through the native file picker. Only opening the catalog requires connectivity; no files are downloaded automatically.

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
- Missing keys fall back to the currently selected built-in language; Android handles its normal system-language fallback.
- Importing the same canonical language code replaces that pack after confirmation. Files are written atomically inside the private app directory.
- The layout direction is applied to Compose UI. OS-owned text (permission dialogs, launcher labels, system notification controls), station names, song metadata and third-party content are not translated by the packs.
- Reset settings disables the active pack and returns to the system language; installed packs, stations, favorites, history and audio profiles remain stored.

## Maintenance

When adding resource strings, update LanguagePackCatalog and its format signature map. The language catalog check in scripts/tests verifies parity against English resources and the built-in locale sets.
