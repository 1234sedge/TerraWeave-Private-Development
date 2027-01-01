#!/usr/bin/env python3
"""Independent Decimal model verification against actual new Java rows and
the frozen predecessor Air and pre-registered design. No production model
is called by this Python checker; both published and binary64 constants."""
from pathlib import Path
from decimal import Decimal as D, localcontext
from collections import Counter
from fractions import Fraction
import hashlib, math, sys, csv
def need(ok,why):
    if not ok:raise SystemExit("DRY_DECIMAL_REJECT "+str(why))
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def f(h):return float.fromhex(h)
def dec(h):return D.from_float(f(h))
def rows(p):
    b=p.read_bytes();need(not b.startswith(b'\xef\xbb\xbf') and b.endswith(b'\n') and b'\r' not in b,'raw UTF8 LF')
    return [r.split('\t') for r in b.decode().splitlines()]
def unique(items,k):
    m={}
    for r in items:
        key=k(r);need(key not in m,'duplicate '+str(key));m[key]=r
    return m
def model(z,binary=False,iso=False,prec=100):
    with localcontext() as c:
        c.prec=prec
        if binary:
            T=D.from_float(288.15);P=D.from_float(101325.0);g=D.from_float(9.80665)
            R=D.from_float(8314.32/28.9644);L=D.from_float(.0065)
        else:
            T=D('288.15');P=D('101325');g=D('9.80665');R=D('8314.32')/D('28.9644');L=D('.0065')
        if iso:return T,P*(-g*z/(R*T)).exp()
        t=T-L*z
        need(t>0,'exact positive T')
        p=P*((g/(R*L))*(t/T).ln()).exp()
        return t,p
if len(sys.argv)!=2:raise SystemExit("usage verify-dry.py <actual dry stdout>")
root=Path(__file__).resolve().parent;raw=Path(sys.argv[1]);prior=root/'reference/air-c1.tsv'
need(sha(prior)=='f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e','frozen prior actual')
pre=root/'dry-design/design-expectations/fixed-actual-position-conditional-expectations.tsv'
need(sha(pre)=='9f4cd09050d795cc4a366213a8f2cb68a7354d60a8d2afe5253d5d463c009324','design input hash')
prev=rows(prior);aold=unique([r for r in prev if r[0]=='AIR_SCENE'],lambda r:(r[1],r[2],r[3],r[6],r[7]))
rev={r[1]:r[2:] for r in prev if r[0]=='REVISION'}
design_rows=rows(pre)[1:];design=unique([r for r in design_rows if r[9]=='LINEAR_6P5K_PER_KM'],lambda r:(r[0],r[1],r[2],r[4],r[5]))
new=rows(raw)
fixed=unique([r for r in new if r[0]=='FIXED'],lambda r:(r[1],r[12],r[13],r[16],r[17]))
need(set(fixed)==set(aold)==set(design) and len(fixed)==1492,'true fixed positions/scenes exact set')
for k,r in fixed.items():
    o=aold[k];d=design[k]
    need(r[2:12]==rev[r[1]],'complete prior revision '+str(k))
    need([r[14],r[15],r[16],r[17],r[21],r[18],r[19],r[20]]==o[4:12],'old exact coordinate/scene '+str(k))
    need([r[14],r[16],r[17],r[18],r[19],r[20]]==[d[3],d[4],d[5],d[6],d[7],d[8]],'pre-registered coordinate')
for r in new:
    if r[0] in ('FIXED','CONTROL','SWEEP'):need(len(r)==34 and r[27:]==['UNKNOWN']*7,'actual state must remain all unknown')
ctrl=unique([r for r in new if r[0]=='CONTROL'],lambda r:r[1])
sweep=unique([r for r in new if r[0]=='SWEEP'],lambda r:int(r[1]))
need(set(sweep)==set(range(1,4097)),'dense fixed levels')
need(sum(k.startswith('non-dyadic-') for k in ctrl)==512,'varied-scale controls')
need([r for r in new if r[0]=='NONROOT']==[['NONROOT','337','1348','ALL_UNKNOWN']],'nonroot evidence')
need(len([r for r in new if r[0]=='REJECT'])==17,'actual ownership negatives')
need(len([r for r in new if r[0]=='PASS_S2B3C2_DRY_REFERENCE_ONLY'])==1,'actual gate done')
expect_status={'budget-1':'UNRESOLVED_SURFACE','budget-128':'UNRESOLVED_SURFACE','budget-288':'UNRESOLVED_SURFACE',
 'gold-no-proof':'UNRESOLVED_SURFACE','exact-over-rounded-limit':'OUTSIDE_SUPPORTED_HEIGHT','above-limit':'OUTSIDE_SUPPORTED_HEIGHT',
 'far-above-limit':'OUTSIDE_SUPPORTED_HEIGHT','min-normal-gradient-lost':'NUMERIC_UNREPRESENTABLE','tiny-gradient-lost':'NUMERIC_UNREPRESENTABLE'}
for k in expect_status:need(k in ctrl and ctrl[k][23]==expect_status[k],'fixed negative '+k)
u=D(2)**-53
maxerr={x:[D(0),D(0),D(0),D(0)] for x in ('decimal','binary64')}
counts=Counter();maxz=D(0);maxzdifference=D(0)
with localcontext() as context:
    context.prec=400
    for r in [*fixed.values(),*ctrl.values(),*sweep.values()]:
        status=r[23];counts[(r[0],status)]+=1
        need(r[22]=='s2b3c2-dry-static-linear-1976-reference-v1','version')
        if r[21]=='UNRESOLVED_SURFACE':
            need(status=='UNRESOLVED_SURFACE' and r[18:21]==['NA']*3 and r[24:27]==['NA']*3,'unknown empty')
            continue
        need(r[21]=='CONDITIONAL_MARINE_HEAD' and r[18]=='42:-19' and dec(r[19])==D(r[11]),'real model root/datum')
        if r[24]=='NA':
            # The real API rejects a nonnormal represented coordinate before
            # publishing any height. Validate the *original* issued location,
            # not a made-up zero or an optional value silently turned into one.
            need(status=='NUMERIC_UNREPRESENTABLE' and r[25:27]==['NA','NA'],
                 'empty represented height requires numeric-unrepresentable and paired empty reference values')
            try: sample,head,scale,offset=map(f,(r[20],r[19],r[16],r[17]))
            except ValueError:raise SystemExit('DRY_DECIMAL_REJECT invalid source coordinates for empty represented height')
            need(all(map(math.isfinite,(sample,head,scale,offset))) and scale>=sys.float_info.min and offset>=sys.float_info.min,
                 'empty represented height requires finite normal source scale and offset')
            # Match the pre-existing Air issuance contract, keeping both the
            # requested offset and actual double operations. Air requires
            # positive represented distance, so a computed zero cannot be
            # issued as a genuine Reference even though the lower model would
            # defensively mark it unrepresentable.
            delta=offset/scale
            rounded=(sample-head)*scale
            need(math.isfinite(delta) and delta>=sys.float_info.min
                 and sample==head+delta and sample>head and int(r[9])<=sample<int(r[10])
                 and math.ulp(sample)/delta<=1e-9 and math.isfinite(rounded) and rounded>0
                 and abs(rounded-offset)/offset<=1e-9,
                 'empty represented height requires issued positive Air location')
            # Fraction.from_float preserves the exact encoded operands;
            # do not let a decimal context round the tiny exact product.
            exact=(Fraction.from_float(sample)-Fraction.from_float(head))*Fraction.from_float(scale)
            nominal=Fraction.from_float(offset)
            need(0<exact<=11000 and abs(exact-nominal)/nominal<=Fraction(1,10**9),
                 'empty represented height exact positive coordinate contract')
            need(rounded<sys.float_info.min,'empty represented height requires positive subnormal represented product')
            continue
        z=(dec(r[20])-dec(r[19]))*dec(r[16])
        nominal=dec(r[17]);need(z>0 and abs(z-nominal)/nominal<=D('1e-9'),'represented not nominal')
        need(math.isfinite(f(r[24])) and f(r[24])>=sys.float_info.min,'published represented height must be finite normal')
        zr=dec(r[24]);need(abs(zr-z)/z<=3*u,'rounded effective coordinate error')
        maxzdifference=max(maxzdifference,abs(zr-z))
        if z>D(11000):
            need(status=='OUTSIDE_SUPPORTED_HEIGHT' and r[25:27]==['NA','NA'],'exact physical support not rounded product')
            continue
        if status=='NUMERIC_UNREPRESENTABLE':
            need(r[25:27]==['NA','NA'],'lost gradient cannot fabricate state')
            t,p=model(z,True,prec=400)
            need(float(t)==288.15 or float(p)==101325.0,'tiny unrepresentable gradient genuine')
            continue
        need(status=='CONDITIONAL_DRY_REFERENCE' and zr<=11000,'admitted domain')
        maxz=max(maxz,z)
        tout,pout=dec(r[25]),dec(r[26])
        need(0<tout<D.from_float(288.15) and 0<pout<D(101325),'strict representable gradient')
        for name,b in [('decimal',False),('binary64',True)]:
            t,p=model(z,b)
            terr=abs(tout-t)/t/u;perr=abs(pout-p)/p/u
            tu=abs(tout-t)/D.from_float(math.ulp(float(t)));pu=abs(pout-p)/D.from_float(math.ulp(float(p)))
            need(terr<=8 and perr<=64,'analytical relative bound '+name+' '+r[1])
            maxerr[name]=[max(v,o) for v,o in zip(maxerr[name],[terr,perr,tu,pu])]
            if name=='decimal' and r[0]=='FIXED':
                d=design[(r[1],r[12],r[13],r[16],r[17])]
                need(abs(z-D(d[11]))<=D('5.1e-25') and abs(t-D(d[12]))<=D('5.1e-25') and abs(p-D(d[13]))<=D('5.1e-25'),'pre-registered independent Decimal')
        it,ip=model(z,False,True)
        t,p=model(z)
        need(t<=it and p<=ip,'isothermal is independent upper-pressure comparison')
    need(counts[('FIXED','CONDITIONAL_DRY_REFERENCE')]==1156 and counts[('FIXED','UNRESOLVED_SURFACE')]==336,'fixed counts')
    need(counts[('SWEEP','CONDITIONAL_DRY_REFERENCE')]==4096,'full sweep supported')
    # Analytic split-column invariant: ref pressure from two consecutive layers
    # agrees with full integral, no second production authority.
    with localcontext() as c:
        c.prec=100;g=D('9.80665');R=D('8314.32')/D('28.9644');L=D('.0065');mx=D(0)
        for total in (D(2),D(1000),D(2400),D(3300),D(5000),D(11000)):
            for frac in (D('.125'),D('.5'),D('.875')):
                a=frac*total;ta,pa=model(a);t,p=model(total);tb=ta-L*(total-a)
                pb=pa*((g/(R*L))*(tb/ta).ln()).exp()
                err=abs(pb-p)/p;need(tb==t and err<=D('1e-95'),'split analytical invariant');mx=max(mx,err)
    print('SPLIT_ANALYTICAL_CONTROLS_18_PASS max_relative',format(mx,'.4E'))
for k,v in sorted(counts.items()):print('STATUS_COUNT',*k,v)
for k,v in maxerr.items():print('MAX_NUMERIC_ERROR',k,'T_relative_u',format(v[0],'.8f'),'p_relative_u',format(v[1],'.8f'),'T_ULP',format(v[2],'.8f'),'p_ULP',format(v[3],'.8f'))
print('EXACT_Z_MAX',str(maxz),'MAX_ROUNDING_ABS_M',format(maxzdifference,'.5E'))
print('S2B3C2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS',sha(raw),'ALL_ACTUAL_UNKNOWN')
