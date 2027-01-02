import csv,math,json
from pathlib import Path
r=Path(__file__).parent
def read(n):return list(csv.DictReader(open(r/'evidence'/n),delimiter='\t'))
a=read('expected-edges.tsv');b=read('raw-actual.tsv')
k=lambda s:tuple(s[x] for x in ('window','case','dx','dz','rx','rz'))
actual={k(s):s for s in b};assert len(actual)==len(a)==len(b)
maxerr=0;maxulp=0;exact=0;strata={};from fractions import Fraction as F
from collections import defaultdict
spent=defaultdict(F)
for v in a:
 old=float.fromhex(v['expected']);new=float.fromhex(actual[k(v)]['actual']);err=abs(new-old)
 stock=1/32 if v["case"]=="thin" else 1.0
 # The old solver rounds down one or more final debit edges only if an exact stock excess remains.
 assert err<=8*math.ulp(stock)+4*math.ulp(old), (v,err)
 spent[(v["window"],v["case"],v["dx"],v["dz"])]+=F(new)
 maxerr=max(maxerr,err);maxulp=max(maxulp,err/math.ulp(old))
 exact+=old.hex()==new.hex()
 s=strata.setdefault(v['window']+' '+v['case'],dict(n=0,bits=0,maxerr=0,maxulp=0));s['n']+=1;s['bits']+=old.hex()==new.hex();s['maxerr']=max(s['maxerr'],err);s['maxulp']=max(s['maxulp'],err/math.ulp(old))
 print('',end='')
for (window,case,x,z),stock_used in spent.items():assert stock_used<=F(1/32 if case=='thin' else 1)
print(json.dumps(dict(donors_exact_bounded=len(spent),edges=len(a),exact_binary=exact,max_abs_error=maxerr,max_ulp=maxulp,strata=strata),indent=2))
