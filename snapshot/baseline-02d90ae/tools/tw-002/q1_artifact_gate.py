#!/usr/bin/env python3
"""Read-only identity gate for the pinned A-prime S2-47 Q1 diagnostic (HOLD)."""
from __future__ import annotations

import argparse
import hashlib
import io
import json
import lzma
import re
import stat
import struct
import sys
import tomllib
import zipfile
import zlib
from dataclasses import dataclass
from pathlib import Path

BASE_COMMIT = "517a84e7903a95387519812c2671d04da47ea5ec"
STAGE_SHA = "9d4ff124beb6d7a0f026774e6b1ce7acf6455571415a98e183b9a6e21a8a6de8"
EVIDENCE_SHA = "a7cedef47079cf45e4955772d495a85a49d6af7485be41fa83b1e4bba6aebece"
ORIGINAL_JAR_SHA = "e14473ae708e65e618f9c2272c9ae4316f32e28ad2f2799ecaf2fa099c81fb16"
BASE_LOCK_SHA = "e4188719a336c00c8d907d59338ed5bcd4c9664857329ed0b2235b88fab5752b"
JAR_ENTRY = "diagnostic-jar/TerraWeave-Aprime-47-Q1-Diagnostic-NOT-PLAYABLE-0.0.47-q1.research.jar"
DIAGNOSTIC = "com/terraweave/aprime/q1/DiagnosticMod.class"
DIAGNOSTIC_SOURCE = DIAGNOSTIC.removesuffix(".class") + ".java"
META = "META-INF/neoforge.mods.toml"
SOURCE_LOCK = "META-INF/terraweave-q1-source-lock.json"
MANIFEST = "META-INF/MANIFEST.MF"
RESOURCES = frozenset((META, SOURCE_LOCK, MANIFEST))
MOD_ID = "terraweave_aprime_q1"
EXPECTED_DEPS = {
    "neoforge": {"modId": "neoforge", "type": "required",
                 "versionRange": "[21.1.268,21.2)", "ordering": "NONE", "side": "BOTH"},
    "minecraft": {"modId": "minecraft", "type": "required",
                  "versionRange": "[1.21.1,1.21.2)", "ordering": "NONE", "side": "BOTH"},
}
# Generous relative to the fixed inputs, but bounded before decompressing.
MAX_ARCHIVE = 128 * 1024 * 1024
MAX_ENTRY = 32 * 1024 * 1024
MAX_EXPANDED = 128 * 1024 * 1024
MAX_ENTRIES = 5000
# The pinned documents are shallow. Bound decoded nesting consistently across Python versions.
MAX_DOCUMENT_DEPTH = 128
SHA_RE = re.compile(r"[0-9a-f]{64}")


class ReferenceError(ValueError):
    """An authority input is untrusted/inconsistent; no candidate PASS possible."""


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def unique_object(items):
    result = {}
    for key, value in items:
        if key in result:
            raise ValueError(f"duplicate JSON key: {key}")
        result[key] = value
    return result


def reject_constant(value: str):
    raise ValueError(f"non-finite JSON value: {value}")


def parse_document(data: bytes, decoder, format_name: str, **options):
    """Normalize only parser recursion failures; use a bounded iterative depth check."""
    try:
        document = decoder(data.decode("utf-8"), **options)
    except RecursionError as exc:
        raise ValueError(f"{format_name} nesting exceeds decoder recursion limit") from exc
    # Python versions differ in their decoder recursion limits. Count nested
    # containers independently without recursively traversing or copying them.
    end = object()
    stack = [iter((document,))]
    while stack:
        item = next(stack[-1], end)
        if item is end:
            stack.pop()
        elif isinstance(item, (dict, list)):
            if len(stack) > MAX_DOCUMENT_DEPTH:
                raise ValueError(f"{format_name} nesting exceeds {MAX_DOCUMENT_DEPTH} containers")
            stack.append(iter(item.values() if isinstance(item, dict) else item))
    return document


def parse_json(data: bytes):
    return parse_document(data, json.loads, "JSON", object_pairs_hook=unique_object,
                          parse_constant=reject_constant)


def parse_toml(data: bytes):
    return parse_document(data, tomllib.loads, "TOML")


def issue(issues: list, code: str, entry: str = "", detail: str = ""):
    issues.append({"code": code, "entry": entry, "detail": detail})


def safe_path(name: str) -> bool:
    """ZIP entry is a canonical relative POSIX path, optionally a directory."""
    stripped = name[:-1] if name.endswith("/") else name
    return (bool(stripped) and all(32 <= ord(c) < 127 for c in name)
            and "\\" not in name and ":" not in name
            and all(p not in ("", ".", "..") for p in stripped.split("/"))
            and all(not p.endswith((" ", ".")) for p in stripped.split("/")))


@dataclass
class InspectedZip:
    files: dict[str, bytes]
    directories: set[str]
    entries: int
    issues: list[dict]


def inspect_zip(raw: bytes) -> InspectedZip:
    """Never extract. Read each ZipInfo individually so duplicates cannot hide."""
    result = InspectedZip({}, set(), 0, [])
    seen: set[str] = set()
    aliases: dict[str, str] = {}
    try:
        with zipfile.ZipFile(io.BytesIO(raw)) as archive:
            infos = archive.infolist()
            result.entries = len(infos)
            if (len(infos) > MAX_ENTRIES or any(i.file_size > MAX_ENTRY for i in infos)
                    or sum(i.file_size for i in infos) > MAX_EXPANDED):
                issue(result.issues, "ZIP_LIMIT_EXCEEDED", detail="entry count or expanded size")
                return result
            for info in infos:
                name = info.orig_filename
                canonical = name.rstrip("/").casefold()
                if name in seen:
                    issue(result.issues, "DUPLICATE_PATH", name)
                if canonical in aliases and aliases[canonical] != name:
                    issue(result.issues, "PATH_ALIAS", name, aliases[canonical])
                aliases[canonical] = name
                duplicate = name in seen
                seen.add(name)
                legal = safe_path(name) and name == info.filename
                if not legal:
                    issue(result.issues, "ILLEGAL_PATH", name)
                mode = (info.external_attr >> 16) & 0xFFFF
                file_type = stat.S_IFMT(mode)
                if (info.create_system == 3 and file_type not in
                    (0, stat.S_IFDIR if info.is_dir() else stat.S_IFREG)):
                    issue(result.issues, "ZIP_FILE_TYPE", name)
                if info.flag_bits & 1:
                    issue(result.issues, "ZIP_ENCRYPTED", name)
                    continue
                try:
                    # ZipFile checks local header, size, compression and CRC as it reads.
                    data = archive.read(info)
                except (OSError, ValueError, RuntimeError, NotImplementedError,
                        zipfile.BadZipFile, EOFError, zlib.error, lzma.LZMAError) as exc:
                    issue(result.issues, "ZIP_ENTRY_READ_OR_CRC", name, str(exc))
                    continue
                if info.is_dir():
                    if data:
                        issue(result.issues, "DIRECTORY_HAS_DATA", name)
                    if legal:
                        result.directories.add(name)
                elif legal and not duplicate:
                    result.files[name] = data
            # File/dir ancestor collision, even without explicit directory entries.
            for name in result.files:
                parts = name.split("/")
                for ix in range(1, len(parts)):
                    parent = "/".join(parts[:ix])
                    if parent in result.files:
                        issue(result.issues, "PATH_ANCESTOR_COLLISION", name, parent)
    except (OSError, ValueError, zipfile.BadZipFile, EOFError, NotImplementedError, RuntimeError, zlib.error, lzma.LZMAError) as exc:
        issue(result.issues, "ZIP_FORMAT", detail=str(exc))
    return result


def read_bounded(path: Path) -> bytes:
    with path.open("rb") as file:
        raw = file.read(MAX_ARCHIVE + 1)
    if len(raw) > MAX_ARCHIVE:
        raise ValueError(f"archive exceeds {MAX_ARCHIVE} bytes: {path.name}")
    return raw


def require(condition, message):
    if not condition:
        raise ReferenceError(message)


def checked_archive(path: Path, expected_sha: str) -> InspectedZip:
    raw = read_bounded(path)
    require(sha(raw) == expected_sha, f"reference SHA-256 mismatch: {path.name}")
    result = inspect_zip(raw)
    require(not result.issues, f"reference ZIP invalid: {path.name}: {result.issues[:3]}")
    return result


def parse_manifest(raw: bytes) -> dict[str, str]:
    values = {}
    for line in raw.decode("utf-8").splitlines():
        checksum, sep, path = line.partition("  ")
        require(sep and SHA_RE.fullmatch(checksum) and safe_path(path)
                and not path.endswith("/") and path not in values,
                f"invalid manifest line: {line!r}")
        values[path] = checksum
    require(bool(values), "empty hash manifest")
    return values


def repo_bytes(repo: Path, relative: str) -> bytes:
    require(safe_path(relative), f"noncanonical repo path: {relative}")
    path = repo / relative
    require(path.resolve().is_relative_to(repo.resolve()), f"repo path escapes root: {relative}")
    require(not any((repo / Path(*relative.split("/")[:i])).is_symlink()
                    for i in range(1, len(relative.split("/")) + 1)),
            f"repo path symlink: {relative}")
    return path.read_bytes()


def class_owners(name: str, source_stems: set[str]) -> list[str]:
    return [stem for stem in source_stems if name == stem + ".class"
            or (name.startswith(stem + "$") and name.endswith(".class"))]


def class_header(data: bytes) -> tuple:
    if len(data) < 10:
        return None, None, None
    return struct.unpack(">IHH", data[:8])


@dataclass
class Reference:
    core_classes: dict[str, str]
    diagnostic_hash: str
    resources: dict[str, bytes]
    original_jar: bytes
    source_lock: dict
    evidence: dict


def load_reference(stage_path: Path, evidence_path: Path, repo: Path) -> Reference:
    """Derive expectations only from already pinned authority bytes, never candidate."""
    stage = checked_archive(stage_path, STAGE_SHA)
    q1 = checked_archive(evidence_path, EVIDENCE_SHA)
    lock_raw = stage.files["payload/source-lock.json"]
    require(sha(lock_raw) == BASE_LOCK_SHA, "47 source lock SHA mismatch")
    require(repo_bytes(repo, "payload/source-lock.json") == lock_raw, "repo source lock differs from 47")
    lock = parse_json(lock_raw)
    sources = lock["sources"]
    core = {s["java"]: s["sha256"] for s in sources if s["role"] == "core"}
    require(len(sources) == 94 and sum(s["role"] == "core" for s in sources) == 36
            and len(core) == 36 and all(safe_path(k) and k.endswith(".java")
                                         and SHA_RE.fullmatch(v) for k, v in core.items()),
            "unexpected source inventory")
    require({n.removeprefix("payload/src/core/") for n in stage.files
             if n.startswith("payload/src/core/") and n.endswith(".java")} == set(core),
            "47 core source set differs from lock")
    require({n.removeprefix("src/main/java/") for n in q1.files
             if n.startswith("src/main/java/")} == set(core) | {DIAGNOSTIC_SOURCE},
            "Q1 source set contains extra/missing sources")
    require({p.relative_to(repo / "payload/src/core").as_posix()
             for p in (repo / "payload/src/core").rglob("*.java")} == set(core),
            "repo core Java source set differs from lock")
    for name, digest in core.items():
        data = stage.files["payload/src/core/" + name]
        require(sha(data) == digest and q1.files["src/main/java/" + name] == data
                and repo_bytes(repo, "payload/src/core/" + name) == data,
                f"locked core source mismatch: {name}")
    require(repo_bytes(repo, "q1/src/main/java/" + DIAGNOSTIC_SOURCE)
            == q1.files["src/main/java/" + DIAGNOSTIC_SOURCE], "diagnostic source mismatch")
    witness = stage.files["build-witness/actual-classes.sha256"]
    stage_meta = parse_json(stage.files["STAGE-METADATA.json"])
    require(sha(witness) == stage_meta["actualClassManifestSHA"], "47 class manifest digest mismatch")
    all_classes = parse_manifest(witness)
    require(len(all_classes) == 417 and all_classes == lock["expected_classes"],
            "47 actual/expected class manifests disagree")
    stems = {n.removesuffix(".java") for n in core}
    core_classes = {}
    for name, digest in all_classes.items():
        owners = class_owners(name, stems)
        require(len(owners) <= 1, f"ambiguous core class owner: {name}")
        if owners:
            core_classes[name] = digest
    require(len(core_classes) == 259 and all(s + ".class" in core_classes for s in stems),
            "47 core class ownership set/count wrong")
    original = q1.files[JAR_ENTRY]
    require(sha(original) == ORIGINAL_JAR_SHA, "original Q1 JAR digest mismatch")
    archived = inspect_zip(original)
    require(not archived.issues, "original Q1 JAR malformed")
    final_manifest = parse_manifest(q1.files["evidence/final-jar-entry-manifest.sha256"])
    require(set(final_manifest) == set(core_classes) | RESOURCES | {DIAGNOSTIC}
            and final_manifest == {n: sha(b) for n, b in archived.files.items()}
            and all(final_manifest[n] == h for n, h in core_classes.items()),
            "Q1 final entry manifest does not equal original JAR and 47 class authority")
    require(all(class_header(archived.files[n]) == (0xCAFEBABE, 0, 65)
                for n in set(core_classes) | {DIAGNOSTIC}), "original Q1 class header invalid")
    resources = {n: archived.files[n] for n in RESOURCES}
    for name in (META, SOURCE_LOCK):
        require(q1.files["src/main/resources/" + name] == resources[name]
                and repo_bytes(repo, "q1/src/main/resources/" + name) == resources[name],
                f"Q1 archived/repo/JAR resource mismatch: {name}")
    qlock = parse_json(resources[SOURCE_LOCK])
    require(qlock["base_47_zip_sha256"] == STAGE_SHA and
            qlock["base_source_lock_sha256"] == BASE_LOCK_SHA and qlock["core_sources"] == core,
            "Q1 embedded source lock contradicts 47 authority")
    metadata_issues: list[dict] = []
    validate_metadata(resources[META], metadata_issues)
    require(not metadata_issues, f"reference metadata invalid: {metadata_issues}")
    return Reference(core_classes, final_manifest[DIAGNOSTIC], resources, original, qlock, {
        "base_commit": BASE_COMMIT, "stage47_sha256": STAGE_SHA,
        "q1_evidence_sha256": EVIDENCE_SHA, "original_q1_jar_sha256": ORIGINAL_JAR_SHA,
        "stage47_zip_entries": stage.entries, "q1_evidence_zip_entries": q1.entries,
        "reference_zip_crc": "PASS", "locked_core_sources": len(core),
        "core_source_hash_checks_by_location": {"stage47": 36, "q1_evidence": 36, "repo": 36},
        "stage47_class_manifest_entries": len(all_classes), "expected_core_classes": len(core_classes),
        "original_q1_jar_entries": archived.entries,
    })


def validate_metadata(data: bytes, issues: list):
    try:
        meta = parse_toml(data)
        mods = meta.get("mods")
        if (not isinstance(mods, list) or len(mods) != 1 or not isinstance(mods[0], dict)
                or mods[0].get("modId") != MOD_ID):
            issue(issues, "WRONG_MOD_ID", META, "expected exactly one " + MOD_ID)
        else:
            if mods[0].get("version") != "0.0.47-q1.research":
                issue(issues, "WRONG_MOD_VERSION", META)
            if "NOT PLAYABLE" not in str(mods[0].get("displayName", "")):
                issue(issues, "RESEARCH_STATUS_MISSING", META)
        if meta.get("modLoader") != "javafml" or meta.get("loaderVersion") != "[4,)":
            issue(issues, "WRONG_MOD_LOADER", META)
        dependencies = meta.get("dependencies")
        rows = dependencies.get(MOD_ID) if isinstance(dependencies, dict) else None
        if not isinstance(rows, list) or any(not isinstance(row, dict) for row in rows):
            issue(issues, "DEPENDENCY_SCHEMA", META)
            return
        if set(dependencies) != {MOD_ID}:
            issue(issues, "EXTRA_DEPENDENCY_OWNER", META)
        seen = set()
        for row in rows:
            name = row.get("modId")
            if not isinstance(name, str):
                issue(issues, "DEPENDENCY_SCHEMA", META, "invalid modId")
                continue
            if name in seen:
                issue(issues, "DUPLICATE_DEPENDENCY", META, name)
            seen.add(name)
            if name not in EXPECTED_DEPS:
                issue(issues, "EXTRA_DEPENDENCY", META, name)
            elif row != EXPECTED_DEPS[name]:
                issue(issues, "WRONG_DEPENDENCY", META, name)
        for name in sorted(set(EXPECTED_DEPS) - seen):
            issue(issues, "MISSING_DEPENDENCY", META, name)
    except (ValueError, UnicodeError, TypeError) as exc:
        issue(issues, "INVALID_TOML", META, str(exc))


def allowed_directories(paths: set[str]) -> set[str]:
    return {"/".join(p.split("/")[:ix]) + "/" for p in paths
            for ix in range(1, len(p.split("/")))}


def verify_candidate(raw: bytes, ref: Reference) -> dict:
    """Accumulate structural/content reasons BEFORE the final whole-JAR identity check."""
    archive = inspect_zip(raw)
    issues = list(archive.issues)
    observed = set(archive.files)
    # A failed central-directory read or an archive-wide budget rejection
    # cannot establish absence. Do not manufacture hundreds of missing entries.
    inventory_complete = not any(i["code"] in {"ZIP_FORMAT", "ZIP_LIMIT_EXCEEDED"}
                                 for i in archive.issues)
    core = set(ref.core_classes)
    expected = core | RESOURCES | {DIAGNOSTIC}
    byte_equal = 0
    class65 = 0
    for name in sorted(core):
        if name not in observed:
            if inventory_complete:
                issue(issues, "MISSING_CORE_CLASS", name)
        elif sha(archive.files[name]) != ref.core_classes[name]:
            issue(issues, "CORE_CLASS_MODIFIED", name)
        else:
            byte_equal += 1
    for name in sorted(observed):
        if name.endswith(".class"):
            if class_header(archive.files[name]) != (0xCAFEBABE, 0, 65):
                issue(issues, "CLASS_VERSION_OR_HEADER", name, "expected CAFEBABE minor 0 major 65")
            else:
                class65 += 1
        if name not in expected:
            code = ("EXTRA_CLASS" if name.endswith(".class") else
                    "FORBIDDEN_WORLDGEN_RESOURCE" if name.startswith(("data/", "assets/"))
                    else "EXTRA_RESOURCE")
            issue(issues, code, name)
    for name in sorted(archive.directories - allowed_directories(expected)):
        issue(issues, "EXTRA_DIRECTORY", name)
    if DIAGNOSTIC not in observed:
        if inventory_complete:
            issue(issues, "MISSING_DIAGNOSTIC_CLASS", DIAGNOSTIC)
    elif sha(archive.files[DIAGNOSTIC]) != ref.diagnostic_hash:
        issue(issues, "DIAGNOSTIC_CLASS_MODIFIED", DIAGNOSTIC)
    for name in sorted(RESOURCES):
        if name not in observed:
            if inventory_complete:
                issue(issues, "MISSING_RESOURCE", name)
            continue
        actual = archive.files[name]
        if name == META:
            validate_metadata(actual, issues)
        elif name == SOURCE_LOCK:
            try:
                if parse_json(actual) != ref.source_lock:
                    issue(issues, "SOURCE_LOCK_MISMATCH", name)
            except (ValueError, UnicodeError, TypeError) as exc:
                issue(issues, "INVALID_SOURCE_LOCK", name, str(exc))
        if actual != ref.resources[name]:
            issue(issues, "RESOURCE_BYTES_MODIFIED", name)
    content_ok = not issues
    candidate_sha = sha(raw)
    exact = candidate_sha == ORIGINAL_JAR_SHA
    if not exact:
        issue(issues, "JAR_SHA256_MISMATCH", detail="whole-JAR identity differs (checked last)")
    return {
        "schema": "tw002-q1-artifact-gate-v1", "status": "PASS" if not issues else "FAIL",
        "exit_code": 0 if not issues else 1, "reference": ref.evidence,
        "candidate": {"sha256": candidate_sha, "bytes": len(raw), "entries": archive.entries,
                      "file_entries": len(observed), "core_classes_byte_equal": byte_equal,
                      "class65_count": class65, "allowed_resources_present": len(RESOURCES & observed),
                      "diagnostic_classes_present": int(DIAGNOSTIC in observed),
                      "zip_crc_and_structure": "FAIL" if archive.issues else "PASS",
                      "content_identity": content_ok, "whole_jar_identity": exact},
        "issues": issues, "scope": "Q1 diagnostic only; game/loader/terrain/release UNVERIFIED",
    }


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stage47", required=True, type=Path)
    parser.add_argument("--q1-evidence", required=True, type=Path)
    parser.add_argument("--jar", required=True, type=Path)
    parser.add_argument("--repo", type=Path, default=Path(__file__).resolve().parents[2])
    args = parser.parse_args(argv)
    try:
        reference = load_reference(args.stage47, args.q1_evidence, args.repo)
        result = verify_candidate(read_bounded(args.jar), reference)
    except (ReferenceError, OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile) as exc:
        result = {"schema": "tw002-q1-artifact-gate-v1", "status": "UNVERIFIED",
                  "exit_code": 2, "issues": [{"code": "INPUT_OR_REFERENCE_ERROR", "entry": "",
                                             "detail": str(exc)}],
                  "scope": "authority/input failure; candidate not accepted"}
    print(json.dumps(result, ensure_ascii=True, sort_keys=True, indent=2))
    return result["exit_code"]


if __name__ == "__main__":
    sys.exit(main())
