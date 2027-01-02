from pathlib import Path
from fractions import Fraction as F
from collections import Counter
import csv,json,hashlib
r=Path(__file__).parents[2]
src=r/'phase03-h3-study/independent/evidence/actual-graph.tsv'
rows=list(csv.DictReader(src.open(),delimiter='\t'))
out={}
for label in sorted({x['window'] for x in rows}):
 data={(int(x['x']),int(x['z'])):x for x in rows if x['window']==label};keys=sorted(data,key=lambda x:(x[1],x[0]))
 w={p:F(float.fromhex(data[p]['precipIndex'])) for p in keys}
 # Strictly dimensionless, positive index from actual source; no implied precipitation units.
 assert all(0<=x<=1 for x in w.values()) and sum(w.values())>0
 # Check dependence by z only, independent of X/geology.
 assert all(len({w[k] for k in keys if k[1]==p[1]})==1 for p in keys)
 n=len(keys);mean=sum(w.values())/n
 def alloc(total,weights,order):
  norm=sum(weights.values());shares={k:F(total)*weights[k]/norm for k in order}
  floor={k:int(v) for k,v in shares.items()};remainder=total-sum(floor.values())
  seq=sorted(shares,key=lambda k:(-(shares[k]-floor[k]),k[1],k[0]))
  for k in seq[:remainder]:floor[k]+=1
  assert sum(floor.values())==total
  return floor
 def trace(src):
  p=src;seen=set()
  while data[p]['receiverX']!='NA':
   assert p not in seen;seen.add(p);p=(int(data[p]['receiverX']),int(data[p]['receiverZ']))
  return p
 terminal={p:trace(p) for p in keys}
 all_one={k:F(1) for k in keys}
 info=dict(points=n,weight_min=float(min(w.values())),weight_max=float(max(w.values())),weight_mean=float(mean),relative_span_percent=float((max(w.values())-min(w.values()))/mean*100),raw_share_min_rel=float(min(w.values())/mean),raw_share_max_rel=float(max(w.values())/mean),distinct_weights=len(set(w.values())),rows_z=len({k[1] for k in keys}))
 for name,total in [('H3_uniform',4*n),('one_extra',4*n+1),('diagnostic_high_only',10000*n)]:
  a=alloc(total,w,keys);u=alloc(total,all_one,keys)
  assert a==alloc(total,w,list(reversed(keys)))
  c1=Counter();c2=Counter()
  # Transfer quanta conditional external supply after an explicitly assumed L1 per-cell loss.
  for p in keys:
   assert a[p]>=1 and u[p]>=1
   c1[terminal[p]]+=a[p]-1;c2[terminal[p]]+=u[p]-1
  assert sum(c1.values())==sum(c2.values())==total-n
  delta=[a[p]-u[p] for p in keys]
  td=[c1[p]-c2[p] for p in set(c1)|set(c2)]
  info[name]=dict(total=total,supply_min=min(a.values()),supply_max=max(a.values()),allocation_diff_cells=sum(d!=0 for d in delta),allocation_l1=sum(abs(d) for d in delta),terminal_diff_count=sum(d!=0 for d in td),terminal_maxdiff=max(map(abs,td),default=0),terminal_l1=sum(map(abs,td)),weighted_local_minimum=sum(v for p,v in c1.items() if data[p]['route']=='LOCAL_NO_DESCENT'),uniform_local_minimum=sum(v for p,v in c2.items() if data[p]['route']=='LOCAL_NO_DESCENT'),weighted_open=sum(v for p,v in c1.items() if data[p]['route'] in ('OPEN_BOUNDARY','OPEN_NEIGHBOR')),uniform_open=sum(v for p,v in c2.items() if data[p]['route'] in ('OPEN_BOUNDARY','OPEN_NEIGHBOR')),weight_total_exact=True,reverse_equal=True)
  if name=='one_extra':info[name].update(extra_weighted=[p for p in keys if a[p]==5],extra_uniform=[p for p in keys if u[p]==5])
 out[label]=info
print(json.dumps(dict(source_sha=hashlib.sha256(src.read_bytes()).hexdigest(),windows=out),indent=2))
