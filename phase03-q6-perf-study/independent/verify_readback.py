"""Compare actual canonical benchmark readback to pre-existing independent I2 true oracle."""
import csv,hashlib,json,sys
from pathlib import Path
p=Path(sys.argv[1]);o=Path('phase03-chunk-contract-study/independent/evidence/oracle.tsv')
r=list(csv.DictReader(p.open(),delimiter='\t'))
old={ (x['x'],x['z']):x for x in csv.DictReader(o.open(),delimiter='\t') if x['seed']=='6542668978087074185' and x['rules']=='reference'}
assert len(r)==len(old)==1024
fields={'identity':'identity','seed':'seed','dimension':'dimension','rules':'rules','profile':'profile','minY':'min','maxYExclusive':'max','seaReferenceY':'sea','producerVersion':'producer','epoch':'epoch','x':'x','z':'z','macroHex':'macro','H0Status':'status','H0Hex':'h0','firstFreeSolid':'first','highestSolid':'highest','actualWater':'water','waterHead':'waterHead'}
seen=set();checks=0
for x in r:
 k=x['x'],x['z'];assert k in old and k not in seen;seen.add(k);q=old[k]
 for a,b in fields.items():assert x[a]==q[b],(k,a,x[a],q[b]);checks+=1
 for a,b in {'macroStage':'MACRO_HEIGHT_GRID4','macroVersion':'fluxdetail-macro-grid4-v1','H0Stage':'RESEARCH_INITIAL_SURFACE_H0','waterCount':'NA'}.items():assert x[a]==b;checks+=1
 xval,zval=map(int,k);mode=['ALIGNED_EXACT','LINEAR_X','LINEAR_Z','BILINEAR'][(xval%2)+2*(zval%2)]
 assert x['macroMode']==mode;checks+=1
assert seen==set(old)
print(json.dumps({'actual_rows':len(r),'field_checks':checks,'sha_readback':hashlib.sha256(p.read_bytes()).hexdigest(),'sha_existing_independent_I2':hashlib.sha256(o.read_bytes()).hexdigest()},indent=2))
