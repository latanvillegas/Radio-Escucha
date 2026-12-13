import json
import hashlib
import importlib.util
import pathlib
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
CATALOG = ROOT / "app/src/main/java/studio/latanvillegas/openradio/data/LanguagePackCatalog.kt"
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
                self.assertTrue(set(pack["translations"]) <= set(english))
                for key, value in pack["translations"].items():
                    self.assertTrue(value.strip(), key)
                    self.assertEqual(sorted(FORMAT.findall(english[key])), sorted(FORMAT.findall(value)), key)

    def test_remote_catalog_matches_actual_payloads_and_current_contract(self):
        directory = ROOT / "languages"
        spec = importlib.util.spec_from_file_location("generate_language_catalog", ROOT / "scripts/generate_language_catalog.py")
        generator = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(generator)
        stored = json.loads((directory / "catalog-v1.json").read_text(encoding="utf-8"))
        self.assertEqual(generator.build_catalog(directory), stored)
        self.assertGreaterEqual(len(stored["packs"]), 50)
        current = self.resources("values-en")
        frozen = json.loads((directory / "openradio-language-template.json").read_text(encoding="utf-8"))["translations"]
        self.assertEqual(set(frozen), set(current))
        legacy = json.loads((directory / "schema-v1-310-template.json").read_text(encoding="utf-8"))["translations"]
        self.assertEqual(310, len(legacy))
        self.assertTrue(set(legacy) <= set(frozen))
        for entry in stored["packs"]:
            raw = (directory / entry["file"]).read_bytes()
            self.assertEqual(entry["sha256"], hashlib.sha256(raw).hexdigest())
            self.assertEqual(entry["bytes"], len(raw))
            pack = json.loads(raw)
            self.assertEqual(entry["strings"], len(pack["translations"]))
            self.assertTrue(set(pack["translations"]) <= set(frozen))
            for key, value in pack["translations"].items():
                self.assertEqual(sorted(FORMAT.findall(current[key])), sorted(FORMAT.findall(value)), key)


if __name__ == "__main__":
    unittest.main()
