#!/usr/bin/env python3
"""Exact secant identity, real frozen B2b sample data only."""
import csv,statistics,math,collections,json,hashlib
from pathlib import Path
p=Path('tw-style001/b2b/experiment/ea-forward/actual.tsv')
r=list(csv.DictReader(p.open(),delimiter='\t'));groups=collections.defaultdict(list)
for a in r:
 key=a['site'] if a['site']!='regional256' else a['seed']+'/regional256'
 groups[key].append(a)
def f(row,n):return float.fromhex(row[n])
def q(v,t):
 a=sorted(v);i=(len(a)-1)*t;j=math.floor(i);return a[j]+(a[min(j+1,len(a)-1)]-a[j])*(i-j)
stats={}
for site,rs in groups.items():
 if len(rs) not in (49,81):continue
 step=1 if len(rs)==49 else 128
 points={(f(x,'x'),f(x,'z')):x for x in rs}
 g0=[];g1=[];r0=[];r1=[];h0=[];h1=[];ss0=[];ss1=[];direct=[];mapchange=[];res=[];zero=0
 for (x,z),a in points.items():
  for t in ((x+step,z),(x,z+step)):
   if t not in points:continue
   b=points[t]
   A,B=[f(b,n)-f(a,n) for n in ['legacyGrid','candidateGrid']]
   C,D=[f(b,n)-f(a,n) for n in ['legacyH0','candidateH0']]
   E,F=[f(b,n)-f(a,n) for n in ['legacyRaw','candidateRaw']]
   g0.append(math.degrees(math.atan(abs(A)/step)));g1.append(math.degrees(math.atan(abs(B)/step)))
   r0.append(math.degrees(math.atan(abs(E)/step)));r1.append(math.degrees(math.atan(abs(F)/step)))
   h0.append(math.degrees(math.atan(abs(C)/step)));h1.append(math.degrees(math.atan(abs(D)/step)))
   if A==0 or B==0:zero+=1;continue
   s0=C/A;s1=D/B
   ss0.append(s0);ss1.append(s1);direct.append((abs(B)-abs(A))*s0);mapchange.append(abs(B)*(s1-s0));res.append(abs((abs(D)-abs(C))-direct[-1]-mapchange[-1]))
 stats[site]={'points':len(rs),'edges':len(g0),'zeroGridEdgesExcludedFromSecant':zero,'p95RawOldNew':[q(r0,.95),q(r1,.95)],'p95GridOldNew':[q(g0,.95),q(g1,.95)],'p95H0OldNew':[q(h0,.95),q(h1,.95)],'GridIncreaseDecrease':[sum(b>a+1e-12 for a,b in zip(g0,g1)),sum(b<a-1e-12 for a,b in zip(g0,g1))],'H0IncreaseDecrease':[sum(b>a+1e-12 for a,b in zip(h0,h1)),sum(b<a-1e-12 for a,b in zip(h0,h1))],'secantMeanOldNew':[statistics.mean(ss0),statistics.mean(ss1)] if ss0 else None,'meanDirectGridLeg':statistics.mean(direct) if direct else None,'meanH0MappingLeg':statistics.mean(mapchange) if mapchange else None,'maxIdentityResidual':max(res) if res else None,'legacyHillRange':[min(f(x,'legacyHill') for x in rs),max(f(x,'legacyHill') for x in rs)]}
report={'dataSHA256':hashlib.sha256(p.read_bytes()).hexdigest(),'status':'actual frozen B2b data, analytic decomposition only','windows':stats}
out=Path(__file__).parent/'HILL-ATTRIBUTION.json';out.write_text(json.dumps(report,indent=2,sort_keys=True)+'\n')
print('PASS arithmetic decomposition windows',len(stats))
