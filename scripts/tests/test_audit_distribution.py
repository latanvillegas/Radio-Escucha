"""Unit tests for distribution audit without Android SDK or network."""
import sys
import unittest
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))

from audit_distribution import check_dependency_graph, check_project, check_action_pins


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

    def test_current_project_network_policy(self):
        self.assertEqual([], check_project(ROOT))


if __name__ == "__main__":
    unittest.main()
