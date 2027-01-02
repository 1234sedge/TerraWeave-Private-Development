import csv,math,json,hashlib,statistics
from pathlib import Path
root=Path(__file__).parents[1].parent
src=root/'b2b/experiment/ea-forward/actual.tsv'
data=list(csv.DictReader(src.open(),delimiter='\t'))
v=lambda r,k:float.fromhex(r[k])
q=112/252
def h0(h):
 if h<=160:return h
 if h>=224:return 192+q*(h-192)
 t=(h-160)/64
 return 160+64*(t-(1-q)*t**3*(1-.5*t))
def deriv(h):
 if h<=160:return 1
 if h>=224:return q
 t=(h-160)/64
 return 1-(1-q)*(3*t*t-2*t*t*t)
def p95(a):
 b=sorted(a);i=.95*(len(b)-1);k=int(i);return b[k]+(b[min(k+1,len(b)-1)]-b[k])*(i-k)
def slope(a,b,pitch):return math.degrees(math.atan(abs(b-a)/pitch))
def calc(rows,pitch):
 pos={(v(r,'x'),v(r,'z')):r for r in rows}
 offsets=[v(r,'candidateGrid')-v(r,'legacyGrid') for r in rows]
 md=statistics.median(offsets)
 result=dict(n=len(rows),pitch=pitch,grid_delta_min=min(offsets),grid_delta_max=max(offsets),grid_delta_median=md,old_deriv_min=min(deriv(v(r,'legacyGrid')) for r in rows),old_deriv_max=max(deriv(v(r,'legacyGrid')) for r in rows),new_deriv_min=min(deriv(v(r,'candidateGrid')) for r in rows),new_deriv_max=max(deriv(v(r,'candidateGrid')) for r in rows),old_raw_range=max(v(r,'legacyRaw') for r in rows)-min(v(r,'legacyRaw') for r in rows),new_raw_range=max(v(r,'candidateRaw') for r in rows)-min(v(r,'candidateRaw') for r in rows))
 edges=[]
 for (x,z),r in pos.items():
  for k in [(x+pitch,z),(x,z+pitch)]:
   if k not in pos:continue
   s=pos[k]
   raw0=v(r,'legacyRaw');raw1=v(s,'legacyRaw');newraw0=v(r,'candidateRaw');newraw1=v(s,'candidateRaw')
   old0=v(r,'legacyGrid');old1=v(s,'legacyGrid');new0=v(r,'candidateGrid');new1=v(s,'candidateGrid')
   oldh0=v(r,'legacyH0');oldh1=v(s,'legacyH0');newh0=v(r,'candidateH0');newh1=v(s,'candidateH0')
   for h,want in [(old0,oldh0),(old1,oldh1),(new0,newh0),(new1,newh1)]:assert abs(h0(h)-want)<1e-10
   e=dict(raw_old=slope(raw0,raw1,pitch),raw_new=slope(newraw0,newraw1,pitch),grid_old=slope(old0,old1,pitch),grid_new=slope(new0,new1,pitch),h0_old=slope(oldh0,oldh1,pitch),h0_new=slope(newh0,newh1,pitch),h0_counter=slope(h0(old0+md),h0(old1+md),pitch),grid_gradient_delta=(new1-new0)-(old1-old0))
   edges.append(e)
 if edges:
  result['edges']=len(edges);result['grid_gradient_delta_maxabs']=max(abs(e['grid_gradient_delta']) for e in edges)
  for k in ('raw_old','raw_new','grid_old','grid_new','h0_old','h0_new','h0_counter'):result[k+'_p95']=p95([e[k] for e in edges])
  result['H0_increase_edges']=sum(e['h0_new']-e['h0_old']>1e-10 for e in edges)
  result['Grid_increase_edges']=sum(e['grid_new']-e['grid_old']>1e-10 for e in edges)
  result['h0_counter_error_maxabs']=max(abs(e['h0_counter']-e['h0_new']) for e in edges)
 return result
out={}
for tag in sorted(set(r['site'] for r in data)):
 rows=[r for r in data if r['site']==tag]
 if len(rows)==49:out[tag]=calc(rows,1)
 if tag=='regional256':
  for seed in ('6542668978087074185','42'):
   out[tag+'_'+seed]=calc([r for r in rows if r['seed']==seed],128)
 if tag.endswith('_transect'):
  parent=tag.rsplit('_',2)[0]
  centre=[r for r in data if r['site']==parent]
  cx=statistics.median([v(r,'x') for r in centre]);cz=statistics.median([v(r,'z') for r in centre])
  central=next(r for r in centre if v(r,'x')==cx and v(r,'z')==cz)
  out[tag]=calc(rows+[central],64)
print(json.dumps(dict(source_sha=hashlib.sha256(src.read_bytes()).hexdigest(),rows=len(data),q=q,windows=out),indent=2))
