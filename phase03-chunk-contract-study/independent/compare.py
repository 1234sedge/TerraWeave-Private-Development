"""Independent raster oracle vs frozen author's chunk-indexed actual TSV."""
import csv,hashlib,json,math,sys
from pathlib import Path
d=Path(__file__).parent; o=d/'evidence/oracle.tsv'; cand=Path(sys.argv[1])
key=lambda r,fx,fz:(r['seed'],r['rules'],r[fx],r[fz])
rows=list(csv.DictReader(o.open(),delimiter='\t'))
baseline={key(r,'x','z'):r for r in rows[:-2]}
assert len(baseline)==4096
mapping={'identity':'identity','seed':'seed','dimension':'dimension','rules':'rules','profile':'profileVersion',
 'min':'minY','max':'maxYExclusive','sea':'seaReferenceY','producer':'producerVersion','epoch':'epoch',
 'x':'absoluteX','z':'absoluteZ','cx':'chunkX','cz':'chunkZ','lx':'localX','lz':'localZ',
 'status':'H0Status','macro':'macroYHex','h0':'H0YHex','first':'firstFreeSolidBoundary','highest':'highestSolidCandidate',
 'water':'actualWater','waterHead':'waterHead','material':'actualMaterial'}
seen=set(); checks=0
for r in csv.DictReader(cand.open(),delimiter='\t'):
 k=key(r,'absoluteX','absoluteZ'); assert k in baseline and k not in seen,k;seen.add(k); q=baseline[k]
 for a,b in mapping.items():
  assert q[a]==r[b],(k,a,q[a],r[b]);checks+=1
 for v,w in {'macroStage':'MACRO_HEIGHT_GRID4','macroVersion':'fluxdetail-macro-grid4-v1','H0Stage':'RESEARCH_INITIAL_SURFACE_H0','waterCount':'NA','highestWater':'NA','MCHeightmap':'UNVERIFIED','placement':'HOLD'}.items():
  assert r[v]==w,(v,r[v]);checks+=1
assert seen==set(baseline)
print(json.dumps({'rows':len(seen),'fieldChecks':checks,'macroStageDistinct':sorted({r['macroStage'] for r in csv.DictReader(cand.open(),delimiter='\t')}),'shaOracle':hashlib.sha256(o.read_bytes()).hexdigest(),'shaCandidate':hashlib.sha256(cand.read_bytes()).hexdigest()},indent=2))
