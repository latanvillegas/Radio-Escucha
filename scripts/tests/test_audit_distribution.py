"""Unit tests for distribution audit without Android SDK or network."""
import sys
import unittest
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))

from audit_distribution import (
    ANDROID, EXPORT_PROVIDER, EXPORT_PROVIDER_SOURCE, check_dependency_graph,
    check_project, check_action_pins, check_export_provider,
)


class DistributionAuditTest(unittest.TestCase):
    def test_rejects_play_services(self):
        graph = "+--- com.google.android.gms:play-services-location:21.3.0\n"
        self.assertTrue(check_dependency_graph(graph))

    def test_rejects_firebase(self):
        graph = "\\--- com.google.firebase:firebase-analytics:22.1.0\n"
        self.assertTrue(check_dependency_graph(graph))

    def test_rejects_background_update_scheduler(self):
        graph = "+--- androidx.work:work-runtime:2.12.0\n"
        self.assertTrue(check_dependency_graph(graph))

    def test_accepts_open_libraries(self):
        graph = "+--- androidx.media3:media3-exoplayer:1.3.1\n"
        self.assertEqual([], check_dependency_graph(graph))

    def test_rejects_unresolved_runtime_dependencies(self):
        graph = "+--- androidx.example:missing:1.0 FAILED\n"
        self.assertTrue(check_dependency_graph(graph))

    def test_action_pin_audit_rejects_mutable_refs_and_accepts_sha(self):
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            workflow = directory / "ci.yml"
            workflow.write_text("jobs:\n  test:\n    steps:\n      - uses: actions/checkout@v4\n", encoding="utf-8")
            self.assertEqual(1, len(check_action_pins(directory)))
            workflow.write_text("      - uses: 'actions/checkout@" + "a" * 40 + "' # v4\n      - uses: ./local-action\n", encoding="utf-8")
            self.assertEqual([], check_action_pins(directory))
            (directory / "reuse.yaml").write_text("    uses: owner/repo/.github/workflows/test.yml@main\n", encoding="utf-8")
            self.assertEqual(1, len(check_action_pins(directory)))

    def export_fixture(self, directory):
        root = Path(directory)
        application = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot().find("application")
        source = root / EXPORT_PROVIDER_SOURCE
        source.parent.mkdir(parents=True)
        source.write_text((ROOT / EXPORT_PROVIDER_SOURCE).read_text(encoding="utf-8"), encoding="utf-8")
        paths = root / "app/src/main/res/xml/file_paths.xml"
        paths.parent.mkdir(parents=True)
        paths.write_text((ROOT / "app/src/main/res/xml/file_paths.xml").read_text(encoding="utf-8"), encoding="utf-8")
        return root, application, source, paths

    def test_accepts_reviewed_export_subclass(self):
        with tempfile.TemporaryDirectory() as directory:
            root, application, _, _ = self.export_fixture(directory)
            self.assertEqual(EXPORT_PROVIDER, application.find("provider").get(ANDROID + "name"))
            self.assertEqual([], check_export_provider(root, application))

    def test_rejects_unsafe_provider_attributes(self):
        variants = (
            ("name", "androidx.core.content.FileProvider"),
            ("name", "example.UnreviewedProvider"),
            ("exported", "true"),
            ("exported", None),
            ("grantUriPermissions", "false"),
            ("grantUriPermissions", None),
            ("authorities", "example.other"),
            ("authorities", "${applicationId}.fileprovider;other"),
            ("readPermission", "example.read"),
        )
        for attribute, value in variants:
            with self.subTest(attribute=attribute, value=value), tempfile.TemporaryDirectory() as directory:
                root, application, _, _ = self.export_fixture(directory)
                provider = application.find("provider")
                if value is None:
                    provider.attrib.pop(ANDROID + attribute)
                else:
                    provider.set(ANDROID + attribute, value)
                self.assertTrue(check_export_provider(root, application))

    def test_rejects_extra_provider_or_grant_and_wrong_metadata(self):
        for variant in ("extra_provider", "grant", "path_permission", "metadata", "missing_provider"):
            with self.subTest(variant=variant), tempfile.TemporaryDirectory() as directory:
                root, application, _, _ = self.export_fixture(directory)
                provider = application.find("provider")
                if variant == "extra_provider":
                    ET.SubElement(application, "provider", {ANDROID + "name": "example.Other"})
                elif variant == "grant":
                    ET.SubElement(provider, "grant-uri-permission", {ANDROID + "pathPrefix": "/"})
                elif variant == "path_permission":
                    ET.SubElement(provider, "path-permission", {ANDROID + "pathPrefix": "/"})
                elif variant == "metadata":
                    provider.find("meta-data").set(ANDROID + "resource", "@xml/other")
                else:
                    application.remove(provider)
                self.assertTrue(check_export_provider(root, application))

    def test_rejects_changed_provider_inheritance(self):
        for replacement in ("class ExportFileProvider : OtherProvider()",
                            "class ExportFileProvider : FileProvider() { }",
                            "// class ExportFileProvider : FileProvider()"):
            with self.subTest(replacement=replacement), tempfile.TemporaryDirectory() as directory:
                root, application, source, _ = self.export_fixture(directory)
                source.write_text(source.read_text(encoding="utf-8").replace(
                    "class ExportFileProvider : FileProvider()", replacement), encoding="utf-8")
                self.assertTrue(check_export_provider(root, application))
        with tempfile.TemporaryDirectory() as directory:
            root, application, source, _ = self.export_fixture(directory)
            source.unlink()
            self.assertTrue(check_export_provider(root, application))

    def test_rejects_broader_shared_paths(self):
        for xml in (
            '<paths><cache-path name="shared_exports" path="."/></paths>',
            '<paths><root-path name="shared_exports" path="shared_exports/"/></paths>',
            '<paths><cache-path name="shared_exports" path="shared_exports/"/><files-path name="private" path="."/></paths>',
            '<paths><cache-path name="shared_exports" path="shared_exports/../"/></paths>',
            '<paths><cache-path name="other" path="shared_exports/"/></paths>',
            '<paths/>',
            '<paths>',
        ):
            with self.subTest(xml=xml), tempfile.TemporaryDirectory() as directory:
                root, application, _, paths = self.export_fixture(directory)
                paths.write_text(xml, encoding="utf-8")
                self.assertTrue(check_export_provider(root, application))

    def test_current_project_network_policy(self):
        self.assertEqual([], check_project(ROOT))


if __name__ == "__main__":
    unittest.main()
