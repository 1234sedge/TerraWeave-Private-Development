"""Decimal90 analytical fixture witness from frozen OB1 *parent* stdout.
No OB2 implementation/output imported. Fixed phase-capacity physical law
from prior shared saturation model, for test equation only.
"""
import sys
from decimal import Decimal as D, localcontext
with localcontext() as ctx:
    ctx.prec=90
    def dhex(x): return D.from_float(float.fromhex(x))
    TR=D.from_float(273.15)
    cpd,cpv,cpl,L=map(D,(1005,1850,4180,2500000))
    def expected(site,branch,md,w,Told,P,Hold):
        def sat(t):
            tc=t-TR
            e=D.from_float(6.112)*D(100)*(D.from_float(17.67)*tc/(tc+D.from_float(243.5))).exp()
            return D.from_float(.622)*e/(P-e)*md
        def eq(t):
            v=min(w,sat(t)); l=w-v
            return (md*cpd+v*cpv+l*cpl)*(t-TR)+L*v,l
        for Q in map(D,(4000000,6500000,8000000,10000000,15000000)):
            target=Hold-Q
            if target<=eq(TR)[0]:
                print(site,branch,int(Q),"UNKNOWN_NO_WARM_ROOT")
                continue
            lo=TR;hi=Told
            for k in range(300):
                m=(lo+hi)/2
                if eq(m)[0]<target:lo=m
                else:hi=m
            t=(lo+hi)/2;l=eq(t)[1]
            print(site,branch,int(Q),f"T={t:.14f}",f"L={l:.14f}")
    for row in open(sys.argv[1]):
        a=row.strip().split('\t')
        if a[0]=="ANCHOR":
            v=list(map(dhex,a[2:]))
            expected(a[1],"canonical",*[v[j] for j in (6,7,8,9,11)])
        if a[0]=="CASE" and a[2]=="moist-exchange":
            v=list(map(dhex,a[3:]))
            expected(a[1],"OB1",*[v[j] for j in (4,5,6,7,9)])
