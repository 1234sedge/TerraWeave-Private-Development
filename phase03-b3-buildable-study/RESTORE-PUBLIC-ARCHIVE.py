#!/usr/bin/env python3
# Run from repository root. Reassemble deterministic gzip; no external access.
from pathlib import Path
import hashlib,gzip,json
root=Path.cwd().resolve()
def safe(s):
 p=(root/s).resolve()
 if not p.is_relative_to(root): raise ValueError(s)
 return p
H=lambda b:hashlib.sha256(b).hexdigest()
manifest=json.loads(safe('phase03-b3-buildable-study/PUBLIC-COMPRESSED-INDEX.json').read_text())
for f in manifest:
 parts=[]
 for x in f['parts']:
  b=safe(x['path']).read_bytes()
  if len(b)!=x['bytes'] or H(b)!=x['sha256']:raise ValueError(x['path'])
  parts.append(b)
 b=gzip.decompress(b''.join(parts));p=safe(f['path'])
 if len(b)!=f['bytes'] or H(b)!=f['sha256']:raise ValueError(f['path'])
 if p.exists() and p.read_bytes()!=b:raise ValueError('Existing different file: '+f['path'])
 p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
print('Restored and verified',len(manifest),'files')
