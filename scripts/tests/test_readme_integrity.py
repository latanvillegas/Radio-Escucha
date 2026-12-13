"""Ensure public documentation stays consistent with tracked project assets."""
from pathlib import Path
import hashlib
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]
README = ROOT / "README.md"
CATALOG = ROOT / "gradle" / "libs.versions.toml"


class ReadmeIntegrityTest(unittest.TestCase):
    def test_wrapper_is_committed_and_pinned(self):
        for file in (
            "gradlew",
            "gradlew.bat",
            "gradle/wrapper/gradle-wrapper.jar",
            "gradle/wrapper/gradle-wrapper.properties",
        ):
            with self.subTest(file=file):
                self.assertTrue((ROOT / file).is_file(), file)
        prop = (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text(encoding="utf-8")
        self.assertIn("gradle-9.6.1-bin.zip", prop)
        self.assertIn("distributionSha256Sum=9c0f7faeeb306cb14e4279a3e084ca6b596894089a0638e68a07c945a32c9e14", prop)

        jar = ROOT / "gradle/wrapper/gradle-wrapper.jar"
        self.assertEqual(hashlib.sha256(jar.read_bytes()).hexdigest(),
                         "497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7")

    def test_sdk_compatibility_contract(self):
        app = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
        manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
        self.assertRegex(app, r"(?m)^\s*minSdk\s*=\s*24\s*$")
        self.assertRegex(app, r"(?m)^\s*targetSdk\s*=\s*35\s*$")
        self.assertRegex(app, r"compileSdk\s*\{\s*version\s*=\s*release\(37\)\s*\{\s*minorApiLevel\s*=\s*1\s*\}\s*\}")
        for path in (".github/workflows/android-validation.yml",
                     ".github/workflows/android-branch-test.yml",
                     ".github/workflows/build-apk.yml"):
            workflow = (ROOT / path).read_text(encoding="utf-8")
            self.assertIn('"platforms;android-37.1"', workflow)
            self.assertNotIn('"platforms;android-37"', workflow)
            self.assertIn("--channel=0 --install", workflow)
        self.assertNotIn("tools:overrideLibrary", manifest)
        self.assertNotIn("alias(libs.plugins.kotlin.android)", app)

    def test_readme_reports_actual_stack_versions(self):
        catalog = CATALOG.read_text(encoding="utf-8")
        readme = README.read_text(encoding="utf-8")
        for alias, name in (("kotlin", "Kotlin"), ("agp", "Android Gradle Plugin"),
                            ("media3", "Media3"), ("roomRuntime", "Room"),
                            ("retrofit", "Retrofit"), ("okhttp", "OkHttp")):
            match = re.search(r"^" + re.escape(alias) + r' = "([^"]+)"', catalog, flags=re.M)
            self.assertIsNotNone(match, alias)
            self.assertIn("| " + name + " | `" + match.group(1) + "` |", readme)

    def test_screenshots_and_local_links_exist(self):
        readme = README.read_text(encoding="utf-8")
        for i in range(1, 6):
            path = f"fastlane/metadata/android/es-ES/images/phoneScreenshots/{i}.jpg"
            self.assertIn(path, readme)
            self.assertTrue((ROOT / path).is_file(), path)
        for link in re.findall(r"\]\(([^)]+)\)", readme):
            if link.startswith(("http://", "https://", "#", "mailto:")):
                continue
            relative = link.split("#", 1)[0]
            self.assertTrue((ROOT / relative).exists(), f"Broken README link: {link}")

    def test_release_is_not_claimed_store_approved(self):
        readme = README.read_text(encoding="utf-8")
        self.assertIn("Solicitud de inclusión", readme)
        self.assertIn("pendiente de aceptación", readme)


if __name__ == "__main__":
    unittest.main()
