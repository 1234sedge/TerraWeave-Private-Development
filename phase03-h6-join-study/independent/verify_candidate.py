import csv, hashlib, json
from pathlib import Path
D=Path(__file__).parent; root=D.parent.parent; E=D/'evidence'; A=D.parent/'experiment'
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
read=lambda p:list(csv.DictReader(p.open(),delimiter='\t'))
get=lambda p:{f.relative_to(p).as_posix():sha(f) for f in p.rglob('*.class')}
p=root/'pilot-root/payload'; x=json.loads((p/'source-lock.json').read_text())
assert sha(p/'source-lock.json')=='b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3'
for r in x['sources']:assert sha(p/'src'/r['role']/r['java'])==r['sha256']
for r in x['fixtures']:assert sha(p/'fixtures'/r['target'])==r['sha256']
assert get(root/'pilot-root/clean/classes')==x['expected_classes']
p3=get(root/'phase03-h3-study/experiment/runtime'); p4=get(root/'phase03-h4a-runoff-study/experiment/runtime'); a=get(A/'classes')
assert all(p4[k]==v for k,v in p3.items()) and all(p4[k]==v for k,v in x['expected_classes'].items())
assert get(D/'replay-classes')==get(D/'exact-replay-classes')==a and not a.keys()&p4.keys()
print('lock 105/43/456 exact; prior H3',len(p3),'H4a',len(p4),'exact candidates',len(a),'unique runtime',len(p4)+len(a))
files={'H6TileJoin.java':'1c231f4b7e74c7cacad4c073950ba01750d0c4b7218225570347b3c97db92db4','H6TileJoinActualGate.java':'14ebf833ece88e4179326b8abc390a4a94b291b5e2c21e98d6a5d58aca458f5e'}
for n,s in files.items():assert sha(A/'src/tw/experiment'/n)==s
baseline=E/'ea-forward'
base={(r['seed'],r['x'],r['z']):r for r in read(baseline/'original.tsv')}
tiles={(r['seed'],r['layout'],r['x'],r['z']):r for r in read(baseline/'seams.tsv')}
pair=lambda x,z:'NA' if x=='NA' else x+','+z
canonical=A/'final/ea-forward.tsv';assert sha(canonical)=='1372d5115a48c9c0c6ed9a04775a7608f2a294d6d2d6d339999d14cffc3ec7c4'
for mode in ('ea-forward','ea-reverse','da-forward','da-reverse'):
 for suffix in ('','-candidate','-author','-author-exact'):
  assert (E/f'{mode}{suffix}.exit').read_text().strip()=='0'
 for leaf in ('original.tsv','candidate.tsv','faces.tsv','seams.tsv'):
  assert sha(E/mode/leaf)==sha(baseline/leaf)
 for leaf in ('author.tsv','author-exact.tsv'):assert sha(E/mode/leaf)==sha(canonical)
 assert sha(E/f'{mode}-author-exact.stdout')==sha(A/'final/ea-forward.stdout')
 print(mode,'all exact all-zero; author SHA',sha(E/mode/'author-exact.tsv'))
count=0;seen=set()
for r in read(canonical):
 seed,x,z=r['seed'],r['x'],r['z'];layout={'FOUR_CHUNKS':'4','TWO_STRIPS':'2'}[r['layout']]
 b=base[seed,x,z];s=tiles[seed,layout,x,z];k=(seed,layout,x,z);assert k not in seen;seen.add(k)
 ox,oz=(20848,-9616) if seed=='6542668978087074185' else (-9312,-6128)
 tx=ox+(int(x)-ox)//16*16;th=16 if layout=='4' else 32;tz=oz+(int(z)-oz)//th*th
 expected={'identity':'09-public-macro-map','dimension':'overworld','rules':'reference','profile':'S1a-test-overworld-v1','epoch':'0','fullX0':str(ox),'fullZ0':str(oz),'tileX0':str(tx),'tileZ0':str(tz),'tileWidth':'16','tileHeight':str(th),'H0Hex':b['bed'],'isolatedRoute':s['localRoute'],'isolatedReceiver':pair(s['localRx'],s['localRz']),'isolatedEscapeHex':s['localE8'],'joinedRoute':b['route'],'joinedReceiver':pair(b['rx'],b['rz']),'joinedPlateauRank':b['rank'],'joinedEscapeHex':b['E8'],'declaredEscapeHex':'NA','actualWater':'UNKNOWN','actualHead':'NA','status':'FINITE_GEOMETRY_ONLY'}
 for key,v in expected.items():assert r[key]==v,(k,key,r[key],v);count+=1
assert len(seen)==4096
print('author TSV independent fields verified',count,'unique rows',len(seen),'(macro additional source values checked by actual Java Sample.prior exact; producer revision checked by Java)')
print('classes candidate manifest', hashlib.sha256(''.join(f'{v}  {k}\n' for k,v in sorted(a.items())).encode()).hexdigest())
