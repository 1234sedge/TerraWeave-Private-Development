"""Independent Decimal80 quarter/full-transfer fixture from old actual receipts.
No new OB3 candidate code or output read. Frozen pilot parent skin H comes
from FINAL field 10 (not lower-air field 11). Midpoint pressure uses g/2.
"""
from decimal import Decimal as D, localcontext
import sys
with localcontext() as ctx:
    ctx.prec=80
    def h(x):return D.from_float(float.fromhex(x))
    TR=D.from_float(273.15);g=D.from_float(9.80665);cp=D(4180);base=D(2000000)
    tanks={}
    for ln in open(sys.argv[1]):
        a=ln.strip().split('\t')
        if a[0]=='FINAL' and a[1]=='PilotProfile-v1' and a[4]=='16':
            xs=list(map(h,a[6:]))
            tanks[a[2]]=(xs[1],xs[3],xs[10])
    for ln in open(sys.argv[2]):
        a=ln.strip().split('\t')
        if a[0]=='CASE' and a[3]=='fixed-10000000':
            x=a[1].split('=')[1].split(',')[0];skin,S,Hg=tanks[x]
            _,dry,v,liquid,ta,ps,pm,Ha,*_=list(map(h,a[5:]))
            for label,r in (('quarter',D('.25')),('full',liquid)):
                E=r*cp*(ta-TR);newHg=Hg+E;newT=TR+newHg/(base+(S+r)*cp)
                newPs=ps-g*r;newPm=pm-g*r/D(2)
                es=D.from_float(6.112)*D(100)*(D.from_float(17.67)*(ta-TR)/(ta-TR+D.from_float(243.5))).exp()
                cap=D.from_float(.622)*es/(newPs-es)*dry
                assert cap>v,"mechanical removal should lower vapour relative to capacity"
                print(x,a[2],label,*(f'{z:.14f}' for z in (r,liquid-r,E,newPs,newPm,S+r,newT,Ha-E,newHg,cap-v)))
