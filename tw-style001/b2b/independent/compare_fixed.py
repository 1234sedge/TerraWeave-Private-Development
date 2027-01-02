import json,csv,hashlib
from pathlib import Path
r=Path(__file__).parent
base=r.parents[2]/'pilot-root/payload/fixtures'
h=lambda x:float.fromhex(x)
read=lambda p:list(csv.DictReader(open(p),delimiter='\t'))
a=read(r/'evidence/initial-forward.tsv');summary=a.pop()['tag']
old={(x['seed'],h(x['x']),h(x['z'])):x for x in a}
fixed=raw=grid=0
for p in [r.parent.parent/'b2a/independent/evidence/baseline.tsv',r.parent.parent/'b2a/independent/evidence/coast-search.tsv']:
 for x in read(p):
  n=old[(x['seed'],h(x['x']),h(x['z']))]
  assert h(n['oldRaw']).hex()==h(x['raw']).hex()
  assert h(n['oldGrid']).hex()==h(x['grid']).hex()
  assert h(n['oldCenter']).hex()==h(x['centerY']).hex()
  assert h(n['oldHill']).hex()==h(x['hillRelief']).hex()
  assert n['mode']==x['mode']
  fixed+=5
for x in read(base/'macro-grid-native.tsv'):
 if x['seed'] not in ('6542668978087074185','42'):continue
 if (x['seed'],h(x['Xworld']),h(x['Zworld'])) not in old:continue
 n=old[(x['seed'],h(x['Xworld']),h(x['Zworld']))]
 assert h(n['oldRaw']).hex()==h(x['rawMacroY']).hex()
 assert h(n['oldGrid']).hex()==h(x['publicMacroY']).hex()
 assert n['mode']==x['mode'];grid+=3
for x in read(base/'volcanic-visible-native.tsv'):
 if x['seed'] not in ('6542668978087074185','42'):continue
 n=old[(x['seed'],h(x['Xworld']),h(x['Zworld']))]
 assert h(n['oldRaw']).hex()==h(x['finalMacroObserved']).hex()
 assert h(n['oldCenter']).hex()==h(x['guardedQueryRawY']).hex()
 assert h(n['oldCore']).hex()==h(x['coreDelta']).hex();raw+=3
strata={}
for x in a:
 b=strata.setdefault(x['seed'],dict(n=0,hill=0,raw=0,grid=0,grid_delta_min=1e9,grid_delta_max=-1e9,raw_cross_datum=0,grid_cross_datum=0,core_change=0))
 b['n']+=1;delta=h(x['newGrid'])-h(x['oldGrid'])
 b['hill']+=h(x['oldHill'])!=h(x['newHill']);b['raw']+=h(x['oldRaw'])!=h(x['newRaw']);b['grid']+=delta!=0
 b['grid_delta_min']=min(b['grid_delta_min'],delta);b['grid_delta_max']=max(b['grid_delta_max'],delta)
 b['raw_cross_datum']+=(h(x['oldRaw'])>63)!=(h(x['newRaw'])>63)
 b['grid_cross_datum']+=(h(x['oldGrid'])>63)!=(h(x['newGrid'])>63)
 b['core_change']+=h(x['oldCore'])!=h(x['newCore'])
print(json.dumps(dict(points=len(a),old_B2a_fields_exact=fixed,old_native_grid_fields_exact=grid,old_native_visible_fields_exact=raw,strata=strata,summary=summary),indent=2))
