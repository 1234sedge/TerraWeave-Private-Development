from pathlib import Path
import csv
from collections import deque, Counter
from fractions import Fraction
from math import sqrt
D=Path(__file__).parent
with (D/'evidence/ea-forward/original.tsv').open() as f: rows=list(csv.DictReader(f,delimiter='\t'))
def exact(x): return Fraction.from_float(float.fromhex(x))
out=[]
checks=0
for seed in sorted({r['seed'] for r in rows}):
 rr={(int(r['x']),int(r['z'])):r for r in rows if r['seed']==seed};h={p:exact(r['bed']) for p,r in rr.items()}
 adj={p:[q for dx in (-1,0,1) for dz in (-1,0,1) if (dx or dz) and (q:=(p[0]+dx,p[1]+dz)) in rr] for p in rr}
 border={p for p in rr if len(adj[p])!=8}; assert len(border)==124
 # Independent threshold reachability: whole finite set, no native heap/reuse.
 E={}
 for level in sorted(set(h.values())):
  reached={p for p in border if h[p]<=level}; q=deque(reached)
  while q:
   for s in adj[q.popleft()]:
    if s not in reached and h[s]<=level: reached.add(s);q.append(s)
  for p in reached:
   if p not in E:E[p]=level
 assert len(E)==1024
 counts=Counter()
 # Independent exact squared slope (distance squared 1 or2), rank via equal height reachability.
 route={};recv={};rank={};flat=set()
 for p in rr:
  if p in border:route[p]='OPEN_BOUNDARY';continue
  cs=[((h[p]-h[s])**2/(2 if p[0]!=s[0] and p[1]!=s[1] else 1),s) for s in adj[p] if h[p]>h[s]]
  if cs:
   b=max(k for k,s in cs); choices=[s for k,s in cs if k==b]
   if len(choices)>1: route[p]='AMBIGUOUS_DESCENT'
   else:route[p]='DOWNHILL';recv[p]=choices[0];rank[p]=0
  elif any(h[p]==h[s] for s in adj[p]):route[p]='UNRESOLVED_FLAT';flat.add(p)
  else:route[p]='LOCAL_NO_DESCENT'
 layer={p for p in rank if rank[p]==0};k=0
 while layer:
  following={s for p in layer for s in adj[p] if s in flat and s not in rank and h[s]==h[p]}
  for s in following:
   rank[s]=k+1;route[s]='PLATEAU_RANK'
   recv[s]=min((p for p in adj[s] if p in layer and h[p]==h[s]),key=lambda p:(p[1],p[0]))
  k+=1;layer=following
 for p,r in rr.items():
  assert E[p]==exact(r['E8']),('E8',seed,p)
  assert route[p]==r['route'],('route',seed,p,route[p],r['route'])
  assert recv.get(p)==(None if r['rx']=='NA' else (int(r['rx']),int(r['rz']))),('receiver',seed,p)
  assert rank.get(p)==(None if r['rank']=='NA' else int(r['rank'])),('rank',seed,p)
  assert r['declared']=='NA' and r['water']=='UNKNOWN'
  checks+=6;counts[route[p]]+=1
 out.append((seed,dict(sorted(counts.items()))))
print('Independent exact threshold flood and squared descent oracle:',checks,out)
# Whole candidate rows across layouts must be exact byte-normalized original.
base={(r['seed'],r['x'],r['z']):r for r in rows}
for mode in ('ea-forward','ea-reverse','da-forward','da-reverse'):
 p=D/'evidence'/mode/'candidate.tsv'
 if not p.exists():continue
 with p.open() as f: cr=list(csv.DictReader(f,delimiter='\t'))
 assert len(cr)==4096
 seen=set()
 for r in cr:
  lay=r.pop('layout'); key=(r['seed'],r['x'],r['z']);assert r==base[key]; assert (lay,key) not in seen; seen.add((lay,key))
 print(mode,'exact rows',len(cr),'fields',len(cr)*len(rows[0]))
# H5 previously frozen real 25-crop positions, true source and monotonic minimax.
h5=D.parent.parent/'phase03-h5-drainage-study/independent/evidence/actual-rows.tsv'
with h5.open() as f: prev=[r for r in csv.DictReader(f,delimiter='\t') if r['width']=='25']
assert len(prev)==1250
increase=Counter();interior=0
for r in prev:
 n=base[(r['seed'],r['x'],r['z'])]
 assert r['bed']==n['bed']
 assert exact(n['E8'])>=exact(r['E8'])
 if exact(n['E8'])>exact(r['E8']):increase[r['seed']]+=1
 if r['route']!='OPEN_BOUNDARY':
  assert all(r[k]==n[k] for k in ('route','rx','rz','rank'));interior+=1
print('H5 old 25 crop exact bed=1250 monotonic=1250 strict interior route exact=',interior,'escape rises=',dict(increase))
