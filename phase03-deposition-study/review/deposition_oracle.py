#!/usr/bin/env python3
"""Independent Decimal80 ledger for prescribed OB3 suspended-liquid transfer.
Frozen actual canonical surface tank and legal OB2 atmosphere are separate sources.
All masses are kg/m² and energies are J/m² (horizontal-area normalization).
No rain/weather dynamics or post-event re-equilibration is modeled.
"""
from decimal import Decimal as D, localcontext
from pathlib import Path

def d(x):
 if isinstance(x,D):return x
 if isinstance(x,float):return D.from_float(x)
 s=str(x);return D.from_float(float.fromhex(s)) if '0x' in s.lower() else D(s)
TR=d(273.15); G=d(9.80665); TOP=d(26000.); CD=d(1005.); CV=d(1850.); CL=d(4180.); LREF=d(2500000.); CSUB=d(2000000.); RHO=d(1000.)
EPS=d(.622); A=d(6.112)*100; B=d(17.67); C=d(243.5)

def sat(md,p,t):
 z=t-TR;es=A*(B*z/(z+C)).exp();return md*EPS*es/(p-es)
def air_h(md,mv,ml,t):return(md*CD+mv*CV+ml*CL)*(t-TR)+mv*LREF
def ground_h(s,t):return(CSUB+s*CL)*(t-TR)

def solve(parent,ob2,deposit):
 with localcontext() as ctx:
  ctx.prec=80
  # parent and ob2 inputs are observed actual receipts; verify separately before solving.
  wd,vs,L0,t,H0,ps0,pm0=(d(ob2[k]) for k in ('md','mv','liquid','ta','h','ps','pm'))
  S0,Ts0,Hs0,Ud,Uv=(d(parent[k]) for k in ('water','ts','hs','ud','uv'))
  q=d(deposit)
  if (not all(x.is_finite() for x in (wd,vs,L0,t,H0,ps0,pm0,S0,Ts0,Hs0,Ud,Uv,q)) or q<0 or q>L0 or wd<=0 or vs<0 or L0<0 or S0<0 or not TR<t<=TR+35 or not TR<=Ts0<=TR+35):raise ValueError('invalid source or budget')
  rem=L0-q; ground=S0+q; transferred=q*CL*(t-TR)
  ha=H0-transferred;hs=Hs0+transferred;ts=TR+hs/(CSUB+CL*ground)
  top=TOP+G*(Ud+Uv); ps=top+G*(wd+vs+rem); pm=top+G*(wd+vs+rem)/2
  before=top+G*(wd+vs+L0);beforemid=top+G*(wd+vs+L0)/2
  cap=sat(wd,ps,t); cap0=sat(wd,ps0,t)
  return dict(md=wd,mv=vs,liquid=rem,ta=t,hair=ha,p_s=ps,p_m=pm,water=ground,t_skin=ts,hskin=hs,waterDepth=ground/RHO,transferH=transferred,cap=cap,cap0=cap0,
   before_pressure=before,before_mid_pressure=beforemid,air_h_rebuilt=air_h(wd,vs,rem,t),ground_h_rebuilt=ground_h(ground,ts),air_h0_rebuilt=air_h(wd,vs,L0,t),ground_h0_rebuilt=ground_h(S0,Ts0),
   dry_residual=wd-wd, water_residual=(vs+rem+ground)-(vs+L0+S0),energy_residual=(ha+hs)-(H0+Hs0),pressure_delta=ps-before,mid_pressure_delta=pm-beforemid)

def keyvalue(parts):return dict(a.split('=',1) for a in parts)

if __name__=='__main__':
 p=Path('phase03-condensation-study/review/evidence/ea-forward.stdout')
 parents={}
 for line in p.read_text().splitlines():
  a=line.split('\t')
  if a[0]=='PARENT' and a[2]=='CANONICAL':
   v=keyvalue(a[3:]);parents[a[1]]={k:v[o] for k,o in (('water','waterKgM2'),('ts','skinK'),('hs','skinEnthalpyJm2'),('ud','upperDryKgM2'),('uv','upperVapourKgM2'))}
  if a[0]=='STATE' and a[2]=='CANONICAL' and a[3]=='Q_1.0E7':
   v=keyvalue(a[4:]);s={k:v[o] for k,o in (('md','lowerDryKgM2'),('mv','lowerVapourKgM2'),('liquid','suspendedLiquidKgM2'),('ta','lowAirK'),('h','lowAirEnthalpyJm2'),('ps','surfacePressurePa'),('pm','representativeLowPressurePa'))}
   for frac in ('0','0.25','0.5','1'):
    with localcontext() as ctx:
     ctx.prec=80;amount=d(s['liquid'])*D(frac)
    x=solve(parents[a[1]],s,amount)
    print(a[1],frac,'delta',f'{amount:.12f}',*(f'{k}={x[k]:.12f}' for k in ('liquid','water','p_s','p_m','ta','t_skin','hair','hskin','transferH','cap','cap0','pressure_delta','mid_pressure_delta')))
