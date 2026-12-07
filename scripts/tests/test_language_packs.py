import json
import pathlib
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
CATALOG = ROOT / "app/src/main/java/com/example/data/LanguagePackCatalog.kt"
FORMAT = re.compile(r"%[1-9][0-9]*\$[dsf]")


class LanguagePackCatalogTest(unittest.TestCase):
    def resources(self, directory):
        entries = ET.parse(RES / directory / "strings.xml").getroot().findall("string")
        values = {entry.attrib["name"]: entry.text or "" for entry in entries}
        self.assertEqual(len(entries), len(values))
        return values

    def test_catalog_and_all_builtin_languages_have_same_keys_and_formats(self):
        english = self.resources("values-en")
        catalog = CATALOG.read_text(encoding="utf-8")
        keys = re.findall(r'"([a-z0-9_]+)" to R\.string\.([a-z0-9_]+)', catalog)
        self.assertEqual(len(keys), len(english))
        self.assertEqual(set(english), {name for name, resource in keys if name == resource})
        signatures = {}
        for key, raw in re.findall(r'"([a-z0-9_]+)" to listOf\(([^\n]*)\)', catalog):
            signatures[key] = sorted(FORMAT.findall(raw.replace("\\$", "$")))
        self.assertEqual(signatures, {key: sorted(FORMAT.findall(value)) for key, value in english.items() if FORMAT.search(value)})
        for directory in ("values", "values-es", "values-pt", "values-fr", "values-it"):
            with self.subTest(locale=directory):
                localized = self.resources(directory)
                self.assertEqual(set(english), set(localized))
                for key, value in english.items():
                    self.assertEqual(sorted(FORMAT.findall(value)), sorted(FORMAT.findall(localized[key])), key)

    def test_downloadable_packs_match_current_catalog(self):
        english = self.resources("values-en")
        directory = ROOT / "language-packs"
        packs = sorted(directory.glob("openradio-*.json"))
        self.assertTrue({"openradio-de.json", "openradio-language-template.json"}.issubset({p.name for p in packs}))
        for path in packs:
            with self.subTest(pack=path.name):
                self.assertLessEqual(path.stat().st_size, 256 * 1024)
                pack = json.loads(path.read_text(encoding="utf-8"))
                self.assertEqual(1, pack["schema_version"])
                self.assertIn(pack["direction"], ("ltr", "rtl"))
                self.assertEqual(set(english), set(pack["translations"]))
                for key, value in pack["translations"].items():
                    self.assertTrue(value.strip(), key)
                    self.assertEqual(sorted(FORMAT.findall(english[key])), sorted(FORMAT.findall(value)), key)


if __name__ == "__main__":
    unittest.main()
