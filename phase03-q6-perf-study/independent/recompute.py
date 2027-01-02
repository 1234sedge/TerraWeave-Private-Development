"""Postprocess one completed execution only; no benchmark rerun."""
import csv, json, math, re, sys
from pathlib import Path
d=Path(sys.argv[1]); chunk=list(csv.DictReader((d/'chunk-timing.tsv').open(),delimiter='\t')); col=list(csv.DictReader((d/'column-timing.tsv').open(),delimiter='\t'))
expected_chunks=[('511','-705'),('512','-705'),('511','-704'),('512','-704')]
expected_orders=['ABC','BCA','CAB','ACB']
assert len(chunk)==12 and len(col)==2048
for j,g in enumerate(expected_chunks):
 rows=[r for r in chunk if (r['chunkX'],r['chunkZ'])==g]
 assert ''.join(r['arm'] for r in rows)==expected_orders[j]
 assert [int(r['orderSlot']) for r in rows]==[0,1,2]
 for r in rows: assert int(r['columns'])==256 and int(r['wallNs'])>0
for arm in 'AB':
 rows=[r for r in col if r['arm']==arm]; assert len(rows)==1024
 seen=set()
 for r in rows:
  cx,cz=int(r['chunkX']),int(r['chunkZ']);i=int(r['index']);x,z=int(r['absoluteX']),int(r['absoluteZ'])
  assert 0<=i<256 and x==16*cx+i%16 and z==16*cz+i//16 and int(r['wallNs'])>0
  assert (x,z) not in seen;seen.add((x,z))
assert not any(r['arm']=='C' for r in col)
def stats(xs):
 v=sorted(xs)
 return {'n':len(v),'min':v[0],'p50':v[math.ceil(len(v)*.5)-1],'p95':v[math.ceil(len(v)*.95)-1],'p99':v[math.ceil(len(v)*.99)-1],'max':v[-1],'total':sum(v)}
def optional(r,k):
 if any(x[k]=='NA' for x in r):return None
 return sum(int(x[k]) for x in r)
s={}
for a in 'ABC':
 rows=[r for r in chunk if r['arm']==a]; cols=[r for r in col if r['arm']==a]
 t=stats([int(r['wallNs']) for r in rows]);s[a]={'chunk_ns':t,'column_ns':stats([int(r['wallNs']) for r in cols]) if cols else None,'cpu_ns':optional(rows,'threadCpuNs'),'allocated_bytes':optional(rows,'threadAllocatedBytes'),'setup_ns':optional(rows,'sessionSetupNs'),'close_ns':optional(rows,'sessionCloseNs'),'columns_per_wall_second':1e9*1024/t['total']}
 if a in 'AB':
  for r in rows:
   subset=[c for c in cols if c['chunkX']==r['chunkX'] and c['chunkZ']==r['chunkZ']]
   assert len(subset)==256
   assert sum(int(c['wallNs']) for c in subset)+int(r['sessionSetupNs'])+int(r['sessionCloseNs'])<=int(r['wallNs'])
s['ratio_A_over_B_wall']=s['A']['chunk_ns']['total']/s['B']['chunk_ns']['total']
s['ratio_A_over_C_wall']=s['A']['chunk_ns']['total']/s['C']['chunk_ns']['total']
s['ratio_B_over_C_wall']=s['B']['chunk_ns']['total']/s['C']['chunk_ns']['total']
print(json.dumps(s,indent=2))
