# Independent vectorized reference on serialized actual H0, not author algorithm.
import csv, math, json, hashlib
from collections import deque
from fractions import Fraction
from pathlib import Path
import numpy as np
from numpy.lib.stride_tricks import sliding_window_view
D=Path(__file__).parent;E=D/'evidence'
CONFIG={'6542668978087074185':(20416,9152),'42':(-9328,-6240)}
SIZES={16:1,32:2,64:4,128:7}
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def coverage(mask,k,values,n=128):
    if not mask.any():return 0,0,0,None
    # Independent direct clipped rectangle paint. No author difference array.
    cover=np.zeros((n,n),np.bool_)
    for z,x in zip(*np.nonzero(mask)):cover[z:z+k,x:x+k]=True
    seen=set();sizes=[];rels=[]
    # D4 DFS stack, row-major first component wins on equal count.
    for z,x in zip(*np.nonzero(cover)):
        p=int(z),int(x)
        if p in seen:continue
        seen.add(p);a=[p];count=0;lo=float('inf');hi=-float('inf')
        while a:
            y,x=a.pop();count+=1;v=float(values[y,x]);lo=min(lo,v);hi=max(hi,v)
            for q in ((y-1,x),(y+1,x),(y,x-1),(y,x+1)):
                if 0<=q[0]<n and 0<=q[1]<n and cover[q] and q not in seen:seen.add(q);a.append(q)
        sizes.append(count);rels.append(hi-lo)
    assert sum(sizes)==int(cover.sum())
    ix=sizes.index(max(sizes))
    return len(seen),sizes[ix],len(sizes),rels[ix]
def calc(h,q):
    for k,t in SIZES.items():
        # Independent separable reductions of genuine one-block raster; every origin included.
        lo=sliding_window_view(h,k,axis=1).min(axis=-1);hi=sliding_window_view(h,k,axis=1).max(axis=-1)
        lo=sliding_window_view(lo,k,axis=0).min(axis=-1);hi=sliding_window_view(hi,k,axis=0).max(axis=-1)
        qlo=sliding_window_view(q,k,axis=1).min(axis=-1);qhi=sliding_window_view(q,k,axis=1).max(axis=-1)
        qlo=sliding_window_view(qlo,k,axis=0).min(axis=-1);qhi=sliding_window_view(qhi,k,axis=0).max(axis=-1)
        rel=hi-lo; qrel=qhi-qlo
        good=rel<=t; goodq=qrel<=t
        # Exact Fraction comparison for every cell whose difference rounds to the threshold.
        for z,x in zip(*np.nonzero(rel==t)):
            good[z,x]=Fraction.from_float(float(hi[z,x]))-Fraction.from_float(float(lo[z,x]))<=t
        assert good.shape==(129-k,129-k)
        yield k,t,lo,hi,qlo,qhi,rel,qrel,good,goodq
if __name__=='__main__':
    import sys
    src=Path(sys.argv[1]);A=src.parent
    assert digest(src)==sys.argv[2], "fixed candidate table"
    data=list(csv.DictReader(src.open(),delimiter='\t'));assert len(data)==32768
    rows={(r['seed'],int(r['x']),int(r['z'])):r for r in data};assert len(rows)==32768
    srcold=D.parent.parent/'pilot-root/clean/s1b1-evidence/actual-h0-research.tsv'
    assert digest(srcold)=='ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650'
    old=0;unique=set()
    for r in csv.DictReader(srcold.open(),delimiter='\t'):
        key=r['seed'],int(r['x']),int(r['z'])
        if key not in rows:continue
        a=rows[key]
        assert a['macroYHex']==r['macroY'] and a['macroMode']==r['macroMode'] and a['H0Hex']==r['h0Y'] and a['firstFreeSolidBoundary']==r['firstAirAboveSolidY'] and a['rules']==r['rules'] and a['identity']==r['identity'] and a['producerVersion']==r['producerVersion']
        old+=1;unique.add(key)
    assert old==6144 and len(unique)==5888
    h6=D.parent.parent/'phase03-h6-join-study/independent/evidence/ea-forward/original.tsv'
    assert digest(h6)=='909b01d0003c292cf94f6154fdb86fc9cf3acd2f99744f3ae814cd8eea0839b4'
    shared=0
    for r in csv.DictReader(h6.open(),delimiter='\t'):
        key=r['seed'],int(r['x']),int(r['z'])
        if key not in rows:continue
        assert rows[key]['H0Hex']==r['bed'];shared+=1
    assert shared==512
    oldanchors=list(csv.DictReader((E/'anchors.tsv').open(),delimiter='\t'))
    for r in oldanchors:
        a=rows[(r['seed'],int(r['x']),int(r['z']))]
        assert a['macroYHex']==r['macro'] and a['macroMode']==r['macroMode'] and a['H0Hex']==r['H0'] and a['firstFreeSolidBoundary']==r['firstFree']
    print('old frozen rows',old,'unique',len(unique),'H6 overlap',shared,'actual independent anchors',len(oldanchors))
    ms={(r['seed'],int(r['size'])):r for r in csv.DictReader((A/'metrics.tsv').open(),delimiter='\t')};assert len(ms)==8
    sq={(r['seed'],int(r['size']),int(r['x0']),int(r['z0'])):r for r in csv.DictReader((A/'all-square-anchors.tsv').open(),delimiter='\t')};assert len(sq)==52808
    sl={(r['seed'],r['basis']):r for r in csv.DictReader((A/'slopes.tsv').open(),delimiter='\t')};assert len(sl)==4
    prof={(r['seed'],r['axis'],int(r['index'])):r for r in csv.DictReader((A/'center-profiles.tsv').open(),delimiter='\t')};assert len(prof)==512
    oracle=[]
    compare_count=0
    for seed,(x0,z0) in CONFIG.items():
        h=np.empty((128,128),np.float64);q=np.empty((128,128),np.int64)
        for z in range(128):
            for x in range(128):
                r=rows[seed,x0+x,z0+z]
                assert r['identity']=='09-public-macro-map' and r['rules']=='reference' and r['H0Status']=='RESOLVED_H0' and r['continuousMetricStatus']==r['wholeMetricStatus']=='VALID' and r['actualWater']==r['actualMaterial']=='UNKNOWN' and r['status']=='FINITE_GEOMETRY_ONLY'
                assert r['producerVersion']=='s1b1-c1-sea-anchored-h0-v1|fluxdetail-macro-grid4-v1|identity=0x1.4p7|width=0x1.0p6|upper=0x1.3p8'
                h[z,x]=float.fromhex(r['H0Hex']);q[z,x]=math.ceil(h[z,x]);assert -64<q[z,x]<320 and q[z,x]==int(r['firstFreeSolidBoundary'])
        print(seed,'H0 range',h.min(),h.max(),'continuous relief',h.max()-h.min(),'integer',q.min(),q.max(),'relative plane below/equal/above',int((h<63).sum()),int((h==63).sum()),int((h>63).sum()))
        for k,t,lo,hi,qlo,qhi,rel,qrel,good,goodq in calc(h,q):
            n=good.shape[0];assert (good & ~goodq).sum()==0
            cp,bp=int(good.sum()),int(goodq.sum());a,b,c,r=coverage(good,k,h);a2,b2,c2,r2=coverage(goodq,k,q)
            m=ms[seed,k];fields={'reliefLimit':t,'totalAnchors':n*n,'contValid':n*n,'contUnknown':0,'contPass':cp,'contUnionCells':a,'contLargestD4':b,'contD4Components':c,'wholeValid':n*n,'wholeUnknown':0,'wholePass':bp,'wholeUnionCells':a2,'wholeLargestD4':b2,'wholeD4Components':c2,'bothPass':cp,'contOnlyKnown':0,'wholeOnlyKnown':bp-cp}
            for field,value in fields.items():assert int(m[field])==value,(seed,k,field,m[field],value)
            for field,value in [('contLargestComponentReliefHex',r),('wholeLargestComponentReliefHex',r2)]:
                assert (m[field]=='NA' if value is None else float.fromhex(m[field])==value)
            assert m['status']=='FINITE_GEOMETRY_ONLY'
            for z in range(n):
                for x in range(n):
                    v=sq[seed,k,x0+x,z0+z]
                    assert int(v['reliefLimit'])==t and float.fromhex(v['contMinHex'])==lo[z,x] and float.fromhex(v['contMaxHex'])==hi[z,x] and v['contStatus']==('PASS' if good[z,x] else 'FAIL')
                    assert int(v['wholeMin'])==qlo[z,x] and int(v['wholeMax'])==qhi[z,x] and v['wholeStatus']==('PASS' if goodq[z,x] else 'FAIL')
                    compare_count+=7
            rr={'seed':seed,'size':k,'threshold':t,'total':n*n,'continuousPass':cp,'integerPass':bp,'contOnly':0,'integerOnly':bp-cp,'contUnion':a,'contLargest':b,'contComponents':c,'reliefMin':float(rel.min()),'reliefMax':float(rel.max()),'integerReliefMin':int(qrel.min()),'integerReliefMax':int(qrel.max()),'contLargestRelief':r,'intUnion':a2,'intLargest':b2,'intComponents':c2,'intLargestRelief':r2}
            oracle.append(rr);print(rr)
        for mode,v in [('continuous',h),('whole',q)]:
            edges=np.sort(np.concatenate((np.abs(np.diff(v,axis=0)).ravel(),np.abs(np.diff(v,axis=1)).ravel())))
            assert len(edges)==32512
            p50=float(edges[math.ceil(len(edges)*.5)-1]);p95=float(edges[math.ceil(len(edges)*.95)-1]);m=float(edges[-1]);r=sl[seed,mode]
            assert int(r['validEdges'])==len(edges) and int(r['unknownEdges'])==0
            for key,x in [('P50',p50),('P95',p95),('Max',m)]:
                assert float.fromhex(r['delta'+key+'Hex'])==x and abs(float(r['angle'+key+'Deg'])-math.degrees(math.atan(x)))<1e-12
            print(seed,mode,'edges',len(edges),'delta p50/p95/max',p50,p95,m)
        for axis in ('X','Z'):
            for i in range(128):
                z,x=(64,i) if axis=='X' else (i,64)
                r=prof[seed,axis,i];assert (int(r['x']),int(r['z']))==(x0+x,z0+z) and float.fromhex(r['H0Hex'])==h[z,x] and int(r['firstFreeSolidBoundary'])==q[z,x]
    print('all square anchors',len(sq),'independent fields',compare_count,'all slope edges and center profiles exact')
    # Reference-only previous old highland 64 window: reused, not part of two 128 sample totals.
    high=[r for r in csv.DictReader(srcold.open(),delimiter='\t') if r['region']=='s1b1-gold-center64-p1']
    assert len(high)==4096
    hv=[float.fromhex(r['h0Y']) for r in high];iv=[int(r['firstAirAboveSolidY']) for r in high]
    print('old Gold summit64 continuous relief',max(hv)-min(hv),'whole',max(iv)-min(iv),'threshold4 NOT LOWLAND')
    (E/'independent-metrics.json').write_text(json.dumps(oracle,indent=2,ensure_ascii=False)+'\n')
