import csv, hashlib, math
from pathlib import Path
from fractions import Fraction
from collections import Counter
D=Path(__file__).parent
P=D.parent.parent/'phase03-h6-join-study/independent/evidence/ea-forward/original.tsv'
assert hashlib.sha256(P.read_bytes()).hexdigest()=='909b01d0003c292cf94f6154fdb86fc9cf3acd2f99744f3ae814cd8eea0839b4'
data={(r['seed'],int(r['x']),int(r['z'])):r for r in csv.DictReader(P.open(),delimiter='\t')}
def h(seed,x,z):return Fraction.from_float(float.fromhex(data[seed,x,z]['bed']))
def classify(a,b,c):
 if a>=b>=c:return 'NONINCREASING' if a>b>c else 'FLAT_STEP'
 return 'MID_ABOVE_SOURCE' if b>a else 'MID_BELOW_TARGET' if b<c else 'UPHILL_ENDPOINT'
out=[];counts=Counter();first={}
for (s,x,z),r in data.items():
 if r['rx']=='NA':continue
 rx,rz=int(r['rx']),int(r['rz'])
 if x==rx or z==rz:continue
 a,c=h(s,x,z),h(s,rx,rz); assert a>c
 p,r1=(rx,z),(x,rz); bx,bz=h(s,*p),h(s,*r1)
 ia,ic,ix,iz=map(math.ceil,(a,c,bx,bz)); assert ia>=ic
 cx,cz=classify(a,bx,c),classify(a,bz,c)
 qx,qz=classify(ia,ix,ic),classify(ia,iz,ic)
 good=lambda t:t in ('NONINCREASING','FLAT_STEP')
 ck=sum(map(good,(cx,cz))); iq=sum(map(good,(qx,qz)))
 cat=(s,ck,iq)
 counts[cat]+=1;first.setdefault(cat,(x,z,rx,rz, float(a),float(bx),float(bz),float(c),ia,ix,iz,ic,cx,cz,qx,qz))
 out.append((s,x,z,rx,rz,r['bed'],data[s,*p]['bed'],data[s,*r1]['bed'],data[s,rx,rz]['bed'],ia,ix,iz,ic,cx,cz,qx,qz,ck,iq))
with (D/'evidence/diagonal-oracle.tsv').open('w') as f:
 w=csv.writer(f,delimiter='\t',lineterminator='\n');w.writerow('seed x z rx rz aHex xMidHex zMidHex cHex aFree xMidFree zMidFree cFree contX contZ intX intZ contWays intWays'.split());w.writerows(out)
for k,v in sorted(counts.items()):print(k,v,'first',first[k])
print('diamond edges',len(out),'two mid cells per edge, all authentic known H0')
