from pathlib import Path
from hashlib import sha256
import json

def digest(p): return sha256(p.read_bytes()).hexdigest()
base=Path('pilot-root/payload'); lock=base/'source-lock.json'
assert digest(lock)=='b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3'
l=json.loads(lock.read_text()); count=0
for row in l['sources']:
    p=base/'src'/row['role']/row['java']; assert p.is_file(),p; assert digest(p)==row['sha256'],p; count+=1
for row in l['fixtures']:
    p=base/'fixtures'/row['target']; assert digest(p)==row['sha256'],p; count+=1
for name,h in l['expected_classes'].items():
    p=Path('pilot-root/clean/classes')/name; assert digest(p)==h,p; count+=1
assert count==604
for d,expected in [('phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java','024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45'),('phase03-open-study/experiment/src/tw/experiment/OpenBoundaryActualGate.java','32c046611e9c8d2ed4b1353c19f00006eb1fbcf1888c26a5fe180100b7bf7dea'),('phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationExperiment.java','4f1c988603dd50e99a1c0badb1888d169e476f39f202ea07b47243d1c37a1d24'),('phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java','fc778ff5b7d62ab0e36d903f863690437a5bb99f36ec801cb2082a361b255399')]: assert digest(Path(d))==expected,d
for manifest,root,n in [('phase03-open-study/review/evidence/author-candidate-classes.sha256','phase03-open-study/experiment/classes',8),('phase03-condensation-study/experiment/classes.sha256','phase03-condensation-study/experiment/classes',13)]:
    rows=Path(manifest).read_text().splitlines(); assert len(rows)==n
    actual={p.relative_to(root).as_posix() for p in Path(root).rglob('*.class')}; assert len(actual)==n+1 if 'open-study' in root else len(actual)==n
    for row in rows:
        h,name=row.split(maxsplit=1); name=name.removeprefix('./'); assert name in actual,(name,actual); assert digest(Path(root)/name)==h,name
    print('FROZEN EXPERIMENT CLASSES',root,n)
print('FROZEN CORE 604 + 4 experimental sources + 21 prior pinned experimental classes; PASS')
