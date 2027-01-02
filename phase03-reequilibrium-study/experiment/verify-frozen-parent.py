"""Verify against historical source and class SHA receipts, without changing originals."""
from pathlib import Path
from hashlib import sha256
import runpy
runpy.run_path('phase03-deposition-study/experiment/verify-frozen-parent.py')
ob3=Path('phase03-deposition-study/experiment')
def ck(p,h):assert sha256(p.read_bytes()).hexdigest()==h,p
ck(ob3/'src/tw/experiment/CondensateDepositionExperiment.java','67a36b332c0d65481c83226cd5083800618395cef0afdc1ac65aaa46ba76b26b')
ck(ob3/'src/tw/experiment/CondensateDepositionActualGate.java','dfd81e10871d80105bb3202e1aca7c14c2eaae08ad2310b4cd466c2664f78904')
ck(ob3/'classes.sha256','2508def86342c009ab06483e3dfbb5b62877b0d87e0c3c5498cd6df45a4f654e')
for f in ('forward.stdout','reverse.stdout','forward-da.stdout','reverse-da.stdout'):ck(ob3/f,'4d463f7e5d9334438b3cb75aa3d8ff4c83af73d215e38a01a0b2c37a679294cb')
n=0
for row in (ob3/'classes.sha256').read_text().splitlines():
 h,p=row.split(None,1);ck(ob3/'classes'/p.strip(),h);n+=1
assert n==12
print('OB3_R1_2_SOURCES_12_CLASSES_AND_4_HISTORICAL_STDOUT_HASHES_MATCH')
