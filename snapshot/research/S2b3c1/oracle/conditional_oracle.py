#!/usr/bin/env python3
"""Read-only feasibility arithmetic on already exported actual Java roots/directions.
No Java, no geographic sampling, no climate/precipitation implementation. All masses
and velocities are explicitly synthetic scenario values, not actual water or weather.
"""
from pathlib import Path
from fractions import Fraction as Q
from collections import Counter
import hashlib, json, math, sys
D=Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).resolve().parent/'actual'
H={'root.tsv':'a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3',
   'wind.tsv':'fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08',
   'thermal.tsv':'721178f8d2088789b51b9f89e39178aca614f7cbf970b6868558c6b0ddfcb2dd',
   '47-source-lock.json':'e4188719a336c00c8d907d59338ed5bcd4c9664857329ed0b2235b88fab5752b',
   '46-source-lock.json':'9df2f50f29fde19f3a9910ad9ea7f5e00ce9b5cc63f00d5f3e50e896a58a0641'}
def need(v,why):
    if not v: raise SystemExit('FAIL '+why)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
for n,want in H.items():
    need(sha(D/n)==want,n+' frozen SHA')
    print('SHA',n,want)
P=json.loads((D/'47-source-lock.json').read_text());B=json.loads((D/'46-source-lock.json').read_text())
a={r['java']:r for r in P['sources']};b={r['java']:r for r in B['sources']}
need(len(a)==94 and len(b)==91 and a.keys()>=b.keys() and {k for k in b if a[k]['sha256']!=b[k]['sha256']}=={'tw/land/CheckpointStore.java'},'47 has only old CheckpointStore change')
need(not any('Vapor' in n or 'Moisture' in n for n in a),'current frozen source has no vapor module')
F=float.fromhex
p={};wide={};W={};leaves={};root=None;identity=None;potential=set()
for line in (D/'root.tsv').read_text().splitlines():
    a=line.split('\t')
    if a[0]=='PATCH_H0':
        k=int(a[1]),int(a[2]);need(k not in p and a[-1]=='UNKNOWN','actual patch source')
        p[k]=F(a[6])
    elif a[0]=='WIDE_H0':
        k=int(a[1]),int(a[2]);need(k not in wide and a[-1]=='UNKNOWN_WATER','actual wide source')
        wide[k]=F(a[4])
    elif a[0]=='MODEL_ROOT':
        need(root is None and a[1:7]==['09-public-macro-map','6542668978087074185','overworld','reference','42','-19'] and a[8:10]==['0','63'] and a[14]=='FIXED_HEAD_UNLIMITED_MODEL_RESERVOIR_NOT_ACTUAL_WATER','one conditional root')
        root=a
    elif a[0]=='POTENTIAL' and a[1]=='actual-root-open':
        need(a[4:7]==['SEA_CONNECTED_POTENTIAL','OPEN_UNKNOWN','42:-19'] and a[-1]=='NO_WATER','actual root potential only')
        potential.add((int(a[2]),int(a[3])))
for line in (D/'wind.tsv').read_text().splitlines():
    a=line.split('\t')
    if a[0]=='H0_ID':identity=a
    if a[0]=='WIND':
        k=tuple(map(int,a[1:4]));need(k not in W,'unique directions')
        W[k]=(F(a[6]),Q(F(a[9])),Q(F(a[10])))
        need(abs(float(W[k][1]**2+W[k][2]**2)-1)<4e-15,'unit direction, not speed')
    elif a[0]=='H0_LEAF':
        k=int(a[1]),int(a[2]);need(k not in leaves and a[-1]=='UNKNOWN','unique actual H0 leaf')
        leaves[k]=F(a[4])
need(root is not None and identity is not None and identity[1:5]==root[1:5] and identity[6]==root[7] and identity[7:]==['-64','320','63','0'],'matching full WorldKey/H0 revision/datum/epoch')
need(len(p)==289 and set(p)==potential and len(wide)==49 and set(p)&set(wide)=={(21760,-9472)},'true fine patch and wide anchors')
A=wide|p
need(len(leaves)==321 and len(A)==337 and A.keys()&leaves.keys()=={(21760,-9472)} and A[21760,-9472].hex()==leaves[21760,-9472].hex(),'same one common true H0')
need(len(A.keys()|leaves.keys())==657,'657 already measured unique coordinates')
print('ACTUAL_SOURCE_UNION 337+321 -1 =657',A[21760,-9472].hex())
areas=Counter((x//256,z//256) for x,z in p)
need(areas=={(84,-38):64,(85,-38):72,(84,-37):72,(85,-37):81},'positive root patch exact half-open ownership')
print('EXACT_AREAS',dict(sorted(areas.items())))
S=sorted(k for k in p if (k[0]//256,k[1]//256)==(85,-38))
need(len(S)==72 and all(k in potential for k in S),'72 preregistered conditional cells')
parents={(x,z) for x,z,s in W};short={(x,-38) for x in range(81,86)}
need(len(W)==66 and len(parents)==33 and short<=parents,'both seasons fixed scopes')
def route(p,season,domain):
    # Positions of the actual block-column tile centers; direction components from exact binary64.
    x,z=Q(p[0])+Q(1,2),Q(p[1])+Q(1,2)
    c=(x//256,z//256)
    path=[];length=Q(0)
    while c in domain:
        h,dx,dz=W[c[0],c[1],season]
        need(h<63,'earlier existing path had no actual candidate high center')
        bx=Q(c[0]*256+(256 if dx>0 else 0))
        bz=Q(c[1]*256+(256 if dz>0 else 0))
        tx=(bx-x)/dx if dx else None;tz=(bz-z)/dz if dz else None
        need(tx!=tz,'no corner ambiguity on current real routes')
        if tz is None or tx is not None and tx<tz:t=tx;n=c[0]+(1 if dx>0 else -1),c[1]
        else:t=tz;n=c[0],c[1]+(1 if dz>0 else -1)
        need(t is not None and t>0,'real positive parametric segment')
        length+=t;x+=t*dx;z+=t*dz
        path.append((c,n,length))
        c=n;need(len(path)<=len(domain),'bounded finite route')
    return path,(x,z,c)
for name,dom in [('short5',short),('expanded33',parents)]:
    for season in (1,-1):
        paths=[route(p,season,dom) for p in S]
        nseg={len(path) for path,end in paths}
        want=(3,(83,-39)) if name=='short5' else (10,(79,-42))
        need(nseg=={want[0]} and {end[2] for path,end in paths}=={want[1]},'all exact open DDA paths')
        seqs=Counter(tuple(a for a,b,t in path) for path,end in paths)
        need(len(seqs)==1,'whole preregistered group same route within each scenario')
        lengths=[path[-1][2] for path,end in paths]
        print('PREEXISTING_ROUTE',name,season,'sequence',next(iter(seqs)),'openNext',want[1],
              'exitX',float(min(e[0] for path,e in paths)),float(max(e[0] for path,e in paths)),
              'exitZ',float(min(e[1] for path,e in paths)),float(max(e[1] for path,e in paths)),
              'parametricBlocks',float(min(lengths)),float(max(lengths)))
        # Strictly hypothetical one-off source test. Each independent scenario uses a
        # one-time 1kg/m² tag and 100kg/m² dry-air test carrier. No unknown ambient
        # moisture is set to zero; it is outside this disjoint tagged inventory.
        for scale in (1,12,16,22):
            per=scale*scale; dry=100*per
            for dt in (600,6000):
                maxparam=Q(dt*8,scale) # U=8 effective metres/s is explicitly assumed
                e=sum(path[-1][2]<=maxparam for path,end in paths)
                remaining=Counter(next(a for a,b,t in path if t>maxparam) for path,end in paths if path[-1][2]>maxparam)
                i=sum(remaining.values());need(i+e==72,'exact tag parcel count')
                need(i*per+e*per==72*per and i*dry+e*dry==72*dry,'exact tag and carrier scenario mass')
                if dt==6000:need(e==72,'long test entirely left measured domain (not lost)')
                if dt==600 and scale==12:
                    target=27 if name=='short5' and season==-1 else 0
                    need(e==target,'fixed exact partial export control')
                    if name=='expanded33' and season==-1:
                        need(remaining=={(83,-38):45,(83,-39):27},'expanded boundary moves to internal face, same admitted source')
                print('HYPOTHETICAL',name,season,'s',scale,'seconds',dt,'tagInputKg',72*per,'tagUnresolvedExteriorKg',e*per,
                      'tagRetainedKg',i*per,'dryInputKg',72*dry,'dryExteriorKg',e*dry,'dryRetainedKg',i*dry,
                      'insideByParent',dict(sorted(remaining.items())),'actualTotalHumidity_T_p_P=UNKNOWN')
print('PASS READ_ONLY_NUMERICAL_FEASIBILITY; conditional source only; no rain, no actual evaporation, no new research implementation')
