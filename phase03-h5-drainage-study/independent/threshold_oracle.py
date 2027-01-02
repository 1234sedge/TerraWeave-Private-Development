"""Independent level-flood oracle using repeated boundary BFS, not minimax priority queue."""
from pathlib import Path
from collections import defaultdict, deque
from decimal import Decimal, localcontext
import csv,math,json
d=Path(__file__).parent
raw=list(csv.DictReader((d/'evidence/actual-rows.tsv').open(),delimiter='\t'))
windows=defaultdict(list)
for r in raw:windows[(int(r['seed']),int(r['width']))].append(r)
D4=[(1,0),(-1,0),(0,1),(0,-1)]
D8=[(a,b) for a in(-1,0,1) for b in(-1,0,1) if a or b]
results=[];levels=[];all_checks=0;summary={}
def f(x):return float.fromhex(x)
def n(x):
 if x is None:return 'NA'
 # Java canonical binary hex strips trailing mantissa zeros and positive exponent plus.
 mant,ex=x.hex().split('p')
 mant=mant.rstrip('0')
 if mant.endswith('.'):mant+='0'
 return mant+'p'+str(int(ex))
def flood(eligible,adj,seeds):
 seen=set(seeds)&eligible;q=deque(seen)
 while q:
  a=q.popleft()
  for b in adj[a]:
   if b in eligible and b not in seen:seen.add(b);q.append(b)
 return seen
def compute(h,adj,edge):
 reached={}
 for y in sorted(set(h.values())):
  eligible={p for p,v in h.items() if v<=y}
  new=flood(eligible,adj,edge)
  for a in new:
   reached.setdefault(a,y)
 assert len(reached)==len(h)
 return reached
def actual_status(h,anchor,u,adj4,adj8,faces):
 if h[anchor]>=u:return ['ANCHOR_NOT_BELOW_LEVEL','NA']+['NA']*12
 strict={p for p,v in h.items() if v<u}; inclusive={p for p,v in h.items() if v<=u}
 c4=flood(strict,adj4,[anchor]);c8=flood(strict,adj8,[anchor]);le8=flood(inclusive,adj8,[anchor])
 other=len((le8&strict)-c4); minimum=min(c4,key=lambda p:(h[p],p[1],p[0]));openfaces=sum(faces[p] for p in le8)
 ring=min((h[q] for p in c4 for q in adj8[p] if q not in c4),default=math.inf)
 weak={minimum};q=deque(weak)
 while q:
  p=q.popleft()
  for k in adj4[p]:
   if k in c4 and k not in weak and h[k]>=h[p]:weak.add(k);q.append(k)
 touch=any(faces[p]>0 for p in c4)
 status='CONDITIONAL_COMPONENT_CAPACITY'
 if len(c4)!=len(c8) or other:status='CORNER_OR_LEVEL_MERGE'
 elif openfaces:status='OPEN_SURFACE_BOUNDARY'
 elif touch or ring<=u:status='INCOMPLETE_HIGH_RING'
 elif len(weak)!=len(c4):status='SECOND_SINK_OR_NESTED'
 with localcontext() as c:
  c.prec=120
  cap=str(sum((Decimal.from_float(u)-Decimal.from_float(h[p]) for p in c4),Decimal(0))) if status=='CONDITIONAL_COMPONENT_CAPACITY' else 'NA'
 return [status,cap,str(minimum[0]),str(minimum[1]),n(h[minimum]),str(len(strict)),str(len(c4)),str(len(c8)),str(len(strict)-len(c4)),str(other),str(len(weak)),str(openfaces),n(ring if math.isfinite(ring) else None),str(touch).lower()]
for (seed,w),rs in windows.items():
 h={(int(r['x']),int(r['z'])):f(r['bed']) for r in rs};xs=[p[0] for p in h];zs=[p[1] for p in h];xmin,xmax=min(xs),max(xs);zmin,zmax=min(zs),max(zs)
 faces={p:int(p[0]==xmin)+int(p[0]==xmax)+int(p[1]==zmin)+int(p[1]==zmax) for p in h};edge={p for p,nfaces in faces.items() if nfaces>0}
 adj=lambda dirs:{p:[(p[0]+a,p[1]+b) for a,b in dirs if (p[0]+a,p[1]+b) in h] for p in h}
 a4,a8=adj(D4),adj(D8)
 e4,e8=compute(h,a4,edge),compute(h,a8,edge)
 d4diff=0;op=0
 for r in rs:
  p=int(r['x']),int(r['z'])
  assert n(e8[p])==r['E8'] and e4[p]>=e8[p]>=h[p] and r['declared']=='NA' and r['water']=='UNKNOWN'
  if p in edge:assert e8[p]==e4[p]==h[p] and r['route']=='OPEN_BOUNDARY';op+=1
  if e4[p]!=e8[p]:d4diff+=1
  results.append([str(seed),str(w),str(p[0]),str(p[1]),r['bed'],n(e4[p]),n(e8[p])])
  all_checks+=1
 anchor=(20864,-9600) if seed!=42 else (-9297,-6114); y=e8[anchor]
 # exact lower and equality thresholds: < E cannot reach edge, <= E must.
 for hop,a,t in [(8,a8,e8[anchor]),(4,a4,e4[anchor])]:
  eligible=lambda v:{p for p,x in h.items() if x<=v}
  assert anchor not in flood(eligible(math.nextafter(t,-math.inf)),a,edge)
  assert anchor in flood(eligible(t),a,edge)
  assert anchor in flood(eligible(math.nextafter(t,math.inf)),a,edge)
 lev=[math.nextafter(y,-math.inf),y,math.nextafter(y,math.inf)]
 if seed==42:lev += [133.10839161263326,136.01862699915364]
 for u in lev:levels.append([str(seed),str(w),str(anchor[0]),str(anchor[1]),n(u)]+actual_status(h,anchor,u,a4,a8,faces))
 summary[f'{seed}/{w}']={'anchor':list(anchor),'bed':h[anchor],'E4':e4[anchor],'E8':e8[anchor],'E4minusE8':e4[anchor]-e8[anchor],'all_columns':len(h),'D4D8_different_columns':d4diff,'edge_columns':op,'minimum':min(h.values())}
# old real overlap exact
old=list(csv.DictReader(Path('phase03-h3-study/independent/evidence/actual-graph.tsv').open(),delimiter='\t'))
orig={(int(r['seed']),int(r['x']),int(r['z'])):r['height'] for r in old}
overlap=0
for r in raw:
 k=tuple(int(r[t]) for t in ('seed','x','z'))
 if k in orig:assert r['bed']==orig[k];overlap+=1
lookup={(int(r[0]),int(r[1]),int(r[2]),int(r[3])):(f(r[5]),f(r[6])) for r in results}
nested=0
for k,x in lookup.items():
 seed,w,cx,cz=k
 if w<25:
  y=lookup[(seed,17 if w==9 else 25,cx,cz)]
  assert all(a<=b for a,b in zip(x,y));nested+=1
actual_levels=list(csv.DictReader((d/'evidence/actual-levels.tsv').open(),delimiter='\t'))
keys={tuple(r[x] for x in ('seed','width','x','z','level')):r for r in actual_levels}
for row in levels:
 a=keys[tuple(row[:5])]
 for idx,k in enumerate(('status','capacity','minX','minZ','minY','allBelow','c4','c8','outsideLow','otherAtLevel','weakReach','openFacesAtOrBelow','ringMin','touches'),5):
  assert a[k]==row[idx] or k=='capacity' and a[k]!='NA' and row[idx]!='NA' and Decimal(a[k])==Decimal(row[idx]),(row[:5],k,a[k],row[idx])
with (d/'evidence/independent-thresholds.tsv').open('w') as f0:
 w=csv.writer(f0,delimiter='\t',lineterminator='\n');w.writerow(['seed','width','x','z','bed','E4','E8']);w.writerows(results)
with (d/'evidence/independent-levels.tsv').open('w') as f0:
 w=csv.writer(f0,delimiter='\t',lineterminator='\n');w.writerow(['seed','width','x','z','level','status','capacity','minX','minZ','minY','allBelow','c4','c8','outsideLow','otherAtLevel','weakReach','openFacesAtOrBelow','ringMin','touches']);w.writerows(levels)
print(json.dumps({'threshold_rows':all_checks,'levels':len(levels),'nested_pair_comparisons':nested,'old_overlap_rows':overlap,'windows':summary},indent=2))
