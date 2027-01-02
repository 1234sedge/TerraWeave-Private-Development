import csv,json,collections,math
from pathlib import Path
r=Path(__file__).parent
rows=list(csv.DictReader(open(r/'evidence/actual-graph.tsv'),delimiter='\t'))
summary={}; out=[]
for label in sorted({x['window'] for x in rows}):
 data={(int(x['x']),int(x['z'])):x for x in rows if x['window']==label};loX=min(x for x,z in data);hiX=max(x for x,z in data);loZ=min(z for x,z in data);hiZ=max(z for x,z in data)
 h=lambda k:float.fromhex(data[k]['height'])
 # Recompute unique steepest downhill using true slope; original route compares scores with common sqrt2.
 for p,x in data.items():
  assert x['water']=='UNKNOWN';assert 0<=float.fromhex(x['precipIndex'])<=1
  if p[0] in (loX,hiX) or p[1] in (loZ,hiZ):
   assert x['route']=='OPEN_BOUNDARY' and x['receiverX']=='NA'
   continue
  a=[]
  for dz in (-1,0,1):
   for dx in (-1,0,1):
    if dx or dz:
     q=(p[0]+dx,p[1]+dz);assert q in data
     a.append(((h(p)-h(q))/math.hypot(dx,dz),q))
  top=max(z[0] for z in a)
  if top>0:
   topq=[q for s,q in a if s==top]
   if len(topq)==1:assert x['route']=='DOWNHILL' and (int(x['receiverX']),int(x['receiverZ']))==topq[0]
   else:assert x['route']=='AMBIGUOUS_DESCENT'
  else:assert x['route'] in ('LOCAL_NO_DESCENT','UNRESOLVED_FLAT','PLATEAU_RANK')
 def trace(src):
  path=[];p=src
  while True:
   assert p not in path;path.append(p)
   a=data[p]
   if a['route'] not in ('DOWNHILL','PLATEAU_RANK'):assert a['receiverX']=='NA';return path
   q=(int(a['receiverX']),int(a['receiverZ']));assert q in data
   if a['route']=='DOWNHILL':assert h(q)<h(p)
   else:assert h(q)==h(p) and int(a['rank'])>int(data[q]['rank'])
   p=q
 paths={k:trace(k) for k in data}
 # Exact per-source path accumulation rather than Kahn traversal avoids review sharing writer algorithm.
 for case in ('uniform','heterogeneous','one_source','zero'):
  source={}
  for i,p in enumerate(sorted(data,key=lambda a:(a[1],a[0]))):
   if case=='uniform':s,l=4,1
   elif case=='heterogeneous':s,l=(i%11),(i%3 if i%11>=i%3 else 0)
   elif case=='one_source':s,l=(256,0) if i==len(data)//2 else (0,0)
   else:s,l=0,0
   source[p]=(s,l)
  accumulated=collections.Counter();terminal=collections.Counter();maxlen=0
  for p,route in paths.items():
   s,l=source[p];net=s-l
   maxlen=max(maxlen,len(route))
   for q in route:accumulated[q]+=net
   terminal[route[-1]]+=net
  assert sum(terminal.values())==sum(s-l for s,l in source.values())
  incoming=collections.Counter()
  for p,a in data.items():
   if a['receiverX']!='NA':incoming[(int(a['receiverX']),int(a['receiverZ']))]+=accumulated[p]
  for p in data:
   s,l=source[p];assert accumulated[p]==s-l+incoming[p]
   out.append(dict(window=label,case=case,x=p[0],z=p[1],supply=s,loss=l,net=s-l,throughput=accumulated[p],incoming=incoming[p],terminal=terminal[p],route=data[p]['route']))
  info=dict(total_supply=sum(s for s,l in source.values()),total_loss=sum(l for s,l in source.values()),total_net=sum(s-l for s,l in source.values()),term_open=sum(n for p,n in terminal.items() if data[p]['route'] in ('OPEN_BOUNDARY','OPEN_NEIGHBOR')),term_local=sum(n for p,n in terminal.items() if data[p]['route']=='LOCAL_NO_DESCENT'),term_other=sum(n for p,n in terminal.items() if data[p]['route'] not in ('OPEN_BOUNDARY','OPEN_NEIGHBOR','LOCAL_NO_DESCENT')),positive_term=sum(n>0 for n in terminal.values()),max_throughput=max(accumulated.values()),max_path=maxlen)
  if case=='uniform':
   counts=collections.Counter(x['route'] for x in data.values());d=collections.Counter()
   for p,a in data.items():
    if a['receiverX']!='NA':d[(int(a['receiverX']),int(a['receiverZ']))]+=1
   info.update(routes=dict(counts),merge_nodes=sum(n>=2 for n in d.values()),max_in_degree=max(d.values(),default=0),diagonal_edges=sum(1 for p,a in data.items() if a['receiverX']!='NA' and p[0]!=int(a['receiverX']) and p[1]!=int(a['receiverZ'])),precip_index_range=[min(float.fromhex(x['precipIndex']) for x in data.values()),max(float.fromhex(x['precipIndex']) for x in data.values())])
  summary[label+' '+case]=info
with open(r/'evidence/oracle-rows.tsv','w') as f:
 fields=list(out[0]);w=csv.DictWriter(f,fieldnames=fields,delimiter='\t',lineterminator='\n');w.writeheader();w.writerows(out)
print(json.dumps(summary,indent=2))
