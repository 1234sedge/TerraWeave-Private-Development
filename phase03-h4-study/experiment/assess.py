"""Feasibility only: exact rational fixed-budget diagnostic, no H4 rule."""
from pathlib import Path
from fractions import Fraction
import csv,hashlib,json,sys,collections,math
src,lat,out=map(Path,sys.argv[1:])
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
assert sha(src)=='f6d3eca6705ccad69ca936abe2fc1d505d3523c897f2182ced206bc7e0050392'
assert sha(lat)=='986dff83c66a0d70a62b14060822dda551ff663f5b7ee8d208427bb7dd12ec59'
a=list(csv.DictReader(src.open(),delimiter='\t'));b=list(csv.DictReader(lat.open(),delimiter='\t'))
assert len(a)==len(b)==706
h3={(r['seed'],r['x'],r['z']):r for r in a};weights={(r['seed'],r['x'],r['z']):r for r in b}
assert len(h3)==len(weights)==706 and h3.keys()==weights.keys()
groups=collections.defaultdict(list)
for k,r in weights.items():
    assert r['window']==h3[k]['window'] and h3[k]['actualWater']=='UNKNOWN'
    groups[(r['seed'],r['window'])].append(k)
def f(r,n):return float.fromhex(r[n])
def bounds(vals):return [min(vals),max(vals)]
results={}
alloc_rows=[]
for (seed,name),ks in sorted(groups.items()):
    ks=sorted(ks,key=lambda k:(int(k[2]),int(k[1])))
    ix=[Fraction.from_float(f(weights[k],'precipitationIndexDimensionless')) for k in ks]
    source=sum(int(h3[k]['suppliedQ']) for k in ks);loss=sum(int(h3[k]['lossQ']) for k in ks)
    assert source==4*len(ks) and loss==len(ks)
    total=sum(ix)
    assert total>0
    quota=[source*w/total for w in ix]
    floor=[q.numerator//q.denominator for q in quota]
    # Largest remainder is mathematical illustration at the EXISTING
    # budget/resolution only. It is not a proposed H4 production rule.
    left=source-sum(floor)
    ranked=sorted(range(len(ks)),key=lambda i:(-(quota[i]-floor[i]),int(ks[i][2]),int(ks[i][1])))
    allocated=floor.copy()
    for i in ranked[:left]:allocated[i]+=1
    assert sum(allocated)==source and all(x>=0 for x in allocated)
    # Repeat exact allocation using reversed enumeration and absolute coordinate tie order.
    backwards=list(reversed(ks))
    revweight=[Fraction.from_float(f(weights[k],'precipitationIndexDimensionless')) for k in backwards]
    rq=[source*w/sum(revweight) for w in revweight];rf=[q.numerator//q.denominator for q in rq]
    rr=sorted(range(len(backwards)),key=lambda i:(-(rq[i]-rf[i]),int(backwards[i][2]),int(backwards[i][1])))
    for i in rr[:source-sum(rf)]:rf[i]+=1
    assert dict(zip(ks,allocated))==dict(zip(backwards,rf))
    inds=[float(w) for w in ix];g=[f(weights[k],'geographicLatitudeFraction') for k in ks]
    wx=[f(weights[k],'zonalUpwindX') for k in ks];wz=[f(weights[k],'zonalUpwindZ') for k in ks]
    parent=sorted({(int(weights[k]['windParentX']),int(weights[k]['windParentZ'])) for k in ks})
    changed=sum(v!=int(h3[k]['suppliedQ']) for k,v in zip(ks,allocated))
    results[seed+'/'+name]={
      'columns':len(ks),'fixedAssumedBudgetQuanta':source,'fixedAssumedLocalLossQuanta':loss,
      'dimensionlessIndexRange':bounds(inds),'indexRelativeSpanPct':float((max(ix)-min(ix))/(total/len(ix))*100),
      'latitudeDegreesRangeModel':[min(g)*90,max(g)*90],
      'zonalUpwindXRange':bounds(wx),'zonalUpwindZRange':bounds(wz),'terrainAwareWindParentCells':parent,
      'idealRelativeQuotaRangeQuanta':bounds([float(x) for x in quota]),
      'allocatedQuantaRange':bounds(allocated),'allocatedTotalQuanta':sum(allocated),
      'changedSupplyColumns':changed,'resultIdenticalToH3':changed==0,
      'terminalHoldingWouldRemainExactIfInputSame':changed==0}
    for k,p,q in zip(ks,allocated,quota):alloc_rows.append([K for K in (*k,str(int(h3[k]['suppliedQ'])),str(p),str(float(q)))])
out.mkdir(exist_ok=True)
(out/'feasibility.json').write_text(json.dumps({'H3_actual_sha':sha(src),'existing_index_sha':sha(lat),'decision':'HOLD_NO_NEW_RULE','groups':results},indent=2,sort_keys=True)+'\n')
with (out/'allocation-diagnostic.tsv').open('w',newline='') as file:
    w=csv.writer(file,delimiter='\t',lineterminator='\n');w.writerow(['seed','x','z','originalH3Quanta','diagnosticAllocatedQuanta','idealQuota']);w.writerows(alloc_rows)
print(json.dumps(results,sort_keys=True,indent=2))
