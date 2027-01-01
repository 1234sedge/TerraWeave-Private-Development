# TW-002 Q1 artifact identity gate — diagnostic only / HOLD

## Scope and authority

Handoff 0001 + authorized repair 0002; source baseline `517a84e7903a95387519812c2671d04da47ea5ec`,
historical rollback `d3298f4cf2e1fda6e6a07ac95a62722a1da74245`.
The user's latest formal handoff names **tools/tw-002/** (the older imported
AGENTS/README name tools/q1-artifact-gate/). Only this directory's two Python
scripts and README are added/updated. Repair parent: `13e2360860e51a313958109bdaf4e76e1c9a2d5a`.
No production sources, locks, build scripts,
fixtures, or existing files changed. No game/EULA, install, remote, or merge.

This tool decides identity of the **one pinned Q1 research artifact**, not
whether a different or future Q1 artifact is safe or ready to publish.
It is not a Java verifier, loader, malware scanner, or compiler.

| Check | Authority |
|---|---|
| 47 and Q1 ZIP integrity | fixed SHA256 constants, ZIP CRC/read of every entry |
| 36 source files | 47 source lock, actual 47 source bytes, Q1 source bytes, canonical repo files |
| 259 core class bytes | 47 locked expected class map + actual 417-class witness; top-level and nested class ownership from 36 source stems |
| Diagnostic entry | single exact Q1 class, SHA from pinned final entry manifest independently checked against original embedded JAR |
| All 260 class headers | CAFEBABE, minor 0 and major 65 |
| Three resources only | pinned Q1 manifest, NeoForge TOML, source-lock JSON; TOML semantics and dependencies, source-lock semantics, and exact bytes |
| Candidate path/CRC/injection | canonical safe ZIP paths, duplicate and case-alias detection, file/dir conflicts, no symlink/special/encrypted files, bounded reads, complete expected file whitelist |
| Whole artifact identity | SHA256 of candidate, checked **after** collecting individual issues |

Only original exact bytes yield exit 0. Identical content repacked with a
different ZIP comment is still exit 1; JSON separately reports content and
whole-jar identity. Extra classes or resources are never permitted, including
foreign classes, vanilla world presets, data/assets and service descriptors.
A changed authority ZIP is rejected as untrusted **before** candidate examination.
No candidate-provided hashes establish any authority. Metadata and dependency
checks are semantic before the stricter byte comparisons. Directory entries
are optional for content comparison, but only expected ancestors are allowed.

## Use (Python 3.11+, standard library only)

Run from the candidate Git checkout. Use real paths to the unchanged attachments
and the Q1 diagnostic JAR copied out of the original Q1 evidence ZIP. No package
installation, source compilation, Java execution, game launch or network needed.

```sh
python3 -B tools/tw-002/q1_artifact_gate.py \
  --stage47 "$STAGE47" --q1-evidence "$Q1_EVIDENCE" \
  --jar "$CANDIDATE" --repo . > "$OUT/positive.json"
```

JSON goes to stdout. Exit 0 = PASS, 1 = candidate FAIL, 2 = untrusted/missing
authority or input/usage error (UNVERIFIED for input/authority failures; argparse
usage error uses ordinary stderr). The report includes all detected issues, not
just the whole-JAR SHA discrepancy. No files are extracted or executed.

Repair 0002 (P2-01): JSON and TOML use the same narrow parser boundary,
normalizing only decoder recursion errors to input ValueError. An iterative
container-depth check (maximum 128, root counted) makes the accepted depth
independent of Python decoder differences; no global recursion-limit change.
Candidate metadata/lock failures are INVALID_TOML/INVALID_SOURCE_LOCK;
resource byte mismatch and whole-JAR mismatch still appear. A reference
parse failure remains INPUT_OR_REFERENCE_ERROR / UNVERIFIED (exit 2).
The validated reference source lock is retained instead of reparsing it
inside the candidate error handler. Archive-wide ZIP_FORMAT/ZIP_LIMIT_EXCEEDED
failures no longer infer hundreds of missing entries from an unknown inventory;
individual CRC failures still report their associated missing entry.

```sh
export TW002_STAGE47="$STAGE47"
export TW002_Q1_EVIDENCE="$Q1_EVIDENCE"
# Use a NEW, empty directory outside Git for every test run.
export TW002_TEST_OUTPUT="$OUT/new-test-run"
export PYTHONPYCACHEPREFIX="$OUT/pycache"
python3 -m py_compile tools/tw-002/q1_artifact_gate.py tools/tw-002/test_q1_artifact_gate.py
python3 -B -m unittest discover -s tools/tw-002 -p test_q1_artifact_gate.py -v
```

Tests invoke the real CLI against the original and independent mutations, check
exact reason-code multisets and affected paths (whole SHA checked last), and save stdout JSON, stderr,
exit codes, candidate digests and before/after digest receipts. They create
mutated JARs only in the output directory. The original test copy uses exclusive
creation to prevent accidental overwrite; a nonempty output directory is
explicitly rejected. Deep TOML (1200/2000) and JSON (4000/10000) are exercised
in real CLI runs, alongside original and missing/tampered authorities.
Authority decoder fault injection is a separate in-process control, not a
claim that an altered authority can pass its pin. Portable unit checks cover illegal
paths, strict JSON/manifest parsing and malformed ZIPs. The test output may
contain intentionally invalid archives; do not install or publish them.

## Limitations and handoff

- This verifies SHA256 against the supplied locked class digests, **not** a
  fresh 47 compile or proof that the recorded witness was originally compiled
  correctly. The reference ZIPs and initial Git bundle are separate pinned
  artifacts. The handoff verifies the bundle/commit outside this Python gate;
  the gate verifies the actual selected repository source/lock bytes.
- ZIP logical-entry checks do not implement a full ZIP parser or Java
  class verifier. Exact whole-JAR digest additionally rejects non-content
  alterations (e.g. appended bytes, alternate compression, headers).
  Limits are 128 MiB input/expanded, 32 MiB per entry and 5000 entries.
- Python 3.12.16 tested; Python 3.11 is the minimum syntax/library target,
  but not executed here. Runtime, new compilation, FULL/NBT, geography,
  actual water, gameplay, engineering score and release remain UNVERIFIED.
- New legitimate artifacts require an independently reviewed new pin;
  do not update the frozen pins or relax gates to make a changed JAR pass.
- Rollback: switch to the recorded repair parent (or formal baseline) in a separate clean
  checkout (or omit this three-file patch). No rewrite of main or reset of
  user changes. Candidate remains unmerged until phone ChatGPT review,
  computer Codex review, computer Dot recommendation and owner approval.
