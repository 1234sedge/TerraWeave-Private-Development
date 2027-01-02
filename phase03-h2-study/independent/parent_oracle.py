from pathlib import Path
import csv,json
from decimal import Decimal as D,localcontext
r=Path(__file__).parent
a=list(csv.DictReader(open(r/'evidence/actual-parent.tsv'),delimiter='\t'))
# Input doubles converted exactly; 1600 digits enough for later subnormal boundary
# when using exact decimal arithmetic (not a precision claim).
with localcontext() as ctx:
 ctx.prec=2000
 out=[]
 for p in a:
  if p['status']!='CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT':continue
  f=lambda k:D(float.fromhex(p[k]))
  avail=min(f('rLedger'),f('S')-f('S0'))
  if avail<=0:continue
  t=f('Ts');theta=t-D(273.15);h=f('Hs');stock=f('S');cp=f('cp')
  for e in (D(.0625),D(.125),avail):
   if e>avail:continue
   heat=e*cp*theta;remaining=stock-e;remH=h-heat
   initialResidual=h-(D(2000000)+stock*cp)*theta
   afterResidual=remH-(D(2000000)+remaining*cp)*theta
   assert initialResidual==afterResidual and remaining>=f('S0')
   out.append(dict(site=p['site'],boundary=p['boundary'],q=p['Q'],r=p['r'],export=str(e),available=str(avail),remainMass=str(remaining),remainRefH=str(remH),creditMass=str(e),creditRefH=str(heat),volume=str(e/D(1000)),residual=str(initialResidual),originalMechanicalH=str(f('Eoriginal'))))
 print(json.dumps(dict(positive_parent_projections=len(out),rows=out),indent=2))
