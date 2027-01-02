"""Read-only verification of every frozen upstream payload and OB1/OB2 hashes."""
from pathlib import Path
from hashlib import sha256
import json
base=Path('pilot-root/payload')
def digest(p):return sha256(p.read_bytes()).hexdigest()
def ck(p,w):assert p.is_file() and digest(p)==w,(p,w,digest(p) if p.is_file() else 'missing')
ck(base/'source-lock.json','b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3')
lock=json.loads((base/'source-lock.json').read_text())
for a in lock['sources']:ck(base/'src'/a['role']/a['java'],a['sha256'])
for a in lock['fixtures']:ck(base/'fixtures'/a['target'],a['sha256'])
for a,h in lock['expected_classes'].items():ck(Path('pilot-root/clean/classes')/a,h)
print(f"BASELINE_BYTES_MATCH {len(lock['sources'])} sources {len(lock['fixtures'])} fixtures {len(lock['expected_classes'])} precompiled classes")
ob1=Path('phase03-open-study/experiment');ob2=Path('phase03-condensation-study/experiment')
for owner,src,h in (
    (ob1,'OpenBoundaryExperiment.java','024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45'),
    (ob1,'OpenBoundaryActualGate.java','32c046611e9c8d2ed4b1353c19f00006eb1fbcf1888c26a5fe180100b7bf7dea'),
    (ob2,'WarmCondensationExperiment.java','4f1c988603dd50e99a1c0badb1888d169e476f39f202ea07b47243d1c37a1d24'),
    (ob2,'WarmCondensationActualGate.java','fc778ff5b7d62ab0e36d903f863690437a5bb99f36ec801cb2082a361b255399')):
    ck(owner/'src/tw/experiment'/src,h)
for owner,h in ((ob1,'16647245cc118de5faa787ee83c27b4264b6771fd081bdc30645639ea6a0a0c4'),
    (ob2,'397053237e8143001e650585ee5a5f48599f0f52b20bf86ead7cba75fef0e1c1')):
    for f in ('forward.stdout','reverse.stdout','forward-da.stdout','reverse-da.stdout'):ck(owner/f,h)
ck(ob2/'classes.sha256','1088b4b1a10ad3f0a0e492dfb943f5e4066b5aaf9dfef416c4ba3c201df92a8b')
for owner,manifest in ((ob1,Path('phase03-open-study/review/evidence/author-candidate-classes.sha256')),
                       (ob2,ob2/'classes.sha256')):
    n=0
    for ln in manifest.read_text().splitlines():
        h,p=ln.split(None,1); ck(owner/'classes'/p.strip(),h);n+=1
    print(f"{owner.name} (OB{'1' if owner==ob1 else '2'}) FROZEN_CLASSES_MATCH {n}")
print("OB1_OB2_4_SOURCE_AND_8_HISTORICAL_STDOUT_HASHES_MATCH")
