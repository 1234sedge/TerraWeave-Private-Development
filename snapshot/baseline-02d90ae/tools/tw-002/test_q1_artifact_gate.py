#!/usr/bin/env python3
"""Real pinned artifact integration tests; mutations are separate temporary JAR copies."""
from __future__ import annotations

import hashlib
import io
import json
import os
from pathlib import Path
import stat
import struct
import subprocess
import sys
import unittest
import warnings
from contextlib import redirect_stdout, redirect_stderr
from unittest.mock import patch
import zipfile

import q1_artifact_gate as gate

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
CORE = "tw/core/WorldKey.class"


def require_env(key):
    value = os.environ.get(key)
    if not value:
        raise RuntimeError(f"set {key} to the exact original input/output path")
    return Path(value).resolve()


def changed_byte(data):
    return data[:-1] + bytes([data[-1] ^ 1])


def rewrite(original, replacements=None, removed=(), additions=()):
    """Preserve original ZipInfo metadata where possible; do not mutate source JAR."""
    replacements = replacements or {}
    out = io.BytesIO()
    with zipfile.ZipFile(io.BytesIO(original)) as src, zipfile.ZipFile(out, "w") as dst:
        for info in src.infolist():
            if info.filename not in removed:
                dst.writestr(info, replacements.get(info.filename, src.read(info)))
        with warnings.catch_warnings():
            warnings.filterwarnings("ignore", message="Duplicate name:", category=UserWarning)
            for name, data in additions:
                dst.writestr(name, data)
    return out.getvalue()


class RealQ1Cases(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.stage = require_env("TW002_STAGE47")
        cls.evidence = require_env("TW002_Q1_EVIDENCE")
        cls.out = require_env("TW002_TEST_OUTPUT")
        if cls.out.is_relative_to(REPO):
            raise RuntimeError("test outputs must be outside repository")
        cls.out.mkdir(parents=True, exist_ok=True)
        if any(cls.out.iterdir()):
            raise RuntimeError("test output directory must be empty; choose a new directory")
        cls.inputs_before = {p: hashlib.sha256(p.read_bytes()).hexdigest()
                             for p in (cls.stage, cls.evidence)}
        cls.reference = gate.load_reference(cls.stage, cls.evidence, REPO)
        cls.original = cls.reference.original_jar
        cls.original_path = cls.out / "original-q1.jar"
        # Never overwrite an existing original copy.
        with cls.original_path.open("xb") as f:
            f.write(cls.original)
        with zipfile.ZipFile(io.BytesIO(cls.original)) as z:
            cls.core = z.read(CORE)
            cls.diag = z.read(gate.DIAGNOSTIC)
            cls.meta = z.read(gate.META)
            cls.lock = z.read(gate.SOURCE_LOCK)
        cls.records = []

    @classmethod
    def tearDownClass(cls):
        after = {p: hashlib.sha256(p.read_bytes()).hexdigest() for p in cls.inputs_before}
        copy_sha = hashlib.sha256(cls.original_path.read_bytes()).hexdigest()
        integrity = after == cls.inputs_before and copy_sha == gate.ORIGINAL_JAR_SHA
        (cls.out / "case-results.json").write_text(json.dumps({
            "cases": sorted(cls.records, key=lambda r: r["case"]),
            "inputs_before": {p.name: h for p, h in cls.inputs_before.items()},
            "inputs_after": {p.name: h for p, h in after.items()},
            "original_jar_copy_sha256_after": copy_sha, "originals_unchanged": integrity,
        }, indent=2) + "\n", encoding="utf-8")
        if not integrity:
            raise AssertionError("original evidence bytes changed")

    def invoke(self, name, candidate, expected_rc, expected_codes=(), *,
               stage=None, evidence=None, entry=None):
        if candidate is None:
            jar = self.original_path
        else:
            jar = self.out / (name + ".jar")
            with jar.open("xb") as f:
                f.write(candidate)
        cmd = [sys.executable, "-B", str(HERE / "q1_artifact_gate.py"),
               "--stage47", str(stage or self.stage), "--q1-evidence", str(evidence or self.evidence),
               "--jar", str(jar), "--repo", str(REPO)]
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=30, check=False)
        (self.out / (name + ".json")).write_text(proc.stdout, encoding="utf-8")
        (self.out / (name + ".stderr")).write_text(proc.stderr, encoding="utf-8")
        # Record raw stdout/stderr before validating even an invalid report.
        self.assertEqual(proc.stderr, "", (name, proc.stderr[-2000:]))
        result = json.loads(proc.stdout)
        codes = [i["code"] for i in result["issues"]]
        # Persist evidence before assertions so unexpected failure is still recorded.
        self.records.append({"case": name, "command": ["python3", "-B",
            "tools/tw-002/q1_artifact_gate.py", "--stage47", (stage or self.stage).name,
            "--q1-evidence", (evidence or self.evidence).name, "--jar", jar.name,
            "--repo", "<fixed working copy>"], "exit": proc.returncode,
            "expected_exit": expected_rc, "issues": codes, "expected_codes": list(expected_codes),
            "jar_sha256": gate.sha(jar.read_bytes())})
        self.assertEqual(proc.returncode, expected_rc, proc.stderr + proc.stdout)
        self.assertEqual(result["exit_code"], expected_rc)
        self.assertIn(result["status"], {0: {"PASS"}, 1: {"FAIL"}, 2: {"UNVERIFIED"}}[expected_rc])
        self.assertCountEqual(codes, expected_codes, (name, codes))
        self.assertEqual(result["schema"], "tw002-q1-artifact-gate-v1")
        if entry:
            for code, path in entry:
                self.assertTrue(any(i["code"] == code and i["entry"] == path
                                    for i in result["issues"]), result)
        if expected_rc == 1:
            self.assertEqual(codes[-1], "JAR_SHA256_MISMATCH")
            self.assertFalse(result["candidate"]["whole_jar_identity"])
            self.assertEqual(result["candidate"]["sha256"], gate.sha(jar.read_bytes()))
            # Every substantive negative must fail content separately from whole-jar hash.
            if set(expected_codes) - {"JAR_SHA256_MISMATCH"}:
                self.assertFalse(result["candidate"]["content_identity"])
        return result

    def test_01_original(self):
        r = self.invoke("01-original", None, 0)
        self.assertEqual(r["candidate"]["core_classes_byte_equal"], 259)
        self.assertEqual(r["candidate"]["class65_count"], 260)
        self.assertEqual(r["candidate"]["allowed_resources_present"], 3)
        self.assertEqual(r["reference"]["locked_core_sources"], 36)
        self.assertTrue(r["candidate"]["content_identity"])
        self.assertTrue(r["candidate"]["whole_jar_identity"])
        self.assertEqual(r["candidate"]["sha256"], gate.ORIGINAL_JAR_SHA)

    def test_02_core_modified(self):
        self.invoke("02-core-modified", rewrite(self.original, {CORE: changed_byte(self.core)}),
                    1, ["CORE_CLASS_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("CORE_CLASS_MODIFIED", CORE)])

    def test_03_core_missing(self):
        self.invoke("03-core-missing", rewrite(self.original, removed=[CORE]), 1,
                    ["MISSING_CORE_CLASS", "JAR_SHA256_MISMATCH"], entry=[("MISSING_CORE_CLASS", CORE)])

    def test_04_extra_class(self):
        path = "foreign/Extra.class"
        self.invoke("04-extra-class", rewrite(self.original, additions=[(path, self.core)]),
                    1, ["EXTRA_CLASS", "JAR_SHA256_MISMATCH"], entry=[("EXTRA_CLASS", path)])

    def test_05_diagnostic_version(self):
        wrong = self.diag[:6] + struct.pack(">H", 64) + self.diag[8:]
        self.invoke("05-diagnostic-version", rewrite(self.original, {gate.DIAGNOSTIC: wrong}),
                    1, ["CLASS_VERSION_OR_HEADER", "DIAGNOSTIC_CLASS_MODIFIED", "JAR_SHA256_MISMATCH"],
                    entry=[("CLASS_VERSION_OR_HEADER", gate.DIAGNOSTIC)])

    def test_06_duplicate_entry(self):
        self.invoke("06-duplicate-entry", rewrite(self.original, additions=[(CORE, self.core)]),
                    1, ["DUPLICATE_PATH", "JAR_SHA256_MISMATCH"], entry=[("DUPLICATE_PATH", CORE)])

    def test_07_illegal_path(self):
        path = "../escape.class"
        self.invoke("07-illegal-path", rewrite(self.original, additions=[(path, self.core)]),
                    1, ["ILLEGAL_PATH", "JAR_SHA256_MISMATCH"], entry=[("ILLEGAL_PATH", path)])

    def test_08_vanilla_world_preset(self):
        path = "data/minecraft/worldgen/world_preset/normal.json"
        self.invoke("08-world-preset", rewrite(self.original, additions=[(path, b"{}")]),
                    1, ["FORBIDDEN_WORLDGEN_RESOURCE", "JAR_SHA256_MISMATCH"], entry=[("FORBIDDEN_WORLDGEN_RESOURCE", path)])

    def test_09_wrong_mod_id(self):
        wrong = self.meta.replace(b'modId="terraweave_aprime_q1"', b'modId="other_mod"', 1)
        self.invoke("09-wrong-modid", rewrite(self.original, {gate.META: wrong}), 1,
                    ["WRONG_MOD_ID", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("WRONG_MOD_ID", gate.META)])

    def test_10_dependency_missing(self):
        marker = b'[[dependencies.terraweave_aprime_q1]]\nmodId="minecraft"'
        wrong = self.meta[:self.meta.index(marker)]
        self.invoke("10-dependency-missing", rewrite(self.original, {gate.META: wrong}), 1,
                    ["MISSING_DEPENDENCY", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("MISSING_DEPENDENCY", gate.META)])

    def test_11_source_lock_wrong(self):
        wrong = json.loads(self.lock)
        wrong["core_sources"]["tw/core/WorldKey.java"] = "0" * 64
        self.invoke("11-source-lock-wrong", rewrite(self.original, {gate.SOURCE_LOCK: json.dumps(wrong).encode()}),
                    1, ["SOURCE_LOCK_MISMATCH", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("SOURCE_LOCK_MISMATCH", gate.SOURCE_LOCK)])

    def test_12_crc_invalid(self):
        # Create a stored manifest entry, then alter its raw local payload without updating CRC.
        stored = zipfile.ZipInfo(gate.MANIFEST)
        byte_data = rewrite(self.original, removed=[gate.MANIFEST],
                            additions=[(stored, self.reference.resources[gate.MANIFEST])])
        with zipfile.ZipFile(io.BytesIO(byte_data)) as z:
            info = z.getinfo(gate.MANIFEST)
            n, x = struct.unpack_from("<HH", byte_data, info.header_offset + 26)
            offset = info.header_offset + 30 + n + x
        changed = bytearray(byte_data)
        changed[offset] ^= 1
        self.invoke("12-crc-invalid", bytes(changed), 1, ["ZIP_ENTRY_READ_OR_CRC", "MISSING_RESOURCE", "JAR_SHA256_MISMATCH"],
                    entry=[("ZIP_ENTRY_READ_OR_CRC", gate.MANIFEST)])

    def test_13_extra_resource(self):
        path = "META-INF/services/java.nio.file.spi.FileSystemProvider"
        self.invoke("13-extra-resource", rewrite(self.original, additions=[(path, b"evil.Provider\n")]),
                    1, ["EXTRA_RESOURCE", "JAR_SHA256_MISMATCH"], entry=[("EXTRA_RESOURCE", path)])

    def test_14_manifest_injection(self):
        wrong = self.reference.resources[gate.MANIFEST].replace(b"\r\n\r\n", b"\r\nClass-Path: foreign.jar\r\n\r\n")
        self.invoke("14-manifest-injection", rewrite(self.original, {gate.MANIFEST: wrong}), 1,
                    ["RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("RESOURCE_BYTES_MODIFIED", gate.MANIFEST)])

    def test_15_symlink(self):
        info = zipfile.ZipInfo("foreign-link")
        info.create_system = 3
        info.external_attr = (stat.S_IFLNK | 0o777) << 16
        self.invoke("15-symlink", rewrite(self.original, additions=[(info, b"../../secret")]),
                    1, ["ZIP_FILE_TYPE", "EXTRA_RESOURCE", "JAR_SHA256_MISMATCH"])

    def test_16_alias(self):
        path = CORE.lower()
        self.invoke("16-case-alias", rewrite(self.original, additions=[(path, self.core)]),
                    1, ["PATH_ALIAS", "EXTRA_CLASS", "JAR_SHA256_MISMATCH"], entry=[("PATH_ALIAS", path)])

    def test_17_repack_content_identical(self):
        # Change ZIP comment only. Semantic identity passes, pinned byte identity fails last.
        result = self.invoke("17-repack", self.original[:-2] + struct.pack("<H", 4) + b"TEST",
                             1, ["JAR_SHA256_MISMATCH"])
        self.assertTrue(result["candidate"]["content_identity"])

    def test_18_reference_tamper(self):
        # Authority error must not be misreported as candidate rejection or acceptance.
        tampered = self.out / "18-tampered-reference.zip"
        with tampered.open("xb") as f:
            f.write(self.stage.read_bytes() + b"EXTRA")
        self.invoke("18-reference-tamper", None, 2, ["INPUT_OR_REFERENCE_ERROR"] , stage=tampered)

    def test_19_wrong_dependency_version(self):
        wrong = self.meta.replace(b"[21.1.268,21.2)", b"[21.1.269,21.2)")
        self.invoke("19-dependency-wrong-version", rewrite(self.original, {gate.META: wrong}),
                    1, ["WRONG_DEPENDENCY", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("WRONG_DEPENDENCY", gate.META)])

    def test_20_duplicate_source_lock_json_key(self):
        wrong = self.lock.replace(b'"base_47_zip_sha256":', b'"base_47_zip_sha256":"forged",\n"base_47_zip_sha256":', 1)
        self.invoke("20-source-lock-duplicate-key", rewrite(self.original, {gate.SOURCE_LOCK: wrong}), 1,
                    ["INVALID_SOURCE_LOCK", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"], entry=[("INVALID_SOURCE_LOCK", gate.SOURCE_LOCK)])


    def test_21_deep_toml_1200(self):
        self.deep_toml(1200, "21-deep-toml-1200")

    def test_22_deep_toml_2000(self):
        self.deep_toml(2000, "22-deep-toml-2000")

    def deep_toml(self, depth, name):
        wrong = b"a=" + b"[" * depth + b"0" + b"]" * depth
        self.invoke(name, rewrite(self.original, {gate.META: wrong}), 1,
                    ["INVALID_TOML", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"],
                    entry=[("INVALID_TOML", gate.META), ("RESOURCE_BYTES_MODIFIED", gate.META)])

    def test_23_deep_json_4000(self):
        self.deep_json(4000, "23-deep-json-4000")

    def test_24_deep_json_10000(self):
        self.deep_json(10000, "24-deep-json-10000")

    def deep_json(self, depth, name):
        wrong = b'{"x":' + b"[" * depth + b"0" + b"]" * depth + b"}"
        self.invoke(name, rewrite(self.original, {gate.SOURCE_LOCK: wrong}), 1,
                    ["INVALID_SOURCE_LOCK", "RESOURCE_BYTES_MODIFIED", "JAR_SHA256_MISMATCH"],
                    entry=[("INVALID_SOURCE_LOCK", gate.SOURCE_LOCK),
                           ("RESOURCE_BYTES_MODIFIED", gate.SOURCE_LOCK)])

    def test_25_missing_authority(self):
        self.invoke("25-missing-authority", None, 2, ["INPUT_OR_REFERENCE_ERROR"],
                    evidence=self.out / "does-not-exist.zip")

    def test_26_deep_tampered_authority(self):
        # Never change the actual authority. Even a syntactically deep document
        # inside an otherwise readable evidence ZIP cannot override the pin.
        path = self.out / "26-deep-tampered-authority.zip"
        path.write_bytes(rewrite(self.evidence.read_bytes(), {
            "src/main/resources/" + gate.SOURCE_LOCK:
                b'{"x":' + b"[" * 4000 + b"0" + b"]" * 4000 + b"}"}))
        self.invoke("26-deep-tampered-authority", None, 2, ["INPUT_OR_REFERENCE_ERROR"],
                    evidence=path)

    def test_27_authority_parser_recursion(self):
        # Fault injection, NOT a real modified pinned artifact: exercise the
        # authority parse path (which SHA checks normally prevent reaching).
        for module, method in ((gate.json, "loads"), (gate.tomllib, "loads")):
            with self.subTest(parser=method, module=module.__name__):
                stdout, stderr = io.StringIO(), io.StringIO()
                with patch.object(module, method, side_effect=RecursionError("injected")), \
                     redirect_stdout(stdout), redirect_stderr(stderr):
                    rc = gate.main(["--stage47", str(self.stage), "--q1-evidence", str(self.evidence),
                                    "--jar", str(self.original_path), "--repo", str(REPO)])
                result = json.loads(stdout.getvalue())
                self.assertEqual((rc, result["exit_code"], result["status"]), (2, 2, "UNVERIFIED"))
                self.assertEqual([i["code"] for i in result["issues"]], ["INPUT_OR_REFERENCE_ERROR"])
                self.assertEqual(stderr.getvalue(), "")
                (self.out / ("27-authority-" + module.__name__ + ".json")).write_text(stdout.getvalue())

    def test_28_bad_zip_no_missing_cascade(self):
        self.invoke("28-invalid-zip", b"not a zip", 1,
                    ["ZIP_FORMAT", "JAR_SHA256_MISMATCH"])

    def test_29_zip_limit_no_missing_cascade(self):
        out = io.BytesIO()
        with zipfile.ZipFile(out, "w") as z:
            for i in range(gate.MAX_ENTRIES + 1):
                z.writestr(f"{i}.txt", b"")
        self.invoke("29-zip-limit", out.getvalue(), 1,
                    ["ZIP_LIMIT_EXCEEDED", "JAR_SHA256_MISMATCH"])


class PureChecks(unittest.TestCase):
    def test_illegal_names(self):
        for path in ("", "/", "/a", "../a", "a/../x", "./a", "a//b", "C:/a", "a\\b",
                     "a\x00b", "a/..", "a/.", "a. ", "a/é"):
            with self.subTest(path=path):
                self.assertFalse(gate.safe_path(path))
        for path in ("META-INF/MANIFEST.MF", "tw/core/", "tw/core/X$Inner.class"):
            self.assertTrue(gate.safe_path(path))

    def test_input_json_and_manifest(self):
        for data in (b'{"a":1,"a":2}', b'{"a": NaN}'):
            with self.assertRaises(ValueError):
                gate.parse_json(data)
        with self.assertRaises(gate.ReferenceError):
            gate.parse_manifest((("a" * 64 + "  a.class\n") * 2).encode())

    def test_document_depth_boundary(self):
        limit = gate.MAX_DOCUMENT_DEPTH
        for depth, expected_valid in ((limit - 1, True), (limit, False)):
            array = b"[" * depth + b"0" + b"]" * depth
            for parser, raw in ((gate.parse_json, b'{"x":' + array + b"}"),
                                (gate.parse_toml, b"x=" + array)):
                with self.subTest(parser=parser.__name__, depth=depth):
                    if expected_valid:
                        self.assertIn("x", parser(raw))
                    else:
                        with self.assertRaisesRegex(ValueError, "nesting exceeds"):
                            parser(raw)

    def test_zip_format_error(self):
        archive = gate.inspect_zip(b"not a zip")
        self.assertIn("ZIP_FORMAT", [i["code"] for i in archive.issues])


if __name__ == "__main__":
    unittest.main(verbosity=2)
