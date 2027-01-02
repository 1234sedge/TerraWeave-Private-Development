"""Independent Decimal80 check of early invalid expected negative and corrected fixture."""
import sys
from decimal import Decimal as D, localcontext
def dec(x): return D.from_float(float.fromhex(x))
with localcontext() as ctx:
    ctx.prec=80
    ref=D.from_float(273.15)
    gravity=D.from_float(9.80665)
    L=D(2500000); cd=D(1005); cv=D(1850); eps=D.from_float(.622)
    def rh(t,p,d,v):
        Tc=t-ref
        es=D.from_float(6.112)*100*(D.from_float(17.67)*Tc/(Tc+D.from_float(243.5))).exp()
        ratio=v/d
        e=p*ratio/(eps+ratio)
        return e/es
    for line in open(sys.argv[1]):
        if not line.startswith("ANCHOR"): continue
        _,site,*vals=line.strip().split("\t")
        bed,time,skin,water,ud,uv,d,v,ta,ps,pm,E=map(dec,vals)
        for qi0 in (0.03,0.034):
            qi=D.from_float(qi0); mi=D(1500); ti=D(305)
            di=mi*(1-qi); vi=mi*qi; nd=d+di; nv=v+vi
            Ei=(cd*di+cv*vi)*(ti-ref)+L*vi
            newT=ref+(E+Ei-L*nv)/(cd*nd+cv*nv)
            newP=ps+gravity*mi
            rh_in=rh(ti,ps,di,vi); rh_final=rh(newT,newP,nd,nv)
            assert rh_in<1 and 50000<newP<110000
            if qi0==0.034: assert rh_final>1, (site,qi0,rh_final)
            if qi0==0.03 and site.startswith('Column[x=20864,'): assert rh_final<1, (site,qi0,rh_final)
            print(f"{site} q={qi0} inlet_RH={rh_in:.12f} final_RH={rh_final:.12f} T={newT:.12f} p={newP:.9f}")
