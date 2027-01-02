from fractions import Fraction as F
from calendar import monthrange
from pathlib import Path
from collections import defaultdict
import sys,csv,json
d=Path(sys.argv[1]); data=Path(sys.argv[2]); totals=Path(sys.argv[3])
rows=list(csv.DictReader(data.open(),delimiter='\t')); ts=list(csv.DictReader(totals.open(),delimiter='\t'))
by=defaultdict(list);checks=0
for r in rows:
 y,m=map(int,r['period'].split('-'));D=monthrange(y,m)[1];s=F(r['scale']);rate=F(r['rate']);A=s*s;C=s**3
 assert s in (1,22)
 Q=C/256;depth=rate*D;volume=depth*A;q=volume//Q;quantized=Q*q;rest=volume-quantized
 oracle={'days':D,'area':A,'depth':depth,'physical':volume,'cube':C,'quanta':q,'quantized':quantized,'remainder':rest}
 for k,v in oracle.items():assert F(r[k])==v,(r['case'],k,r[k],v);checks+=1
 assert 0<=rest<Q
 by[r['case']].append(r)
assert len(rows)==len(ts)*4==304
carry={}
for r in ts:
 a=by[r['case']];assert len(a)==4 and {int(x['index']) for x in a}==set(range(4))
 D=monthrange(*map(int,r['period'].split('-')))[1];s=F(r['scale']);A=s*s;C=s**3;Q=C/256
 oracle={'days':D,'area':A,'cube':C,'quantum':Q,'quanta':sum(F(x['quanta']) for x in a),'physical':sum(F(x['physical']) for x in a),'quantized':sum(F(x['quantized']) for x in a),'remainder':sum(F(x['remainder']) for x in a)}
 for k,v in oracle.items():assert F(r[k])==v,(r['case'],k,r[k],v);checks+=1
 assert F(r['physical'])==F(r['quantized'])+F(r['remainder']) and F(r['quantized'])==Q*F(r['quanta'])
 if r['case'].endswith('carry-not-supported'):
  seed=r['case'].split('/')[0]
  carry.setdefault(seed,[]).append({'period':r['period'],'quantum_total_if_combined':str(F(a[0]['physical'])/Q),'issued_floor_per_cell':int(a[0]['quanta']),'unassigned_m3_per_cell':str(F(a[0]['remainder']))})
for seed,rr in carry.items():
 assert len(rr)==2 and sum(r['issued_floor_per_cell'] for r in rr)==0
 assert sum(F(r['quantum_total_if_combined']) for r in rr)//1==1
print(json.dumps({'actual_cases':len(ts),'actual_rows':len(rows),'exact_numeric_field_checks':checks,'controlled_not_ERA_data':True,'cross_month_not_implemented':carry},indent=2))
