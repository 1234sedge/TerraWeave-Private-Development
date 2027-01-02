#!/usr/bin/env python3
"""Independent Decimal80 reference for one warm liquid-phase equilibrium cooling event.
No candidate routines imported. T is K; mass kg/m²; enthalpy J/m²;
pressure Pa. Condensate is suspended and supported, not deposited rain.
"""
from decimal import Decimal as D, localcontext
from pathlib import Path
import sys

def d(x):
 if isinstance(x,D):return x
 if isinstance(x,float):return D.from_float(x)
 s=str(x);return D.from_float(float.fromhex(s)) if '0x' in s.lower() else D(s)
# Published constants from the previously frozen canonical model, preserving encoded values.
TR=d(273.15); MAX=TR+D(35); G=d(9.80665); TOP=d(26000.); CD=d(1005.); CV=d(1850.); CL=d(4180.); L=d(2500000.)
EPS=d(.622); A=d(6.112)*100; B=d(17.67); C=d(243.5)

def sat(md,p,t):
 z=t-TR; es=A*(B*z/(z+C)).exp()
 return md*EPS*es/(p-es)

def h(md,v,liq,t):return (md*CD+v*CV+liq*CL)*(t-TR)+v*L

def eq(md,w,p,t):
 v=min(w,sat(md,p,t)); liquid=w-v
 return h(md,v,liquid,t),v,liquid

def bisect(f,lo,hi,wanted):
 if f(lo)>wanted or f(hi)<wanted:raise ValueError('outside closed warm bracket')
 for _ in range(290):
  mid=(lo+hi)/2
  if mid==lo or mid==hi:break
  if f(mid)<wanted:lo=mid
  else:hi=mid
 return (lo+hi)/2

def calculate(start, q):
 with localcontext() as ctx:
  ctx.prec=80
  md,w,p,t0,h0=(d(start[k]) for k in ('md','mv','ps','ta','h'))
  q=d(q)
  if not all(x.is_finite() for x in (md,w,p,t0,h0,q)) or md<=0 or w<0 or q<0 or not TR<=t0<=MAX or not 50000<=p<=110000:
   raise ValueError('invalid input or base')
  target=h0-q
  lower=eq(md,w,p,TR)[0]; upper=eq(md,w,p,MAX)[0]
  if target<=lower or target>upper:raise ValueError('outside closed warm equilibrium enthalpy interval')
  allv=TR+(target-w*L)/(md*CD+w*CV)
  if TR<allv<=MAX and w<=sat(md,p,allv):
   return dict(md=md,mv=w,liquid=D(0),ta=allv,h=target,ps=p,pm=d(start['pm']),cap=sat(md,p,allv),regime='all_vapour',q=q,Hmin=lower,Qmax=h0-lower)
  t=bisect(lambda x:eq(md,w,p,x)[0],TR,MAX,target)
  hh,v,ll=eq(md,w,p,t)
  return dict(md=md,mv=v,liquid=ll,ta=t,h=hh,ps=p,pm=d(start['pm']),cap=sat(md,p,t),regime='condensed',q=q,Hmin=lower,Qmax=h0-lower)

def thresholds(start):
 with localcontext() as ctx:
  ctx.prec=80
  md,w,p,t,h0=(d(start[k]) for k in ('md','mv','ps','ta','h'))
  dew=None
  if w>sat(md,p,TR) and w<sat(md,p,t):dew=bisect(lambda t1:sat(md,p,t1),TR,t,w)
  return dict(Tdew=dew,Qdew=h0-h(md,w,D(0),dew) if dew is not None else None,Qmax=h0-eq(md,w,p,TR)[0],Q_no_phase_all_to_ref=h0-w*L,cap0=sat(md,p,TR))

if __name__=='__main__':
 path=Path('pilot-review/final/evidence/candidate-gate-da-forward.stdout')
 for line in path.read_text().splitlines():
  a=line.split('\t')
  if a[:2]!=['FINAL','PilotProfile-v1'] or a[4]!='16':continue
  start=dict(zip(('elapsed','ts','ta','water','md','mv','ud','uv','ps','pm','hs','h','depth'),a[6:]))
  th=thresholds(start);print(a[2],th)
  for q in [0,1e5,2e6,5e6,7e6,9e6,1e7,1.2e7]:
   try:
    e=calculate(start,q);print(q,e['regime'],f"{e['ta']:.9f}",f"{e['mv']:.9f}",f"{e['liquid']:.9f}",f"{e['h']:.9f}")
   except ValueError as er:print(q,'HOLD',er)
