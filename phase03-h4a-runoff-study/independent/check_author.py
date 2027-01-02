from fractions import Fraction as F
from calendar import monthrange
from pathlib import Path
import csv,json,sys,collections
p=Path(sys.argv[1]);v=list(csv.DictReader((p/'controlled-arithmetic.tsv').open(),delimiter='\t'));w=list(csv.DictReader((p/'two-month-witness.tsv').open(),delimiter='\t'))
b=collections.defaultdict(list);checks=0
for r in v:
 y,m=map(int,r['GregorianMonth'].split('-'));days=monthrange(y,m)[1];s=F(r['metresPerBlock']);rate=F(r['controlledRateMPerDay']);a=s*s;c=s**3;quantum=c/256;depth=rate*days;volume=a*depth;q=volume//quantum;quantized=q*quantum;remain=volume-quantized
 fields={'days':days,'conditionalAreaM2':a,'monthDepthM':depth,'physicalM3':volume,'worldCubeDenominatorM3':c,'quantumM3':quantum,'potentialWholeQuanta':q,'quantizedM3':quantized,'unassignedSubquantumM3':remain}
 for k,x in fields.items():assert F(r[k])==x,(k,r[k],x);checks+=1
 assert r['sourceMode']=='CONTROLLED_ARITHMETIC' and r['actualRunoff']=='UNKNOWN' and r['publication']=='NO_H3_SUPPLY'
 assert 0<=remain<quantum
 b[(r['seed'],r['scenario'])].append(r)
assert len(v)%4==0
blocks=[v[i:i+4] for i in range(0,len(v),4)]
assert len(b)==len(blocks), 'ambiguous duplicate scenario identifiers in author report'
standalone=collections.Counter(r['scenario'] for r in v)
assert len(standalone)==18 and set(standalone.values())=={4}
for rs in blocks:
 assert len({(r['seed'],r['scenario']) for r in rs})==1
 assert len(rs)==4 and len({(r['x'],r['z']) for r in rs})==4
 assert sum(int(r['potentialWholeQuanta']) for r in rs)<=2**63-1
 assert sum(F(r['physicalM3']) for r in rs)==sum(F(r['quantizedM3'])+F(r['unassignedSubquantumM3']) for r in rs)
pair_ids=collections.Counter()
for r in w:
 pair_ids.update((r['firstScenarioId'],r['secondScenarioId']))
 assert r['firstScenarioId']!=r['secondScenarioId'] and r['firstMonth'] in r['firstScenarioId'] and r['secondMonth'] in r['secondScenarioId']
 y,m=map(int,r['firstMonth'].split('-'));y2,m2=map(int,r['secondMonth'].split('-'))
 assert (y*12+m+1)==(y2*12+m2)
 assert int(r['firstDays'])==monthrange(y,m)[1] and int(r['secondDays'])==monthrange(y2,m2)[1]
 s=1 if r['scale']=='CONDITIONAL_ONE_METRE' else 22
 qv=F(s**3,256)
 expected_rate=F('0.0001') if s==1 else F('0.002')
 vol1=expected_rate*int(r['firstDays'])*s*s;vol2=expected_rate*int(r['secondDays'])*s*s
 expect={'firstM3':vol1,'secondM3':vol2,'firstResidualM3':vol1,'secondResidualM3':vol2,'quantumM3':qv,'worldCubeDenominatorM3':s**3,'potentialExtraQuantum':(vol1+vol2)//qv,'remainderM3':(vol1+vol2)%qv}
 assert vol1<qv and vol2<qv and (vol1+vol2)//qv==1
 for k,x in expect.items():assert F(r[k])==x,(k,r[k],x);checks+=1
 assert r['status']=='TEST_ONLY_NO_CARRY_ISSUED'
assert len(pair_ids)==8 and set(pair_ids.values())=={4} and not set(pair_ids)&set(standalone)
print(json.dumps({'distinct_witness_ids':len(pair_ids),'controlled_rows':len(v),'controlled_scenarios':len(blocks),'distinct_seed_scenario_ids':len(b),'same_cell_two_month_diagnostic_rows':len(w),'exact_fraction_fields':checks,'publication':'NO_ACTUAL_WATER_NO_CARRY'},indent=2))
