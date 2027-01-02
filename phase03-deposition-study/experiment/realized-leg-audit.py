"""Author Decimal80 audit of actual accepted receipts for the per-leg policy."""
import sys
from decimal import Decimal as D, localcontext
def h(x):return D.from_float(float.fromhex(x))
rows=open(sys.argv[1]).read().splitlines()
with localcontext() as c:
    c.prec=80
    tr=D.from_float(273.15);G=D.from_float(9.80665);cp=D(4180);C0=D(2000000)
    anchors={}; maxima=[D(0)]*7; count=0
    for line in rows:
        a=line.split('\t')
        if a[0]=='ANCHOR':
            anchors[tuple(a[1:4])]=list(map(h,a[3:]))
        if a[0]=='CASE':
            old=anchors[tuple(a[1:4])]
            v=list(map(h,a[6:]))
            r=v[0]
            if r==0:continue
            count+=1
            E=r*cp*(old[8]-tr)
            reconstructed=(C0+cp*v[8])*(v[9]-tr)
            actual=(old[7]-v[3],v[8]-old[12],old[11]-v[7],v[10]-old[14],reconstructed-old[14],
                    old[9]-v[5],old[10]-v[6])
            intended=(r,r,E,E,E,G*r,G*r/2)
            for n,(x,y) in enumerate(zip(actual,intended)):
                err=abs(x-y)/y
                maxima[n]=max(maxima[n],err)
                assert err<=D('.01'),(a[1:6],n,x,y,err)
    print(f"ACTUAL_ACCEPTED_POSITIVE {count} ALL_SEVEN_LEGS_WITHIN_1PCT")
    print("max_relative_air_mass,ground_mass,air_H,ground_H_stored,ground_H_reconstructed,ps,pm")
    print(*(f"{z:.14g}" for z in maxima))
