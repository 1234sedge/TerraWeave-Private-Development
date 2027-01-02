"""Read-only exact known H3 row comparison on the original cuts."""
import csv,sys,hashlib
from pathlib import Path
def read(p):
 with open(p,encoding='utf-8',newline='') as f:return list(csv.DictReader(f,delimiter='\t'))
h=Path(sys.argv[1]);x=Path(sys.argv[2])
assert hashlib.sha256(h.read_bytes()).hexdigest()=='f6d3eca6705ccad69ca936abe2fc1d505d3523c897f2182ced206bc7e0050392'
def key(r):return r['seed'],r['x'],r['z']
base={key(r):r for r in read(h)};assert len(base)==706
current={key(r):r for r in read(x) if (r['seed']=='42' and r['cut']=='primary25') or(r['seed']=='6542668978087074185' and r['cut']=='primary9')}
assert current.keys()==base.keys()
for k,b in base.items():
 r=current[k]
 assert r['H0Hex']==b['bedY'] and r['route']==b['route']
 assert r['receiver']==('NA' if b['receiverX']=='NA' else b['receiverX']+','+b['receiverZ'])
 assert r['actualWater']==b['actualWater']=='UNKNOWN' and r['declaredEscapeHex']=='NA'
print('706 original H3 actual bed, route, receiver, water state exact; old data independent of new crop')
