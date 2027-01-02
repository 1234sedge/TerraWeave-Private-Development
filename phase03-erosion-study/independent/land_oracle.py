from fractions import Fraction as F
from collections import defaultdict,Counter
from pathlib import Path
import csv, math,json,hashlib
r=Path(__file__).parents[2]
src=r/'phase03-h3-study/independent/evidence/actual-graph.tsv'
data=list(csv.DictReader(src.open(),delimiter='\t'))
out={};edges=[]
for tag in sorted({a['window'] for a in data}):
 h={(int(a['x']),int(a['z'])):F(float.fromhex(a['height'])) for a in data if a['window']==tag}
 for case,stock,alpha in [('standard',F(1),F(1,8)),('thin',F(1,32),F(1,8)),('zero_stock',F(0),F(1,8)),('zero_alpha',F(1),F(0))]:
  requests=defaultdict(list)
  for p,a in h.items():
   for q in [(p[0]+1,p[1]),(p[0],p[1]+1)]:
    if q not in h:continue
    b=h[q];d=abs(a-b)
    if d==0 or alpha==0:continue
    donor,receiver=(p,q) if a>b else (q,p)
    requested=alpha*d
    requests[donor].append((receiver,requested,d))
  cumulative=Counter();inflow=Counter();outflow=Counter();bound=Counter();limited=0;move=F(0);max_cfl=F(0);cross=F(0);edge_count=0
  for donor,req in requests.items():
   tot=sum((x[1] for x in req),F(0))
   ratio=min(F(1),stock/tot)
   limited+=ratio<1 and ratio>0
   for rec,q,d in req:
    v=q*ratio
    if v==0:continue
    outflow[donor]+=v;inflow[rec]+=v;bound[donor]+=v/d;bound[rec]+=v/d
    move+=v;edge_count+=1
    if (donor[0]//16,donor[1]//16)!=(rec[0]//16,rec[1]//16):cross+=v
    edges.append(dict(window=tag,case=case,dx=donor[0],dz=donor[1],rx=rec[0],rz=rec[1],request=float(q).hex(),expected=float(v).hex()))
  assert all(v<=stock for v in outflow.values())
  after={p:h[p]+inflow[p]-outflow[p] for p in h}
  assert sum(after.values())==sum(h.values())
  max_cfl=max(bound.values(),default=F(0))
  max_delta=max((abs(after[p]-h[p]) for p in h),default=F(0))
  out[tag+' '+case]=dict(n=len(h),edges=edge_count,limitedDonors=limited,model_stock=float(stock),alpha=float(alpha),moved=float(move),crossOwnerMoved=float(cross),maxCfl=float(max_cfl),maxDelta=float(max_delta),oldRelief=float(max(h.values())-min(h.values())),newRelief=float(max(after.values())-min(after.values())),exactModelStockBefore=str(stock*len(h)))
with open(r/'phase03-erosion-study/independent/evidence/expected-edges.tsv','w') as f:
 writer=csv.DictWriter(f,fieldnames=list(edges[0]),delimiter='\t',lineterminator='\n');writer.writeheader();writer.writerows(edges)
print(json.dumps(dict(source_sha=hashlib.sha256(src.read_bytes()).hexdigest(),summary=out,edgeRows=len(edges)),indent=2))
