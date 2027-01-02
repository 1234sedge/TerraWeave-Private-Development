from pathlib import Path
from fractions import Fraction
from collections import Counter
import csv,hashlib,math,json
D=Path(__file__).parent;E=D/'evidence'; A=D.parent/'experiment';root=D.parent.parent
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
read=lambda p:list(csv.DictReader(p.open(),delimiter='\t'))
get=lambda p:{f.relative_to(p).as_posix():sha(f) for f in p.rglob('*.class')}
assert sha(A/'src/tw/experiment/H7FacePathActualGate.java')=='a41c5b9ca8a34220477cd3aa358733e3507943442163ec9676fa2163a536ff0a'
p=root/'pilot-root/payload';x=json.loads((p/'source-lock.json').read_text())
assert sha(p/'source-lock.json')=='b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3'
for r in x['sources']:assert sha(p/'src'/r['role']/r['java'])==r['sha256']
for r in x['fixtures']:assert sha(p/'fixtures'/r['target'])==r['sha256']
assert get(root/'pilot-root/clean/classes')==x['expected_classes']
parent=get(root/'phase03-h6-join-study/experiment/runtime');new=get(D/'replay-classes');exp=get(A/'classes')
assert all(parent[k]==v for k,v in x['expected_classes'].items())
assert new==exp and not new.keys()&parent.keys()
print('source105+fixture43+class456 PASS; parent',len(parent),'new',len(new),'unique',len(parent)+len(new))
canon={'paths.tsv':'8cdca23cc030b0ca9c216eabf2c5b44b01d201bad7638a703dd4cfa54ae930b4','edges.tsv':'184e696402d65ab4b6159f60ba10d52ee5e68782b0605d6297c41d54bff4e7c9','controlled.tsv':'caa97243b357a31c82b1d939fa0af5fedcde13019e5e2a94e0fe06b5e06b9717'}
for mode in ('ea-forward','ea-reverse','da-forward','da-reverse'):
 assert (E/f'{mode}.exit').read_text().strip()=='0'
 for k,v in canon.items():assert sha(E/mode/k)==sha(A/'final/ea-forward'/k)==v
 assert sha(E/f'{mode}.stdout')==sha(A/'final/ea-forward.stdout')
 print(mode,'all 3 actual output TSV exact')
assert (E/'tamper.exit').read_text().strip()!='0' and not (E/'rejected-output').exists()
assert 'fixed complete H6 evidence SHA' in (E/'tamper.stderr').read_text()
print('bad fixture append LF rejected before output')
rows=read(E/'diagonal-oracle.tsv')
R={(r['seed'],r['x'],r['z'],r['rx'],r['rz']):r for r in rows}
quality={'NONINCREASING':'STRICT_BOTH','FLAT_STEP':'NONINCREASING_WITH_FLAT','MID_ABOVE_SOURCE':'INTERMEDIATE_ABOVE_SOURCE','MID_BELOW_TARGET':'INTERMEDIATE_BELOW_RECEIVER','UPHILL_ENDPOINT':'RECEIVER_ABOVE_SOURCE'}
tile=lambda x,z:(int(x)//16,int(z)//16)
checks=0;seen=set()
for r in read(E/'ea-forward/paths.tsv'):
 key=tuple(r[k] for k in ('seed','Sx','Sz','Tx','Tz'));v=R[key]; option=r['option']; assert option in ('Mx_Tx_Sz','Mz_Sx_Tz');dx=option.startswith('Mx');k2=key+(option,);assert k2 not in seen;seen.add(k2)
 mx,mz=(v['rx'],v['z']) if dx else (v['x'],v['rz'])
 cross=tile(v['x'],v['z'])!=tile(mx,mz) or tile(mx,mz)!=tile(v['rx'],v['rz'])
 expected={'Mx':mx,'Mz':mz,'S_H0Hex':v['aHex'],'M_H0Hex':v['xMidHex'] if dx else v['zMidHex'],'T_H0Hex':v['cHex'],'S_firstFree':v['aFree'],'M_firstFree':v['xMidFree'] if dx else v['zMidFree'],'T_firstFree':v['cFree'],'continuousStatus':quality[v['contX'] if dx else v['contZ']],'wholeStatus':quality[v['intX'] if dx else v['intZ']],'crossesTile':str(cross).lower(),'actualWater':'UNKNOWN','actualHead':'NA','publication':'LOCAL_GEOMETRY_ONLY'}
 for k,value in expected.items():assert r[k]==value,(key,k,r[k],value);checks+=1
assert len(seen)==2708
print('paths independent fields',checks,'exact rows',len(seen))
edgechecks=0;seen=set()
for r in read(E/'ea-forward/edges.tsv'):
 k=(r['seed'],*r['source'].split(','),*r['receiver'].split(','));v=R[k];assert k not in seen;seen.add(k)
 cw=int(v['contWays'])>0;ww=int(v['intWays'])>0;cs=any(v[x]=='NONINCREASING' for x in ('contX','contZ'));ws=any(v[x]=='NONINCREASING' for x in ('intX','intZ'))
 expected={'originalRoute':'DOWNHILL','anyContinuousWeak':cw,'anyContinuousStrict':cs,'anyWholeWeak':ww,'anyWholeStrict':ws,'wholeHidesContinuousBarrier':not cw and ww,'wholeFlatNoStrict':ww and not ws,'crossesTile':tile(v['x'],v['z'])!=tile(v['rx'],v['rz']),'actualWater':'UNKNOWN','publication':'LOCAL_GEOMETRY_ONLY'}
 for k2,value in expected.items():
  v2=str(value).lower() if type(value) is bool else value
  assert r[k2]==v2,(k,k2,r[k2],v2);edgechecks+=1
assert len(seen)==1354
print('edges independent fields',edgechecks,'exact rows',len(seen))
def relation(s,m,t):
 if s<t:return 'RECEIVER_ABOVE_SOURCE'
 if m>s:return 'INTERMEDIATE_ABOVE_SOURCE'
 if m<t:return 'INTERMEDIATE_BELOW_RECEIVER'
 if s>m>t:return 'STRICT_BOTH'
 return 'NONINCREASING_WITH_FLAT'
ctrlcheck=0
for r in read(E/'ea-forward/controlled.tsv'):
 hs=[None if r[k]=='NA' else Fraction.from_float(float.fromhex(r[k])) for k in ('sourceHex','midHex','targetHex')]
 zs=[None if x is None else math.ceil(x) for x in hs]
 for k,z in zip(('sourceFirstFree','midFirstFree','targetFirstFree'),zs):assert r[k]==('NA' if z is None else str(z));ctrlcheck+=1
 if None in hs:cq=wq='UNKNOWN_BED'
 elif -64 in zs:cq=wq='NO_REPRESENTABLE_SOLID'
 else:cq=relation(*hs);wq='NO_FREE_BOUNDARY' if 320 in zs else relation(*zs)
 assert r['continuousStatus']==cq and r['wholeStatus']==wq and r['publication']=='CONTROLLED_ONLY_NO_ACTUAL_H0';ctrlcheck+=3
print('controlled fields',ctrlcheck,'exact, no real H0 claim')
