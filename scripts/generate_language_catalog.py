"""Generate the v1 remote language index from actual UTF-8 pack bytes."""
import hashlib
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
DIRECTORY = ROOT / "languages"
FORMAT = re.compile(r"%[1-9][0-9]*\$[dsf]")
TAG = re.compile(r"[A-Za-z]{2,8}(?:-[A-Za-z0-9]{1,8}){0,7}")
LIMIT = 256 * 1024


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError("Duplicate key: " + key)
        result[key] = value
    return result


def read_json(raw):
    if len(raw) > LIMIT:
        raise ValueError("File exceeds 256 KiB")
    return json.loads(raw.decode("utf-8"), object_pairs_hook=unique_object)


def build_catalog(directory=DIRECTORY):
    reference = read_json((directory / "openradio-language-template.json").read_bytes())["translations"]
    entries = []
    codes = set()
    for path in sorted(directory.glob("openradio-*.json")):
        if path.name == "openradio-language-template.json":
            continue
        raw = path.read_bytes()
        pack = read_json(raw)
        required = {"schema_version", "language_code", "language_name", "direction", "translations"}
        if not required <= pack.keys() or pack.keys() - (required | {"author"}):
            raise ValueError(f"Invalid metadata: {path}")
        code = pack["language_code"]
        name = pack["language_name"]
        translations = pack["translations"]
        if (type(pack["schema_version"]) is not int or pack["schema_version"] != 1
                or pack["direction"] not in ("ltr", "rtl")
                or not isinstance(code, str) or not TAG.fullmatch(code)
                or len(code) > 64 or code.lower() == "und"
                or path.name != f"openradio-{code.lower()}.json"
                or code.lower() in codes or not isinstance(name, str)
                or not name.strip() or len(name) > 80
                or not isinstance(translations, dict) or not translations):
            raise ValueError(f"Invalid language pack: {path}")
        codes.add(code.lower())
        for key, value in translations.items():
            if (key not in reference or not isinstance(value, str)
                    or not value.strip() or len(value) > 4096):
                raise ValueError(f"Invalid translation: {path}: {key}")
            expected = sorted(FORMAT.findall(reference[key]))
            if sorted(FORMAT.findall(value)) != expected:
                raise ValueError(f"Format mismatch: {path}: {key}")
            if expected and "%" in FORMAT.sub("", value).replace("%%", ""):
                raise ValueError(f"Invalid percent format: {path}: {key}")
        entries.append({
            "language_code": code, "language_name": name, "file": path.name,
            "sha256": hashlib.sha256(raw).hexdigest(), "bytes": len(raw),
            "strings": len(translations)
        })
    if len(entries) > 500:
        raise ValueError("Catalog exceeds 500 entries")
    return {"schema_version": 1, "packs": entries}


if __name__ == "__main__":
    output = json.dumps(build_catalog(), ensure_ascii=False, indent=2) + "\n"
    if len(output.encode("utf-8")) > LIMIT:
        raise ValueError("Catalog exceeds 256 KiB")
    (DIRECTORY / "catalog-v1.json").write_text(output, encoding="utf-8")
