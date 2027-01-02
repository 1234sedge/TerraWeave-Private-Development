"""Deterministic finite-window H0 diagnostics, not global terrain statistics."""
import csv,math,sys,json,collections
from pathlib import Path
rows=list(csv.DictReader(Path(sys.argv[1]).open(),delimiter='\t'))
def h(r,n):return float.fromhex(r[n])
def q(a,p):
 a=sorted(a);i=(len(a)-1)*p;lo=math.floor(i);hi=math.ceil(i);return a[lo]+(a[hi]-a[lo])*(i-lo)
def stats(a):return {'min':min(a),'p50':q(a,.5),'p95':q(a,.95),'max':max(a),'range':max(a)-min(a)}
groups=collections.defaultdict(list)
for r in rows:groups[(r['seed'],r['site'])].append(r)
out={}
for (seed,name),rs in sorted(groups.items()):
 a=[h(r,'legacyH0') for r in rs];b=[h(r,'candidateH0') for r in rs];d=[y-x for x,y in zip(a,b)]
 rec={'count':len(rs),'changed':sum(x!=y for x,y in zip(a,b)),'legacyH0':stats(a),'candidateH0':stats(b),'deltaH0':stats(d)}
 if len(rs) in (49,81):
  step=1 if len(rs)==49 else 128
  p={(h(r,'x'),h(r,'z')):(h(r,'legacyH0'),h(r,'candidateH0')) for r in rs};sa=[];sb=[]
  for (x,z),(a0,b0) in p.items():
   for target in [(x+step,z),(x,z+step)]:
    if target in p:
     a1,b1=p[target];sa.append(math.degrees(math.atan(abs(a1-a0)/step)));sb.append(math.degrees(math.atan(abs(b1-b0)/step)))
  rec['axisSegments']=len(sa);rec['legacyAxisSlopeDeg']=stats(sa);rec['candidateAxisSlopeDeg']=stats(sb);rec['slopeIncreased']=sum(y>x+1e-12 for x,y in zip(sa,sb));rec['slopeDecreased']=sum(y<x-1e-12 for x,y in zip(sa,sb));rec['sameWithin1e-12']=len(sa)-rec['slopeIncreased']-rec['slopeDecreased']
  oldrank=sorted(p,key=lambda k:(p[k][0],k));newrank=sorted(p,key=lambda k:(p[k][1],k));rec['rankedPositionsChanged']=sum(x!=y for x,y in zip(oldrank,newrank))
 out[f'{seed}/{name}']=rec
print(json.dumps(out,ensure_ascii=False,indent=2,sort_keys=True))
