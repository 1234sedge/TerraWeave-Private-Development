#!/usr/bin/env python3
"""Exact finite-window attribution on actual frozen B2b output; no new height field.
   Decompose absolute H0 rise change into macro-grid rise and mapping secant
   contributions. Use exact binary input converted to 90-digit Decimal.
   Symmetric and ordered decompositions are both retained; neither is causal
   attribution to an individual geological mechanism without source evidence.
"""
import csv,math,hashlib,json,sys
from decimal import Decimal as D, getcontext
from collections import defaultdict
from pathlib import Path
getcontext().prec=90
Q=D(112)/D(252)
EPS=D('1e-78')
HEAD=['seed','window','pitch','x0','z0','x1','z1','legacyRawRise','candidateRawRise','legacyGridRise','candidateGridRise','legacyH0Rise','candidateH0Rise','oldSecant','newSecant','orderedGridTerm','orderedC1Term','symmetricGridTerm','symmetricC1Term','riseDelta','orderedResidual','symmetricResidual','legacyHillRawRise','directHillSignedEdgeDelta','actualSignedRawEdgeDelta','directHillResidual','legacySlopeDeg','candidateSlopeDeg']
TERM_NAMES=['legacyIso','legacyMountainDelta','legacyFolds','legacyBasinRange','legacyHill','legacyDome','legacyTrench','legacyForearcContribution','legacyTransform','legacyForeland','legacyOceanExtra','legacyLandLip','legacyMicroM1','legacyRegionalDetail','legacyCoastRelief']
def value(r,key):return D.from_float(float.fromhex(r[key]))
def actual_sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def fx(x):
    if x<=160:return x
    u=x-D(63);t0=D(97);w=D(64)
    if u<t0+w:
        t=(u-t0)/w
        return D(63)+t0+w*(t-(1-Q)*t*t*t*(1-D('.5')*t))
    return D(63)+t0+w/2+Q*(u-t0-w/2)
def derivative(x):
    if x<=160:return D(1)
    if x>=224:return Q
    t=(x-D(160))/D(64)
    return 1-(1-Q)*(3*t*t-2*t*t*t)
def secant(x,y,hx,hy):
    if x==y:
        assert hx==hy
        return derivative(x)
    s=(hy-hx)/(y-x)
    assert Q-D('1e-8')<=s<=1+D('1e-8'),(x,y,hx,hy,s)
    return s
def mean(a):return sum(a,D(0))/D(len(a))
def rms(a):return (mean([x*x for x in a])).sqrt()
def f(x):return float(x)
def quantile(a,p):
    a=sorted(a);i=(len(a)-1)*p;lo=math.floor(i);hi=math.ceil(i)
    return a[lo]+(a[hi]-a[lo])*(i-lo)
def tidy(x):
    if x==0:return '0'
    return format(x,'.28g')
def main(b2b,replay,out):
    assert actual_sha(b2b)=='9f3cc3714755559402e8b12aa6f8dd20c43132c47cf83f165da56531451b17ac'
    assert actual_sha(replay)=='7de80fe3ac62cb1d7a997ce9ef8d0b0e73722953194c8a6794a48968c87666a8'
    rows=list(csv.DictReader(b2b.open(),delimiter='\t'))
    groups=defaultdict(dict)
    max_map_err=D(0);max_map_ulp=D(0);model_checks=0
    for r in rows:
        # Verify independently the unchanged C1 mapping for ALL actual 492 points.
        for pre in ('legacy','candidate'):
            x=value(r,pre+'Grid');y=value(r,pre+'H0');e=abs(fx(x)-y)
            ulp=D.from_float(math.ulp(float(y)))
            assert e<=16*ulp,(r['site'],pre,e,ulp)
            max_map_err=max(max_map_err,e);max_map_ulp=max(max_map_ulp,e/ulp);model_checks+=1
        if r['site'] in ('gold_strong','gold_partial','gold_high','seed42_strong','seed42_partial','seed42_high','regional256'):
            p=(int(value(r,'x')),int(value(r,'z')))
            g=groups[(int(r['seed']),r['site'])]
            assert p not in g;g[p]=r
    assert len(groups)==8
    assert sorted(map(len,groups.values()))==[49]*6+[81]*2
    all_edge=[]; summaries={};max_residual=D(0)
    for (seed,name),grid in sorted(groups.items()):
        pitch=128 if name=='regional256' else 1
        edges=[]
        for (x,z),a in sorted(grid.items()):
            for u,v in [(x+pitch,z),(x,z+pitch)]:
                if (u,v) not in grid:continue
                b=grid[u,v]
                dif=lambda key:value(b,key)-value(a,key)
                G0=abs(dif('legacyGrid'));G1=abs(dif('candidateGrid'))
                H0=abs(dif('legacyH0'));H1=abs(dif('candidateH0'))
                R0=abs(dif('legacyRaw'));R1=abs(dif('candidateRaw'))
                s0=secant(value(a,'legacyGrid'),value(b,'legacyGrid'),value(a,'legacyH0'),value(b,'legacyH0'))
                s1=secant(value(a,'candidateGrid'),value(b,'candidateGrid'),value(a,'candidateH0'),value(b,'candidateH0'))
                delta=H1-H0
                # Ordered decomposition: change rise at old slope, then
                # change slope at the new rise. Symmetric allocates interaction.
                old_geom=(G1-G0)*s0;new_map=G1*(s1-s0)
                sym_geom=(G1-G0)*(s0+s1)/2;sym_map=(s1-s0)*(G0+G1)/2
                e1=delta-old_geom-new_map;e2=delta-sym_geom-sym_map
                assert abs(e1)<=EPS and abs(e2)<=EPS,(name,x,z,e1,e2)
                max_residual=max(max_residual,abs(e1),abs(e2))
                hill=dif('legacyHill');direct=-hill/4;actual=dif('candidateRaw')-dif('legacyRaw')
                a0=math.degrees(math.atan(f(H0)/pitch));a1=math.degrees(math.atan(f(H1)/pitch))
                e=[seed,name,pitch,x,z,u,v,R0,R1,G0,G1,H0,H1,s0,s1,old_geom,new_map,sym_geom,sym_map,delta,e1,e2,hill,direct,actual,actual-direct,a0,a1]
                edges.append(dict(zip(HEAD,e)));all_edge.append(e)
        assert len(edges)==(144 if pitch==128 else 84)
        def values(k):return [r[k] for r in edges]
        def sign_counts(a,b):
            pairs=list(zip(values(a),values(b)))
            return {'up':sum(y-x>D('1e-12') for x,y in pairs),'down':sum(x-y>D('1e-12') for x,y in pairs),
                    'same':sum(abs(x-y)<=D('1e-12') for x,y in pairs)}
        delta=mean(values('riseDelta'));symmetric_map=mean(values('symmetricC1Term'))
        rises={name_:tidy(mean(values(name_))) for name_ in ['legacyRawRise','candidateRawRise','legacyGridRise','candidateGridRise','legacyH0Rise','candidateH0Rise','oldSecant','newSecant','orderedGridTerm','orderedC1Term','symmetricGridTerm','symmetricC1Term','riseDelta']}
        summary={'edgeCount':len(edges),'pitch':pitch,'means':rises,
                 'meanGridRiseChangePct':f((mean(values('candidateGridRise'))/mean(values('legacyGridRise'))-1)*100),
                 'meanH0RiseChangePct':f((mean(values('candidateH0Rise'))/mean(values('legacyH0Rise'))-1)*100),
                 'rawChangeCounts':sign_counts('legacyRawRise','candidateRawRise'),'gridChangeCounts':sign_counts('legacyGridRise','candidateGridRise'),
                 'h0ChangeCounts':sign_counts('legacyH0Rise','candidateH0Rise'),
                 'meanSecantChange':f(mean(values('newSecant'))-mean(values('oldSecant'))),
                 'symmetricMappingShareOfSignedMeanNet':None if abs(delta)<D('1e-12') else f(symmetric_map/delta),
                 'meanAbsRawHillGradient':f(mean([abs(v) for v in values('legacyHillRawRise')])),
                 'meanAbsDirectRawHillEdgeChange':f(mean([abs(v) for v in values('directHillSignedEdgeDelta')])),
                 'maxAbsDirectRawHillResidual':f(max(abs(v) for v in values('directHillResidual'))),
                 'oldP95AxisSlopeDegrees':quantile(values('legacySlopeDeg'),.95),'newP95AxisSlopeDegrees':quantile(values('candidateSlopeDeg'),.95)}
        summaries[f'{seed}/{name}']=summary
    assert len(all_edge)==792
    # Newly executed same-engine samples provide exact decomposition of the
    # local raw edge terms. Exclude from direct-effect oracle any visible
    # volcano, cap or coastline feedback (do not claim no real water).
    replay_rows=list(csv.DictReader(replay.open(),delimiter='\t'));assert len(replay_rows)==98
    rgr=defaultdict(dict);source_terms={}
    for r in replay_rows:
        key=(int(r['seed']),r['site'])
        p=(int(value(r,'x')),int(value(r,'z')))
        assert p in groups[key];rgr[key][p]=r
        for k in ('legacyHill','candidateHill','legacyRaw','candidateRaw','legacyGrid','candidateGrid','legacyH0','candidateH0'):
            assert value(r,k)==value(groups[key][p],k)
    for key,grid in rgr.items():
        assert len(grid)==49
        geom_values={n:[] for n in TERM_NAMES};raw_delta=[];oracle_res=[];eligible=0;oracle_ulps=[]
        for (x,z),a in sorted(grid.items()):
            for p in ((x+1,z),(x,z+1)):
                if p not in grid:continue
                b=grid[p]
                dif=lambda k:value(b,k)-value(a,k)
                for n in TERM_NAMES:geom_values[n].append(dif(n))
                raw_delta.append(dif('legacyRaw'))
                ok=all(value(r,n)==0 for r in (a,b) for n in ('legacyHotspot','legacyArc','legacyCore','candidateHotspot','candidateArc','candidateCore'))
                ok=ok and all(value(r,'legacyRaw')==value(r,'legacyCenter') and value(r,'candidateRaw')==value(r,'candidateCenter')
                              and value(r,'legacyCoastRelief')==value(r,'candidateCoastRelief') for r in (a,b))
                if not ok:continue
                expected=-dif('legacyHill')/4
                realized=dif('candidateRaw')-dif('legacyRaw')
                err=abs(realized-expected)
                ulps=sum(D.from_float(math.ulp(float(value(r,k)))) for r in (a,b) for k in ('legacyRaw','candidateRaw','legacyIso','legacyHill'))
                assert err<=64*ulps,(key,x,z,'raw direct residual',err,ulps)
                oracle_res.append(err);oracle_ulps.append(err/ulps);eligible+=1
        assert len(raw_delta)==84 and eligible>0
        geom_rms={k:f(rms(a)) for k,a in geom_values.items()}
        # RMS comparisons are diagnostics of gradients, not independent
        # additive variance attribution (geologic terms are correlated).
        source_terms[f'{key[0]}/{key[1]}']={'rawEdgeCount':84,'cleanDirectOracleEdges':eligible,
            'maxDirectRawEdgeResidual':f(max(oracle_res)),'maxResidualOverSumEndpointUlps':f(max(oracle_ulps)),
            'legacyRawSignedEdgeRms':f(rms(raw_delta)),'termSignedEdgeRms':geom_rms,
            'hillTermRmsOverRawSlopeRms':f(rms(geom_values['legacyHill'])/rms(raw_delta))}
    result={'frozenB2bSha':actual_sha(b2b),'newReplaySha':actual_sha(replay),'actualPriorColumns':492,
            'actualNewReplayColumns':98,'actualAxisEdges':792,'independentC1ValueChecks':model_checks,
            'maxC1ValueAbsoluteErrorBlocks':tidy(max_map_err),'maxC1ValueErrorUlps':tidy(max_map_ulp),
            'maxExactAttributionResidual':tidy(max_residual),'groups':summaries,'newSourceGradientEvidence':source_terms}
    out.mkdir(exist_ok=True)
    with (out/'edge-attribution.tsv').open('w',encoding='utf-8',newline='') as fobj:
        w=csv.writer(fobj,delimiter='\t',lineterminator='\n');w.writerow(HEAD)
        for row in all_edge:w.writerow([tidy(v) if isinstance(v,D) else v for v in row])
    (out/'attribution.json').write_text(json.dumps(result,indent=2,sort_keys=True,ensure_ascii=False)+'\n',encoding='utf-8')
    print('B2C_ATTRIBUTION_PASS columns=492 newReplay=98 edges=792 C1ValueChecks='+str(model_checks)+' maxAttributionResidual='+tidy(max_residual))
if __name__=='__main__':
    if len(sys.argv)!=4:raise SystemExit('usage: attribute.py frozenB2bTSV actualReplayTSV outputDir')
    main(*map(Path,sys.argv[1:]))
