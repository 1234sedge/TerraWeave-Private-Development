# TerraWeave A-prime local baseline working agreement

This project is a research baseline. Read README.md, ARTIFACTS.lock, payload/source-lock.json and existing tests before any change. Core data authority is exactly payload/src/core; research, verification and optional Windows native layer are separate roles. Avoid duplicated mechanisms or a second authoritative geography implementation.

Do not alter source locks/fixtures/tests to make a failing result pass. Do not add generated game artifacts, old mod binaries, raw historical evidence, dependency caches, saves or unrelated code to Git. Keep the original imported commit and all external archive hashes available. Keep changes small and grouped; prove exact tests, platform and unaudited gaps. No remote, external push, global Git/OS config or user world mutation without explicit approval. Never launch a game or accept EULA as part of a compile-only task.

Handoff 0001: TW001 owns integration. TW002 is authorized only a new tools/q1-artifact-gate/ independent verifier exercise (two Python scripts, README, scoped logs). No production/47/Q1 source or build modifications, no ordinary release, no remote writes. Report proposed patch, actual positive and negative tests, and original-byte preservation for TW001 review. No other permissions or protocol ownership are implied.
