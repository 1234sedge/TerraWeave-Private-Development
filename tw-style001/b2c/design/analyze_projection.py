#!/usr/bin/env python3
"""Trace-based ablation screen. No generated candidate: excludes nonlinear branches."""
from pathlib import Path
import csv,collections,math,json,hashlib
root=Path(__file__).parent
rows=list(csv.DictReader((root/'regional-survey.tsv').open(),delimiter='\t'))
q=112/252
def h0(h):
 if h<=160:return h
 u=h-63.;t0=97.;w=64.
 if u<t0+w:
  t=(u-t0)/w;g=t0+w*(t-(1.-q)*t*t*t*(1.-.5*t))
 else:g=t0+.5*w+q*(u-t0-.5*w)
 return 63.+g
def quant(v,p):
 s=sorted(v);i=(len(s)-1)*p;lo=math.floor(i);hi=math.ceil(i);return s[lo]+(s[hi]-s[lo])*(i-lo)
def slope(a,b,d):return math.degrees(math.atan(abs(a-b)/d))
groups=collections.defaultdict(dict)
for r in rows:
 key=(r['seed'],r['group']);c=(int(r['x']),int(r['z']))
 if r['status']!='RESOLVED':groups[key][c]=(None,'UNKNOWN');continue
 d={n:float.fromhex(r[n]) for n in ['macroY','H0','regionalDetail','coastCrust','coastGate','base','tect','hotspot','arc','core','uncapped','gridY']}
 assert h0(d['macroY']).hex()==d['H0'].hex(),('old formula bit mismatch',r)
 # Project exact existing additive field scaling, but no real new query:
 # all three volcano terms zero, old coast zero, post-scale coast gate provably zero, neither cap active.
 pRaw=(d['base']+d['tect'])+0.75*d['regionalDetail']
 reasons=[]
 if not (d['hotspot']==d['arc']==d['core']==0):reasons.append('volcano')
 if d['coastGate']!=0 or (abs((pRaw-63)/30)<1 and abs((d['coastCrust']-.55)/.42)<1):reasons.append('coast')
 if not (-36<=d['uncapped']<=372 and -36<=pRaw<=372):reasons.append('cap')
 if d['macroY']!=d['uncapped']:reasons.append('cap-old')
 if not reasons:
  assert ((d['base']+d['tect'])+d['regionalDetail']).hex()==d['macroY'].hex(),('geometry arithmetic',r)
 groups[key][c]=(dict(d,projectedRaw=pRaw,projectedH0=h0(pRaw)),','.join(reasons) or 'ELIGIBLE')
out={}
for key,pts in groups.items():
 step=128 if key[1]=='regional' else 2
 ok=[v for v,s in pts.values() if s=='ELIGIBLE'];reasons=collections.Counter(s for v,s in pts.values())
 totalEdges=eligibleEdges=0;la=[];lb=[];ra=[];rb=[]
 for (x,z),(v,s) in pts.items():
  for k in ((x+step,z),(x,z+step)):
   if k not in pts:continue
   totalEdges+=1
   u,t=pts[k]
   if s!='ELIGIBLE' or t!='ELIGIBLE':continue
   eligibleEdges+=1
   la.append(slope(v['H0'],u['H0'],step));lb.append(slope(v['projectedH0'],u['projectedH0'],step))
   ra.append(slope(v['macroY'],u['macroY'],step));rb.append(slope(v['projectedRaw'],u['projectedRaw'],step))
 rec={'points':len(pts),'eligiblePoints':len(ok),'reasons':dict(reasons),'edges':totalEdges,'eligibleEdges':eligibleEdges,'eligibleFraction':eligibleEdges/totalEdges,'regionalDetailRange':[min(v['regionalDetail'] for v,s in pts.values() if v),max(v['regionalDetail'] for v,s in pts.values() if v)]}
 if la:
  rec.update(dict(oldP95=quant(la,.95),projectedP95=quant(lb,.95),relativeP95Reduction=(quant(la,.95)-quant(lb,.95))/quant(la,.95),oldMedian=quant(la,.5),projectedMedian=quant(lb,.5),oldRawP95=quant(ra,.95),projectedRawP95=quant(rb,.95),increasedEdges=sum(y>x+1e-12 for x,y in zip(la,lb)),decreasedEdges=sum(y<x-1e-12 for x,y in zip(la,lb)),maxSlopeIncrease=max(y-x for x,y in zip(la,lb)),maxSlopeDecrease=max(x-y for x,y in zip(la,lb))))
  rec['screenPass']=rec['eligibleFraction']>=.8 and rec['relativeP95Reduction']>=.05 and rec['projectedMedian']<=1.02*rec['oldMedian']
 else:rec['screenPass']=False
 out['/'.join(key)]=rec
report={'status':'DIAGNOSTIC_PROJECTION_NOT_REAL_CANDIDATE','rule':'all four fixed groups eligible edges >=80%, p95 reduction >=5%, median not worsen >2%; no source edits; no sample replacement','inputSHA256':hashlib.sha256((root/'regional-survey.tsv').read_bytes()).hexdigest(),'groups':out,'decision':'CANDIDATE_WARRANTED_ONLY_IF_AUTHORIZED' if all(x['screenPass'] for x in out.values()) else 'HOLD_DO_NOT_IMPLEMENT'}
(root/'REGIONAL-SCREEN.json').write_text(json.dumps(report,indent=2,sort_keys=True)+'\n')
print(json.dumps(report,indent=2,sort_keys=True))
