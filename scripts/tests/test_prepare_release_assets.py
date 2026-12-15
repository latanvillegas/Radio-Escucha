"""Metadata and staged release tests; fixtures only, no APK build or network."""
import copy
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import prepare_release_assets as release

# Actual aapt badging lines from private validation job 152380431141.
BADGING = ("package: name='studio.latanvillegas.openradio' versionCode='1000003' "
           "versionName='1.0.3' platformBuildVersionName='17' platformBuildVersionCode='37' "
           "compileSdkVersion='37' compileSdkVersionCodename='17'\n"
           "sdkVersion:'24'\ntargetSdkVersion:'35'\napplication: label='OpenRadio' icon='res/BW.xml'\n")
TAG = "v1.0.3"
COMMIT = "8c934e036f6a7110a96ce7f0d5788e9a64b3dd79"


class MetadataTest(unittest.TestCase):
    def test_actual_aapt_output(self):
        release.check_badging(BADGING, TAG)

    def test_rejects_wrong_fields_with_specific_diagnostics(self):
        for old, new, error in (
            (release.PACKAGE, "other.package", "package name"),
            ("versionCode='1000003'", "versionCode='1000004'", "versionCode"),
            ("versionName='1.0.3'", "versionName='1.0.4'", "versionName"),
            ("sdkVersion:'24'", "sdkVersion:'23'", "sdkVersion"),
            ("targetSdkVersion:'35'", "targetSdkVersion:'36'", "targetSdkVersion"),
            ("application: label=", "application-debuggable\napplication: label=", "debuggable"),
        ):
            with self.subTest(error=error), self.assertRaisesRegex(ValueError, error):
                release.check_badging(BADGING.replace(old, new), TAG)

    def test_rejects_missing_and_duplicate_metadata(self):
        for line in BADGING.splitlines()[:3]:
            for output in (BADGING.replace(line + "\n", ""), BADGING + line + "\n"):
                with self.subTest(line=line), self.assertRaises(ValueError):
                    release.check_badging(output, TAG)

    def test_version_tag_is_strict(self):
        self.assertEqual(("1.0.3", "1000003"), release.version(TAG))
        for tag in ("v1.0.03", "v0.1.0", "v1.0.1000", "1.0.3", "v1.0.3-rc1"):
            with self.assertRaises(ValueError):
                release.version(tag)


class AssetsTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.apk = self.root / "app-release.apk"
        self.apk.write_bytes(b"signed APK fixture, not a real APK")
        self.dist = self.root / "dist"
        for locale, text in (("es-ES", "Notas de versión"), ("en-US", "Release notes")):
            path = self.root / "fastlane/metadata/android" / locale / "changelogs/1000003.txt"
            path.parent.mkdir(parents=True)
            path.write_text(text, encoding="utf-8")

    def stage(self):
        with patch.object(release.subprocess, "run", return_value=subprocess.CompletedProcess([], 0, BADGING, "")) as run:
            release.prepare(self.root, self.apk, self.dist, TAG, Path("sdk/aapt"))
            run.assert_called_once_with(["sdk/aapt", "dump", "badging", str(self.apk)], check=True, text=True, capture_output=True)
        apk, checksum = release.asset_paths(self.dist, TAG)
        return {"tag_name": TAG, "target_commitish": COMMIT, "draft": True, "prerelease": False,
                "body": (self.dist / "RELEASE-NOTES.md").read_text(encoding="utf-8") + "\nGenerated notes",
                "assets": [{"name": p.name, "state": "uploaded", "size": p.stat().st_size,
                            "digest": "sha256:" + release.digest(p)} for p in (apk, checksum)]}

    def test_prepare_and_verify_uploaded_draft(self):
        draft = self.stage()
        release.check_draft(draft, self.dist, TAG, COMMIT)
        self.assertEqual(self.apk.read_bytes(), release.asset_paths(self.dist, TAG)[0].read_bytes())

    def test_rejects_extra_apk_and_bad_aapt(self):
        extra = self.root / "other.apk"
        extra.touch()
        with self.assertRaisesRegex(ValueError, "exactly one"):
            release.prepare(self.root, self.apk, self.dist, TAG, Path("sdk/aapt"))
        extra.unlink()
        with patch.object(release.subprocess, "run", side_effect=subprocess.CalledProcessError(1, "aapt")):
            with self.assertRaises(subprocess.CalledProcessError):
                release.prepare(self.root, self.apk, self.dist, TAG, Path("sdk/aapt"))
        self.assertFalse(self.dist.exists())

    def test_rejects_missing_changelog_before_staging(self):
        (self.root / "fastlane/metadata/android/en-US/changelogs/1000003.txt").unlink()
        with patch.object(release.subprocess, "run", return_value=subprocess.CompletedProcess([], 0, BADGING, "")):
            with self.assertRaises(OSError):
                release.prepare(self.root, self.apk, self.dist, TAG, Path("sdk/aapt"))
        self.assertFalse(self.dist.exists())

    def test_rejects_corrupted_or_extra_local_assets(self):
        draft = self.stage()
        apk, checksum = release.asset_paths(self.dist, TAG)
        checksum.write_text("invalid", encoding="ascii")
        with self.assertRaisesRegex(ValueError, "SHA-256"):
            release.check_draft(draft, self.dist, TAG, COMMIT)
        checksum.write_text(f"{release.digest(apk)}  {apk.name}\n", encoding="ascii")
        (self.dist / "extra.apk").touch()
        with self.assertRaisesRegex(ValueError, "Unexpected"):
            release.check_draft(draft, self.dist, TAG, COMMIT)

    def test_rejects_wrong_draft_metadata_and_assets(self):
        draft = self.stage()
        for key, value in (("tag_name", "v1.0.2"), ("target_commitish", "wrong"), ("draft", False),
                           ("prerelease", True), ("body", "wrong"), ("assets", draft["assets"][:1])):
            with self.subTest(key=key), self.assertRaises(ValueError):
                release.check_draft(dict(draft, **{key: value}), self.dist, TAG, COMMIT)
        for i in range(2):
            for key, value in (("digest", "sha256:" + "0" * 64), ("size", 0), ("state", "starter"), ("name", "wrong")):
                bad = copy.deepcopy(draft)
                bad["assets"][i][key] = value
                with self.subTest(asset=i, key=key), self.assertRaises(ValueError):
                    release.check_draft(bad, self.dist, TAG, COMMIT)


if __name__ == "__main__":
    unittest.main()
