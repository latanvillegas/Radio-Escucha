#!/usr/bin/env python3
"""Fail-closed, read-only production certificate and APK compatibility checks."""
import argparse
import hashlib
import re
import struct
import subprocess
import sys
import zipfile
from pathlib import Path

# Published v1.0.2 signing job 136474078700, run 44788779647.
PRODUCTION_CERT_SHA256 = "92758685b8b37bcf12d40672c9e3e7d4e3c315da867e4b02c8abe2f0e78a783b"
PAGE = 16384
ABI_MACHINES = {"arm64-v8a": 183, "x86_64": 62}
EXPECTED_ABIS = {"arm64-v8a", "armeabi-v7a", "x86", "x86_64"}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def check_certificate(data):
    require(hashlib.sha256(data).hexdigest() == PRODUCTION_CERT_SHA256,
            "Production keystore certificate differs from v1.0.2")
    

def check_signer_output(output):
    counts = re.findall(r"(?m)^Number of signers:\s*(\d+)\s*$", output)
    require(counts == ["1"], "Expected exactly one APK signer")
    # Build Tools 36 prints "Signer #1 certificate"; older formats include a colon.
    # Capture malformed values too, so a valid line cannot mask a conflicting digest.
    digests = {value.strip().lower() for value in re.findall(
        r"(?mi)^(?:Signer #1:?|V[0-9.]+ Signer:) certificate SHA-256 digest:[ \t]*([^\r\n]*)",
        output)}
    require(digests == {PRODUCTION_CERT_SHA256},
            "APK signer differs from historical production certificate")


def check_elf64(data, abi):
    require(len(data) >= 64 and data[:7] == b"\x7fELF\x02\x01\x01",
            "Expected little-endian ELF64")
    kind, machine, version = struct.unpack_from("<HHI", data, 16)
    require(kind == 3 and machine == ABI_MACHINES[abi] and version == 1,
            "Unexpected ELF type or machine")
    phoff = struct.unpack_from("<Q", data, 32)[0]
    ehsize, phentsize, phnum = struct.unpack_from("<HHH", data, 52)
    require(ehsize == 64 and phentsize == 56 and 0 < phnum < 65535
            and phoff >= ehsize and phoff + phentsize * phnum <= len(data),
            "Invalid ELF program header table")
    loads = 0
    for index in range(phnum):
        kind, _, offset, vaddr, _, filesz, memsz, align = struct.unpack_from(
            "<IIQQQQQQ", data, phoff + index * phentsize)
        if kind != 1:
            continue
        loads += 1
        require(filesz <= memsz and offset + filesz <= len(data),
                "Invalid PT_LOAD file bounds")
        require(align >= PAGE and align & (align - 1) == 0
                and offset % align == vaddr % align,
                "PT_LOAD is not compatible with 16 KiB alignment")
    require(loads > 0, "ELF has no PT_LOAD segments")
    return loads


def check_native_libraries(apk):
    results = []
    abis = set()
    with zipfile.ZipFile(apk) as archive:
        entries = [i for i in archive.infolist() if i.filename.startswith("lib/")
                   and i.filename.endswith(".so")]
        require(len({i.filename for i in entries}) == len(entries),
                "Duplicate native library paths")
        for entry in entries:
            parts = entry.filename.split("/")
            require(len(parts) == 3 and parts[1] in EXPECTED_ABIS
                    and parts[2] not in ("", ".", ".."), "Unexpected native library path")
            abi = parts[1]
            abis.add(abi)
            if abi in ABI_MACHINES:
                try:
                    loads = check_elf64(archive.read(entry), abi)
                except ValueError as exc:
                    raise ValueError(f"{entry.filename}: {exc}") from exc
                results.append((entry.filename, loads))
        require(abis == EXPECTED_ABIS, "Expected four previously supported ABIs")
    return results


def verify_apk(apk, build_tools):
    # Check the final signed file only; never run zipalign in modification mode.
    subprocess.run([str(build_tools / "zipalign"), "-c", "-P", "16", "-v", "4", str(apk)],
                   check=True)
    signed = subprocess.run([str(build_tools / "apksigner"), "verify", "--verbose",
                             "--print-certs", str(apk)], check=True, text=True,
                            capture_output=True)
    check_signer_output(signed.stdout)
    for name, count in check_native_libraries(apk):
        print(f"PASS: {name}: {count} aligned PT_LOAD segments")
    print("PASS: APK signature matches v1.0.2; ZIP 16 KiB alignment and 64-bit ELF checks passed")
    print("Physical 16 KiB runtime compatibility still requires device validation")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--certificate", type=Path)
    mode.add_argument("--apk", type=Path)
    parser.add_argument("--build-tools", type=Path)
    args = parser.parse_args()
    try:
        if args.certificate:
            check_certificate(args.certificate.read_bytes())
            print("PASS: Production keystore certificate matches v1.0.2")
        else:
            require(args.build_tools is not None, "--build-tools is required for APK verification")
            verify_apk(args.apk, args.build_tools)
    except (ValueError, OSError, struct.error, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
        print(f"RELEASE BLOCKED: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
