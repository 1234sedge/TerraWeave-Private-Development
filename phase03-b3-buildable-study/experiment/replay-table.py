"""Optional read-only actual-table replay, no Java/terrain re-sampling.
NumPy used only for exact archived grid window extrema, not a source algorithm.
Fraction checks exact represented endpoints; no epsilon.
"""
import argparse,csv,hashlib
from collections import deque
from fractions import Fraction
from pathlib import Path
import numpy as np

def check(x,msg):
    if not x: raise ValueError(msg)
def read(p):
    with p.open(encoding='utf8',newline='') as f:return list(csv.DictReader(f,delimiter='\t'))
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def exact(x):return Fraction.from_float(float(x))
def closehex(v,text):
    return (v is None and text=='NA') or (v is not None and float.fromhex(text)==float(v))
def qualification(a,size,limit):
    views=np.lib.stride_tricks.sliding_window_view(a,(size,size))
    valid=np.isfinite(views).all(axis=(-1,-2))
    lo=np.min(views,axis=(-1,-2));hi=np.max(views,axis=(-1,-2))
    result=np.zeros(valid.shape,dtype=bool)
    for iz,ix in zip(*np.where(valid)):
        result[iz,ix]=exact(hi[iz,ix])-exact(lo[iz,ix])<=limit
    return valid,lo,hi,result
def union(a,passmask,size):
    d=np.zeros((a.shape[0]+1,a.shape[1]+1),dtype=np.int32)
    z,x=np.where(passmask)
    np.add.at(d,(z,x),1);np.add.at(d,(z+size,x),-1);np.add.at(d,(z,x+size),-1);np.add.at(d,(z+size,x+size),1)
    mask=d.cumsum(0).cumsum(1)[:-1,:-1]>0
    visited=set();largest=components=0;spread=None
    H,W=mask.shape
    for z,x in np.ndindex(mask.shape):
        if not mask[z,x] or (z,x) in visited:continue
        components+=1;todo=deque([(z,x)]);visited.add((z,x));count=0;mi=ma=float(a[z,x])
        while todo:
            zz,xx=todo.popleft();v=float(a[zz,xx]);mi=min(mi,v);ma=max(ma,v);count+=1
            for j,k in ((zz-1,xx),(zz+1,xx),(zz,xx-1),(zz,xx+1)):
                if 0<=j<H and 0<=k<W and mask[j,k] and (j,k) not in visited:
                    visited.add((j,k));todo.append((j,k))
        if count>largest:largest=count;spread=ma-mi
    return int(mask.sum()),largest,components,spread
def grid(rows,start,extent):
    cx,cz=start;a=np.full((extent,extent),np.nan);b=a.copy();seen=set()
    for r in rows:
        x,z=int(r['x']),int(r['z']);ix,iz=x-cx,z-cz
        check(0<=ix<extent and 0<=iz<extent and (x,z) not in seen,'duplicate/missing/outside column');seen.add((x,z))
        if r['continuousMetricStatus']=='VALID':a[iz,ix]=float.fromhex(r['H0Hex'])
        if r['wholeMetricStatus']=='VALID':b[iz,ix]=int(r['firstFreeSolidBoundary'])
        check(r['actualWater']=='UNKNOWN' and r['actualMaterial']=='UNKNOWN','actual state promotion')
    check(len(seen)==extent**2,'incomplete actual domain')
    return a,b
def validate(path,order):
    check(sha(path/'actual-H0.tsv')=='bcc83d84fd2b7b802979b96364ff6cda09e34d0edabe8f2a16e4614700312c9c','fixed actual source digest')
    check(sha(path/'all-square-anchors.tsv')=='b48e7f798377e3ee3397884c66bf23196c18983713437da20b2a8290a8b00b03','fixed actual anchor digest')
    rows=read(path/'actual-H0.tsv');ar=read(path/'all-square-anchors.tsv');metrics=read(path/'metrics.tsv')
    if order=='reverse':rows.reverse();ar.reverse();metrics.reverse()
    rr={(r['seed'],int(r['size']),int(r['x0']),int(r['z0'])):r for r in ar}
    mt={(r['seed'],int(r['size'])):r for r in metrics}
    check(len(rows)==32768 and len(rr)==len(ar)==52808 and len(mt)==8,'frozen row counts')
    summary=[]
    for seed,start in [('6542668978087074185',(20416,9152)),('42',(-9328,-6240))]:
        a,b=grid([r for r in rows if r['seed']==seed],start,128)
        for size,limit in [(16,1),(32,2),(64,4),(128,7)]:
            c,lo,hi,cp=qualification(a,size,limit);w,lw,hw,wp=qualification(b,size,limit)
            check(not np.any(cp&w&~wp),'ceil reversed continuous pass')
            x0,z0=start
            for iz,ix in np.ndindex(c.shape):
                r=rr[(seed,size,x0+ix,z0+iz)]
                check(r['contStatus']==('PASS' if cp[iz,ix] else 'FAIL' if c[iz,ix] else 'UNKNOWN'),'cont predicate')
                check(r['wholeStatus']==('PASS' if wp[iz,ix] else 'FAIL' if w[iz,ix] else 'UNKNOWN'),'whole predicate')
                check(closehex(lo[iz,ix] if c[iz,ix] else None,r['contMinHex']) and closehex(hi[iz,ix] if c[iz,ix] else None,r['contMaxHex']),'raw square extrema')
                check(r['wholeMin']==(str(int(lw[iz,ix])) if w[iz,ix] else 'NA') and r['wholeMax']==(str(int(hw[iz,ix])) if w[iz,ix] else 'NA'),'whole square extrema')
            u=union(a,cp,size);v=union(b,wp,size);m=mt[(seed,size)]
            for prefix,valid,pas,un in [('cont',c,cp,u),('whole',w,wp,v)]:
                found=(int(valid.sum()),int((~valid).sum()),int(pas.sum()),*un[:3])
                given=tuple(int(m[prefix+k]) for k in ('Valid','Unknown','Pass','UnionCells','LargestD4','D4Components'))
                check(found==given,'full aggregate mismatch')
                check(closehex(un[3],m[prefix+'LargestComponentReliefHex']),'largest component relief')
            check(int((cp&wp).sum())==int(m['bothPass']) and int((cp&w&~wp).sum())==int(m['contOnlyKnown']) and int((wp&c&~cp).sum())==int(m['wholeOnlyKnown']),'disagreement counts')
            summary.append((seed,size,c.size,int(cp.sum()),u[0],u[1],int(wp.sum()),v[0],v[1]))
    for r in summary:print(*r,sep='\t')
    print('PASS archived fixed 32768 columns / 52808 anchors all extrema/status/union/D4 exact; no new sample')
if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('path',type=Path);p.add_argument('order',choices=['forward','reverse']);a=p.parse_args();validate(a.path,a.order)
