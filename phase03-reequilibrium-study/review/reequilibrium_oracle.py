#!/usr/bin/env python3
"""Independent Decimal90 solve on observed *actual* OB3 post-transfer receipt.

No implementation helper, WarmSaturationCapacity API, or new candidate output is
used to derive root; inputs are exact binary64 endpoints converted to decimal.
"""
from decimal import Decimal as D, localcontext
from pathlib import Path
import json,sys,math,collections

def d(x):
 if isinstance(x,D):return x
 if isinstance(x,float):return D.from_float(x)
 s=str(x)
 return D.from_float(float.fromhex(s)) if '0x' in s.lower() else D(s)
TR=d(273.15); G=d(9.80665); TOP=d(26000.); CD=d(1005.); CV=d(1850.); CL=d(4180.); LREF=d(2500000.); CSUB=d(2000000.)
EPS=d(.622); A=d(6.112)*100; B=d(17.67); C=d(243.5)

def sat(md,p,t):
 z=t-TR;es=A*(B*z/(z+C)).exp();return md*EPS*es/(p-es)
def sensible(md,v,l,t):return (md*CD+v*CV+l*CL)*(t-TR)
def H(md,v,l,t):return sensible(md,v,l,t)+v*LREF

def oracle(before):
 md,v0,l0,t0,h0,p,pm=[d(before[k]) for k in ('lowerDryKgM2','lowerVapourKgM2','suspendedLiquidKgM2','lowAirK','lowAirEnthalpyJm2','surfacePressurePa','representativeLowPressurePa')]
 W=v0+l0
 if before['airPhase']!='NEEDS_REEQUILIBRATION':
  return {'kind':'ZERO','T':t0,'V':v0,'L':l0,'H':h0,'cap':sat(md,p,t0),'E':D(0),'dt':D(0),'phase':before['airPhase'],'md':md,'p':p,'pm':pm,'W':W}
 def at(t):
  cap=sat(md,p,t);v=min(W,cap);l=W-v
  return H(md,v,l,t),v,l,cap
 if h0<=at(TR)[0]:return {'kind':'COLD','warm_min_H':at(TR)[0],'target_H':h0}
 if h0>=at(t0)[0]:return {'kind':'NONREPRESENTABLE_NO_COOL','upper_H':at(t0)[0],'target_H':h0}
 lo,hi=TR,t0
 for k in range(310):
  mid=(lo+hi)/2;hm=at(mid)[0]
  if hm<h0:lo=mid
  else:hi=mid
 t=(lo+hi)/2
 h,v,l,cap=at(t)
 return {'kind':'WARM','T':t,'V':v,'L':l,'H':h,'cap':cap,'E':v-v0,'dt':t0-t,'phase':'SATURATED_LIQUID' if l>0 else 'UNSATURATED','md':md,'p':p,'pm':pm,'W':W,
         'sensibleLoss':sensible(md,v0,l0,t0)-sensible(md,v,l,t),'latentGain':(v-v0)*LREF,'h_original_reconstructed':H(md,v0,l0,t0)}

def kv(seq):return dict(a.split('=',1) for a in seq)
def parse(path):
 rows={}; prep=collections.Counter();rej=0
 for line in Path(path).read_text().splitlines():
  a=line.split('\t');kind=a[0]
  if kind=='CASE':rows[tuple(a[1:4])]={'status':a[4],'req':kv(a[5:])}
  elif kind in ('OB3','UPPER','STATE','LEDGER'):rows[tuple(a[1:4])][kind.lower()]=kv(a[4:])
  elif kind=='PREP_REJECT':prep[a[4]]+=1
  elif kind=='REJECT':rej+=1
 return rows,prep,rej
def audit(path,out):
 rows,prep,exc=parse(path); counts=collections.Counter();max_abs={};max_relative={};witness=[];fail=[];accepted_delta=collections.defaultdict(list)
 def check(p,k,a,b,tol):
  error=abs(a-b)
  if k not in max_abs or error>max_abs[k]['value']:max_abs[k]={'value':error,'case':list(p)}
  if error>tol:fail.append(dict(case=list(p),reason=k,actual=a,expected=b,error=error,tol=tol))
 def rel(p,k,actual,expect):
  if expect<=0: fail.append(dict(case=list(p),reason=k+' nonpositive expected',expected=expect,actual=actual));return
  err=abs(actual-expect)/expect
  if k not in max_relative or err>max_relative[k]['value']:max_relative[k]={'value':err,'case':list(p),'actual':actual,'expected':expect}
  if err>D('.01'):fail.append(dict(case=list(p),reason=k,actual=actual,expected=expect,error=err,tol=D('.01')))
 for key,row in rows.items():
  prior=row['ob3']; oracle_result=oracle(prior);kind=oracle_result['kind']; status=row['status'];counts[(status,kind)]+=1
  if status!='CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT':
   if kind=='WARM' and oracle_result['E']>0 and oracle_result['dt']>0:
    e=oracle_result['E'];dt=oracle_result['dt']
    if e>D('1e-8') and dt>D('1e-7') and oracle_result['T']-TR>D('1e-7') and abs(oracle_result['W']-oracle_result['cap'])>D('1e-9'):
     fail.append(dict(case=list(key),reason='clear representable warm root rejected',E=e,dt=dt,T=oracle_result['T'],phase=oracle_result['phase']))
   continue
  if kind not in ('ZERO','WARM'):fail.append(dict(case=list(key),reason='nonwarm or no cooling accepted',oracle=oracle_result));continue
  actual=row['state']; md,v,l,t,h,p,pm=[d(actual[k]) for k in ('lowerDryKgM2','lowerVapourKgM2','suspendedLiquidKgM2','lowAirK','lowAirEnthalpyJm2','surfacePressurePa','representativeLowPressurePa')]
  v0,l0,t0,h0=[d(prior[k]) for k in ('lowerVapourKgM2','suspendedLiquidKgM2','lowAirK','lowAirEnthalpyJm2')]
  for k in ('lowerDryKgM2','surfacePressurePa','representativeLowPressurePa','receivingLiquidKgM2','receivingSkinK','receivingEnthalpyJm2'):
   if actual[k]!=prior[k]:fail.append(dict(case=list(key),reason='changed frozen '+k))
  if actual['airPhase']!=oracle_result['phase']:fail.append(dict(case=list(key),reason='phase mismatch',actual=actual['airPhase'],expected=oracle_result['phase']))
  # Reconstruct supported total mass and hydrostatic pressure independently.
  ud,uv=[d(row['upper'][k]) for k in ('ud','uv')]
  top=TOP+G*(ud+uv);check(key,'surface_pressure',p,top+G*(md+v+l),D('1e-8'));check(key,'mid_pressure',pm,top+G*(md+v+l)/2,D('1e-8'))
  led=row['ledger']; counts[('ledger','validated')]+=1
  for k,act,exp,tol in [('ledger_evaporated',d(led['evaporatedLiquidKgM2']),v-v0,D('1e-17')),('ledger_water',d(led['waterResidualKgM2']),(v+l)-(v0+l0),D('3e-14')),('ledger_H',d(led['enthalpyResidualJm2']),h-h0,D('1e-15')),('ledger_ps',d(led['surfacePressureResidualPa']),top+G*(md+v+l)-p,D('3e-11')),('ledger_pm',d(led['representativePressureResidualPa']),top+G*(md+v+l)/2-pm,D('3e-11')),('ledger_capacity',d(led['equilibriumCapacityKgM2']),sat(md,p,t),D('3e-13'))]:
   check(key,k,act,exp,tol)
  iterations=int(led['iterations'])
  if not 0<=iterations<=64:fail.append(dict(case=list(key),reason='iteration budget exceeded',actual=iterations))
  if kind=='ZERO':
   if actual!=prior:fail.append(dict(case=list(key),reason='no-op not exact'))
   if iterations!=0 or any(d(led[k])!=0 for k in ('evaporatedLiquidKgM2','waterResidualKgM2','enthalpyResidualJm2','surfacePressureResidualPa','representativePressureResidualPa')):fail.append(dict(case=list(key),reason='no-op ledger not exact'))
   continue
  counts[('phase',actual['airPhase'])]+=1
  for k,act,exp in [('temperature',t,oracle_result['T']),('vapour',v,oracle_result['V']),('liquid',l,oracle_result['L'])]:
   check(key,k,act,exp, D('2e-12') if k=='temperature' else D('3e-12'))
  check(key,'water_conservation',v+l,oracle_result['W'],D('3e-12'))
  check(key,'reference_H_conservation',h,h0,D('2e-5'));check(key,'reference_H_reconstruction',H(md,v,l,t),h,D('2e-6'))
  check(key,'capacity_relation_vapour',v,min(v+l,sat(md,p,t)),D('3e-12'))
  e=oracle_result['E'];dt=oracle_result['dt']
  rel(key,'vapour_vs_decimal_root',v-v0,e);rel(key,'liquid_vs_decimal_root',l0-l,e);rel(key,'temperature_drop_vs_decimal_root',t0-t,dt)
  rel(key,'sensible_loss_vs_decimal_root',sensible(md,v0,l0,t0)-sensible(md,v,l,t),e*LREF)
  rel(key,'latent_gain_vs_decimal_root',(v-v0)*LREF,e*LREF)
  rel(key,'reference_h_residual_vs_signal',(v-v0)*LREF+abs(h-h0),(v-v0)*LREF)
  rel(key,'rebuilt_h_residual_vs_signal',(v-v0)*LREF+abs(H(md,v,l,t)-H(md,v0,l0,t0)),(v-v0)*LREF)
  accepted_delta[(key[0],key[1])].append(d(row['req']['r']))
  if key[2] in ('FIXED_QUARTER','PART_0.25','PART_0.99999','PART_0.999999'):
   witness.append(dict(case=list(key),T=t,E=v-v0,L=l,p=p,H=h,ground=d(actual['receivingLiquidKgM2']),phase=actual['airPhase']))
 report={'input':str(path),'observed_cases':len(rows),'prep_rejections':dict(prep),'exceptional':exc,'counts':{'|'.join(k):v for k,v in counts.items()},'max_absolute':max_abs,'max_relative':max_relative,'smallest_tested_accepted_deposition':{'|'.join(k):min(v) for k,v in accepted_delta.items()},'selected_witnesses':witness,'failures':fail}
 out=Path(out);out.write_text(json.dumps(report,default=str,indent=2)+'\n')
 print('CASES',len(rows),'PREP_REJECT',sum(prep.values()),'EXCEPTIONAL',exc,'COUNTS',dict(counts),'FAILURES',len(fail))
 print('MAX_RELATIVE', {k:str(v['value']) for k,v in max_relative.items()})
 for f in fail[:8]:print('FAIL',json.dumps(f,default=str))
 if fail:return 1
 return 0
if __name__=='__main__':
 with localcontext() as ctx:
  ctx.prec=90
  sys.exit(audit(sys.argv[1],sys.argv[2]))
