#!/usr/bin/env python3
from pathlib import Path
from hashlib import sha256
import json

def digest(path):return sha256(Path(path).read_bytes()).hexdigest()
def ck(path,want):
 actual=digest(path)
 if actual!=want:raise AssertionError((str(path),actual,want))
base=Path('pilot-root/payload'); lock=base/'source-lock.json';ck(lock,'b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3');x=json.loads(lock.read_text());n=0
for s in x['sources']:ck(base/'src'/s['role']/s['java'],s['sha256']);n+=1
for f in x['fixtures']:ck(base/'fixtures'/f['target'],f['sha256']);n+=1
for k,v in x['expected_classes'].items():ck(Path('pilot-root/clean/classes')/k,v);n+=1
assert n==604
srcs={
'phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java':'024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45',
'phase03-open-study/experiment/src/tw/experiment/OpenBoundaryActualGate.java':'32c046611e9c8d2ed4b1353c19f00006eb1fbcf1888c26a5fe180100b7bf7dea',
'phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationExperiment.java':'4f1c988603dd50e99a1c0badb1888d169e476f39f202ea07b47243d1c37a1d24',
'phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java':'fc778ff5b7d62ab0e36d903f863690437a5bb99f36ec801cb2082a361b255399'}
for p,w in srcs.items():ck(p,w)
classes=0
for root,manifest,count in [('phase03-open-study/experiment','phase03-open-study/review/evidence/author-candidate-classes.sha256',8),('phase03-condensation-study/experiment','phase03-condensation-study/experiment/classes.sha256',13)]:
 rows=Path(manifest).read_text().splitlines();assert len(rows)==count
 for row in rows:
  expected,name=row.split(None,1);ck(Path(root)/'classes'/name.strip(),expected);classes+=1
for root,witness in [('phase03-open-study/review/evidence','b01f35562ede89c46a9916a8f56d4c810afa97ff53245ea065d2c38237b49195'),('phase03-condensation-study/review/evidence','914185cd02cacac8597af0ce06430f323cba171a1a040c8cca649eb8c703b9e6')]:
 for name in ('ea-forward.stdout','ea-reverse.stdout','da-forward.stdout','da-reverse.stdout'):ck(Path(root)/name,witness)
print('FROZEN_VERIFY PASS',n,'pinned core source/fixture/classes + 4 experimental sources +',classes,'prior pinned experiment classes + 8 independent historical output SHAs')
