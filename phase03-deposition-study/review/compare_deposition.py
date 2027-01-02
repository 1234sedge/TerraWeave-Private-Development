#!/usr/bin/env python3
"""Independent Decimal80 audit: prior receipts exact, new state and ledgers independently reconstructed."""
from decimal import Decimal as D, localcontext
from pathlib import Path
import json,sys,struct,math
from deposition_oracle import d,solve,sat,air_h,ground_h,TR,G,CL

rows=['group\tname\tactual\tdecimal80_expected\tabs_error\ttolerance\tULPs'];stats={}
def ck(b,m):
 if not b:raise AssertionError(m)
def kv(p):return dict(x.split('=',1) for x in p)
def fp(x):return float.fromhex(x) if '0x' in x.lower() else float(x)
def same(a,b):return fp(a).hex()==fp(b).hex()
def u(a,b):return abs(struct.unpack('>q',struct.pack('>d',float(a)))[0]-struct.unpack('>q',struct.pack('>d',float(b)))[0]) if a*b>0 else 0
def cmp(group,name,x,e,tol):
 a=d(x);e=d(e);err=abs(a-e);t=D(tol);ulp=u(a,e);ck(a.is_finite() and err<=t,f'{group}/{name}: actual {a} expected {e} error {err} tol {t}')
 z=stats.setdefault(group,{'n':0,'max_abs':D(0),'max_ulp':0});z['n']+=1;z['max_abs']=max(z['max_abs'],err);z['max_ulp']=max(z['max_ulp'],ulp);rows.append(f'{group}\t{name}\t{x}\t{e}\t{err}\t{t}\t{ulp}')

def to_parent(s):return {o:s[f] for o,f in {'water':'waterKgM2','ts':'skinK','hs':'skinEnthalpyJm2','ud':'upperDryKgM2','uv':'upperVapourKgM2'}.items()}
def to_ob2(s):return {o:s[f] for o,f in {'md':'lowerDryKgM2','mv':'lowerVapourKgM2','liquid':'suspendedLiquidKgM2','ta':'lowAirK','h':'lowAirEnthalpyJm2','ps':'surfacePressurePa','pm':'representativeLowPressurePa'}.items()}
# Exact prior independently verified output, not author's test oracle. The new probe does not load this at runtime.
prior_source=Path('phase03-condensation-study/review/evidence/ea-forward.stdout')
oldp={};olda={};oldreq={};oldcase={};olds={}
for line in prior_source.read_text().splitlines():
 a=line.split('\t');k=a[0]
 if k in ('PARENT','ANCHOR','OB1REQ'):{'PARENT':oldp,'ANCHOR':olda,'OB1REQ':oldreq}[k][tuple(a[1:3])]=kv(a[3:])
 elif k=='CASE':oldcase[tuple(a[1:4])]=tuple(a[4:6])
 elif k=='STATE':olds[tuple(a[1:4])]=kv(a[4:])
MAP={'CANONICAL_ZERO':('CANONICAL','Q_0.0'),'CANONICAL_Q4':('CANONICAL','Q_4000000.0'),'CANONICAL_Q10':('CANONICAL','Q_1.0E7'),'OB1_HUMID_Q15':('OB1_HUMID','Q_1.5E7'),'OB1_DRY_Q15':('OB1_DRY_DILUTE','Q_1.5E7'),'OB1_BALANCED_Q10':('OB1_BALANCED','Q_1.0E7'),'CANONICAL_NEAR_FREEZE':('CANONICAL','warm_limit_minus_1'),'CANONICAL_NEAR_DEW':('CANONICAL','dew_plus_1')}
parent={};anchor={};ob2={};req={};cases={};states={};ledgers={};rej=[];prej=[]
for line in Path(sys.argv[1]).read_text().splitlines():
 a=line.split('\t');k=a[0]
 if k in ('PARENT','ANCHOR','OB2','OB1REQ'):
  target={'PARENT':parent,'ANCHOR':anchor,'OB2':ob2,'OB1REQ':req}[k];key=tuple(a[1:3]);ck(key not in target,'duplicate '+k);target[key]=kv(a[3:])
 elif k in ('CASE','STATE','LEDGER'):
  target={'CASE':cases,'STATE':states,'LEDGER':ledgers}[k];key=tuple(a[1:4]);ck(key not in target,'duplicate '+k);target[key]=tuple(a[4:6]) if k=='CASE' else kv(a[4:])
 elif k=='REJECT':rej.append(a[1])
 elif k=='PREP_REJECT':prej.append(tuple(a[1:]))
ck(set(parent)==set(anchor)==set(ob2) and len(parent)==16 and len(req)==6,'16 actual receipts, two real columns with all eight modes')
ck(len(set(rej))==len(rej),'duplicate exception cases')
count_witness=0
for key,cur in ob2.items():
 site,tag=key;pt,cl=MAP[tag];priorp=oldp[(site,pt)];priora=olda[(site,pt)];priors=olds[(site,pt,cl)];q=cur['Q'];past=oldcase[(site,pt,cl)]
 ck(past[0]=='CONDITIONAL_WARM_PHASE_EXPERIMENT' and same(q,past[1]),'exact old cooling q')
 for label,new,old in [('parent',parent[key],priorp),('anchor',anchor[key],priora),('OB2',{k:v for k,v in cur.items() if k!='Q'},priors)]+([('OB1REQ',req[key],oldreq[(site,pt)])] if key in req else []):
  ck(new.keys()==old.keys(),str(key)+'/'+label+' keys differ')
  for k,x in new.items():
   ck(x==old[k] if k in ('phase','pilotWaterState','elapsedSeconds') else same(x,old[k]),f'{key}/{label}/{k} prior source changed');count_witness+=1

accepted=zero=partial=full=limits=missing=0;positive_r=[];examples=[];heat_witness=[];max_actual_residuals={}
with localcontext() as ctx:
 ctx.prec=80
 for key,(status,delta) in cases.items():
  site,tag,label=key;desc='/'.join(key);p=to_parent(parent[(site,tag)]);old=to_ob2(ob2[(site,tag)]);oldphase=ob2[(site,tag)]['phase']
  if status!='CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT':
   ck(key not in states and key not in ledgers,'HOLD leaked partial output')
   if status=='UNKNOWN_INPUT':ck(delta=='NA','missing explicit amount');missing+=1;continue
   limits+=1;r=d(delta)
   if label=='heat_credit_unrepresentable':
    o=solve(p,old,r);h0=d(p['hs']);ha=d(old['h']);S0=d(p['water']);ps0=d(old['ps']);pm0=d(old['pm'])
    # A genuine counterexample to naïve ledger residual-only validation: mass and column pressure change in binary64 but heat doesn't survive either endpoint.
    ck(float(o['water'])>float(S0) and float(o['p_s'])<float(ps0) and float(o['p_m'])<float(pm0),'tiny test must actually change tank mass and pressures')
    ck(float(o['hskin'])==float(h0) and float(o['hair'])==float(ha),'tiny test must lack both represented heat changes')
    heat_witness.append(dict(site=site,transferH=o['transferH'],ground_mass_gain=o['water']-S0,delta_ps=o['p_s']-ps0,air_h_unchanged=True,ground_h_unchanged=True))
   elif label in ('old_precision_false_accept','precision_edge_0p001'):
    # These are valid physical amounts but precision-limited numerical events.
    # Exact old false-accept source and Decimal proof are archived separately;
    # a more conservative result is permitted only for the predeclared edge case.
    ck(0<r<=d(old['liquid']),'expected precision HOLD must be a physically valid budget')
   elif label in ('tiny_unrepresented','subulp_liquid'):
    o=solve(p,old,r);ck(float(o['liquid'])==float(d(old['liquid'])) or float(o['hskin'])==float(d(p['hs'])) or float(o['hair'])==float(d(old['h'])),'tiny mass/heat expected unrepresentable')
   else:
    try:solve(p,old,r);raise AssertionError('budget-valid amount wrongly rejected in non-precision case '+desc)
    except ValueError:pass
   continue
  accepted+=1;r=d(delta);e=solve(p,old,r);s=states.pop(key);L=ledgers.pop(key)
  wanted=oldphase if r==0 else 'NEEDS_REEQUILIBRATION' if e['liquid']>0 else 'UNSATURATED';ck(s['airPhase']==wanted,desc+' expected physically honest post-event phase')
  if r==0:zero+=1
  elif e['liquid']>0:partial+=1
  else:full+=1
  fields={'lowerDryKgM2':('md','1e-10','mass'),'lowerVapourKgM2':('mv','1e-10','mass'),'suspendedLiquidKgM2':('liquid','1e-10','mass'),'lowAirK':('ta','1e-10','temperature'),'surfacePressurePa':('p_s','1e-8','pressure'),'representativeLowPressurePa':('p_m','1e-8','pressure'),'lowAirEnthalpyJm2':('hair','1e-6','enthalpy'),'receivingLiquidKgM2':('water','1e-10','mass'),'receivingSkinK':('t_skin','1e-10','temperature'),'receivingEnthalpyJm2':('hskin','1e-6','enthalpy')}
  ck(set(s)==set(fields)|{'airPhase'},desc+' state schema')
  for f,(of,tol,group) in fields.items():cmp(group,desc+'/'+f,s[f],e[of],tol)
  y={k:d(v) for k,v in s.items() if k!='airPhase'};md=y['lowerDryKgM2'];mv=y['lowerVapourKgM2'];ml=y['suspendedLiquidKgM2']; t=y['lowAirK'];ps=y['surfacePressurePa'];pm=y['representativeLowPressurePa'];H=y['lowAirEnthalpyJm2'];S=y['receivingLiquidKgM2'];Ts=y['receivingSkinK'];Hs=y['receivingEnthalpyJm2'];
  actualCap=sat(md,ps,t);cmp('capacity',desc,L['postTransferCapacityKgM2'],actualCap,'1e-10')
  if r>0:
   ck(actualCap>mv and actualCap>e['cap0'],desc+' a positive transfer is unsaturated at fixed T/(lower p), never an invented equilibrium')
   heat_exact=e['transferH'];skin_recover=ground_h(S,Ts)
   legs={'air_mass':(d(old['liquid'])-ml,r),'ground_mass':(S-d(p['water']),r),'air_H':(d(old['h'])-H,heat_exact),'ground_H_stored':(Hs-d(p['hs']),heat_exact),'ground_H_reconstructed':(skin_recover-d(p['hs']),heat_exact),'p_s':(d(old['ps'])-ps,G*r),'p_mid':(d(old['pm'])-pm,G*r/2)}
   for lk,(observed,target) in legs.items():ck(abs(observed-target)<=D('.01')*target,desc+' accepted transfer exceeds 1% numerical precision for '+lk+': '+str(abs(observed-target)/target))
   positive_r.append({'name':desc,'cap_minus_v':actualCap-mv,'remaining_liquid':ml})
  cmp('air_h_reconstruct',desc,s['lowAirEnthalpyJm2'],air_h(md,mv,ml,t),'1e-6');cmp('skin_h_reconstruct',desc,s['receivingEnthalpyJm2'],ground_h(S,Ts),'1e-6')
  cmp('heat_transfer',desc,L['transferredEnthalpyJm2'],e['transferH'],'1e-6');cmp('mass_transfer',desc,L['transferredLiquidKgM2'],r,'0')
  heat=d(L['transferredEnthalpyJm2']);wa=ml-d(old['liquid'])+r;wg=S-d(p['water'])-r;ea=H-d(old['h'])+heat;eg=Hs-d(p['hs'])-heat
  residuals={'dryResidualKgM2':md-d(old['md']),'vapourResidualKgM2':mv-d(old['mv']),'airWaterResidualKgM2':wa,'receivingWaterResidualKgM2':wg,'totalWaterResidualKgM2':wa+wg,'airEnthalpyResidualJm2':ea,'receivingEnthalpyResidualJm2':eg,'totalEnthalpyResidualJm2':ea+eg,'surfacePressureResidualPa':ps-d(old['ps'])+G*r,'representativePressureResidualPa':pm-d(old['pm'])+G*r/2}
  ck(set(L)==set(residuals)|{'transferredLiquidKgM2','transferredEnthalpyJm2','postTransferCapacityKgM2'},'ledger schema')
  for f,z in residuals.items():
   t0='1e-6' if f.endswith('Jm2') else '1e-10' if f.endswith('KgM2') else '1e-8';ck(abs(z)<=D(t0),desc+' independently reconstructed ledger residual '+f);cmp('residual_'+f,desc,L[f],z,t0);max_actual_residuals[f]=max(abs(z),max_actual_residuals.get(f,D(0)))
  # Whole supported-mass and total-water/enthalpy independently measured; vapor and liquid may not be reassigned.
  ck(abs((mv+ml+S)-(d(old['mv'])+d(old['liquid'])+d(p['water'])))<D('1e-10'),'whole water independent balance')
  ck(abs((H+Hs)-(d(old['h'])+d(p['hs'])))<D('1e-6'),'whole heat independent balance')
  if tag=='CANONICAL_Q10' and label in ('fixed_quarter_kg','full'):examples.append(dict(site=site,case=label,r=r,remaining=ml,skin_water=S,air_p_s=ps,air_p_m=pm,air_K=t,skin_K=Ts,transfer_H=heat,postcap_minus_v=actualCap-mv))
 ck(not states and not ledgers,'unexpected state or ledger rows')
print(json.dumps(dict(accepted=accepted,zero=zero,partial=partial,full=full,model_limit=limits,unknown_input=missing,invalid_exception=len(rej),preparation_HOLD=len(prej),old_exact_field_witnesses=count_witness,decimal_fields=len(rows)-1,stats=stats,max_actual_residuals=max_actual_residuals,min_positive_capacity_margin=min(x['cap_minus_v'] for x in positive_r),heat_unrepresentable_counterexamples=heat_witness,canonical_examples=examples),default=str,indent=2))
Path(sys.argv[2],'decimal-comparisons.tsv').write_text('\n'.join(rows)+'\n')
