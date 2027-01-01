#!/usr/bin/env python3
"""Independent exact oracle: use only frozen 47 native root and wind ledgers,
not candidate coordinates/scalars, to compute entire ray paths first then
clip each scenario and verify all packets & integer mass accounts."""
from pathlib import Path
from collections import Counter,defaultdict
from fractions import Fraction as Q
import struct,hashlib,sys
d=Path(__file__).resolve().parent
frozen=d/'oracle/actual';logs=d/'logs'
def need(v,why):
    if not v:raise SystemExit('FAIL '+why)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def records(p):return [x.split('\t') for x in p.read_text().splitlines()]
def bits(h):return struct.pack('>d',float.fromhex(h))
def nums(xs):return tuple(bits(x) for x in xs)
def coord(a):return tuple(map(int,a))
def add(m,k,v,why):
    if k in m:need(m[k]==v,'disagreement '+why+str(k))
    m[k]=v
def put(m,k,v,why):
    need(k not in m,'duplicate '+why+str(k));m[k]=v
known={'root.tsv':'a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3','wind.tsv':'fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08',
       'thermal.tsv':'721178f8d2088789b51b9f89e39178aca614f7cbf970b6868558c6b0ddfcb2dd','47-source-lock.json':'e4188719a336c00c8d907d59338ed5bcd4c9664857329ed0b2235b88fab5752b','46-source-lock.json':'9df2f50f29fde19f3a9910ad9ea7f5e00ce9b5cc63f00d5f3e50e896a58a0641'}
for n,h in known.items():need(sha(frozen/n)==h,'wrong original native SHA '+n)
root=records(frozen/'root.tsv');wind=records(frozen/'wind.tsv')
rootid=next(x for x in root if x[0]=='MODEL_ROOT');wid=next(x for x in wind if x[0]=='H0_ID')
h0={};raw={};potential={};area={};directions={};velocities={}
for row in root:
    tag=row[0]
    if tag=='WIDE_H0':
        k=coord(row[1:3]);add(h0,k,('ALIGNED_EXACT',*nums(row[3:5]),'UNKNOWN'),'wide H0')
    elif tag=='PATCH_H0':
        k=coord(row[1:3]);add(h0,k,(row[3],*nums([row[4],row[6]]),row[7]),'patch H0')
        put(area,k,True,'fine area')
    elif tag=='ROOT_GEOLOGY':
        put(raw,coord(row[1:3]),nums(row[3:7]),'native raw')
    elif tag=='POTENTIAL' and row[1]=='actual-root-open':
        put(potential,coord(row[2:4]),tuple(row[4:]),'native potential')
need(len(area)==289 and set(area)==set(potential),'root patch geography')
for row in wind:
    if row[0]=='H0_LEAF':
        add(h0,coord(row[1:3]),('ALIGNED_EXACT',*nums(row[3:5]),row[5]),'wind H0')
    elif row[0]=='WIND':
        k=coord(row[1:4]);put(directions,k,nums(row[6:13]),'actual direction')
        put(velocities,k,(float.fromhex(row[6]),Q(float.fromhex(row[9])),Q(float.fromhex(row[10]))),'exact binary64 wind')
need(len(h0)==657 and len(raw)==5 and len(directions)==66,'frozen inputs unique')
def parent(c):return c[0]//256,c[1]//256
registered={k for k in area if parent(k)==(85,-38)}
need(len(registered)==72 and all(potential[k][:3]==('SEA_CONNECTED_POTENTIAL','OPEN_UNKNOWN','42:-19') for k in registered),'72 unit positive source locations')
short={(x,-38) for x in range(81,86)}
expanded={(x,z) for x,z,s in velocities}
need(len(expanded)==33 and short<=expanded,'fixed measured direction scopes')
# Build complete exact trajectories independently from frozen 47 direction
# data; step times on measured finite actual paths are positive and distinct.
def whole_route(k,season,domain):
    pos=tuple(Q(c)+Q(1,2) for c in k);p=parent(k);total=Q(0);out=[]
    while p in domain:
        H,dx,dz=velocities[(*p,season)];v=(dx,dz)
        need(H<63,'actual route at or above datum')
        candidates=[(Q(256*(p[i]+(v[i]>0)))-pos[i])/v[i] if v[i] else None for i in range(2)]
        events=sorted((t,i) for i,t in enumerate(candidates) if t is not None)
        need(events and events[0][0]>0 and (len(events)==1 or events[0][0]<events[1][0]),'real positive unique first face')
        step,i=events[0];n=list(p);n[i]+=1 if v[i]>0 else -1;n=tuple(n)
        nxt=tuple(pos[j]+step*v[j] for j in range(2))
        out.append((p,n,pos,nxt,total,total+step,v))
        pos=nxt;total+=step;p=n
        need(len(out)<=len(domain),'route exceeds finite envelope')
    return out
paths={(name,season,k):whole_route(k,season,domain) for name,domain in [('short5',short),('expanded33',expanded)] for season in [1,-1] for k in registered}
need(len(paths)==288,'288 prior measured direction routes')
for (name,season,k),path in paths.items():
    need(len(path)==(3 if name=='short5' else 10) and path[-1][1]==((83,-39) if name=='short5' else (79,-42)),'preregistered route')
# Expected trial configurations are fixed independently of candidate output.
cfgs={(name,season,scale,dt,8,1,33) for name in ['short5','expanded33'] for season in [1,-1] for scale in [1,12,16,22] for dt in [600,6000]}
controls={('control-zero-dose',1,12,600,8,0,33),('control-zero-speed',1,12,600,0,1,33),('control-zero-time',1,12,0,8,1,33),
          ('control-budget-zero',1,12,600,8,1,0),('control-budget-one',1,12,6000,8,1,1),('control-missing-source-direction',1,12,600,8,1,33),
          ('control-missing-later-direction',1,12,6000,8,1,33)}
cfgs|=controls
def expected_route(c,cfg):
    name,season,scale,seconds,speed,dose,budget=cfg
    dist=Q(seconds*speed,scale)
    route=paths[(name if not name.startswith('control-') else 'short5',season,c)]
    # Interview complete old route first; scenario limits only clip that path.
    crossed=[]
    for p,n,pos,end,t0,t1,v in route:
        if dist==t0: return 'RETAINED',p,*pos,t0,crossed
        if len(crossed)>=budget:return 'PENDING_BUDGET',p,*pos,t0,crossed
        if (name=='control-missing-source-direction' and p==(85,-38)) or (name=='control-missing-later-direction' and p==(84,-38)):
            return 'PENDING_MISSING_DIRECTION',p,*pos,t0,crossed
        if dist<t1:
            x,z=(pos[j]+(dist-t0)*v[j] for j in range(2))
            return 'RETAINED',p,x,z,dist,crossed
        crossed.append((p,n,t1))
    p,n,pos,end,t0,t1,v=route[-1]
    return 'EXTERIOR_UNRESOLVED',n,*end,t1,crossed
def parse_edges(v):
    out=[]
    if not v:return out
    for el in v.split(','):
        pair,t=el.split('@');a,b=pair.split('>')
        out.append((coord(a.split(':')),coord(b.split(':')),Q(t)))
    return out
p=logs/'actual-forward.stdout'
need(p.read_bytes()==(logs/'actual-reverse.stdout').read_bytes(),'reverse not exact')
got_h0={};got_raw={};got_pot={};got_source=set();got_wind={};get_trials={};packets=defaultdict(dict);identity=root_proof=passed=synthetic=None
for row in records(p):
    tag=row[0]
    if tag=='IDENTITY':
        need(identity is None,'repeat identity');identity=row
    elif tag=='ROOT_PROOF':
        need(root_proof is None,'repeat proof');root_proof=row
    elif tag=='H0':
        put(got_h0,coord(row[1:3]),(row[3],*nums(row[4:6]),row[6]),'new H0')
    elif tag=='RAW':
        put(got_raw,coord(row[1:3]),nums(row[3:7]),'new raw')
    elif tag=='POTENTIAL':
        put(got_pot,coord(row[1:3]),tuple(row[3:]),'new potential')
    elif tag=='SOURCE':
        c=coord(row[1:3]);need(row[3:]==['85','-38','SEA_CONNECTED_POTENTIAL','OPEN_UNKNOWN','ACTUAL_WATER_UNKNOWN'] and c not in got_source,'real source identity');got_source.add(c)
    elif tag=='BOUND_WIND':
        need(row[-1]=='DIRECTION_ONLY','not a measured velocity')
        put(got_wind,coord(row[1:4]),nums(row[4:11]),'new scoped wind')
    elif tag=='TRIAL':
        cfg=(row[2],*map(int,row[3:9]));k=row[1]
        need(k==':'.join(map(str,cfg)) and cfg in cfgs,'unregistered scenario identity')
        need(row[18:]==['ASSUMED_TEST','ACTUAL_TOTAL_HUMIDITY_T_p_P_UNKNOWN',f'area_m2={72*cfg[2]**2}','t0_s=0','dry_dose_kg_m2=100','remaining_initial_tag_kg=0','remaining_initial_dry_kg=0'],'explicit scenario units/unknown/one inventory consumption')
        put(get_trials,cfg,tuple(map(int,row[9:18])),'new trial')
    elif tag=='PACKET':
        cfg=(row[1].split(':')[0],*map(int,row[1].split(':')[1:]))
        c=coord(row[2:4]);need(c in registered and cfg in cfgs and row[-1]=='NO_RAIN','packet source/identity/unknown rain')
        tagKg,dryKg=coord(row[4:6]);state=row[6];q=coord(row[7:9]);x,z,used=map(Q,row[9:12]);high=int(row[12]);edges=parse_edges(row[13])
        need((tagKg,dryKg)==(cfg[2]**2*cfg[5],cfg[2]**2*100),'per unit area exact separate kg')
        exp=expected_route(c,cfg)
        need((state,q,x,z,used,edges)==exp,'exact path position/face/status split differs '+str((cfg,c)))
        need(high==0,'actual path center evidence remains below datum')
        put(packets[cfg],c,(state,q,tagKg,dryKg),'packet once per trial')
    elif tag=='SYNTHETIC_GEOMETRY':
        need(synthetic is None,'repeat synthetic control');synthetic=row
    elif tag=='PASS_S2B3A_FINITE_TAG_RESEARCH_ONLY':
        need(passed is None,'repeat final result');passed=row
    else:raise SystemExit('unexpected row '+tag)
need(identity is not None and root_proof is not None and passed is not None and synthetic is not None,'structural evidence missing')
need(identity[1:7]==wid[1:7] and identity[7:11]==[wid[10],*wid[7:10]] and identity[11:15]==[rootid[13],rootid[15],*rootid[5:7]],'full actual WorldKey/profile/revision/root identity')
need(identity[15:] ==['97205c18614bab48a24d2bd16be6974039e9c9b32204b6764303ae177bfc3be2','ASSUMED_TEST_ONLY'],'actual direction source provenance')
need(root_proof[1:]==[rootid[9],'289','68',*rootid[10:15]],'actual root proof dimensions/min depth')
need(got_h0==h0 and got_raw==raw and got_pot==potential and got_source==registered and got_wind==directions,'actual source data differs frozen 47')
need(set(get_trials)==cfgs and set(packets)==cfgs,'32 + 7 separate exact scenarios')
for cfg in sorted(cfgs):
    name,season,scale,seconds,speed,dose,budget=cfg
    rows=packets[cfg];need(set(rows)==registered,'one packet per identical 72-unit source')
    mass=defaultdict(lambda:[0,0,0]);inside=Counter()
    for k,(state,parent_,tag,dry) in rows.items():
        bucket='retained' if state=='RETAINED' else 'exported' if state=='EXTERIOR_UNRESOLVED' else 'pending'
        mass[bucket][0]+=tag;mass[bucket][1]+=dry;mass[bucket][2]+=1
        if bucket=='retained':inside[parent_]+=1
    a,b,c=[mass[i] for i in ['retained','exported','pending']]
    totals=(72*scale*scale*dose,72*scale*scale*100,a[0],b[0],c[0],a[1],b[1],c[1],72)
    need(get_trials[cfg]==totals and sum(i[2] for i in [a,b,c])==72 and sum(i[0] for i in [a,b,c])==totals[0] and sum(i[1] for i in [a,b,c])==totals[1],'independent exact whole trial budgets')
    if (name,season,scale,seconds)==('expanded33',-1,12,600):
        need(inside=={(83,-38):45,(83,-39):27},'fixed cross-domain sensitivity')
    print('TRIAL_EXACT',':'.join(map(str,cfg)),'tag/dry retained',a[:2],'export',b[:2],'pending',c[:2],'counts',[a[2],b[2],c[2]])
need(passed[1].startswith('checks=') and passed[2].startswith('rejected=') and passed[-1]=='NO_ACTUAL_EVAPORATION_WIND_SPEED_HUMIDITY_RAIN_WATER','strict final evidence scope')
print('PACKET_ORACLE_PASS actual_H0=657 raw_anchors=5 root_cells=289 bound_winds=66 source=72 actual_packets=2808 fixed_trials=32 controls=7 exact_binary64_rays=288 actual_geography_sha='+sha(p))
