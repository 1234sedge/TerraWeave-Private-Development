#!/usr/bin/env python3
"""Exact Decimal90 audit of represented endpoint mass & reference energy.
Nominal constants match the physical reference law; separate exact binary64
reference temperature used for represented-precision accounting."""
from decimal import Decimal as D,getcontext
from pathlib import Path
import sys
getcontext().prec=90
TR=D.from_float(273.15);CD=D(1005);CV=D(1850);CL=D(4180);LV=D(2500000)
maxima=[D(0)]*5; n=0
def val(z):return D.from_float(float.fromhex(z))
def h(d,v,l,t):return (d*CD+v*CV+l*CL)*(t-TR)+LV*v
def sens(d,v,l,t):return (d*CD+v*CV+l*CL)*(t-TR)
for line in Path(sys.argv[1]).read_text().splitlines():
 s=line.split('\t')
 if s[0]!='CASE' or s[6]!='NEEDS_REEQUILIBRATION':continue
 d,v0,l0,t0,ps,pm,h0,S,Ts,Hg,v,l,t,H,evap,*_=map(val,s[8:])
 dv=v-v0;dl=l0-l;latent=dv*LV
 assert dv>0 and dl>0 and t<t0 and latent>0
 reconstructedDecrement=sens(d,v0,l0,t0)-sens(d,v,l,t)
 errors=[abs(dl-dv)/dv,abs(reconstructedDecrement-latent)/latent,abs(H-h0)/latent,
         abs(h(d,v,l,t)-h0)/latent,abs(h(d,v,l,t)-h(d,v0,l0,t0))/latent]
 assert all(e<=D('.01') for e in errors),(s[:8], errors)
 maxima=[max(a,b) for a,b in zip(maxima,errors)]
 n+=1
 print(s[1],s[2],s[5],*(str(e) for e in errors),sep='\t')
print("REALIZED_PHASE_PRECISION_PASS",n,"positive phase relaxations, exact Decimal legs within 1%; maxima",*(str(x) for x in maxima))
