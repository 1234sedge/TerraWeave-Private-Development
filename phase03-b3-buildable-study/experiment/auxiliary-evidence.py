"""Reuse frozen old actual H0 and B2b/I2 data only. No new sampling."""
import argparse,csv,hashlib,runpy
from pathlib import Path
import numpy as np
m=runpy.run_path(str(Path(__file__).parent/'replay-table.py'))
qualification=m['qualification'];union=m['union']
def check(x,msg):
 if not x:raise ValueError(msg)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(p):
 with p.open(newline='',encoding='utf8') as f:return list(csv.DictReader(f,delimiter='\t'))
p=argparse.ArgumentParser();p.add_argument('oldH0',type=Path);p.add_argument('oldI2',type=Path);p.add_argument('out',type=Path);args=p.parse_args()
old=args.oldH0;I2=args.oldI2
check(sha(old)=='ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650','old H0 SHA')
check(sha(I2)=='a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208','I2 SHA')
rows=[]
for r in read(old):
 if r['region']=='s1b1-gold-center64-p1':
  check(r['waterState']=='UNKNOWN' and r['h0Status']=='RESOLVED_H0' and r['step']=='1','old highland actual state')
  rows.append(('oldGoldHigh64',r['seed'],r['rules'],r['x'],r['z'],r['h0Y'],r['firstAirAboveSolidY'],r['macroMode'],'ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650'))
for r in read(I2):
 check(r['actualWater']=='UNKNOWN' and r['actualMaterial']=='UNKNOWN','old I2 actual state')
 rows.append(('oldI2pair32',r['seed'],r['rules'],r['absoluteX'],r['absoluteZ'],r['H0YHex'],r['firstFreeSolidBoundary'],r['macroMode'],'a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208'))
out=args.out
with (out/'auxiliary-source-extract.tsv').open('w',encoding='utf8') as f:
 f.write('group\tseed\trules\tx\tz\tH0Hex\twholeBoundary\tmacroMode\toriginalSourceSHA\n')
 for r in rows:f.write('\t'.join(r)+'\n')
lines=['group\tseed\trules\tn\tx0\tz0\tH0minHex\tH0maxHex\tH0relief\twholeRelief\twindowSize\tthreshold\tlegalAnchors\tcontPass\tcontUnion\tcontLargest\twholePass\twholeUnion\twholeLargest\n']
for group,seed,rules in sorted({(a,b,c) for a,b,c,*rest in rows}):
 r=[x for x in rows if x[:3]==(group,seed,rules)]
 size=64 if group=='oldGoldHigh64' else 32
 check(len(r)==size*size,'original full p1 footprint')
 x0=min(int(x[3]) for x in r);z0=min(int(x[4]) for x in r)
 a=np.full((size,size),np.nan);b=a.copy()
 for _,_,_,x,z,h,q,mode,_ in r:
  x,z=int(x)-x0,int(z)-z0
  check(0<=x<size and 0<=z<size and np.isnan(a[z,x]),'unique original cell')
  a[z,x]=float.fromhex(h);b[z,x]=int(q)
 check(np.isfinite(a).all() and np.isfinite(b).all(),'complete old actual p1')
 for k,t in [(16,1),(32,2),(64,4)]:
  if k>size:continue
  ca,_,_,cp=qualification(a,k,t);ba,_,_,bp=qualification(b,k,t)
  check(ca.all() and ba.all(),'complete old square')
  u=union(a,cp,k);v=union(b,bp,k)
  vals=[group,seed,rules,size,x0,z0,float(a.min()).hex(),float(a.max()).hex(),float(a.max()-a.min()),int(b.max()-b.min()),k,t,cp.size,int(cp.sum()),u[0],u[1],int(bp.sum()),v[0],v[1]]
  lines.append('\t'.join(map(str,vals))+'\n')
(out/'auxiliary-metrics.tsv').write_text(''.join(lines))
print('PASS frozen old Gold 64 p1 high-elevation counterexample + old I2 both rules 32 p1, reused only; no new experimental windows')
