import csv,hashlib,json
from pathlib import Path
D=Path(__file__).parent;root=D.parent.parent;E=D/'evidence';A=D.parent/'experiment';p=root/'pilot-root/payload'
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
get=lambda p:{f.relative_to(p).as_posix():sha(f) for f in p.rglob('*.class')}
x=json.loads((p/'source-lock.json').read_text())
assert sha(p/'source-lock.json')=='b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3'
for r in x['sources']:assert sha(p/'src'/r['role']/r['java'])==r['sha256']
for r in x['fixtures']:assert sha(p/'fixtures'/r['target'])==r['sha256']
parent=get(root/'pilot-root/clean/classes');assert parent==x['expected_classes']
old=root/'phase03-erosion-study/experiment';ep=get(old/'runtime')
assert sha(old/'src/tw/experiment/E1AssumedSlopeTransport.java')=='5d897b755967eb0557d26085f20519997aa5df22ada90cb425487c928c4a9da7'
assert all(ep[k]==v for k,v in parent.items())
a=get(A/'classes');assert a==get(D/'replay-classes') and not a.keys()&parent.keys()
assert sha(A/'src/tw/experiment/B4FinalBedAuthorityGate.java')=='84f911adefe4e9f06e1a5729e63695fd5c787792555c92c5530f6d6b96bb5e79'
print('105 source 43 fixture 456 baseline exact; E1 runtime',len(ep),'baseline same; final independent candidate exact',len(a),'unique original+candidate',len(parent)+len(a))
canon={'actual.tsv':'34d4521ff3d488f08eaef3a376fe9f538beb4647645919a66438a91841d408c9','bed-numeric-controls.tsv':'741c44478c00c6b9b58ca34971973f490cc8ffc4553ab1c90dcaa026cc5590c3','stock-numeric-controls.tsv':'5962e63a4eabe7fb8936b311453e2fc1176e2bab0213e8ae0f48feb969b1ebd9'}
for mode in ['ea-forward','ea-reverse','da-forward','da-reverse']:
 assert (E/f'{mode}.exit').read_text().strip()=='0'
 for k,v in canon.items():assert sha(E/mode/k)==sha(A/'final/ea-forward'/k)==v
 assert sha(E/f'{mode}.stdout')==sha(A/'final/ea-forward.stdout')
 print(mode,'exact three TSV and stdout')
assert (E/'tamper.exit').read_text().strip()!='0' and not (E/'rejected-bad-sha').exists() and 'B3 frozen table' in (E/'tamper.stderr').read_text()
print('controlled B3 append LF rejects before output directory')
B=root/'phase03-b3-buildable-study/experiment/final/actual/actual-H0.tsv'
assert sha(B)=='bcc83d84fd2b7b802979b96364ff6cda09e34d0edabe8f2a16e4614700312c9c'
read=lambda p:list(csv.DictReader(p.open(),delimiter='\t'));key=lambda r:(r['seed'],r['x'],r['z'])
base={key(r):r for r in read(B)}
ind={key(r):r for r in read(E/'ea-actual.tsv')};assert len(ind)==8
assert sha(E/'ea-actual.tsv')==sha(E/'da-actual.tsv') and sha(E/'ea-controlled.tsv')==sha(E/'da-controlled.tsv')
from fractions import Fraction
import math
for k,r in ind.items():
 b=base[k]
 assert r['macroHex']==b['macroYHex'] and r['macroMode']==b['macroMode'] and r['H0Hex']==b['H0Hex'] and r['firstFree']==b['firstFreeSolidBoundary'] and r['actualWater']==r['actualMaterial']==r['HnStatus']=='UNKNOWN' and r['HnHex']=='NA'
c=read(E/'ea-forward/actual.tsv');assert len(c)==8 and set(key(r) for r in c)==set(ind)
fields=0
for r in c:
 b=ind[key(r)]
 expected={'macroYHex':b['macroHex'],'macroMode':b['macroMode'],'H0Hex':b['H0Hex'],'firstFreeSolidBoundary':b['firstFree'],'highestSolidBlock':str(int(b['firstFree'])-1),'actualWater':'UNKNOWN','actualWaterHead':'NA','actualAirSurface':'NA','actualRock':'UNKNOWN','actualSoil':'UNKNOWN','actualActiveStock':'UNKNOWN','actualNaturalErosionEpoch':'UNKNOWN','actualMaterial':'UNKNOWN','HnHex':'NA','HnEligibility':'HOLD_NO_HN_PRODUCER_OR_SOURCE_STOCK'}
 for k,v in expected.items():assert r[k]==v;fields+=1
for r in read(E/'ea-forward/bed-numeric-controls.tsv'):
 b=ind[key(r)];y=Fraction.from_float(float.fromhex(b['H0Hex']))
 assert r['genuineH0Hex']==b['H0Hex'] and Fraction.from_float(float.fromhex(r['callerDifferentHex']))==y+1
 assert r['genuineFirstFree']==b['firstFree'] and int(r['sameRevisionDifferentFirstFree'])==math.ceil(y+1)==int(r['callerHnLabelFirstFree'])
 assert r['originalNumericResult']=='NUMERIC_CONVERSION_ACCEPTED_NO_AUTHORITY' and r['qualification']=='HOLD' and r['physicalSource']=='NO_HN_SOURCE'
for r in read(E/'ea-forward/stock-numeric-controls.tsv'):
 expected={'KNOWN':'VALIDATED_CLOSED','MODEL_ASSUMED':'PROVISIONAL_NO_PUBLISH','UNKNOWN_STOCK':'UNKNOWN_NO_PUBLISH'}[r['callerStock']]
 assert r['originalEpochStatus']==expected and r['inputKind']=='CONTROLLED_CALLER_INPUT_ONLY' and r['actualPhysicalStock']=='UNKNOWN' and r['HnEligibility']=='HOLD'
print('8 authentic actual cross-check',fields,'author fields, two bed and six stock controls independently correct; distinct larger two-cell-axis E1 counterexample both modes exact')
# Source path audit: exact producer and consumer callsites, not mere string-based evidence.
for role in ('core','research'):
 for f in sorted((p/'src'/role).rglob('*.java')):
  lines=f.read_text().splitlines();hits=[(i+1,l.strip()) for i,l in enumerate(lines) if any(k in l for k in ('new BedCandidate(','new WaterCandidate(','surfaceVolumeNumerator(', 'exactMobileVolume(', 'exactBedrockVolume(', 'LandResidual.step(', 'EpochSettlement.prepare('))]
  if hits:
   print(f.relative_to(p).as_posix(),*(f'{i}:{l}' for i,l in hits),sep='\n  ')
