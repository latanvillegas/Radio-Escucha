"""Regression checks for explicit, minimal Android Auto Backup configuration."""
import pathlib
import unittest
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main"
ANDROID = "{http://schemas.android.com/apk/res/android}"

class BackupPolicyTest(unittest.TestCase):
    def test_manifest_binds_both_android_backup_formats(self):
        app = ET.parse(ROOT / "AndroidManifest.xml").getroot().find("application")
        self.assertEqual(app.get(ANDROID + "allowBackup"), "true")
        self.assertEqual(app.get(ANDROID + "fullBackupContent"), "@xml/backup_rules")
        self.assertEqual(app.get(ANDROID + "dataExtractionRules"), "@xml/data_extraction_rules")

    def test_only_language_is_included_in_legacy_cloud_and_device_transfer(self):
        legacy = ET.parse(ROOT / "res/xml/backup_rules.xml").getroot()
        modern = ET.parse(ROOT / "res/xml/data_extraction_rules.xml").getroot()
        self.assertEqual(legacy.tag, "full-backup-content")
        self.assertEqual(modern.tag, "data-extraction-rules")
        self.assertEqual([node.tag for node in modern], ["cloud-backup", "device-transfer"])
        self.assertEqual(modern.find("cloud-backup").get("disableIfNoEncryptionCapabilities"), "true")
        for section in (legacy, *modern):
            self.assertEqual(len(section), 1)
            self.assertEqual(section[0].tag, "include")
            self.assertEqual(section[0].attrib, {"domain": "sharedpref", "path": "app_language.xml"})

if __name__ == "__main__":
    unittest.main()
