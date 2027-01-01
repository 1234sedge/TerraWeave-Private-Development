#!/usr/bin/env python3
"""S2b3c.2.2: one input and discrete-publication contract, then independent
continuous Decimal audit. Registered frozen source provenance is distinct
from explicitly numeric-only external/constructed inputs. No geo generation
or production atmosphere code is invoked by this checker."""
from pathlib import Path
from decimal import Decimal as D, localcontext
from fractions import Fraction
from collections import Counter
import argparse,hashlib,math,sys
def need(ok,why):
    if not ok:raise SystemExit("DRY_DECIMAL_REJECT "+str(why))
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def f(v):
    try:return float.fromhex(v)
    except (ValueError,OverflowError):raise SystemExit("DRY_DECIMAL_REJECT invalid encoded numeric input")
def dec(v):return D.from_float(f(v))
def integer(v):
    try:return int(v)
    except ValueError:raise SystemExit("DRY_DECIMAL_REJECT invalid integer source field")
def rows(p):
    b=p.read_bytes();need(not b.startswith(b'\xef\xbb\xbf') and b.endswith(b'\n') and b'\r' not in b,'raw UTF8 LF')
    try:return [r.split('\t') for r in b.decode().splitlines()]
    except UnicodeDecodeError:raise SystemExit('DRY_DECIMAL_REJECT invalid UTF8 input')
def unique(items,k):
    m={}
    for r in items:
        key=k(r);need(key not in m,'duplicate '+str(key));m[key]=r
    return m
KINDS={'FIXED','CONTROL','SWEEP'}
MODEL='s2b3c2-dry-static-linear-1976-reference-v1'
MIN_NORMAL=sys.float_info.min
MAX_HEIGHT=11000.
GUARD_LOW=MAX_HEIGHT-4*math.ulp(MAX_HEIGHT)
T0=288.15;P0=101325.;L=.0065;u=D(2)**-53
def model(z,binary=False,iso=False,prec=100):
    with localcontext() as c:
        c.prec=prec
        if binary:
            T=D.from_float(T0);P=D.from_float(P0);g=D.from_float(9.80665)
            R=D.from_float(8314.32/28.9644);lapse=D.from_float(L)
        else:
            T=D('288.15');P=D('101325');g=D('9.80665');R=D('8314.32')/D('28.9644');lapse=D('.0065')
        if iso:return T,P*(-g*z/(R*T)).exp()
        t=T-lapse*z;need(t>0,'exact positive T')
        return t,P*((g/(R*lapse))*(t/T).ln()).exp()
def project(r):
    if r[0] in KINDS:
        need(len(r)==34,'complete registered source/result row schema')
        return r[:23]
    return r
REGISTRATION_HASHES={'base': 'cedef9496767fc4afbd93330636736ad664188dc09d1baefaa471bd87624970a', 'six': 'eec5f00225951879393495b0ecc136a6548a5e60e28c4ea5566a3fddde06bbc9', 'three': '975e7783cbdbceb31660dca07ca71d60755040db89b1dcf58675743cb7e8f9cb'}
def registered(root,records,scope):
    levels={'base':('base',),'tool21':('base','three'),'tool22':('base','three','six')}
    expected=[]
    for n in levels[scope]:
        path=root/'authority'/f'{n}-source.tsv'
        need(sha(path)==REGISTRATION_HASHES[n],f'authenticated source registration {n}')
        expected.extend(rows(path))
    actual=[project(r) for r in records]
    need(len(actual)==len(expected),'registered source identity/scope row count')
    for i,(a,b) in enumerate(zip(actual,expected),1):
        need(a==b,f'registered source identity/scope mismatch row {i}')
    # Every expected row included exact WorldKey, complete revision, absolute
    # column, scene, input location and source status. This only verifies
    # registered real data, not arbitrary TSV as proof of Java object identity.
def input_geometry(r):
    """Validate one source row and reconstruct eligibility without using any
    reported model status or height/T/p. In numeric-only mode this is a
    mathematical input audit, NOT authentic source certification."""
    need(len(r)==34 and r[0] in KINDS and r[27:]==['UNKNOWN']*7,'actual state must remain all unknown')
    need(r[22]==MODEL,'version')
    need(all(r[i].strip() for i in (1,2,4,5,6,7,14,15)),'nonempty source/WorldKey/scene')
    seed=integer(r[3]);epoch=integer(r[8]);lo=integer(r[9]);hi=integer(r[10]);sea=integer(r[11])
    x=integer(r[12]);z=integer(r[13])
    need(-(1<<63)<=seed<(1<<63) and epoch>=0 and -(1<<31)<=lo<=sea<hi<(1<<31)
         and -(1<<31)<=x<(1<<31) and -(1<<31)<=z<(1<<31),'valid encoded source revision/datum/column')
    scale,offset=f(r[16]),f(r[17])
    need(math.isfinite(scale) and math.isfinite(offset) and scale>=MIN_NORMAL and offset>=MIN_NORMAL,
         'finite normal source scale and offset')
    if r[21]=='UNRESOLVED_SURFACE':
        need(r[18:21]==['NA']*3,'unknown source has no root or coordinates')
        return None
    need(r[21]=='CONDITIONAL_MARINE_HEAD','conditional source state')
    root=r[18].split(':')
    need(len(root)==2 and all(-(1<<31)<=integer(a)<(1<<31) for a in root),'encoded root reference')
    head,sample=f(r[19]),f(r[20])
    need(math.isfinite(head) and math.isfinite(sample) and head==sea,'real model root/datum')
    delta=offset/scale;ordinary=(sample-head)*scale
    need(math.isfinite(delta) and delta>=MIN_NORMAL and sample==head+delta and sample>head
         and lo<=sample<hi and math.ulp(sample)/delta<=1e-9 and math.isfinite(ordinary) and ordinary>0
         and abs(ordinary-offset)/offset<=1e-9,'issued positive Air location')
    exact=(Fraction(sample)-Fraction(head))*Fraction(scale);nominal=Fraction(offset)
    need(exact>0 and abs(exact-nominal)/nominal<=Fraction(1,10**9),'exact positive coordinate and nominal offset')
    return exact,ordinary
def expected_publication(geometry):
    """One independent publication decision before continuous error limits.
    FMA temperature rounding reconstructed exactly as a rational affine value;
    for T to decrease one-half ULP requires z>=4.37e-12 m. At this offset
    static pressure drops >3.5 ULP(p0), enough despite StrictMath near-unity
    exp (<1 ULP) and final p multiplication rounding, so either T rounds to
    baseline (pair absent) or both values have a real representable decrease.
    All admitted slopes have positive T/p through 11 km."""
    if geometry is None:return 'UNRESOLVED_SURFACE',None
    exact,ordinary=geometry
    # Normality is a strict discrete field-availability rule, not 3u tolerance.
    if ordinary<MIN_NORMAL:return 'NUMERIC_UNREPRESENTABLE',None
    if exact>11000:return 'OUTSIDE_SUPPORTED_HEIGHT',ordinary
    evaluation=float(exact) if ordinary>=GUARD_LOW else ordinary
    # Exact arithmetic for binary64 affine rounding: independent of the JVM
    # FMA implementation, no loss of subnormal/near-tie state.
    rounded_temperature=float(Fraction(T0)-Fraction(L)*Fraction(evaluation))
    if rounded_temperature==T0:return 'NUMERIC_UNREPRESENTABLE',evaluation
    need(0<rounded_temperature<T0,'supported exact affine temperature')
    return 'CONDITIONAL_DRY_REFERENCE',evaluation
def check_publication(r,expected):
    status,height=expected
    need(r[23]==status,'discrete publication status from source input')
    need((r[24]!='NA')==(height is not None),'discrete height availability from ordinary source product')
    has_pair=status=='CONDITIONAL_DRY_REFERENCE'
    need((r[25]!='NA')==has_pair and (r[26]!='NA')==has_pair,'discrete paired temperature/pressure availability')
    if height is None:return None
    reported=f(r[24])
    need(math.isfinite(reported) and reported>=MIN_NORMAL,'published represented height must be finite normal')
    return reported
def audit_height(r,geometry,expected,reported):
    if reported is None:return None
    exact,_=geometry
    # Error budget applies ONLY after all registered records' publication
    # decisions. Preserve historical Decimal formatting for existing oracles.
    need(abs(Fraction(reported)-exact)/exact<=Fraction(3,2**53),'rounded effective coordinate error')
    if expected[0]!='OUTSIDE_SUPPORTED_HEIGHT':need(reported<=MAX_HEIGHT,'admitted domain')
    with localcontext() as c:
        c.prec=400
        z=(dec(r[20])-dec(r[19]))*dec(r[16])
        zr=D.from_float(reported)
    return z,zr
def run():
    par=argparse.ArgumentParser(description=__doc__);g=par.add_mutually_exclusive_group()
    g.add_argument('--authority',choices=['base','tool21','tool22'])
    g.add_argument('--numeric-only',action='store_true')
    par.add_argument('raw',type=Path);args=par.parse_args()
    root=Path(__file__).resolve().parent;new=rows(args.raw);scope=args.authority or 'base'
    design={};data=[]
    if not args.numeric_only:
        registered(root,new,scope)
        prior=root/'reference/air-c1.tsv'
        need(sha(prior)=='f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e','frozen prior actual')
        pre=root/'dry-design/design-expectations/fixed-actual-position-conditional-expectations.tsv'
        need(sha(pre)=='9f4cd09050d795cc4a366213a8f2cb68a7354d60a8d2afe5253d5d463c009324','design input hash')
        prev=rows(prior);aold=unique([r for r in prev if r[0]=='AIR_SCENE'],lambda r:(r[1],r[2],r[3],r[6],r[7]))
        rev={r[1]:r[2:] for r in prev if r[0]=='REVISION'}
        design=unique([r for r in rows(pre)[1:] if r[9]=='LINEAR_6P5K_PER_KM'],lambda r:(r[0],r[1],r[2],r[4],r[5]))
        fixed=unique([r for r in new if r[0]=='FIXED'],lambda r:(r[1],r[12],r[13],r[16],r[17]))
        need(set(fixed)==set(aold)==set(design) and len(fixed)==1492,'true fixed positions/scenes exact set')
        for k,r in fixed.items():
            o=aold[k];d=design[k]
            need(r[2:12]==rev[r[1]],'complete prior revision '+str(k))
            need([r[14],r[15],r[16],r[17],r[21],r[18],r[19],r[20]]==o[4:12],'old exact coordinate/scene '+str(k))
            need([r[14],r[16],r[17],r[18],r[19],r[20]]==[d[3],d[4],d[5],d[6],d[7],d[8]],'pre-registered coordinate')
        ctrl=unique([r for r in new if r[0]=='CONTROL'],lambda r:r[1])
        sweep=unique([r for r in new if r[0]=='SWEEP'],lambda r:int(r[1]))
        need(set(sweep)==set(range(1,4097)) and sum(k.startswith('non-dyadic-') for k in ctrl)==512,'original fixed numeric controls')
        # Preserved exact source and actual metadata, not inferred from text.
        need([r for r in new if r[0]=='NONROOT']==[['NONROOT','337','1348','ALL_UNKNOWN']],'nonroot evidence')
        need(len([r for r in new if r[0]=='REJECT'])==17 and len([r for r in new if r[0]=='PASS_S2B3C2_DRY_REFERENCE_ONLY'])==1,'actual gate done')
        data=[*fixed.values(),*ctrl.values(),*sweep.values()]
    else:
        need(new and all(r[0] in KINDS for r in new),'numeric-only accepts data rows, never source-certification summaries')
        data=new
    maxerr={x:[D(0),D(0),D(0),D(0)] for x in ('decimal','binary64')}
    counts=Counter();maxz=D(0);maxzdifference=D(0)
    # Complete discrete eligibility audit before applying ANY continuous
    # tolerance to an output or declaring a verified numerical value.
    prepared=[]
    for r in data:
        geom=input_geometry(r);expected=expected_publication(geom)
        published=check_publication(r,expected)
        counts[(r[0],expected[0])]+=1
        prepared.append((r,geom,expected,published))
    with localcontext() as context:
        context.prec=400
        for r,geom,expected,published in prepared:
            status=expected[0];audited=audit_height(r,geom,expected,published)
            if audited is None:continue
            z,zr=audited;maxzdifference=max(maxzdifference,abs(zr-z))
            if status!='CONDITIONAL_DRY_REFERENCE':continue
            maxz=max(maxz,z);tout,pout=dec(r[25]),dec(r[26])
            need(tout.is_finite() and pout.is_finite() and 0<tout<D.from_float(T0) and 0<pout<D(101325),'strict representable gradient')
            for name,b in [('decimal',False),('binary64',True)]:
                t,p=model(z,b);terr=abs(tout-t)/t/u;perr=abs(pout-p)/p/u
                tu=abs(tout-t)/D.from_float(math.ulp(float(t)));pu=abs(pout-p)/D.from_float(math.ulp(float(p)))
                need(terr<=8 and perr<=64,'analytical relative bound '+name+' '+r[1])
                maxerr[name]=[max(v,o) for v,o in zip(maxerr[name],[terr,perr,tu,pu])]
                if name=='decimal' and not args.numeric_only and r[0]=='FIXED':
                    d=design[(r[1],r[12],r[13],r[16],r[17])]
                    need(abs(z-D(d[11]))<=D('5.1e-25') and abs(t-D(d[12]))<=D('5.1e-25') and abs(p-D(d[13]))<=D('5.1e-25'),'pre-registered independent Decimal')
            it,ip=model(z,False,True);t,p=model(z);need(t<=it and p<=ip,'isothermal is independent upper-pressure comparison')
        if not args.numeric_only:
            need(counts[('FIXED','CONDITIONAL_DRY_REFERENCE')]==1156 and counts[('FIXED','UNRESOLVED_SURFACE')]==336,'fixed counts')
            need(counts[('SWEEP','CONDITIONAL_DRY_REFERENCE')]==4096,'full sweep supported')
            expect_extra={'base':2,'tool21':5,'tool22':11}[scope]
            need(counts[('CONTROL','NUMERIC_UNREPRESENTABLE')]==expect_extra and counts[('CONTROL','OUTSIDE_SUPPORTED_HEIGHT')]==3 and counts[('CONTROL','UNRESOLVED_SURFACE')]==4,'registered discrete control counts')
            with localcontext() as c:
                c.prec=100;g=D('9.80665');R=D('8314.32')/D('28.9644');L0=D('.0065');mx=D(0)
                for total in (D(2),D(1000),D(2400),D(3300),D(5000),D(11000)):
                    for frac in (D('.125'),D('.5'),D('.875')):
                        a=frac*total;ta,pa=model(a);t,p=model(total);tb=ta-L0*(total-a);pb=pa*((g/(R*L0))*(tb/ta).ln()).exp()
                        err=abs(pb-p)/p;need(tb==t and err<=D('1e-95'),'split analytical invariant');mx=max(mx,err)
            print('SPLIT_ANALYTICAL_CONTROLS_18_PASS max_relative',format(mx,'.4E'))
    for k,v in sorted(counts.items()):print('STATUS_COUNT',*k,v)
    for k,v in maxerr.items():print('MAX_NUMERIC_ERROR',k,'T_relative_u',format(v[0],'.8f'),'p_relative_u',format(v[1],'.8f'),'T_ULP',format(v[2],'.8f'),'p_ULP',format(v[3],'.8f'))
    print('EXACT_Z_MAX',str(maxz),'MAX_ROUNDING_ABS_M',format(maxzdifference,'.5E'))
    if args.numeric_only:
        print('S2B3C2_NUMERIC_AUDIT_ONLY_PASS_NOT_SOURCE_AUTHENTICATED',sha(args.raw),'CONDITIONAL_MATH_ONLY')
    else:
        # Keep the base frozen proof output compatible with the original gate.
        if scope=='tool22':print('REGISTERED_SOURCE_SCOPE_22_PASS',len(new),'FROZEN_INPUT_PROJECTIONS_ONLY')
        print('S2B3C2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS',sha(args.raw),'ALL_ACTUAL_UNKNOWN')
if __name__=='__main__':run()
