import csv,math,json
from pathlib import Path
from decimal import Decimal as D,getcontext
getcontext().prec=100
p=Path(__file__).parent/'evidence/author-replay.tsv'
a=list(csv.DictReader(p.open(),delimiter='\t'))
out={}
for seed in sorted({x['seed'] for x in a}):
 b=[x for x in a if x['seed']==seed];m={(int(x['x']),int(x['z'])):x for x in b};xmin=min(x for x,z in m);xmax=max(x for x,z in m);zmin=min(z for x,z in m);zmax=max(z for x,z in m)
 old=lambda x:float.fromhex(x['H0hex']);new=lambda x:float.fromhex(x['nexthex'])
 edges=[]
 for (x,z),v in m.items():
  for q in [(x+1,z),(x,z+1)]:
   if q in m:
    u=m[q];edges.append((math.degrees(math.atan(abs(old(v)-old(u)))),math.degrees(math.atan(abs(new(v)-new(u))))))
 def p95(e):
  a=sorted(e);i=.95*(len(a)-1);k=int(i);return a[k]+(a[min(k+1,len(a)-1)]-a[k])*(i-k)
 inner=[v for (x,z),v in m.items() if x>=xmin+2 and x<=xmax-2 and z>=zmin+2 and z<=zmax-2]
 out[seed]=dict(n=len(m),edges=len(edges),p95_old=p95([x for x,y in edges]),p95_new=p95([y for x,y in edges]),rise_edges=sum(y>x for x,y in edges),steep40_old=sum(x>40 for x,y in edges),steep40_new=sum(y>40 for x,y in edges),changed=sum(old(v)!=new(v) for v in b),floor_changed=sum(math.floor(old(v))!=math.floor(new(v)) for v in b),max_delta=max(abs(D(v['deltaExact'])) for v in b).to_eng_string(),interior_n=len(inner),inner_max_delta=max(abs(D(v['deltaExact'])) for v in inner).to_eng_string(),net=str(sum(D(v['deltaExact']) for v in b)))
print(json.dumps(out,indent=2))
