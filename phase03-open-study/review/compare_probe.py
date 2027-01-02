#!/usr/bin/env python3
"""Compare actual probe outputs against the frozen source witness and independent Decimal80 math."""
from pathlib import Path
from decimal import Decimal as D, localcontext
from independent_oracle import calc, d, acceptable, G, CD, CV, TR, L
import sys,json,math,struct

def parsekv(parts):return dict(p.split('=',1) for p in parts)
def ck(b,m):
 if not b:raise AssertionError(m)
def fp(x):return float.fromhex(x) if '0x' in x.lower() else float(x)
def ulp_diff(a,b):
 return abs(struct.unpack('>q',struct.pack('>d',float(a)))[0]-struct.unpack('>q',struct.pack('>d',float(b)))[0]) if a*b>0 else 0

def cmp(outrows, stats, group, name, value, expect, abstol, rel='0'):
 a=d(value); er=abs(a-expect); tol=max(D(abstol),D(rel)*abs(expect)); u=ulp_diff(a,expect)
 ck(a.is_finite() and er<=tol,f'{name}/{group}: {a} expected {expect}, err={er} tol={tol}')
 st=stats.setdefault(group,{'n':0,'max_abs':D(0),'max_ulp':0});st['n']+=1;st['max_abs']=max(st['max_abs'],er);st['max_ulp']=max(st['max_ulp'],u)
 outrows.append(f'{group}\t{name}\t{value}\t{expect}\t{er}\t{tol}\t{u}')

p=Path(sys.argv[1]); out=Path(sys.argv[2]); out.mkdir(parents=True,exist_ok=True)
old_fields=('elapsedSeconds','skinK','lowAirK','waterKgM2','lowerDryKgM2','lowerVapourKgM2','upperDryKgM2','upperVapourKgM2','surfacePressurePa','representativeLowPressurePa','skinEnthalpyJm2','lowAirEnthalpyJm2','waterDepthM')
frozen={}
for l in Path('pilot-review/final/evidence/candidate-gate-da-forward.stdout').read_text().splitlines():
 a=l.split('\t')
 if a[:2]==['FINAL','PilotProfile-v1'] and a[4]=='16':frozen[a[2]]=dict(zip(old_fields,a[6:]))
source={}; cases={}; states={}; ledgers={}; rejects=[]
for l in p.read_text().splitlines():
 a=l.split('\t');kind=a[0]
 if kind=='SOURCE':ck(a[1] not in source,'duplicate source');source[a[1]]=parsekv(a[2:])
 elif kind=='CASE':
  k=(a[1],a[2]);ck(k not in cases,'duplicate case');cases[k]=(a[3],parsekv(a[4:]))
 elif kind=='STATE':
  k=(a[1],a[2]);ck(k not in states,'duplicate state');states[k]=parsekv(a[3:])
 elif kind=='LEDGER':
  k=(a[1],a[2]);ck(k not in ledgers,'duplicate ledger');ledgers[k]=parsekv(a[3:])
 elif kind=='REJECT':rejects.append(a[1])
ck(set(source)==set(frozen),'must actually visit the two canonical locations')
ck(len(rejects)==len(set(rejects)),'duplicate invalid log')
for x,s in source.items():
 for k,v in frozen[x].items():ck(fp(v).hex()==fp(s[k]).hex(),f'{x}/{k}: parent witness exact mismatch')
 ck(s['pilotWaterState']==('DRY' if x=='20864' else 'WET'),'source restored initial water scope')
rows=['group\tcase\tactual\tdecimal80_expected\tabs_error\tolerance\tULPs'];stats={};n_ok=0;n_lim=0;n_miss=0
with localcontext() as ctx:
 ctx.prec=80
 for (site,name),(status,fl) in cases.items():
  k=(site,name)
  if status!='CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT':
   ck(k not in states and k not in ledgers,'unavailable case leaked state/ledger')
   if name in ('inlet_supersaturated_final_clear','inlet_clear_final_supersaturated'):
    s0=source[site]
    s={o:s0[f] for o,f in {'md':'lowerDryKgM2','mv':'lowerVapourKgM2','ud':'upperDryKgM2','uv':'upperVapourKgM2','ta':'lowAirK','h':'lowAirEnthalpyJm2'}.items()}
    T=d(fl['ti']); q=d(fl['qi']); p0=d(s0['surfacePressurePa']); t=T-TR
    es=100*d(6.112)*(d(17.67)*t/(t+d(243.5))).exp()
    inlet_qsat=d(.622)*es/(p0-es+d(.622)*es)
    ox=calc(s,fl); final_clear=acceptable(ox); inlet_clear=q<inlet_qsat
    ck((inlet_clear,final_clear)==((False,True) if name=='inlet_supersaturated_final_clear' else (True,False)),'isolated inlet/final gate not proven '+site+'/'+name)
    print('ISOLATED_GUARD',site,name,'inlet_q/qcapacity=',q/inlet_qsat,'final_mv/capacity=',ox['mv']/ox['cap'])
   n_lim+=(status=='UNKNOWN_MODEL_LIMIT');n_miss+=(status=='UNKNOWN_INPUT');continue
  n_ok+=1;s0=source[site]; state=states.pop(k); ledger=ledgers.pop(k)
  s={o:s0[f] for o,f in {'md':'lowerDryKgM2','mv':'lowerVapourKgM2','ud':'upperDryKgM2','uv':'upperVapourKgM2','ta':'lowAirK','h':'lowAirEnthalpyJm2'}.items()}
  # missing q and T on an explicitly zero inlet are immaterial.
  inputs={v:(fl[v] if fl[v]!='NA' else ('290' if v=='ti' else '0')) for v in ('mi','qi','ti','mo')}
  oracle=calc(s,inputs);desc=f'{site}/{name}'
  ck(acceptable(oracle),'accepted outgoing state fails independent capacity or warm-domain policy: '+desc)
  cmp(rows,stats,'old_h',desc,s['h'],oracle['h_start_derived'],'1e-7')
  state_spec={'lowerDryKgM2':('md','1e-10','mass'),'lowerVapourKgM2':('mv','1e-10','mass'),'lowAirK':('ta','1e-10','temperature'),'surfacePressurePa':('ps','1e-8','pressure'),'representativeLowPressurePa':('pm','1e-8','pressure'),'lowAirEnthalpyJm2':('h','1e-6','enthalpy')}
  ck(set(state)==set(state_spec),'state field contract '+desc)
  for key,(o,at,gr) in state_spec.items():cmp(rows,stats,gr,desc+'/'+key,state[key],oracle[o],at,'1e-12')
  ledger_spec={'inflowKgM2':(d(inputs['mi']),'1e-12','external_mass'),'outflowKgM2':(d(inputs['mo']),'1e-12','external_mass'),'donorVapourFraction':(oracle['qold'],'1e-15','composition'),'incomingDryKgM2':(oracle['mdi'],'1e-10','transfer_mass'),'incomingVapourKgM2':(oracle['mvi'],'1e-10','transfer_mass'),'outgoingDryKgM2':(oracle['mdo'],'1e-10','transfer_mass'),'outgoingVapourKgM2':(oracle['mvo'],'1e-10','transfer_mass'),'enthalpyInJm2':(oracle['hi'],'1e-6','transfer_enthalpy'),'enthalpyOutJm2':(oracle['ho'],'1e-6','transfer_enthalpy')}
  for key,(e,at,gr) in ledger_spec.items():cmp(rows,stats,gr,desc+'/'+key,ledger[key],e,at,'1e-12')
  R={k:d(v) for k,v in ledger.items()}; y={k:d(v) for k,v in state.items()};old={k:d(v) for k,v in s.items()}
  mass0=old['md']+old['mv']; mass1=y['lowerDryKgM2']+y['lowerVapourKgM2']
  residuals={'dryResidualKgM2':(y['lowerDryKgM2']-old['md'])-(R['incomingDryKgM2']-R['outgoingDryKgM2']), 'vapourResidualKgM2':(y['lowerVapourKgM2']-old['mv'])-(R['incomingVapourKgM2']-R['outgoingVapourKgM2']), 'totalMassResidualKgM2':(mass1-mass0)-(R['inflowKgM2']-R['outflowKgM2']), 'enthalpyResidualJm2':(y['lowAirEnthalpyJm2']-old['h'])-(R['enthalpyInJm2']-R['enthalpyOutJm2']), 'pressureResidualPa':(y['surfacePressurePa']-d(s0['surfacePressurePa']))-G*(R['inflowKgM2']-R['outflowKgM2'])}
  ck(set(ledger)==set(ledger_spec)|set(residuals),'ledger field contract '+desc)
  for key,e in residuals.items():
   tol='1e-6' if key.endswith('Jm2') else '1e-9' if key.endswith('KgM2') else '1e-8'
   ck(abs(e)<=D(tol),desc+' independent residual: '+key+' '+str(e));cmp(rows,stats,'residual',desc+'/'+key,ledger[key],e,tol)
  # The resulting emitted T and mass must independently reconstruct its claimed enthalpy.
  rebuilt=(CD*y['lowerDryKgM2']+CV*y['lowerVapourKgM2'])*(y['lowAirK']-TR)+L*y['lowerVapourKgM2']
  cmp(rows,stats,'state_h_reconstruction',desc,state['lowAirEnthalpyJm2'],rebuilt,'1e-6')
 ck(not states and not ledgers,'unexpected positive state/ledger rows')
(out/'decimal-field-comparison.tsv').write_text('\n'.join(rows)+'\n')
print(json.dumps({'accepted':n_ok,'model_limit':n_lim,'unknown_input':n_miss,'exceptional':len(rejects),'decimal_fields':len(rows)-1,'stats':stats},default=str,indent=2))
