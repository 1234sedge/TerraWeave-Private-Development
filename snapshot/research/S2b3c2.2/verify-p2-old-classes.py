#!/usr/bin/env python3
"""Verify old scalar compiled from frozen source and unchanged nested
class structure (only exact line-number values differ). No class input is
used for compiling new candidate. Reproducible with original Java21 JDK."""
from pathlib import Path
import hashlib,json,re,subprocess,sys
old,new,lock=map(Path,sys.argv[1:])
prior=json.loads(lock.read_text())['expected_classes']
def need(ok,msg):
 if not ok:raise SystemExit('OLD_CLASS_ID_REJECT '+msg)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def structure(root,n):
 cls=n.removesuffix('.class').replace('/','.')
 s=subprocess.check_output(['java','-m','jdk.jdeps/com.sun.tools.javap.Main','-p','-v','-classpath',str(root),cls]).decode()
 s=re.sub(r'(?m)^Classfile .+\n|^  Last modified .+\n|^  SHA-256 checksum .+\n','',s)
 return re.sub(r'(?m)^(\s+line )\d+(: \d+)$',r'\1SOURCE_LINE\2',s).encode()
names=sorted(k for k in prior if k.startswith('tw/core/WarmSaturationCapacity') and not k.startswith('tw/core/WarmSaturationCapacityGate'))
need(len(names)==8,'wrong original scalar class family')
for n in ['tw/core/ZonalForcing.class']+names:
 need(sha(old/n)==prior[n],'old class byte differs '+n)
 if '$' in n:
  need(structure(old,n)==structure(new,n),'nested implementation/signature drift '+n)
  print('LINE_MAP_ONLY',n,sha(old/n),sha(new/n))
print('OLD_EXACT_9_AND_NESTED_7_LINE_MAP_ONLY_PASS')
