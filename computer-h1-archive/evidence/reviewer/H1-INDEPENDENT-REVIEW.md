# H1 independent review — PASS within conditional research scope; HOLD overall
Fixed parent commit 6618dd4fe242617b7a76853925d4ec779fb42d2c, source lock b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3. Parent worktree clean at end. Candidate source hash 86ff8247eccd369a6b46495966a4d214919139fabe8aa765ff73e3264ea56b04; author gate hash 1703d86da56d67d129dea6b5b58ca14365d3120a6a00932d169cda31ebce5cfc. No production or remote changes.

## Actual build/replay
Native Java 21.0.13.1 Debian compiler module (-source 21 -target 21, not --release 21 because standalone javac absent). Clean build matched all 456 locked parent class hashes; 38 OB4 overlay classes individually matched expected frozen bytes and exact complete set. Parent, OB1, overlay, H1 (12 implementation classes), author gate (1), and independent R2 gate (2) all class-major 65, names disjoint across roots. Candidate author gate repeated independently in EA/DA × forward/reverse: 13,428 checks, 20 rejected, 4 positive/2 zero/10 unknown each, stdout byte-identical to all four author-mode results. Independent H1 R2 gate EA/DA × forward/reverse: 1,387 assertions, 44 rejected, 14 accepted, 10 UNKNOWN each; logs all identical. Do not sum repeated assertion counts as independent case coverage. Parent independent 476 checks, 1 rejection, 4 positive, all four modes identical. Old focused actual replay: OB3 1497, OB4 943, land 146, H0 348670, drainage 700439, basin 1202, exits zero. OB3 and OB4 old outputs byte-identical, H0/drainage/basin generated frozen geographic digest evidence matched exact reference values.

## Cross-domain witness
Two real H0 seeds (gold 6542668978087074185 and independent -6139345139156314073), 5x5 unit windows around both exact pilot sites; every computed path step/endpoint agrees with independent direct SurfaceDrainage result, geometry is unchanged by conditional deposit. The independent seed explicitly rejects thermal bind: positive thermal authority belongs only to original golden seed/pilot sites, never invented for arbitrary terrain. Author gate separately exercised seed42 geometry and controlled nested basin. Open boundaries terminate the geometric path explicitly, do not transfer water; H0 actual water remains UNKNOWN. No natural ambiguous route was witnessed in our H1 real windows; old SurfaceDrainage controlled topology cases passed with ambiguity, and H1 switch explicitly terminates AMBIGUOUS_GEOMETRY without transport. This is not an actual ambiguous terrain runoff result.

Actual two-site 1025x1 unit grid (no external geometry fabricated): mechanical 0.125kg per pilot cell yields .25kg, .00025m3 (also .00025 world-block^3 only within declared 1m/block scale). Mixed .8kg actual request exceeds HIGH liquid inventory but LOW accepts; aggregate is absent, not partial mass. Independent test directly recomputes each accepted original OB3 debit/credit water and H residual from actual parent states and exact ledger object values, verifies own conditional mass, volume, reference enthalpy, unchanged receiving tank in OB4 (not double-credit), excludes the ~999kg original artificial LOW tank. Zero receipt contributes zero; unknown receipt contributes no aggregate. Negative cases for invalid epoch, mapping/revision, foreign world/seed, coarse grid, missing bed, offgrid/nonpilot column, duplicate input, empty input, negative/NaN/infinite amount. Repeated pure calls return exactly equal counterfactuals; no persistent consumption or inventory exists and the public diagnostic records cannot be accepted as input by any H1 API.

## Verdict
No blocking issue identified within the H1 isolated diagnostic scope. Do not promote as rainfall or actual storage/transport: no atmospheric path, hydrologic face connectivity, actual reservoir, ground/water head, flux rate, time integration, actual world-scale volume or persisted settlement. Real physical inflow/outflow/soil water and mineable/generated world water remain unknown. BasinStorage.observe is only a conditional geometric capacity view; no solveAssumed, no solid EpochSettlement use. Cross-JDK --release packaging, all 47 old gates anew, real Minecraft FULL, compatibility, real hydrologic performance, runtime scale remain UNVERIFIED in this independent review. Keep candidate HOLD, no new whole-mod engineering score. No use of Codex.

## Evidence SHA256
d3b9a6637ae2f65bcf234488608f053d6f3684d4492a09a1d0e18ab37d53935d  H1ParentWitness.java
cdf9862ab0de1753ff97de1ce88c0c0f304cba800f69451d775041845c25fc62  H1IndependentGate.java
3573df059ce3c5a241002134eb5524b82fcf9dca2ec06e8c265aa983d91e4ef9  witness-ea-forward.stdout
094ce6f8fb54130e175e5229f32899f9dfbf6934bf79ae8e740765d1d5c8de1a  h1-r2-ea-forward.stdout
094ce6f8fb54130e175e5229f32899f9dfbf6934bf79ae8e740765d1d5c8de1a  h1-r2-ea-reverse.stdout
094ce6f8fb54130e175e5229f32899f9dfbf6934bf79ae8e740765d1d5c8de1a  h1-r2-da-forward.stdout
094ce6f8fb54130e175e5229f32899f9dfbf6934bf79ae8e740765d1d5c8de1a  h1-r2-da-reverse.stdout
699f277cbd2f71d5a77bbede8610cbe70e363b065a5b74d629c7c93758594384  h1-author-ea-forward.stdout
699f277cbd2f71d5a77bbede8610cbe70e363b065a5b74d629c7c93758594384  h1-author-ea-reverse.stdout
699f277cbd2f71d5a77bbede8610cbe70e363b065a5b74d629c7c93758594384  h1-author-da-forward.stdout
699f277cbd2f71d5a77bbede8610cbe70e363b065a5b74d629c7c93758594384  h1-author-da-reverse.stdout
2986d7c0a2c9ffe3a580e8a621eef95dfd5c38ab63767db0fcfd926b0f616faf  h1-classes.sha256
cd3b571ac8c255925357728f5a5d092ff70202df63be883a380a5a2d58fb3b43  parent-build.log
3ca6321fd664cbc20029e4b50ff4da5a88a6fff2575ea7ab588970696aeb7e8d  overlay-verify.log
967e6ffb598c8eaee9fe4c21f433a16ca52f8f49b30ba4a6945207d9fab8736a  core/actual-classes.sha256
4d463f7e5d9334438b3cb75aa3d8ff4c83af73d215e38a01a0b2c37a679294cb  ob3.stdout
3e9bb6d3cbf712135f135d989c238cb29bffe60d08869062d70dcbbdfdacd6da  ob4.stdout
33439c28ddd7d4157b32835cdb027dbed62c93c4aeb135d4633bdf3cec01e7f7  land.stdout
2d2486c10470c12d889dea9efe1d9f2114a0026da20ab01b8b7984e4437b8b82  s1b1.stdout
5365f8c9f528455fd8a5443952b7e00d949f40c46fc64fcf420808ec32bcc5ac  drainage.stdout
a7049e18cc1ba09d45059cc490d19e3ff3511f9fc989faf9b9399acdc7b39075  basin.stdout
