import csv,math,json
from pathlib import Path
r=Path(__file__).parent
def read(n):return list(csv.DictReader(open(r/'evidence'/n),delimiter='\t'))
a=read('expected-edges.tsv');b=read('raw-actual.tsv')
k=lambda s:tuple(s[x] for x in ('window','case','dx','dz','rx','rz'))
actual={k(s):s for s in b};assert len(actual)==len(a)==len(b)
maxerr=0;maxulp=0;exact=0;strata={}
for v in a:
 old=float.fromhex(v['expected']);new=float.fromhex(actual[k(v)]['actual']);err=abs(new-old)
 assert err<=max(5e-15*old,1e-18)
 maxerr=max(maxerr,err);maxulp=max(maxulp,err/math.ulp(old))
 exact+=old.hex()==new.hex()
 s=strata.setdefault(v['window']+' '+v['case'],dict(n=0,bits=0,maxerr=0,maxulp=0));s['n']+=1;s['bits']+=old.hex()==new.hex();s['maxerr']=max(s['maxerr'],err);s['maxulp']=max(s['maxulp'],err/math.ulp(old))
 print('',end='')
print(json.dumps(dict(edges=len(a),exact_binary=exact,max_abs_error=maxerr,max_ulp=maxulp,strata=strata),indent=2))
