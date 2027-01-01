#!/usr/bin/env python3
"""Independent Decimal100 checks on true Java public API rows; also run with -OO.
Decimal model: exact binary64 encoded inputs, either published decimal constants
or exact binary64 kernel constants. This does not certify empirical meteorology.
The prospective outward interval is computed independently in Python, not read
from an implementation-provided result; retained value bytes checked against
the original Java outputs. No Java source or lock is modified here.
"""
from decimal import Decimal as D, localcontext
from math import nextafter,ldexp,inf,ulp,isfinite
from collections import Counter
from functools import lru_cache
from pathlib import Path
import sys
directory=Path(sys.argv[1] if len(sys.argv)>1 else Path(__file__).parent/'logs')
NORMAL=float.fromhex('0x1.0p-1022')
MIN=ulp(0.0)
BELOW='BELOW_MODEL_CAPACITY'; ABOVE='ABOVE_MODEL_CAPACITY'
BOUND='AT_OR_NUMERIC_BOUNDARY'
EMPTY='UNREPRESENTABLE'; ONLY='CAPACITY_ONLY_ASSUMED'; EXPLICIT='EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED'
def need(ok,msg):
    if not ok:raise SystemExit('PRECISION_ORACLE_REJECT '+str(msg))
def raw(name):return [l.split('\t') for l in (directory/name).read_text().splitlines()]
def f(x):return float.fromhex(x)
def dec(x):return D.from_float(x)
def num(x):return dec(f(x))
@lru_cache(maxsize=50000)
def exact(t,p,md,binary):
    T,P,M=map(dec,(t,p,md))
    a,b,c,k=(dec(6.112)*100,dec(17.67),dec(243.5),dec(.622)) if binary else (D('611.2'),D('17.67'),D('243.5'),D('.622'))
    es=a*(b*T/(T+c)).exp()
    rs=k*es/(P-es)
    return es,rs,rs/(1+rs),M*rs,k
def exacts(t,p,md):return [exact(t,p,md,b) for b in (False,True)]
def relative(x,y):return abs(dec(x)-y)/abs(y) if y else abs(dec(x))
def normal(x):return isfinite(x) and x>=NORMAL
def band(m):
    e=nextafter(ldexp(m,-47)+2*MIN,inf)
    return max(0.,nextafter(m-e,-inf)),nextafter(m+e,inf)
def want_side(m,mt):
    lo,hi=band(m)
    return BELOW if mt<lo else ABOVE if mt>hi else BOUND
def exact_side(m,mt):return BELOW if dec(mt)<m else ABOVE if dec(mt)>m else BOUND
def verify_definite(m,mt,side,reals,label):
    lo,hi=band(m)
    for re in reals:
        need(dec(lo)<=re[3]<=dec(hi),('analytic capacity outside bracket',label,re[3]))
        need(side==BOUND or side==exact_side(re[3],mt),('new definitive wrong side',label,side,mt,re[3]))
    need(side==want_side(m,mt),('strict outward endpoint contract',label,m,mt,side,want_side(m,mt)))
def old_wrong(c,mt,side,reals):
    return [int(side!=BOUND and side!=exact_side(x[3],mt)) for x in reals]
def normal_pair(old,new,align_type):
    # fixed review sweeps: same actual inputs and capacity/total bits; only
    # previously false definite sides become conservative boundary.
    if align_type=='grid': t,p,md,m,lo,ols,hi,ohs=old[1:]; nls,nhs=new[6],new[8]
    else: _,t,p,md,m,lo,ols,hi,ohs=old; nls,nhs=new[6],new[8]
    need(old[:6]==new[:6] and old[7]==new[7],('normal capacity or input drift',old[:8],new[:8]))
    t=f(t) if align_type!='grid' else f(t);p=f(p) if align_type!='grid' else float(p);md=f(md) if align_type!='grid' else float(md)
    m,lo,hi=map(f,(m,lo,hi));reals=exacts(t,p,md)
    oldbad=[0,0]
    for total,prev,side in ((lo,ols,nls),(hi,ohs,nhs)):
        verify_definite(m,total,side,reals,align_type)
        for i,v in enumerate(old_wrong(m,total,prev,reals)):oldbad[i]+=v
    return oldbad
def tiny_pair(old,new):
    need(old[:4]==new[:4],'tiny scope drift')
    t,p,md= float(old[1]),float(old[2]),f(old[3])
    oldcap=f(old[5]) if old[5]!='NA' else 0
    expected=ONLY if old[4]==ONLY and normal(md) and normal(oldcap) else EMPTY
    need(new[4]==expected and new[5]==(old[5] if expected==ONLY else 'NA'),('tiny classification',old,new))
    if expected==ONLY:
        lo,hi=band(oldcap)
        for re in exacts(t,p,md):need(dec(lo)<=re[3]<=dec(hi),'normal near minimum capacity outside bound')
    return expected
def total_pair(old,new):
    need(old[:3]==new[:3],'explicit tiny input drift')
    md,mt=map(f,old[1:3])
    ok=old[3]==EXPLICIT and normal(md) and (mt==0 or normal(mt) and all(normal(f(s)) for s in old[4:8]))
    need(new[3]==(EXPLICIT if ok else EMPTY) and new[4:]==(old[4:] if ok else ['NA']*4),('subnormal explicit classification',old,new))
    return ok
def numeric_diagnostics(row):
    label,t,p,md,mt,status,es,rs,qs,m,r,q,e,rh,delta,side=row[1:]
    t,p,md=map(f,(t,p,md)); mt=None if mt=='NA' else f(mt)
    if status==EMPTY:
        need(all(v=='NA' for v in row[7:]),('unrepresentable emitted values',label))
        # A rejection needs an observable reason. Formula reference converted
        # once to nearest binary64, with threshold-near intervals allowed.
        # Inputs are exact encoded binary64 values; domain-appropriate
        # rejections are not fabricated NaN/zero values.
        vals=exacts(t,p,md)[0]; real=vals[3]
        r0=None if mt is None else dec(mt)/dec(md)
        near_under=real < dec(NORMAL)*(1+D('1e-14'))
        pure_or_bad=False
        if mt is not None and mt>0:
            q0=r0/(1+r0);e0=dec(p)*r0/(vals[4]+r0);rh0=e0/vals[0]
            pure_or_bad=any(x<dec(NORMAL)*(1+D('1e-14')) for x in [r0,q0,e0,rh0]) or r0>dec(float.fromhex('0x1.fffffffffffffp1023')) or float(q0)>=1.0 or float(e0)>=p
            # rounding extremely close to pure vapor can round to q/e in
            # either path; no valid positive dry fraction certificate.
            pure_or_bad=pure_or_bad or q0>=D(1)-D('1e-15') or e0>=dec(p)*(1-D('1e-15'))
        need(not normal(md) or near_under or mt is not None and mt>0 and (not normal(mt) or pure_or_bad),('unexpected refusal',label,md,mt,real,r0))
        return status
    need(status in (ONLY,EXPLICIT),'unexpected status '+str(status))
    es,rs,qs,m=map(f,(es,rs,qs,m))
    need(normal(md) and all(normal(x) for x in (es,rs,qs,m)),'non-normal accepted capacity')
    reals=exacts(t,p,md);lo,hi=band(m)
    for re in reals:
        need(dec(lo)<=re[3]<=dec(hi),('edge capacity not enclosed',label))
        for actual,reference in zip((es,rs,qs,m),re[:4]):
            need(relative(actual,reference)<D('1e-14'),('nonconvergent ordinary formula',label))
    if mt is None:
        need(status==ONLY and all(x=='NA' for x in (r,q,e,rh,delta,side)),'unknown total was diagnosed')
        return status
    need(status==EXPLICIT,'known normal total not diagnosed')
    r,q,e,rh,delta=map(f,(r,q,e,rh,delta));need(delta==mt-m,'rounded difference changed')
    if mt==0:need((r,q,e,rh)==(0.,0.,0.,0.),'explicit true zero not represented')
    else:need(normal(mt) and all(normal(x) for x in (r,q,e,rh)) and q<1 and e<p,'accepted invalid positive diagnostic')
    for re in reals:
        r0=dec(mt)/dec(md);q0=r0/(1+r0);e0=dec(p)*r0/(re[4]+r0);rh0=e0/re[0]
        for actual,ref in zip((r,q,e,rh),(r0,q0,e0,rh0)):
            need(relative(actual,ref)<D('1e-14'),('explicit model relative precision',label,actual,ref))
    verify_definite(m,mt,side,reals,label)
    return status,side
with localcontext() as ctx:
    ctx.prec=100
    grid_old=raw('OLD-WarmPrecisionSweep.stdout');grid_new=raw('NEW-WarmPrecisionSweep.stdout')
    need(len(grid_old)==len(grid_new)==21537 and grid_old[-1]==grid_new[-1]==['COVERAGE','19656','1872','8'],'fixed geographic-independent sweep coverage')
    grid_wrong=[0,0];tiny=Counter();tot=Counter()
    for a,b in zip(grid_old[:-1],grid_new[:-1]):
        if a[0]=='NORMAL':
            for i,v in enumerate(normal_pair(a,b,'grid')):grid_wrong[i]+=v
        elif a[0]=='TINY':tiny[tiny_pair(a,b)]+=1
        elif a[0]=='EXTREME_TOTAL':tot[total_pair(a,b)]+=1
        else:raise SystemExit('unexpected review sweep row')
    need(grid_wrong==[86,17],('old independent grid reproduction differs',grid_wrong))
    print('GEOGRAPHY_REVIEW_SWEEP',19656,'old wrong sides decimal/binary',grid_wrong,'new wrong sides',0,'near-boundary',39312,'normal capacities unchanged')
    need(sum(tiny.values())==1872 and sum(tot.values())==8,'tiny coverage')
    print('TINY_MASSES',dict(sorted(tiny.items())),'EXTREME_TOTAL',dict(sorted(tot.items())))
    eng_old=raw('OLD-CapacityBoundSweep.stdout');eng_new=raw('NEW-CapacityBoundSweep.stdout')
    need(len(eng_old)==len(eng_new)==4096,'independent seeded normal span')
    wrong=[0,0]
    for a,b in zip(eng_old,eng_new):
        for i,v in enumerate(normal_pair(a,b,'eng')):wrong[i]+=v
    need(wrong[0]==14,('old engineering Decimal reproduction differs',wrong))
    print('ENGINEERING_REVIEW_SWEEP',4096,'old wrong sides decimal/binary',wrong,'new wrong sides',0,'near-boundary',8192,'normal capacities unchanged')
    eo=raw('OLD-WarmNumericEdgeGate.stdout');en=raw('NEW-WarmNumericEdgeGate.stdout')
    need(len(eo)==len(en)==71 and eo[-1]==en[-1],'original reviewer ordinary checks')
    for a,b in zip(eo[:-1],en[:-1]):
        if a[0].startswith('NORMAL'):
            need(a[:-1]==b[:-1],'review fixed ordinary value changed')
            if a[-1]!='NA':
                m=f(a[9]);mt=f(a[4]);re=exacts(f(a[1]),f(a[2]),f(a[3]))
                verify_definite(m,mt,b[-1],re,a[0])
        elif a[0].startswith('TINY'):
            need(b[5]==EMPTY and all(v=='NA' for v in b[6:]),('tiny audit falsely resolved',b))
    e=next(x for x in eo if x[0]=='NORMAL_BAND_0_-5');n=next(x for x in en if x[0]==e[0])
    need(e[9]=='0x1.fdb38acd51121p1' and e[4]=='0x1.fdb38acd5111cp1' and e[-1]==BELOW and n[-1]==BOUND,'specific Geo/Eng shared false side not reproduced')
    print('FIXED_GEO_CASE_32_2',e[9],e[4],e[-1],n[-1], 'both exact-reference capacities below total')
    # Exact fixed engineering red/green audit, retaining all input bits.
    ea=raw('OLD-CapacityBoundaryAudit.stdout');eb=raw('NEW-CapacityBoundaryAudit.stdout')
    need(len(ea)==len(eb)==12,'engineering fixture coverage')
    for a,b in zip(ea,eb):
        if a[0]=='CASE':
            need(a[:8]==b[:8] and a[9:]==b[9:],'engineering ordinary diagnostics changed')
            re=exacts(f(a[2]),f(a[3]),f(a[4]))
            verify_definite(f(a[5]),f(a[6]),b[8],re,a[1])
            print('FIXED_ENG_CASE',a[1],a[5],a[6],a[8],b[8])
        else:
            good=a[2]==ONLY and normal(f(a[1])) and normal(f(a[3]))
            need(a[:2]==b[:2] and b[2]==(ONLY if good else EMPTY) and b[3]==(a[3] if good else 'NA'),'extreme mass case changed invalidly')
    codex_old=raw('OLD-CodexWarmNumericAudit.stdout');codex_new=raw('NEW-CodexWarmNumericAudit.stdout')
    need(len(codex_old)==len(codex_new)==21413 and codex_old[-1]==codex_new[-1]==['CODEX_GRID_COVERAGE','21411'],'Codex sampled domain')
    codex_wrong=[0,0];codex_min=D('Infinity');codex_max=-codex_min
    for a,b in zip(codex_old[:-2],codex_new[:-2]):
        need(a[0]==b[0]=='CODEX_GRID' and a[:-1]==b[:-1],'Windows reviewer fixed grid value changed')
        t,p,md,m,mt=f(a[1]),float(a[2]),f(a[3]),f(a[4]),f(a[5])
        reals=exacts(t,p,md)
        verify_definite(m,mt,b[6],reals,'codex grid')
        for i,v in enumerate(old_wrong(m,mt,a[6],reals)):codex_wrong[i]+=v
        err=(dec(m)-reals[0][3])/dec(ulp(m)); codex_min=min(codex_min,err);codex_max=max(codex_max,err)
    need(codex_wrong[0]==93,('exact Windows Codex fixed sweep reproduced on Linux discrepancy',codex_wrong))
    a,b=codex_old[-2],codex_new[-2];need(a[:3]==b[:3]==['CODEX_TINY','0x0.000000000000dp-1022','0x0.0000000000001p-1022'] and a[3]==EXPLICIT and a[4]==a[2] and a[5].endswith('/'+BOUND) and b[3:]==[EMPTY,'NA','NA'],'exact Codex subnormal red/green')
    print('CODEX_REVIEW_GRID',21411,'old wrong sides decimal/binary',codex_wrong,'new wrong sides',0,'old error ULP decimal min/max',str(codex_min)[:15],str(codex_max)[:15])
    print('CODEX_TINY_13_MIN',a[3:],b[3:])
    edges=raw('NEW-WarmPrecisionBoundaryGate.stdout')
    need(edges[-1]==['PASS_PRECISION_BOUNDARY_RAW',str(len(edges)-1),'TAG_ONLY_EXACT_INPUT_NOT_HUMIDITY'],'boundary gate provenance')
    stats=Counter();endpoints=Counter()
    for row in edges[:-1]:
        need(len(row)==17 and row[0]=='EDGE','malformed edge row')
        result=numeric_diagnostics(row);stats[str(result)]+=1
        label=row[1]
        if label.endswith(('/lo','/hi','/insideLo','/insideHi','/outsideLo','/outsideHi')) and row[6]==EXPLICIT:
            expect=BELOW if label.endswith('/outsideLo') else ABOVE if label.endswith('/outsideHi') else BOUND
            need(row[-1]==expect,('endpoint strict boundary',label,row[-1],expect))
            endpoints[label.rsplit('/',1)[1]]+=1
    need(all(endpoints[n]>0 for n in ('lo','hi','insideLo','insideHi','outsideLo','outsideHi')),'endpoint branch coverage')
    print('NEW_ENDPOINT_PROBE',len(edges)-1,'result_counts',dict(sorted(stats.items())),'endpoint_coverage',dict(sorted(endpoints.items())))
    print('S2B3B_P2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS; actual T/p/RH/energy/condensation/water UNKNOWN')
