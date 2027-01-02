#!/usr/bin/env python3
'''Audit observed per-transfer precision of accepted shifts with independent Decimal80.
Do not confuse whole-storage tolerances with signal-sized increments. A positive
source amount is meaningful only if each separately realized debit/credit is accurate.
'''
from pathlib import Path
from decimal import Decimal as D, localcontext
import sys,json,math
from deposition_oracle import d,solve,ground_h,TR,G

def kv(xs):return dict(s.split('=',1) for s in xs)
p=Path(sys.argv[1]);bases={};ground={};witness={};ledgers={};sweeps={}
for l in p.read_text().splitlines():
 a=l.split('\t')
 if a[0]=='BASE':bases[tuple(a[1:3])]=kv(a[3:])
 if a[0]=='GROUND':ground[tuple(a[1:3])]=kv(a[3:])
 if a[0]=='WITNESS':witness[tuple(a[1:4])]=kv(a[4:])
 if a[0]=='LEDGER':ledgers[tuple(a[1:4])]=kv(a[4:])
 if a[0]=='SWEEP':sweeps[tuple(a[1:3])]=kv(a[3:])
rows=[]
with localcontext() as c:
 c.prec=80
 for key,st in witness.items():
  a=bases[key[:2]];g=ground[key[:2]];l=ledgers[key];r=d(st['r']);oldL=d(a['suspendedLiquidKgM2']);oldHa=d(a['lowAirEnthalpyJm2']);oldS=d(g['waterKgM2']);oldHg=d(g['skinEnthalpyJm2']);oldPs=d(a['surfacePressurePa']);oldPm=d(a['representativeLowPressurePa']);oldT=d(a['lowAirK']);
  newL=d(st['suspendedLiquidKgM2']);newHa=d(st['lowAirEnthalpyJm2']);newS=d(st['receivingLiquidKgM2']);newHg=d(st['receivingEnthalpyJm2']);newPs=d(st['surfacePressurePa']);newPm=d(st['representativeLowPressurePa']);newTs=d(st['receivingSkinK']);
  e=r*D(4180)*(oldT-TR);newHgrecovered=ground_h(newS,newTs)
  legs={'air_mass':(oldL-newL,r,oldL,newL),'ground_mass':(newS-oldS,r,oldS,newS),'air_H':(oldHa-newHa,e,oldHa,newHa),'ground_H_stored':(newHg-oldHg,e,oldHg,newHg),'ground_H_reconstructed':(newHgrecovered-oldHg,e,oldHg,newHgrecovered),'ps_drop':(oldPs-newPs,G*r,oldPs,newPs),'pm_drop':(oldPm-newPm,G*r/2,oldPm,newPm)}
  legresults={}
  for name,(actual,expect,o,n) in legs.items():
   er=abs(actual-expect);scale=max(abs(o),abs(n));ulp=D.from_float(math.ulp(float(scale)));legresults[name]=dict(actual=actual,expect=expect,abs_error=er,relative_error=er/expect,absolute_error_in_endpoint_ULP=er/ulp,endpoint_ULP=ulp)
  rows.append(dict(site=key[0],anchor=key[1],selection=key[2],r=r,heat_expected=e,ledger_heat=d(l['transferredEnthalpyJm2']),legs=legresults))
print(json.dumps(rows,default=str,indent=2))
