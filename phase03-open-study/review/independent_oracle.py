#!/usr/bin/env python3
"""Independent Decimal80 audit of one explicitly forced moist-air exchange.
No dependence on the candidate implementation beyond structured observed TSV fields.
"""
from decimal import Decimal as D, localcontext
from pathlib import Path
import math,sys,struct

def d(v):
    if isinstance(v,D):return v
    if isinstance(v,float):return D.from_float(v)
    if '0x' in str(v).lower():return D.from_float(float.fromhex(v))
    return D(v)

# Published and frozen constants; exact encoded values used where decimal does not equal binary64.
G=d(9.80665); TR=d(273.15); TOP=d(26000.0)
CD=d(1005.0); CV=d(1850.0); L=d(2500000.0)

def calc(s, flux):
    with localcontext() as c:
        c.prec=80
        md,mv,ud,uv,t,h=(d(s[k]) for k in ('md','mv','ud','uv','ta','h'))
        mi,qi,ti,mo=(d(flux[k]) for k in ('mi','qi','ti','mo'))
        old=md+mv
        if min(md,mv,mi,mo)<0 or md==0 or qi<0 or qi>=1 or mo>old:
            raise ValueError('invalid input/old stock')
        retained=1-mo/old
        mdi=mi*(1-qi); mvi=mi*qi
        mdo=md*(1-retained); mvo=mv*(1-retained)
        md1=md*retained+mdi; mv1=mv*retained+mvi
        if md1<=0 or mv1<0:raise ValueError('invalid mixed stock')
        hcalc=(CD*md+CV*mv)*(t-TR)+L*mv
        hi=(CD*mdi+CV*mvi)*(ti-TR)+L*mvi
        ho=(CD*mdo+CV*mvo)*(t-TR)+L*mvo
        h1=h+hi-ho
        ta1=TR+(h1-L*mv1)/(CD*md1+CV*mv1)
        p0=TOP+G*(ud+uv)
        ps=p0+G*(md1+mv1); pm=p0+G*(md1+mv1)/2
        es=100*d(6.112)*(d(17.67)*(ta1-TR)/(ta1-TR+d(243.5))).exp()
        cap=md1*d(.622)*es/(ps-es) if ps>es else D('-Infinity')
        return { 'old_total':old,'qold':mv/old,'md':md1,'mv':mv1,'ta':ta1,'h':h1,'ps':ps,'pm':pm,'mdi':mdi,'mvi':mvi,'mdo':mdo,'mvo':mvo,'hi':hi,'ho':ho,'h_start_derived':hcalc,'cap':cap }

def acceptable(expect):
    return TR<=expect['ta']<=TR+35 and D(50000)<=expect['ps']<=D(110000) and expect['mv']<expect['cap']

# Runnable standalone pre-candidate controls using frozen real source evidence.
if __name__=='__main__' and len(sys.argv)==1:
    frozen=Path('pilot-review/final/evidence/candidate-gate-da-forward.stdout')
    for l in frozen.read_text().splitlines():
        a=l.split('\t')
        if a[:2]!=['FINAL','PilotProfile-v1'] or a[4]!='16':continue
        s=dict(zip(('elapsed','ts','ta','water','md','mv','ud','uv','ps','pm','hs','h','depth'),a[6:]))
        M=d(s['md'])+d(s['mv']); Q=d(s['mv'])/M; T=d(s['ta'])
        for name,flux in (
            ('zero',dict(mi=0,qi=0,ti=290,mo=0)),
            ('dry_in',dict(mi=20,qi=0,ti=300,mo=0)),
            ('moist_in',dict(mi=15,qi=.012,ti=300,mo=0)),
            ('out',dict(mi=0,qi=0,ti=290,mo=25)),
            ('balanced',dict(mi=30,qi=Q,ti=T,mo=30)),
            ('replace_50',dict(mi=50,qi=.009,ti=302,mo=50)),
            ('saturating',dict(mi=100,qi=.09,ti=280,mo=0)),
        ):
            x=calc(s,flux)
            print(a[2],name,'acceptable',acceptable(x),'md',f"{x['md']:.9f}",'mv',f"{x['mv']:.9f}",'Ta',f"{x['ta']:.9f}",'ps',f"{x['ps']:.9f}",'mass_capacity',f"{x['cap']:.9f}")
        try:calc(s,dict(mi=M*2,qi=Q,ti=T,mo=M*2));raise AssertionError('excess masked withdrawal accepted by oracle')
        except ValueError:pass
        assert abs(calc(s,dict(mi=0,qi=0,ti=290,mo=0))['ta']-T)<D('1e-12')
