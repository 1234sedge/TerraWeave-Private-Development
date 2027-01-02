from pathlib import Path
import json,csv,math
r=Path(__file__).parent
a=list(csv.DictReader(open(r/'evidence/regional-conditional.tsv'),delimiter='\t'))
q=112/252
def h0(h):
 if h<=160:return h
 if h>=224:return 192+q*(h-192)
 t=(h-160)/64
 return 160+64*(t-(1-q)*t**3*(1-.5*t))
def pct(a):
 b=sorted(a);i=.95*(len(a)-1);k=int(i);return b[k]+(b[min(k+1,len(b)-1)]-b[k])*(i-k)
def slope(a,b,pitch):return math.degrees(math.atan(abs(a-b)/pitch))
def calc(rows,pitch):
 pos={(int(x['x']),int(x['z'])):x for x in rows}
 n=0;valid=0;g=[];h=[];delta=[]
 for (x,z),a in pos.items():
  for k in [(x+pitch,z),(x,z+pitch)]:
   if k not in pos:continue
   b=pos[k];n+=1
   if a['eligible']!='true' or b['eligible']!='true':continue
   valid+=1
   v=lambda r,k:float.fromhex(r[k])
   o1,o2=v(a,'oldFull'),v(b,'oldFull');n1,n2=v(a,'conditional'),v(b,'conditional')
   g.append((slope(o1,o2,pitch),slope(n1,n2,pitch)))
   h.append((slope(h0(o1),h0(o2),pitch),slope(h0(n1),h0(n2),pitch)))
 d=dict(n=len(rows),edge_total=n,edge_eligible=valid,coverage=valid/n)
 if valid:
  for name,v in [('raw',g),('h0',h)]:
   p0,p1=map(pct,zip(*v));d[name+'_p95_old']=p0;d[name+'_p95_new']=p1;d[name+'_change_percent']=100*(p1/p0-1) if p0 else None
   d[name+'_up_edges']=sum(x1-x0>1e-10 for x0,x1 in v);d[name+'_max_rise_degrees']=max(x1-x0 for x0,x1 in v)
 return d
out={}
for seed in ('6542668978087074185','42'):
 rs=[x for x in a if x['seed']==seed]
 rg=[x for x in rs if x['window']=='regional'];xs=[x for x in rs if x['window']=='x_axis'];zs=[x for x in rs if x['window']=='z_axis']
 center=next(x for x in xs if int(x['x'])==(-18432 if seed=='6542668978087074185' else -15360))
 out[seed]={'regional':calc(rg,128),'p2_x':calc(xs,2),'p2_z':calc(zs+[center],2)}
print(json.dumps(out,indent=2))
