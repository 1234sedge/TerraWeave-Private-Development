#!/usr/bin/env python3
"""Test-only Decimal90 equilibrium on frozen actual OB3-R1 raw receipts."""
from decimal import Decimal as D,getcontext
from pathlib import Path
import sys
getcontext().prec=90
TR=D('273.15');CPD=D(1005);CPV=D(1850);CPL=D(4180);LV=D(2500000)
def d(x):return D.from_float(float.fromhex(x))
def cap(dry,p,t):
 c=t-TR;e=D('611.2')*(D('17.67')*c/(c+D('243.5'))).exp()
 return dry*D('.622')*e/(p-e)
def solve(dry,v,l,t,p,h):
 w=v+l
 def f(t):
  vv=min(w,cap(dry,p,t));ll=w-vv
  return (CPD*dry+CPV*vv+CPL*ll)*(t-TR)+LV*vv,vv,ll
 lo=TR;hi=t
 if h<=f(lo)[0]:return None
 for _ in range(300):
  m=(lo+hi)/2
  if f(m)[0]<h:lo=m
  else:hi=m
 m=(lo+hi)/2
 ht,vv,ll=f(m)
 return m,vv,ll,vv-v
for row in Path(sys.argv[1]).read_text().splitlines():
 z=row.split('\t')
 if z[0]!='CASE' or z[5]!='NEEDS_REEQUILIBRATION' or z[4] not in ('explicit-quarter','half','Q8-half','small-representable','near-ice-resolved-reference-enthalpy','near-dew-half','near-full-retains-positive-liquid'):continue
 r,dry,v,l,t,p,pm,h,*_=map(d,z[6:])
 sol=solve(dry,v,l,t,p,h)
 print(z[1],z[2],z[3],z[4],*(str(a) for a in sol) if sol else ('NO_WARM_ROOT',),sep='\t')
