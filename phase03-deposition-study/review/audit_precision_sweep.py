#!/usr/bin/env python3
'''Independently audit *every* accepted small positive shift reported by the targeted sweep.
Measure per-leg actual increments (including exact emitted Tskin/C reconstruction),
not merely global residuals or claimant ledger fields. The threshold is a numerical
representability policy, not physical accuracy. Exit 1 for any accepted >1% leg error.
'''
from decimal import Decimal as D,localcontext
from pathlib import Path
import sys,json
from deposition_oracle import d,ground_h,TR,G,CL

def kv(xs):return dict(s.split('=',1) for s in xs)
bases={};grounds={};accepted={};sweeps={}
for line in Path(sys.argv[1]).read_text().splitlines():
 a=line.split('\t');k=a[0]
 if k=='BASE':bases[tuple(a[1:3])]=kv(a[3:])
 if k=='GROUND':grounds[tuple(a[1:3])]=kv(a[3:])
 if k=='ACCEPTED':accepted[tuple(a[1:4])]=kv(a[4:])
 if k=='SWEEP':sweeps[tuple(a[1:3])]=kv(a[3:])
if len(bases)!=6 or len(grounds)!=6 or len(sweeps)!=6:raise AssertionError('two real columns × three query anchors required')
threshold=D('.01');summary={};fail=[];rows=['site\tanchor\tcase\ttransfer_kg_m2\texpected_heat_Jm2\tleg\trealized\texpected\trelative_error'];overall={}
with localcontext() as ctx:
 ctx.prec=80
 for key,st in accepted.items():
  site,tag,label=key;a=bases[key[:2]];g=grounds[key[:2]];r=d(st['r']);oldL=d(a['suspendedLiquidKgM2']);ha=d(a['lowAirEnthalpyJm2']);S=d(g['waterKgM2']);hg=d(g['skinEnthalpyJm2']);ps=d(a['surfacePressurePa']);pm=d(a['representativeLowPressurePa']);T=d(a['lowAirK']);E=r*CL*(T-TR)
  newL=d(st['suspendedLiquidKgM2']);newS=d(st['receivingLiquidKgM2']);newHa=d(st['lowAirEnthalpyJm2']);newHg=d(st['receivingEnthalpyJm2']);newPs=d(st['surfacePressurePa']);newPm=d(st['representativeLowPressurePa']);newTs=d(st['receivingSkinK']);realHg=ground_h(newS,newTs)
  legs={'air_mass':(oldL-newL,r),'ground_mass':(newS-S,r),'air_H':(ha-newHa,E),'ground_H_stored':(newHg-hg,E),'ground_H_reconstructed':(realHg-hg,E),'p_s':(ps-newPs,G*r),'p_mid':(pm-newPm,G*r/2)}
  group=summary.setdefault(site+'/'+tag,dict(n=0,min_r=r,min_heat=E,worst_relative=D(0),worst_leg=None,worst_r=None));group['n']+=1;group['min_r']=min(group['min_r'],r);group['min_heat']=min(group['min_heat'],E)
  for k,(actual,expected) in legs.items():
   rel=abs(actual-expected)/expected;rows.append(f'{site}\t{tag}\t{label}\t{r}\t{E}\t{k}\t{actual}\t{expected}\t{rel}')
   if rel>group['worst_relative']:group.update(worst_relative=rel,worst_leg=k,worst_r=r)
   if rel>overall.get(k,{}).get('relative_error',D(-1)):overall[k]=dict(relative_error=rel,site=site,anchor=tag,r=r,actual=actual,expected=expected)
   if rel>threshold:fail.append(dict(site=site,anchor=tag,label=label,r=r,leg=k,relative_error=rel,actual=actual,expected=expected))
 for key,s in sweeps.items():
  desc='/'.join(key);n=int(s['ok']);actual=summary.get(desc,{}).get('n',0)
  if n!=actual:raise AssertionError('accepted coverage mismatch: '+desc)
  if actual<1:raise AssertionError('over-conservative no valid small positive shifts found: '+desc)
  print('SWEEP',desc,'requested=',int(s['ok'])+int(s['reject']),'accepted=',actual,'minR=',summary[desc]['min_r'],'maxRel=',summary[desc]['worst_relative'])
Path(sys.argv[2],'all_accepted_legs.tsv').write_text('\n'.join(rows)+'\n')
result=dict(accepted=len(accepted),legs=len(rows)-1,threshold=threshold,failed=len(fail),groups=summary,worst_by_leg=overall,violations=fail)
Path(sys.argv[2],'precision-summary.json').write_text(json.dumps(result,default=str,indent=2)+'\n');print(json.dumps({k:v for k,v in result.items() if k!='violations'},default=str,indent=2))
if fail:
 print('FIRST VIOLATION',json.dumps(fail[0],default=str));raise SystemExit(1)
