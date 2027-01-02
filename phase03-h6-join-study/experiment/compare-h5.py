"""Compare the original H5 real 25x25 subdomains against H6 extent.
Not a second hydrologic solver; no inferred physical outlet.
"""
import csv,sys,hashlib
from pathlib import Path
def read(p):
 with open(p,encoding='utf8',newline='') as f:return list(csv.DictReader(f,delimiter='\t'))
p=Path(sys.argv[1]);q=Path(sys.argv[2])
assert hashlib.sha256(p.read_bytes()).hexdigest()=='8bee07ef4750c1a0b6b712fa44c02b5bad085e4318a287f0668bf4ff0149d9dd'
def key(r):return r['seed'],r['x'],r['z']
old={key(r):r for r in read(p) if r['cut']=='primary25'}
assert len(old)==1250
allrows=read(q);assert len(allrows)==4096
for name in ['FOUR_CHUNKS','TWO_STRIPS']:
 new={key(r):r for r in allrows if r['layout']==name};assert len(new)==2048 and old.keys()<=new.keys()
 rise=stable=0
 for k,b in old.items():
  r=new[k]
  assert r['H0Hex']==b['H0Hex']
  a=float.fromhex(b['hypotheticalEscapeHex']);z=float.fromhex(r['joinedEscapeHex'])
  assert z>=a
  rise+=z>a
  assert r['declaredEscapeHex']==b['declaredEscapeHex']=='NA' and r['actualWater']==b['actualWater']=='UNKNOWN'
  x,z=int(b['x']),int(b['z']);x0,z0=int(b['x0']),int(b['z0'])
  if x0<x<x0+24 and z0<z<z0+24 and b['route'] in ['DOWNHILL','LOCAL_NO_DESCENT']:
   assert r['joinedRoute']==b['route'] and r['joinedReceiver']==b['receiver'];stable+=1
 print(name,'1250 old H5 actual H0 and UNKNOWN exact; finite E nondecreasing; rises',rise,'unchanged strict old interior',stable)
