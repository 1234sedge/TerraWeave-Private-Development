import csv,json,math,hashlib
from pathlib import Path
from decimal import Decimal as D,getcontext
getcontext().prec=90
root=Path(__file__).parent
e=root/'evidence'
def read(p):
 with p.open() as f:return list(csv.DictReader(f,delimiter='\t'))
def dec(r,k):return D(float.fromhex(r[k]))
def h(r,k):return float.fromhex(r[k])
def bell(t):return D(0) if abs(t)>=1 else (1-t*t)**2
before=read(e/'baseline.tsv')+read(e/'coast-search.tsv')
a=read(e/'ea-forward.tsv')
summary=a.pop()
assert len(a)==len(before)==381 and summary['tag']=='PASS points=381 checks=2809 invalid=24'
fields=['base','tect','detail','coastGate','coastRel','centerY','centerNonVisibleY']
max_err={k:D(0) for k in fields};max_old_err={k:D(0) for k in fields}
max_ulps={k:0.0 for k in fields};field_checks=0; old_fields=0
strata={};changes=[];naive=[];gate_switch=[];shore_cross=[];coast_witnesses=[];close_boundary=[]
for b,r in zip(before,a):
 for k in ['tag','seed']:assert b[k]==r[k]
 for k in ['x','z']:assert h(b,k)==h(r,k)
 for k,k2 in [('raw','oldRaw'),('grid','oldGrid')]:assert h(b,k).hex()==h(r,k2).hex();old_fields+=1
 assert b['mode']==r['mode'];old_fields+=1
 f=lambda k:dec(b,k)
 def oracle(ratio):
  base=f('base')
  tect=(f('iso')-base)+sum((f('mountainDelta'),f('folds'),f('basinRange'),f('hillRelief')*ratio,-f('trench'),-f('forearc')*f('forearcGate'),f('transform'),-f('foreland'),f('dome'),f('oceanExtraRel'),f('landLipRel'),f('microM1Rel')))
  gate=bell((base+tect+f('regionalDetail')-63)/30)*bell((f('coastCrust')-D(float(.55)))/D(float(.42)))
  coast_rel=gate*22*f('coastNoise')
  detail=f('regionalDetail')+coast_rel
  y=base+tect+detail
  return dict(zip(fields,[base,tect,detail,gate,coast_rel,y,y]))
 old=oracle(D(1));new=oracle(D('.75'))
 oldcols=dict(zip(fields,['base','centerTect','centerDetail','centerGate','centerCoastRel','centerY','centerNonVisibleY']))
 for k in fields:
  av=dec(r,k)
  er=abs(av-new[k]);er0=abs(dec(b,oldcols[k])-old[k])
  max_err[k]=max(max_err[k],er);max_old_err[k]=max(max_old_err[k],er0)
  max_ulps[k]=max(max_ulps[k],float(er)/math.ulp(float(new[k])))
  assert er<=D('3e-12') and er0<=D('3e-12'),(r,k,er,er0)
  if f('hillRelief')==0:assert h(b,oldcols[k]).hex()==h(r,k).hex()
  field_checks+=2
 diff=dec(r,'centerY')-f('centerY')
 s=strata.setdefault(r['seed'],dict(total=0,changed=0,zero=0,hill_coast=0,visible=0,visible_changed=0))
 s['total']+=1
 visible=f('hotspot')!=0 or f('arc')!=0
 s['visible']+=visible
 if f('hillRelief')>0:
  s['changed']+=1;changes.append(diff);assert diff!=0
  s['visible_changed']+=visible
  naive.append(abs(diff+f('hillRelief')/4))
  if f('centerGate')>0:s['hill_coast']+=1
  if f('centerGate')>0 and len(coast_witnesses)<30:coast_witnesses.append(dict(seed=r['seed'],x=float(h(r,'x')),z=float(h(r,'z')),hill=float(f('hillRelief')),g0=float(f('centerGate')),g1=float(dec(r,'coastGate')),delta=float(diff),naive_error=float(abs(diff+f('hillRelief')/4))))
 else:s['zero']+=1;assert diff==0
 if (f('centerGate')>0)!=(dec(r,'coastGate')>0):gate_switch.append(coast_witnesses[-1] if f('hillRelief')>0 and f('centerGate')>0 else {'seed':r['seed'],'x':r['x'],'z':r['z']})
 if (f('centerY')>=63)!=(dec(r,'centerY')>=63):shore_cross.append([r['seed'],r['x'],r['z'],float(f('centerY')),float(dec(r,'centerY'))])
 if abs(diff)>0 and abs(diff)<D('.001'): close_boundary.append([r['seed'],h(r,'x'),h(r,'z'),float(diff)])
# Confirm old independent baseline raw exactly equals native stored values on 56 named fixture rows.
fixture={(x['tag'],x['seed'],h(x,'Xworld'),h(x,'Zworld')):x for x in read(root.parents[2]/'pilot-root/payload/fixtures/volcanic-visible-native.tsv')}
native=0
for b in before[:56]:
 x=fixture[(b['tag'],b['seed'],h(b,'x'),h(b,'z'))]
 assert h(b,'raw').hex()==h(x,'finalMacroObserved').hex()
 native+=1
hashes=[hashlib.sha256((e/f'{mode}-{order}.tsv').read_bytes()).hexdigest() for mode in ['ea','da'] for order in ['forward','reverse']]
assert len(set(hashes))==1
out=dict(points=len(a),unique=len({(r['seed'],h(r,'x'),h(r,'z')) for r in a}),strata=strata,oracle_scalar_checks=field_checks,old_raw_grid_mode_exact=old_fields,native_raw_exact=native,max_abs_candidate_err={k:str(v) for k,v in max_err.items()},max_abs_old_err={k:str(v) for k,v in max_old_err.items()},max_ulps_candidate=max_ulps,delta_min=float(min(changes)),delta_max=float(max(changes)),positive_delta=sum(x>0 for x in changes),max_naive_subtraction_error=float(max(naive)),coast_gate_switch=gate_switch,center_sea63_crossing=shore_cross,coast_witnesses=coast_witnesses,tiny_real=close_boundary,mode_sha=hashes[0])
print(json.dumps(out,indent=2))
