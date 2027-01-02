"""Compare author actual finite graph/readback to pre-frozen independent oracle; verify witnesses."""
from pathlib import Path
from collections import defaultdict,deque
from decimal import Decimal,localcontext
import csv,math,sys,json
d=Path(__file__).parent; src=Path(sys.argv[1])
def load(x):return list(csv.DictReader(x.open(),delimiter='\t'))
base=load(d/'evidence/actual-rows.tsv'); thresholds=load(d/'evidence/independent-thresholds.tsv'); levels=load(d/'evidence/independent-levels.tsv')
key=lambda r:(int(r['seed']),int(r.get('width',r.get('size',0))),int(r['x']),int(r['z']))
by={key(r):r for r in base}; ext={key(r):r for r in thresholds}
outer={(int(r['x']),int(r['z'])):r for r in base if r['seed']=='42' and r['width']=='25'}
oldrows=[r for r in load(Path('phase03-h3-study/independent/evidence/actual-graph.tsv')) if r['window']=='basin11']
assert len(oldrows)==121
D4=[(1,0),(-1,0),(0,1),(0,-1)];D8=[(x,z) for x in(-1,0,1) for z in(-1,0,1) if x or z]
def graph(rows):
 h={(int(r['x']),int(r['z'])):float.fromhex(r.get('bed',r.get('height'))) for r in rows};xs=[p[0] for p in h];zs=[p[1] for p in h]
 faces={p:int(p[0]==min(xs))+int(p[0]==max(xs))+int(p[1]==min(zs))+int(p[1]==max(zs)) for p in h}
 adj=lambda dirs:{p:[(p[0]+x,p[1]+z) for x,z in dirs if (p[0]+x,p[1]+z) in h] for p in h}
 return h,faces,adj(D4),adj(D8)
def flood(eligible,adj,seeds):
 seen=eligible&set(seeds);q=deque(seen)
 while q:
  p=q.popleft()
  for x in adj[p]:
   if x in eligible and x not in seen:seen.add(x);q.append(x)
 return seen
def levels_to_edge(h,faces,adj):
 e={};edge={p for p,n in faces.items() if n}
 for y in sorted(set(h.values())):
  for p in flood({p for p,v in h.items() if v<=y},adj,edge):e.setdefault(p,y)
 assert len(e)==len(h);return e
h,faces,a4,a8=graph(oldrows); e4=levels_to_edge(h,faces,a4);e8=levels_to_edge(h,faces,a8)
for r in oldrows:
 p=(int(r['x']),int(r['z']));k=(42,11,*p);assert r['height']==outer[p]['bed']
 by[k]={'bed':r['height'],'route':r['route'],'rx':r['receiverX'],'rz':r['receiverZ'],'rank':r['rank'],'E8':e8[p].hex(),'declared':'NA','water':'UNKNOWN'}
 ext[k]={'E4':e4[p].hex(),'E8':e8[p].hex()}
h0,faces0,aa4,aa8=graph(outer.values())
for u in (133.10839161263326,136.01862699915364):
 anchor=(-9296,-6116); strict={p for p,v in h0.items() if v<u};inclusive={p for p,v in h0.items() if v<=u}
 c4=flood(strict,aa4,[anchor]);c8=flood(strict,aa8,[anchor]);le8=flood(inclusive,aa8,[anchor]);other=(le8&strict)-c4
 mini=min(c4,key=lambda p:(h0[p],p[1],p[0]));reach={mini};q=deque(reach)
 while q:
  p=q.popleft()
  for x in aa4[p]:
   if x in c4 and x not in reach and h0[x]>=h0[p]:reach.add(x);q.append(x)
 ring=min((h0[x] for p in c4 for x in aa8[p] if x not in c4),default=math.inf)
 openfaces=sum(faces0[p] for p in le8);touch=any(faces0[p] for p in c4)
 status='CONDITIONAL_COMPONENT_CAPACITY'
 if len(c4)!=len(c8) or other:status='CORNER_OR_LEVEL_MERGE'
 elif openfaces:status='OPEN_SURFACE_BOUNDARY'
 elif touch or ring<=u:status='INCOMPLETE_HIGH_RING'
 elif len(reach)!=len(c4):status='SECOND_SINK_OR_NESTED'
 with localcontext() as c:
  c.prec=120;cap=str(sum((Decimal.from_float(u)-Decimal.from_float(h0[p]) for p in c4),Decimal(0))) if status=='CONDITIONAL_COMPONENT_CAPACITY' else 'NA'
 levels.append({'seed':'42','width':'25','x':str(anchor[0]),'z':str(anchor[1]),'level':u.hex(),'status':status,'capacity':cap,'c4':str(len(c4)),'c8':str(len(c8)),'openFacesAtOrBelow':str(openfaces),'ringMin':ring.hex() if math.isfinite(ring) else 'NA','touches':str(touch).lower()})
num=lambda x:None if x=='NA' else float.fromhex(x)
levels_by={(r['seed'],r['width'],r['x']+','+r['z'],num(r['level'])):r for r in levels}
actual=load(src/'nodes.tsv'); assert len(actual)==2111==len(by); seen=set();checks=0
gs=defaultdict(list)
for r in actual:
 k=key(r);q=by[k];assert k not in seen;seen.add(k)
 for a,b in [('H0Hex','bed'),('hypotheticalEscapeHex','E8'),('declaredEscapeHex','declared')]:
  assert num(r[a])==num(q[b]),(k,a,r[a],q[b]);checks+=1
 for a,b in [('route','route'),('plateauRank','rank'),('actualWater','water')]:assert r[a]==q[b],(k,a,r[a],q[b]);checks+=1
 recv='NA' if q['rx']=='NA' else q['rx']+','+q['rz'];assert r['receiver']==recv;checks+=1
 for a,b in {'identity':'09-public-macro-map','dimension':'overworld','rules':'reference','profile':'S1a-test-overworld-v1','minY':'-64','maxYExclusive':'320','seaReferenceY':'63','epoch':'0','actualHead':'NA','status':'FINITE_GEOMETRY_ONLY'}.items():
  assert r[a]==b;checks+=1
 gs[(r['seed'],r['cut'])].append(r)
assert seen==set(by)
basins=load(src/'basins.tsv'); assert len(basins)==26==len(levels_by)
for r in basins:
 k=(r['seed'],r['cutSize'],r['anchor'],num(r['levelHex']));q=levels_by[k]
 for a,b in [('geometryStatus','status'),('component4','c4'),('component8','c8'),('openFacesAtOrBelow','openFacesAtOrBelow'),('touchesFiniteEdge','touches')]:
  assert r[a]==q[b],(k,a,r[a],q[b]);checks+=1
 assert num(r['ringMinimumHex'])==num(q['ringMin']);checks+=1
 x=r['conditionalCapacityWorld3'];y=q['capacity'];assert x==y or x!='NA' and y!='NA' and Decimal(x)==Decimal(y);checks+=1
 assert r['actualWater']=='UNKNOWN' and r['actualHead']=='NA' and r['publication']=='CONDITIONAL_ONLY';checks+=3
paths=defaultdict(list)
for r in load(src/'paths.tsv'):paths[(r['seed'],r['cut'])].append(r)
total_path=0
for k,rs in paths.items():
 h,face,a4,a8=graph([dict(r,bed=r['H0Hex']) for r in gs[k]])
 w=int(gs[k][0]['size']);seed=int(k[0]);anchor=(20864,-9600) if seed!=42 else (-9297,-6114)
 cc=[tuple(map(int,r['column'].split(','))) for r in rs]
 assert cc[0]==anchor and face[cc[-1]] and len(cc)==len(set(cc))
 e=num(rs[0]['EHex']);assert e==num(ext[seed,w,*anchor]['E8']);assert max(h[x] for x in cc)==e
 for i,(r,p) in enumerate(zip(rs,cc)):
  assert int(r['index'])==i and num(r['H0Hex'])==h[p] and num(r['EHex'])==e and r['finiteEdge']==str(face[p]>0).lower()
  assert r['D4ReachAtD8E']==str(num(ext[seed,w,*anchor]['E4'])<=e).lower()
  assert r['status']=='D8_FINITE_EXTERIOR_WITNESS_NOT_PHYSICAL_OUTLET'
  if i:assert p in a8[cc[i-1]]
 total_path+=len(rs)
assert len(paths)==7 and total_path==75
print(json.dumps({'node_rows':len(actual),'basin_rows':len(basins),'path_rows':total_path,'field_checks':checks,'legacy11_E8':e8[(-9297,-6114)],'legacy11_E4':e4[(-9297,-6114)],'all_water_and_declared_unknown':True},indent=2))
