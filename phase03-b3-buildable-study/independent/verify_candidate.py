from pathlib import Path
import hashlib,json,csv
D=Path(__file__).parent;root=D.parent.parent;p=root/'pilot-root/payload';x=json.loads((p/'source-lock.json').read_text())
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
get=lambda p:{f.relative_to(p).as_posix():sha(f) for f in p.rglob('*.class')}
assert sha(p/'source-lock.json')=='b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3'
for r in x['sources']:assert sha(p/'src'/r['role']/r['java'])==r['sha256']
for r in x['fixtures']:assert sha(p/'fixtures'/r['target'])==r['sha256']
assert get(root/'pilot-root/clean/classes')==x['expected_classes']
A=D.parent/'experiment';parent=get(root/'phase03-h7-face-path-study/experiment/runtime');new=get(D/'replay-classes');exp=get(A/'classes')
assert len(parent)==500 and all(parent[k]==v for k,v in x['expected_classes'].items())
assert new==exp and len(new)==4 and not new.keys()&parent.keys()
assert sha(A/'src/tw/experiment/B3BuildableActualGate.java')=='6cd8bce3328464212330be1f21b8fe9f8d514f715eca3fc86a02957d176101c7'
T=A/'final/actual'
f={'actual-H0.tsv':'bcc83d84fd2b7b802979b96364ff6cda09e34d0edabe8f2a16e4614700312c9c','all-square-anchors.tsv':'b48e7f798377e3ee3397884c66bf23196c18983713437da20b2a8290a8b00b03','metrics.tsv':'f25d2815eeee8b2b1902eb0c11a4be86dff0bc353c5a86e1a3ec43c35a0aa96f','raw-geology-context.tsv':'369a3060642eb19b65bf126f398b1247895fd975c51754fb1049a6ca21b7a3f0','slopes.tsv':'60645668e871edc58b3fd395a1c55c93cf130abf1682df8a3a9b4161390874e9','center-profiles.tsv':'b00fb1213f8f72ba0b3f9c5602add661296ed8995bd8d99d140d2b35a90df106'}
for k,v in f.items():assert sha(T/k)==v
assert (A/'final/actual.exit').read_text().strip()=='0'
for n in ['anchor','control-ea','control-da','oracle','replay-compile','control-compile']:
 assert (D/'evidence'/f'{n}.exit').read_text().strip()=='0'
print('PASS source105 fixture43 originalclass456',len(parent),'parent',len(new),'new',len(parent)+len(new),'unique; six author TSV hashes fixed, no extra complete sampling')
read=lambda p:list(csv.DictReader(p.open(),delimiter='\t'));key=lambda r:(r['seed'],r['x'],r['z'])
h={key(r):r for r in read(T/'actual-H0.tsv')};a={key(r):r for r in read(D/'evidence/anchors.tsv')}
go=read(T/'raw-geology-context.tsv');assert len(go)==13 and len({key(r) for r in go})==13
over=fields=nonaligned=0
for r in go:
 p=key(r);v=h[p]
 assert r['publicMacroMode']==v['macroMode'] and r['publicMacroHex']==v['macroYHex'] and r['H0Hex']==v['H0Hex']
 assert r['context']=='SHAPE_PROXY_ONLY' and r['actualLithology']==r['actualLand']=='UNKNOWN' and r['rawStage']=='MACRO_HEIGHT_RAW_EVAL' and r['rawVersion']=='fluxdetail-macro-v1' and r['rawStatus']=='RESOLVED'
 if r['publicMacroHex']!=r['rawMacroHex']:nonaligned+=1
 if p not in a:continue
 w=a[p];over+=1
 for k,l in [('publicMacroMode','macroMode'),('rawMacroHex','macro'),('H0Hex','H0'),('landProxyHex','landProxy'),('foldsHex','folds'),('hillReliefHex','hillRelief'),('mountainEnvelopeHex','mountainEnvelope'),('hotspotReliefHex','hotspotRelief'),('arcReliefHex','arcRelief'),('coreDeltaHex','coreBaseDelta')]:
  assert r[k]==w[l],(p,k,r[k],w[l]);fields+=1
assert over==5 and nonaligned==3
print('13 author geology rows exact attached source coordinates; independent actual 5 common rows',fields,'fields exact; 3 raw/public differences nonaligned separate; no actual land or rock')
