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
        self.assertIn("gradle-9.9.4-bin.zip", prop)
        self.assertIn("distributionSha256Sum=b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b", prop)

        jar = ROOT / "gradle/wrapper/gradle-wrapper.jar"
        self.assertEqual(hashlib.sha256(jar.read_bytes()).hexdigest(),
                         "621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8")

    def test_promotion_workflows_do_not_publish_implicitly(self):
        build = (ROOT / ".github/workflows/build-apk.yml").read_text(encoding="utf-8")
        validation, release = build.split("\n  release:\n", 1)
        self.assertNotIn(":app:assemble", validation)
        self.assertNotIn("openradio-debug-ci", validation)
        self.assertNotIn("contents: write", validation)
        self.assertIn("Verify validation generated no Android packages", validation)
        self.assertIn("startsWith(github.ref, 'refs/tags/v')", release)
        self.assertIn(":app:assembleRelease", release)
        store = (ROOT / ".github/workflows/store-assets.yml").read_text(encoding="utf-8")
        self.assertIn("workflow_dispatch:", store)
        self.assertNotIn("\n  push:", store)
        self.assertNotIn("git push", store)
        self.assertNotIn("git commit", store)
        self.assertNotIn("contents: write", store)
        self.assertIn("Pillow==13.0.0 CairoSVG==2.9.1", store)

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

    def test_app_identity_contract(self):
        package = "studio.latanvillegas.openradio"
        app = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
        manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
        self.assertIn(f'namespace = "{package}"', app)
        self.assertIn(f'applicationId = "{package}"', app)
        self.assertIn(f'android:name="{package}.MainActivity"', manifest)
        self.assertIn(f'android:name="{package}.service.PlaybackService"', manifest)
        self.assertIn('android:authorities="${applicationId}.fileprovider"', manifest)
        for source_set in ("main", "test", "androidTest"):
            java = ROOT / "app/src" / source_set / "java"
            root = java / Path(package.replace(".", "/"))
            files = list(java.rglob("*.kt"))
            self.assertTrue(files, source_set)
            for path in files:
                with self.subTest(path=path):
                    self.assertTrue(path.is_relative_to(root))
                    self.assertRegex(path.read_text(encoding="utf-8"),
                                     r"(?m)^package " + re.escape(package) + r"(?:\.[a-zA-Z0-9_]+)*\s*$")
        self.assertIn(f"-keep class {package}.data.**",
                      (ROOT / "app/proguard-rules.pro").read_text(encoding="utf-8"))

    def test_release_notice_workflow_is_explicit_and_identity_bound(self):
        gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
        catalog = CATALOG.read_text(encoding="utf-8")
        workflow = (ROOT / ".github/workflows/build-apk.yml").read_text(encoding="utf-8")
        validation, production = workflow.split("\n  release:\n", 1)
        self.assertNotIn("androidx.work", catalog)
        self.assertNotIn("libs.androidx.work", gradle)
        self.assertIn('gradleProperty("APP_OFFICIAL_RELEASE")', gradle)
        self.assertNotIn("APP_OFFICIAL_RELEASE=true", validation)
        self.assertIn("APP_OFFICIAL_RELEASE=true", production)
        assets = (ROOT / "scripts/prepare_release_assets.py").read_text(encoding="utf-8")
        self.assertIn('PACKAGE = "studio.latanvillegas.openradio"', assets)
        self.assertIn('MARKER = f"<!-- openradio-package:{PACKAGE} -->"', assets)
        self.assertIn('return MARKER +', assets)
        self.assertIn('[str(aapt), "dump", "badging", str(apk)]', assets)
        self.assertIn("check_badging(output.stdout, tag)", assets)
        signature = 'python3 scripts/verify_release_apk.py --apk "$apk" --build-tools "$tools"'
        metadata = 'python3 scripts/prepare_release_assets.py --apk "$apk" --aapt "$tools/aapt" --tag "$RELEASE_TAG"'
        draft = "      - name: Create unpublished GitHub release and upload verified assets"
        uploaded = 'python3 scripts/prepare_release_assets.py --draft-json "$RUNNER_TEMP/openradio-release-draft.json" --tag "$RELEASE_TAG" --commit "$GITHUB_SHA"'
        publish = 'gh api --method PATCH "repos/$GITHUB_REPOSITORY/releases/$DRAFT_ID" -F draft=false -F prerelease=false -f make_latest=true'
        positions = []
        for command in (signature, metadata, draft, uploaded, publish):
            self.assertEqual(production.count(command), 1, command)
            positions.append(production.index(command))
        self.assertEqual(positions, sorted(positions))
        self.assertIn("draft: true", production[positions[2]:positions[3]])
        self.assertIn("overwrite_files: false", production[positions[2]:positions[3]])
        self.assertIn("set -euo pipefail", production[production.rfind("      - name:", 0, positions[0]):positions[0]])
        self.assertIn("set -euo pipefail", production[production.rfind("      - name:", 0, positions[3]):positions[3]])
        for name in ("android-branch-test.yml", "android-validation.yml"):
            source = (ROOT / ".github/workflows" / name).read_text(encoding="utf-8")
            self.assertNotIn("APP_OFFICIAL_RELEASE=true", source)
        source_root = ROOT / "app/src/main/java/studio/latanvillegas/openradio"
        self.assertFalse((source_root / "data/ReleaseNoticeWorker.kt").exists())
        activity = (source_root / "MainActivity.kt").read_text(encoding="utf-8")
        self.assertIn("repeatOnLifecycle(Lifecycle.State.RESUMED) { updates.whileVisible() }", activity)
        updates = (source_root / "data/AppUpdates.kt").read_text(encoding="utf-8")
        self.assertIn("foregroundUpdateTriggers", updates)
        self.assertIn("invokeOnCancellation { call.cancel() }", updates)
        notices = (source_root / "data/UpdateNotifications.kt").read_text(encoding="utf-8")
        self.assertIn("FLAG_IMMUTABLE", notices)
        self.assertIn("BATTERY_PROPERTY_CAPACITY", notices)
        self.assertIn("isPowerSaveMode", notices)
        for path in source_root.rglob("*.kt"):
            source = path.read_text(encoding="utf-8")
            self.assertNotIn("import androidx.work.", source, str(path))
            self.assertNotIn("enqueueUniquePeriodicWork(", source, str(path))
        self.assertNotIn("REQUEST_INSTALL_PACKAGES", notices)

    def test_release_is_not_claimed_store_approved(self):
        readme = README.read_text(encoding="utf-8")
        self.assertIn("Solicitud de inclusión", readme)
        self.assertIn("pendiente de aceptación", readme)


if __name__ == "__main__":
    unittest.main()
