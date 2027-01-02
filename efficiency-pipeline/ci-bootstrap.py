#!/usr/bin/env python3
"""Transport-only GitHub CI adapter for the existing frozen research pipeline.

Stages immutable inputs into a fresh Linux workspace, runs the existing gates
once, and copies bounded evidence. Never approves source edits or a release.
"""
import argparse
import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import subprocess
import sys
import tarfile
import zipfile

INPUTS = {
    "pipeline.py": "c42d91318adbc0d2fcf1a60bbe3c94b08f6bad9161e4792afdfc4ec089fd1fbb",
    "pack-handoff.py": "cd98ff4763cce7cbe2334e6acc0947d3c510930b2beb93668a8213518cd69561",
    "task.json": "cc4b6b73c63bb415113ae0699c1381ad1010aaa4879e58aa0f6174844f9de8e2",
    "review-receipt.json": "7fd1d4ed5467807fbdf6d8e0c4860babc3bbad32d008465885ad21615e2ae2ac",
    "test-pipeline.py": "ff12b8ef9a9125460daa56c596854e75bd0a0726086fde8a17d391df83317ed1",
    "test-pack-handoff.py": "6867ece726713d872ce8ffba78693e875f7ba991746d8de844d56859d9ad8457",
}
REPLAY = "0000000000000000000000000000000000000000000000000000000000000000"
JDK_ARCHIVE = "bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e"
JDK_SIZE = 207869899
JDK_ROOT = "jdk-21.0.13.1+2"
JDK_URL = ("https://github.com/adoptium/temurin21-binaries/releases/download/"
           "jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz")
JDK_FILES = {
    "bin/java": "75fc4bd3b528a2058a94fa2249a620c73c0717d652e9a072be1e13ba2fcc10dc",
    "release": "6e5af5fd8dd18811f37933a8f9be2d27ef64884b32f6f63a1df24d7a6c1299e0",
}
REPLAY_ROOTS = {"pilot-root", "thermal-root", "pilot-review", "pilot-stage", "TW010"}
LIMIT = 5_000_000


def need(ok, why):
    if not ok:
        raise ValueError(why)


def sha_file(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def sha_bytes(data):
    return hashlib.sha256(data).hexdigest()


def direct(path, *, directory=False, fresh=False):
    path = path.absolute()
    need(path.resolve() == path and not path.is_symlink(), "not a direct path: " + str(path))
    if fresh:
        need(not path.exists() and path.parent.is_dir(), "not a fresh path: " + str(path))
    else:
        need(path.is_dir() if directory else path.is_file(), "missing input: " + str(path))
    return path


def distinct(a, b):
    need(not (a.is_relative_to(b) or b.is_relative_to(a)), "overlapping paths: " + str(a) + " and " + str(b))


def relpath(name):
    p = PurePosixPath(name)
    need(name and p.as_posix() == name and not p.is_absolute() and "\\" not in name
         and all(part not in ("", ".", "..") for part in name.split("/"))
         and not any(ord(c) < 32 or ord(c) == 127 or c in '<>:"|?*' for c in name),
         "unsafe replay member: " + repr(name))
    return p


def json_write(path, obj):
    path.write_text(json.dumps(obj, sort_keys=True, indent=2) + "\n", encoding="utf-8")


def run(evidence, label, argv, cwd, expect=0, marker=None, stderr_marker=None):
    argv = [str(a) for a in argv]
    json_write(evidence / (label + ".command.json"), argv)
    with (evidence / (label + ".stdout")).open("wb") as out, (evidence / (label + ".stderr")).open("wb") as err:
        result = subprocess.run(argv, cwd=cwd, stdout=out, stderr=err, check=False, timeout=240)
    (evidence / (label + ".exit")).write_text(str(result.returncode) + "\n", encoding="ascii")
    need(result.returncode == expect, f"{label}: exit {result.returncode}, expected {expect}")
    if marker:
        need(marker in (evidence / (label + ".stdout")).read_bytes(), label + ": missing positive witness")
    if stderr_marker:
        need(stderr_marker in (evidence / (label + ".stderr")).read_bytes(), label + ": wrong negative witness")
    print(label, "PASS", "exit=" + str(result.returncode), flush=True)


def replay_unpack(repo, work):
    archive = direct(repo / "efficiency-pipeline/replay-inputs.zip")
    need(archive.stat().st_size == 2_480_768, "replay archive SHA/size mismatch")
    data = archive.read_bytes()
    need(len(data) == 2_480_768 and sha_bytes(data) == REPLAY, "replay archive SHA/size mismatch")
    # Contents are verified from the same pinned byte object before writing.
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        infos = z.infolist()
        names = [i.filename for i in infos]
        need(len(names) == len(set(names)) == 304 and len({n.casefold() for n in names}) == 304,
             "replay member cardinality/collision")
        need(sum(i.file_size for i in infos) == 11_181_409, "replay expansion budget mismatch")
        for i in infos:
            p = relpath(i.filename)
            need(i.filename == "SHA256SUMS.txt" or p.parts[0] in REPLAY_ROOTS, "unexpected replay root")
            need(not i.is_dir() and stat.S_IFMT(i.external_attr >> 16) == stat.S_IFREG,
                 "nonregular replay member")
            need(not (work / p).exists(), "replay would overwrite staged data")
        table = {}
        for line in z.read("SHA256SUMS.txt").decode("utf-8").splitlines():
            h, name = line.split("  ", 1)
            need(re.fullmatch(r"[0-9a-f]{64}", h) and name not in table, "invalid replay manifest")
            table[name] = h
        need(set(table) == set(names) - {"SHA256SUMS.txt"}, "replay manifest coverage mismatch")
        for name, expected in table.items():
            need(sha_bytes(z.read(name)) == expected, "replay inner SHA mismatch: " + name)
        for name in names:
            target = work / relpath(name)
            target.parent.mkdir(parents=True, exist_ok=True)
            with target.open("xb") as f:
                f.write(z.read(name))
    print("fixed replay ZIP, 304 regular entries and 303 inner SHA256: PASS", flush=True)


def stage_jdk(work, evidence, supplied_archive):
    archive = work / "jdk-archive.tar.gz"
    if supplied_archive is not None:
        supplied_archive = direct(supplied_archive)
        need(supplied_archive.stat().st_size == JDK_SIZE, "JDK archive SHA/size mismatch")
        shutil.copyfile(supplied_archive, archive)
    else:
        run(evidence, "jdk-download", ["curl", "--fail", "--silent", "--show-error", "--location",
            "--proto", "=https", "--proto-redir", "=https", "--connect-timeout", "20", "--max-time", "180",
            "--retry", "1", "--max-filesize", str(JDK_SIZE), "--output", archive, JDK_URL], work)
    need(archive.stat().st_size == JDK_SIZE and sha_file(archive) == JDK_ARCHIVE, "JDK archive SHA/size mismatch")
    target = work / "TW009/toolchain"
    target.mkdir(parents=True, exist_ok=False)
    with tarfile.open(archive, "r:gz") as tar:
        members = tar.getmembers()
        need(len(members) == 542 and sum(m.size for m in members) == 361802982, "JDK tar member budget mismatch")
        for m in members:
            need(relpath(m.name).parts[0] == JDK_ROOT and (m.isfile() or m.isdir() or m.issym()), "unexpected JDK tar member")
        # Python 3.12 data filter denies absolute/traversing link targets,
        # special files and escaping extraction. The legal-license symlinks
        # contained in the verified JDK are relative and internal.
        tar.extractall(target, members=members, filter="data")
    jdk = target / "jdk21"
    (target / JDK_ROOT).rename(jdk)
    for name, expected in JDK_FILES.items():
        need(sha_file(direct(jdk / name)) == expected, "JDK file SHA mismatch: " + name)
    archive.unlink()
    return jdk


def gate_evidence(work, evidence, failed):
    result = work / "result"
    if not result.is_dir():
        return
    for name in ("status.json", "verification.json"):
        p = result / name
        if p.is_file() and not p.is_symlink():
            shutil.copyfile(p, evidence / name)
    packed = result / "evidence-HOLD.zip"
    if not failed:
        need(packed.is_file() and packed.stat().st_size <= LIMIT, "full pipeline evidence missing/over budget")
        with zipfile.ZipFile(packed) as z:
            need(z.testzip() is None, "full pipeline evidence CRC failure")
        shutil.copyfile(packed, evidence / packed.name)
    else:
        # On failure, retain only raw gate logs in a bounded ZIP, not the JDK,
        # copied source tree, unverified payload, or other runner files.
        log_root = result / "logs"
        legacy_root = result / "legacy/gate-logs"
        files = [p for root in (log_root, legacy_root) if root.is_dir()
                 for p in root.rglob("*") if p.is_file() and not p.is_symlink()]
        if files:
            dest = evidence / "failed-gates.zip"
            with zipfile.ZipFile(dest, "x", compression=zipfile.ZIP_DEFLATED) as z:
                for p in sorted(files):
                    z.write(p, p.relative_to(result).as_posix())
            if dest.stat().st_size > LIMIT:
                dest.unlink()
                (evidence / "failure-evidence-limit.txt").write_text("Failed gate logs exceed the 5 MB artifact budget; runner logs retained until job ends.\n", encoding="utf-8")


def entry():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--repo", type=Path, required=True)
    p.add_argument("--work", type=Path, required=True)
    p.add_argument("--evidence", type=Path, required=True)
    p.add_argument("--revision", required=True)
    p.add_argument("--jdk-archive", type=Path, help="local verification only; same complete archive SHA required")
    x = p.parse_args()
    repo = direct(x.repo, directory=True)
    work = direct(x.work, fresh=True)
    evidence = direct(x.evidence, fresh=True)
    for a, b in ((repo, work), (repo, evidence), (work, evidence)):
        distinct(a, b)
    need(re.fullmatch(r"[0-9a-f]{40}", x.revision), "invalid checked-out revision")
    evidence.mkdir()
    state = {"status": "CI_HOLD_FAILED", "revision": x.revision, "scope": "FROZEN_RESEARCH_ADAPTER_ONLY",
             "release": "HOLD", "minecraft": "NOT_RUN", "branch_protection": "NOT_CONFIGURED_BY_CI"}
    stage = "stage"
    try:
        work.mkdir()
        src = work / "efficiency-pipeline"
        src.mkdir()
        for name, expected in INPUTS.items():
            original = direct(repo / "efficiency-pipeline" / name)
            need(original.stat().st_size <= 100_000, "frozen CI input over budget: " + name)
            data = original.read_bytes()
            need(len(data) <= 100_000 and sha_bytes(data) == expected, "frozen CI input SHA mismatch: " + name)
            (src / name).write_bytes(data)
        replay_unpack(repo, work)
        stage = "toolchain"
        jdk = stage_jdk(work, evidence, x.jdk_archive)
        stage = "negative-controls"
        cmd = [sys.executable, "-I", "-B", src / "pipeline.py", "--workspace", work,
               "--task", src / "task.json", "--jdk", jdk]
        bad_out = work / "bad-pin-result"
        run(evidence, "bad-task-pin", [*cmd, "--task-sha", "0" * 64, "--out", bad_out, "--mode", "full"],
            work, expect=1, stderr_marker=b"PIPELINE_HOLD preflight task SHA mismatch")
        need(not bad_out.exists(), "negative test produced output")
        run(evidence, "pipeline-self-tests", [sys.executable, "-I", "-B", src / "test-pipeline.py"],
            work, marker=b"TOTAL 19 PASS")
        run(evidence, "pack-self-tests", [sys.executable, "-I", "-B", src / "test-pack-handoff.py"],
            work, marker=b"TOTAL 20 PASS")
        stage = "full-gates"
        run(evidence, "frozen-pipeline", [*cmd, "--task-sha", INPUTS["task.json"], "--out", work / "result", "--mode", "full"],
            work, marker=b"RESEARCH_STAGE_GATES_PASS_HOLD")
        verdict = json.loads((work / "result/status.json").read_text(encoding="utf-8"))
        need(verdict.get("status") == "RESEARCH_STAGE_GATES_PASS_HOLD" and verdict.get("release") == "HOLD"
             and verdict.get("minecraft") == "NOT_RUN" and verdict.get("targeted_modes") == 4
             and verdict.get("legacy_gates") == 47 and verdict.get("frozen_geography") == 28
             and verdict.get("original_inputs_unchanged") is True, "wrong frozen pipeline verdict")
        stage = "evidence"
        gate_evidence(work, evidence, failed=False)
        need(sha_file(evidence / "evidence-HOLD.zip") == verdict.get("evidence_sha256"), "artifact SHA mismatch")
        state.update(status="CI_RESEARCH_GATES_PASS_HOLD", targeted_modes=4, legacy_gates=47,
                     frozen_geography=28, pipeline_negative_controls=19, pack_controls=20,
                     bad_task_pin_exit=1, pipeline_compilations=1,
                     evidence_sha256=verdict["evidence_sha256"])
        print(state["status"], "release=HOLD", "minecraft=NOT_RUN", flush=True)
        return 0
    except (ValueError, OSError, KeyError, TypeError, zipfile.BadZipFile, tarfile.TarError, subprocess.SubprocessError) as exc:
        state.update(stage=stage, reason=str(exc))
        print("CI_HOLD_FAILED", stage, str(exc), file=sys.stderr, flush=True)
        try:
            gate_evidence(work, evidence, failed=True)
        except (ValueError, OSError, zipfile.BadZipFile) as collect:
            state["failure_evidence_error"] = str(collect)
        return 1
    finally:
        json_write(evidence / "ci-status.json", state)


if __name__ == "__main__":
    sys.exit(entry())
