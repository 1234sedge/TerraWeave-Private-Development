#!/usr/bin/env python3
"""Read independent probe output. Independently check prior actual source/OB1 and each phase root.
No imports from the implementation. Decimal80 formula is also used to disambiguate meaningful limits.
"""
from pathlib import Path
from decimal import Decimal as D, localcontext
from condensation_oracle import d,calculate,thresholds,sat,h,TR,CD,CV,CL,L,G,TOP
import sys,json,struct,math

def ck(b,m):
 if not b:raise AssertionError(m)
def kv(parts):return dict(x.split('=',1) for x in parts)
def fp(x):return float.fromhex(x) if '0x' in x.lower() else float(x)
def same(a,b):return fp(a).hex()==fp(b).hex()
def ulps(a,b):return abs(struct.unpack('>q',struct.pack('>d',float(a)))[0]-struct.unpack('>q',struct.pack('>d',float(b)))[0]) if a*b>0 else 0
rows=['group\tname\tactual\tdecimal80_expected\tabs_error\ttolerance\tULPs'];stats={}
def cmp(gr,name,actual,e,tol,relative='0'):
 x=d(actual);err=abs(x-e); t=max(D(tol),D(relative)*abs(e)); u=ulps(x,e)
 ck(x.is_finite() and err<=t,f'{gr}/{name}: actual={x} expected={e} err={err} tol={t}')
 st=stats.setdefault(gr,{'n':0,'max_abs':D(0),'max_ulp':0});st['n']+=1;st['max_abs']=max(st['max_abs'],err);st['max_ulp']=max(st['max_ulp'],u);rows.append(f'{gr}\t{name}\t{actual}\t{e}\t{err}\t{t}\t{u}')

parentfields=('elapsedSeconds','skinK','lowAirK','waterKgM2','lowerDryKgM2','lowerVapourKgM2','upperDryKgM2','upperVapourKgM2','surfacePressurePa','representativeLowPressurePa','skinEnthalpyJm2','lowAirEnthalpyJm2','waterDepthM')
frozen={}
for line in Path('pilot-review/final/evidence/candidate-gate-da-forward.stdout').read_text().splitlines():
 a=line.split('\t')
 if a[:2]==['FINAL','PilotProfile-v1'] and a[4]=='16':frozen[a[2]]=dict(zip(parentfields,a[6:]))
parent={};anchor={};req={};cases={};state={};ledger={};rej=[];prej=[]
for line in Path(sys.argv[1]).read_text().splitlines():
 a=line.split('\t');k=a[0]
 if k in ('PARENT','ANCHOR','OB1REQ'):
  obj={'PARENT':parent,'ANCHOR':anchor,'OB1REQ':req}[k];key=tuple(a[1:3]);ck(key not in obj,'duplicate '+k);obj[key]=kv(a[3:])
 elif k in ('CASE','STATE','LEDGER'):
  obj={'CASE':cases,'STATE':state,'LEDGER':ledger}[k];key=tuple(a[1:4]);ck(key not in obj,'duplicate '+k);obj[key]=tuple(a[4:6]) if k=='CASE' else kv(a[4:])
 elif k=='REJECT':rej.append(a[1])
 elif k=='PREP_REJECT':prej.append(tuple(a[1:]))
ck(set(anchor)==set(parent) and len(anchor)==8 and len(req)==6,'anchor coverage exactly 2 real columns × canonical, 3 OB1 input modes')
ck(len(rej)==len(set(rej)),'duplicate exception cases')

def start(s):return {o:s[k] for o,k in {'md':'lowerDryKgM2','mv':'lowerVapourKgM2','ta':'lowAirK','h':'lowAirEnthalpyJm2','ps':'surfacePressurePa','pm':'representativeLowPressurePa'}.items()}

def derive_ob1(old,fl):
 md,mv,ta,H,ud,uv=(d(old[k]) for k in ('lowerDryKgM2','lowerVapourKgM2','lowAirK','lowAirEnthalpyJm2','upperDryKgM2','upperVapourKgM2'))
 mi,q,ti,mo=(d(fl[k]) for k in ('mi','qi','ti','mo'))
 rest=1-mo/(md+mv);di=mi*(1-q);vi=mi*q
 md1=md*rest+di;mv1=mv*rest+vi
 hi=h(di,vi,D(0),ti);ho=h(md*(1-rest),mv*(1-rest),D(0),ta)
 h1=H+hi-ho;ta1=TR+(h1-L*mv1)/(CD*md1+CV*mv1)
 top=TOP+G*(ud+uv)
 return dict(md=md1,mv=mv1,ta=ta1,h=h1,ps=top+G*(md1+mv1),pm=top+G*(md1+mv1)/2)

accepted=allvap=mixed=limits=unknown=0;ambiguities=0;maxiter=0;thresh=[];canonical_q=[]
with localcontext() as c:
 c.prec=80
 for key,s in parent.items():
  site,tag=key;desc='/'.join(key)
  for f,v in frozen[site].items():ck(same(s[f],v),f'{desc}/{f} frozen witness changed')
  ck(s['pilotWaterState']==('DRY' if site=='20864' else 'WET'),'canonical pilot ground state')
  a=start(anchor[key]);expected={k:d(v) for k,v in start(s).items()} if tag=='CANONICAL' else derive_ob1(s,req[key])
  for k,v in expected.items():cmp('anchor_'+k,desc,a[k],v,{'md':'1e-10','mv':'1e-10','ta':'1e-10','h':'1e-6','ps':'1e-8','pm':'1e-8'}[k])
  # A declared supported mass pressure is independently reconstructed; condensate cannot later reduce it.
  ptop=TOP+G*(d(s['upperDryKgM2'])+d(s['upperVapourKgM2']));mass=d(a['md'])+d(a['mv']);
  cmp('anchor_pressure_mass',desc+'/ps',a['ps'],ptop+G*mass,'1e-8');cmp('anchor_pressure_mass',desc+'/pm',a['pm'],ptop+G*mass/2,'1e-8')
  ck(d(a['mv'])<sat(d(a['md']),d(a['ps']),d(a['ta'])),'anchor is unambiguously warm and unsaturated')
  th=thresholds(a);thresh.append({'site':site,'anchor':tag,**th})
 for key,(status,Q) in cases.items():
  site,tag,label=key;desc='/'.join(key);a=start(anchor[(site,tag)])
  if status!='CONDITIONAL_WARM_PHASE_EXPERIMENT':
   ck(key not in state and key not in ledger,'HOLD leaked state/ledger')
   if status=='UNKNOWN_INPUT':unknown+=1;ck(Q=='NA','missing Q exactly');continue
   limits+=1
   q=d(Q);th=thresholds(a)
   if label in ('dew_near','warm_limit_near'):
    ref=th['Qdew' if label=='dew_near' else 'Qmax'];ck(ref is not None and abs(q-ref)<D('1e-5'),'near test not proven numerically near '+desc);ambiguities+=1
   elif label in ('tiny_Q','sub_ulp_Q'):ck(float(d(a['h'])-q)==float(d(a['h'])),'positive unrepresented target expected')
   else:
    try:badroot=calculate(a,q);raise AssertionError('model limit has a viable independent root: '+desc+' '+str(badroot))
    except ValueError:pass
   continue
  accepted+=1;q=d(Q);expected=calculate(a,q);y=state.pop(key);Ldg=ledger.pop(key)
  phase=y['phase'];want='UNSATURATED' if expected['regime']=='all_vapour' else 'SATURATED_LIQUID';ck(phase==want or label=='dew_near' and expected['liquid']<D('1e-11'),f'{desc}: expected {want}, got {phase}')
  if phase=='UNSATURATED':allvap+=1
  else:mixed+=1
  fields={'lowerDryKgM2':('md','1e-10','mass'),'lowerVapourKgM2':('mv','1e-10','mass'),'suspendedLiquidKgM2':('liquid','1e-10','mass'),'lowAirK':('ta','1e-10','temperature'),'lowAirEnthalpyJm2':('h','1e-6','enthalpy'),'surfacePressurePa':('ps','1e-8','pressure'),'representativeLowPressurePa':('pm','1e-8','pressure')}
  ck(set(y)==set(fields)|{'phase'},'state schema')
  for f,(ef,tol,gr) in fields.items():cmp(gr,desc+'/'+f,y[f],expected[ef],tol)
  t=d(y['lowAirK']);md=d(y['lowerDryKgM2']);v=d(y['lowerVapourKgM2']);liquid=d(y['suspendedLiquidKgM2']);ps=d(y['surfacePressurePa']);pm=d(y['representativeLowPressurePa']); H=d(y['lowAirEnthalpyJm2'])
  ck(t>TR and md>0 and v>0 and liquid>=0,'valid warm branch actual outputs')
  c_sat=sat(md,ps,t)
  if phase=='SATURATED_LIQUID':ck(abs(v-c_sat)<D('1e-10') and liquid>0 and d(a['mv'])>c_sat,'phase and equilibrium saturation')
  else:ck(liquid==0 and v<c_sat,'all vapor truly unsaturated')
  cmp('capacity',desc,Ldg['equilibriumCapacityKgM2'],c_sat,'1e-10')
  cmp('state_h_reconstruction',desc,y['lowAirEnthalpyJm2'],h(md,v,liquid,t),'1e-6')
  residuals={'dryResidualKgM2':md-d(a['md']),'waterResidualKgM2':v+liquid-d(a['mv']),'enthalpyResidualJm2':H-d(a['h'])+q,'surfacePressureResidualPa':ps-d(a['ps']),'representativePressureResidualPa':pm-d(a['pm'])}
  for f,e in residuals.items():
   tol={'dryResidualKgM2':'1e-10','waterResidualKgM2':'1e-10','enthalpyResidualJm2':'1e-6','surfacePressureResidualPa':'1e-8','representativePressureResidualPa':'1e-8'}[f]
   ck(abs(e)<=D(tol),desc+'/'+f+' exceeds tolerance '+str(e));cmp('residual_'+f,desc,Ldg[f],e,tol)
  cmp('cooling',desc,Ldg['heatRemovedJm2'],q,'0')
  p0=parent[(site,tag)];tp=TOP+G*(d(p0['upperDryKgM2'])+d(p0['upperVapourKgM2']));mp=md+v+liquid
  cmp('phase_supported_pressure',desc+'/ps',y['surfacePressurePa'],tp+G*mp,'1e-8');cmp('phase_supported_pressure',desc+'/pm',y['representativeLowPressurePa'],tp+G*mp/2,'1e-8')
  if liquid>0:
   wrong_pressure=tp+G*(md+v)
   ck(abs(ps-wrong_pressure)>D('1e-7'),'lost condensate weight would not be testably distinct')
  i=int(Ldg['iterations']);maxiter=max(maxiter,i);ck(0<=i<=64 and (i==0 if phase=='UNSATURATED' else i>0),'iteration phase')
  ck(set(Ldg)=={'heatRemovedJm2','equilibriumCapacityKgM2','iterations'}|set(residuals),'ledger schema')
  if tag=='CANONICAL' and label=='Q_1.0E7':canonical_q.append(dict(site=site,T=float(t),v=float(v),liquid=float(liquid),Q=float(q),T_vapour_only=float(TR+(d(a['h'])-q-d(a['mv'])*L)/(d(a['md'])*CD+d(a['mv'])*CV))))
 ck(not state and not ledger,'unexpected positive rows')
print(json.dumps({'accepted':accepted,'all_vapour':allvap,'mixed':mixed,'model_limit':limits,'unknown_input':unknown,'invalid_exception':len(rej),'preparation_HOLD':len(prej),'near_ambiguity_HOLD':ambiguities,'max_iterations':maxiter,'decimal_fields':len(rows)-1,'stats':stats,'thresholds':thresh,'canonical_q10MJ':canonical_q},default=str,indent=2))
Path(sys.argv[2],'decimal-comparisons.tsv').write_text('\n'.join(rows)+'\n')
