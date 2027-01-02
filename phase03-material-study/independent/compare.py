from pathlib import Path
import csv,sys,json,hashlib
d=Path(__file__).parent
oracle=d/'evidence/ea-forward.tsv'; candidate=Path(sys.argv[1])
key=lambda r:(r['seed'],r['rules'],r['x'],r['z'])
o={key(r):r for r in csv.DictReader(oracle.open(),delimiter='\t')}
c={key(r):r for r in csv.DictReader(candidate.open(),delimiter='\t')}
assert len(o)==len(c)==12 and o.keys()==c.keys()
mapped={'seed':'seed','rules':'rules','x':'x','z':'z','mode':'publicMacroMode','rawMacro':'rawMacroYHex','gridMacro':'publicMacroYHex','h0':'H0YHex','first':'firstFreeSolidBoundary','preCrust':'crustProxyHex','lateCrust':'lateCrustProxyHex','baseDensity':'nominalDensityProxyHex','baseThickness':'nominalThicknessKmProxyHex','sagLand':'landProxyHex','landSagSed':'sedimentSagShapeProxyHex','hillRelief':'hillReliefHex','hotspotRelief':'hotspotReliefHex','arcRelief':'arcReliefHex','coreBaseDelta':'coreDeltaHex','water':'actualWater','material':'actualMaterialId'}
checks=0
for k,a in o.items():
 b=c[k]
 for x,y in mapped.items():
  assert a[x]==b[y],(k,x,a[x],b[y]);checks+=1
 for y,v in {'identity':'09-public-macro-map','dimension':'overworld','profile':'S1a-test-overworld-v1','minY':'-64','maxYExclusive':'320','seaReferenceY':'63','epoch':'0',
  'publicMacroStage':'MACRO_HEIGHT_GRID4','publicMacroVersion':'fluxdetail-macro-grid4-v1','rawStage':'MACRO_HEIGHT_RAW_EVAL','rawVersion':'fluxdetail-macro-v1',
  'crustStage':'DRIFTED_CRUST_PREPAIR','crustVersion':'fluxdetail-prepair-background-v1','lateStage':'LATE_CRUST_BACKGROUND','lateVersion':'fluxdetail-lip-m2-v1','isostaticStage':'ISOSTATIC_BASE_BEFORE_SEDIMENT','isostaticVersion':'fluxdetail-base-isostasy-v1','sedimentStage':'BASE_AFTER_LEGACY_SEDIMENT_SAG','sedimentVersion':'fluxdetail-sag-v1','waterHead':'NA','actualRock':'UNKNOWN','actualSoil':'UNKNOWN','actualStrata':'UNKNOWN','actualActiveStock':'UNKNOWN','actualOre':'UNKNOWN','actualMaterialId':'UNKNOWN','actualBiome':'UNKNOWN','actualColor':'UNKNOWN','publication':'HOLD_NO_MATERIAL_AUTHORITY'}.items():
  assert b[y]==v,(k,y,b[y],v);checks+=1
 assert b['rawContextRelation']==('ALIGNED_HEIGHT_EQUAL_DIAGNOSTIC_ONLY' if a['mode']=='ALIGNED_EXACT' else 'NONALIGNED_RAW_CONTEXT_NOT_H0_PRIOR');checks+=1
print(json.dumps({'rows':12,'exact_fields':checks,'oracle_sha':hashlib.sha256(oracle.read_bytes()).hexdigest(),'candidate_sha':hashlib.sha256(candidate.read_bytes()).hexdigest()},indent=2))
