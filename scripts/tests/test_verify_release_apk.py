"""Release guard regression tests: no APK build, signing key, SDK or network."""
import hashlib
import io
import struct
import sys
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import verify_release_apk as guard


def elf(machine=183, alignment=16384, offset=0, vaddr=0, kind=1):
    data = bytearray(120)
    data[:7] = b"\x7fELF\x02\x01\x01"
    struct.pack_into("<HHI", data, 16, 3, machine, 1)
    struct.pack_into("<Q", data, 32, 64)
    struct.pack_into("<HHH", data, 52, 64, 56, 1)
    struct.pack_into("<IIQQQQQQ", data, 64, kind, 5, offset, vaddr, 0, 0, 0, alignment)
    return bytes(data)


def apk(entries):
    result = io.BytesIO()
    with zipfile.ZipFile(result, "w") as archive:
        for name, data in entries:
            archive.writestr(name, data)
    result.seek(0)
    return result


class ReleaseGuardTest(unittest.TestCase):
    def test_keystore_digest_is_exact(self):
        with patch.object(guard, "PRODUCTION_CERT_SHA256", hashlib.sha256(b"cert").hexdigest()):
            guard.check_certificate(b"cert")
            with self.assertRaises(ValueError):
                guard.check_certificate(b"other")

    def test_accepts_modern_and_historical_signer_output(self):
        for prefix in ("Signer #1", "Signer #1:", "V2 Signer:", "V3 Signer:", "V3.1 Signer:"):
            with self.subTest(prefix=prefix):
                guard.check_signer_output("Number of signers: 1\n" + prefix +
                                          " certificate SHA-256 digest: " + guard.PRODUCTION_CERT_SHA256 + "\n")

    def test_rejects_other_missing_or_multiple_signers(self):
        good = "Signer #1: certificate SHA-256 digest: " + guard.PRODUCTION_CERT_SHA256
        bad = "Signer #1: certificate SHA-256 digest: " + "0" * 64
        for output in (bad, "Number of signers: 1\n" + bad,
                       "Number of signers: 2\n" + good, "Number of signers: 1",
                       "Number of signers: 1\n" + good + "\n" + bad):
            with self.subTest(output=output), self.assertRaises(ValueError):
                guard.check_signer_output(output)

    def test_rejects_real_private_signer_output(self):
        # Actual Build Tools 36 output from private validation job 152380431141.
        with self.assertRaises(ValueError):
            guard.check_signer_output(
                "Number of signers: 1\n"
                "Signer #1 certificate SHA-256 digest: "
                "3e17b21fd3a65035ac79ff91ce0ba1f04ec835884b770e476ae9aa7b5d83acf3\n")

    def test_modern_format_fails_closed_on_malformed_or_conflicting_digests(self):
        good = "Signer #1 certificate SHA-256 digest: " + guard.PRODUCTION_CERT_SHA256
        for digest in ("0" * 64, "x" * 64, "", guard.PRODUCTION_CERT_SHA256[:-1],
                       guard.PRODUCTION_CERT_SHA256 + "0"):
            bad = "Signer #1 certificate SHA-256 digest: " + digest
            for output in (bad, "Number of signers: 1\n" + bad,
                           "Number of signers: 1\n" + good + "\n" + bad):
                with self.subTest(output=output), self.assertRaises(ValueError):
                    guard.check_signer_output(output)
        for output in ("Number of signers: 2\n" + good, "Number of signers: 1", good,
                       "Number of signers: 1\n" + good + "\nV2 Signer: certificate SHA-256 digest: " + "0" * 64):
            with self.subTest(output=output), self.assertRaises(ValueError):
                guard.check_signer_output(output)

    def test_accepts_same_certificate_across_signature_schemes(self):
        guard.check_signer_output(
            "Number of signers: 1\nSigner #1 certificate SHA-256 digest: " +
            guard.PRODUCTION_CERT_SHA256 + "\nV2 Signer: certificate SHA-256 digest: " +
            guard.PRODUCTION_CERT_SHA256)

    def test_elf_accepts_16k_and_larger_alignment(self):
        self.assertEqual(1, guard.check_elf64(elf(), "arm64-v8a"))
        self.assertEqual(1, guard.check_elf64(elf(62, 65536), "x86_64"))

    def test_elf_rejects_invalid_alignment_and_structure(self):
        for data in (elf(alignment=4096), elf(alignment=8192), elf(alignment=24576),
                     elf(vaddr=4096), elf(offset=4096), elf(machine=62), elf(kind=0),
                     elf()[:80], b"not ELF"):
            with self.subTest(data=data[:24]), self.assertRaises(ValueError):
                guard.check_elf64(data, "arm64-v8a")

    def test_apk_checks_64bit_libraries_and_keeps_four_abis(self):
        entries = [
            ("lib/arm64-v8a/libtest.so", elf()),
            ("lib/x86_64/libtest.so", elf(62)),
            ("lib/armeabi-v7a/libtest.so", b"32-bit fixture"),
            ("lib/x86/libtest.so", b"32-bit fixture"),
        ]
        self.assertEqual(2, len(guard.check_native_libraries(apk(entries))))
        with self.assertRaises(ValueError):
            guard.check_native_libraries(apk(entries[:-1]))
        with self.assertRaises(ValueError):
            guard.check_native_libraries(apk(entries + [("lib/x86_64/bad.so", elf(62, 4096))]))

    def test_alignment_failure_prevents_any_further_checks(self):
        with patch.object(guard.subprocess, "run", side_effect=guard.subprocess.CalledProcessError(1, "zipalign")) as run:
            with self.assertRaises(guard.subprocess.CalledProcessError):
                guard.verify_apk(Path("not-built.apk"), Path("sdk"))
            self.assertEqual(1, run.call_count)
            self.assertEqual(["sdk/zipalign", "-c", "-P", "16", "-v", "4", "not-built.apk"],
                             run.call_args.args[0])


if __name__ == "__main__":
    unittest.main()
