"""Frozen attribution evidence and offline viewer asset contract."""
import csv
import hashlib
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
ASSETS = ROOT / "app/src/main/assets/third_party"
EXPECTED = {
    "runtime-inventory.tsv": "ae19cc617cc587ea2e967770d748e7c6770968f8",
    "copyrights.txt": "a2103d98f3af2cc96240309d0bc11dbd8dd17c85",
    "Apache-2.0.txt": "d645695673349e3947e8e5ae42332d0ac3164cd7",
    "BSD-3-Clause.txt": "372122bb7e2e466a5d0c996c436a607096373740",
    "OpenRadio-MIT.txt": "b401751fc41dcde02e74bd260a602993216b06f7",
    "Coil-2.7.0-LICENSE.txt": "af738510b670834ab85e43db8fc3d977b31c3481",
    "Coroutines-1.11.0-LICENSE.txt": "9c308d958bf91eafe83f66106ca692ff414a4965",
    "AndroidSVG-1.4-LICENSE.txt": "2f6599bc6145a483121ce9d8f27731785dbd1ddd",
    "Java-annotations-23.0.0-LICENSE.txt": "4c4a741bfd6103cc173315b0c699ea93bfe71383",
    "Kotlin-1.8.21-1.9.0-COPYRIGHT.txt": "889fda8f50006c5ee1229f55158a5d3ac2276400",
    "Kotlin-2.4.21-COPYRIGHT.txt": "8dc8226f64f07dc5134d3674371cbfe109465cd9",
    "Protobuf-upstream-reference.txt": "19b305b00060a774a9180fb916c14b49edb2008f",
}

class ThirdPartyAttributionTest(unittest.TestCase):
    def test_exact_frozen_inventory(self):
        with (ASSETS / "runtime-inventory.tsv").open(encoding="utf-8", newline="") as stream:
            rows = list(csv.DictReader(stream, delimiter="\t"))
        self.assertEqual(len(rows), 179)
        self.assertEqual(len({row["coordinate"] for row in rows}), 179)
        self.assertEqual(sum(row["license"] == "Apache-2.0" for row in rows), 178)
        self.assertEqual(sum(row["license"] == "BSD-3-Clause" for row in rows), 1)
        self.assertEqual(sum(row["packaging"] == "pom" for row in rows), 7)
        self.assertEqual(hashlib.sha256((ASSETS / "runtime-inventory.tsv").read_bytes()).hexdigest(),
                         "b5b7cfdcde60c1f165cc720ddf0a05740f167017981f868455bb33acb3779b72")

    def test_exact_license_and_copyright_bytes(self):
        for filename, expected in EXPECTED.items():
            data = (ASSETS / filename).read_bytes()
            blob = hashlib.sha1(f"blob {len(data)}\0".encode() + data).hexdigest()
            self.assertEqual(blob, expected, filename)
        self.assertEqual((ASSETS / "OpenRadio-MIT.txt").read_bytes(), (ROOT / "LICENSE").read_bytes())
        self.assertEqual(hashlib.sha256((ASSETS / "copyrights.txt").read_bytes()).hexdigest(),
                         "7864e2ff3c62b00f718cff073e80e49557f557cd5f1f37b000cd2480d8926834")

    def test_every_bundled_document_is_visible_in_offline_viewer(self):
        source = (ROOT / "app/src/main/java/studio/latanvillegas/openradio/ui/ThirdPartyLicenses.kt").read_text(encoding="utf-8")
        match = re.search(r"private val licenseFiles = listOf\((.*?)\n\)", source, re.S)
        self.assertIsNotNone(match)
        files = re.findall(r'"([^"]+)"', match.group(1))
        self.assertEqual(len(files), len(set(files)))
        self.assertEqual(set(files), set(EXPECTED) | {"NOTICE.txt"})
        self.assertEqual({p.name for p in ASSETS.iterdir() if p.is_file()}, set(files))
        self.assertLess(sum(p.stat().st_size for p in ASSETS.iterdir() if p.is_file()), 256 * 1024)
        self.assertIn("context.assets.open", source)

if __name__ == "__main__":
    unittest.main()
