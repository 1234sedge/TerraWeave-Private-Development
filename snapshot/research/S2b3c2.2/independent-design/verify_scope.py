#!/usr/bin/env python3
# Read-only offline evidence; no Java generator or air model, no source/candidate mutations.
from pathlib import Path
from collections import defaultdict,Counter
import zipfile,hashlib,csv,math,sys,io
F=float.fromhex
def need(c,s):
 if not c:raise RuntimeError(s)
def sha(b):return hashlib.sha256(b).hexdigest()
def tab(b):
 d=defaultdict(list)
 for l in b.decode().splitlines():
  k,*r=l.split('\t');d[k].append(r)
 return d
def pt(r):return tuple(map(int,r[:2]))
A=Path(sys.argv[1]);D=Path(sys.argv[2])
need(sha(A.read_bytes())=='5b3f87db8bcd4e9cbaaccd006b4fa3cd455a40cf62d3c983bebdcdab78fffe14','frozen warm main ZIP')
need(sha(D.read_bytes())=='42618de901cc972fa7bffb62f39328cafa712486665e72d898e4e87b6ad5c6cf','frozen D1 evidence')
with zipfile.ZipFile(A) as z:
 need(z.testzip() is None,'main ZIP CRC')
 b={n:z.read('reference/'+n+'.tsv') for n in ('wind','root','s2b3a','thermal')}
 expected={'wind':'fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08','root':'a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3','s2b3a':'a38bf96c3d6fcbe770afd2a5beb9e5a9c07fb99a65cbd85f15c117e12b5c59e7','thermal':'721178f8d2088789b51b9f89e39178aca614f7cbf970b6868558c6b0ddfcb2dd'}
 for n,v in b.items():need(sha(v)==expected[n],n+' prior SHA');print('frozen',n,sha(v))
 rows=list(csv.DictReader(io.StringIO(z.read('RAW-EVIDENCE-INDEX.tsv').decode()),delimiter='\t'))
 marginSHA='a32ef284ad07a1a4f9e0ae6d2e046cbacb6253a65c07976cb104000e4d43b43f'
 places=[r for r in rows if r['SHA256']==marginSHA]
 need(places,'partition actual table present')
 mb=z.read(places[0]['storedMember']);need(sha(mb)==marginSHA,'partition bytes')
 root=tab(b['root']);wind=tab(b['wind']);tag=tab(b['s2b3a']);therm=tab(b['thermal']);margin=tab(mb)
 p={pt(r):F(r[5]) for r in root['PATCH_H0']}
 w={pt(r):F(r[3]) for r in root['WIDE_H0']}
 need(len(p)==289 and len(w)==49 and len(set(p)&set(w))==1,'patch and broad count')
 need(set(p)&set(w)=={(21760,-9472)} and p[(21760,-9472)]==w[(21760,-9472)],'same root anchor')
 need(all(r[-1]=='UNKNOWN' for r in root['PATCH_H0']) and all(r[-1]=='UNKNOWN_WATER' for r in root['WIDE_H0']),'all actual water unknown')
 exactPot={tuple(map(int,r[1:3])):r[3:] for r in root['POTENTIAL'] if r[0]=='actual-root-open'}
 need(set(exactPot)==set(p) and all(r[0:3]==['SEA_CONNECTED_POTENTIAL','OPEN_UNKNOWN','42:-19'] and r[-1]=='NO_WATER' for r in exactPot.values()),'qualified finite connected only')
 # root key/epoch/head, complete world identity and H0 revision equal wind.
 rr=root['MODEL_ROOT'][0];wi=wind['H0_ID'][0]
 need(rr[:4]==wi[:4] and rr[4:6]==['42','-19'] and rr[6]==wi[5] and rr[7]==wi[9] and rr[8]==wi[8]=='63' and rr[13]=='FIXED_HEAD_UNLIMITED_MODEL_RESERVOIR_NOT_ACTUAL_WATER','root exact model policy/datum/revision')
 source={pt(r) for r in tag['SOURCE']}
 need(len(source)==72 and source<=set(p) and all(r[2:]==['85','-38','SEA_CONNECTED_POTENTIAL','OPEN_UNKNOWN','ACTUAL_WATER_UNKNOWN'] for r in tag['SOURCE']),'only existing 72 source subset')
 need(source=={(x,z) for x in range(21760,21769) for z in range(-9480,-9472)},'exact source rectangle')
 T={};seasons=defaultdict(set)
 for r in wind['WIND']:
  k=pt(r);v=tuple(map(F,r[3:6]))
  need(k not in T or T[k]==v,'both seasons same geometry');T[k]=v
  seasons[k].add(int(r[2]))
 need(len(T)==33 and all(s=={-1,1} for s in seasons.values()),'33 both seasons')
 L={pt(r):F(r[3]) for r in wind['H0_LEAF']}
 PP={pt(r):tuple(map(F,r[2:])) for r in wind['PLANET']}
 RB={pt(r):F(r[2]) for r in wind['ROSSBY']}
 need(set(T)<=set(PP) and set(T)<=set(RB),'all actual parent support exists')
 need(all(r[-1]=='UNKNOWN' for r in wind['H0_LEAF']),'actual direction H0 water unknown')
 C={(256*x+128,256*z+128):k for k in T for x,z in [k]}
 need(all(L[c]==T[k][2] for c,k in C.items()),'actual parent center same sample')
 need(not (set(C)&(set(p)|set(w))), 'no center coincides with bounded root proof or broad control')
 paths=set()
 for r in tag['PACKET']:
  id,x,z,tagkg,dry,state,px,pz,endx,endz,param,high,faces,norain=r
  if id.startswith(('short5:','expanded33:')):
   for seg in faces.split(','):
    if seg:paths.add(tuple(map(int,seg.split('>')[0].split(':'))))
   if state=='RETAINED':paths.add((int(px),int(pz)))
 need(len(paths)==11 and all(T[k][2]<63 for k in paths),'11 path centers subdatum and not qualified root')
 S={**w,**p,**{c:T[k][2] for c,k in C.items()}}
 need(len(S)==370,'370 distinct design columns')
 result=[]
 for c,y in sorted(S.items()):
  if c in p:
   role='QUALIFIED_FINE_PATCH_72_SOURCE' if c in source else 'QUALIFIED_FINE_PATCH'
   potential='CONDITIONAL_MARINE_HEAD'
  elif c in w:role='WIDE_CONTROL_NO_FINITE_FACE_PROOF';potential='UNRESOLVED_SURFACE'
  else:role='WIND_PARENT_PASSED_CENTER' if C[c] in paths else 'WIND_PARENT_CONTROL_CENTER';potential='UNRESOLVED_SURFACE'
  result.append(('GOLD',*c,y.hex(),role,potential,'UNKNOWN','UNKNOWN'))
 m={pt(r):F(r[3]) for r in margin['MARGIN']}
 need(set(m)=={(-9280,-6175),(-9280,-6174),(-9280,-6173)},'three prior 42 actual margin')
 for c,y in sorted(m.items()):
  result.append(('SEED42',*c,y.hex(),'THIN_POSITIVE_ABOVE_CONTROLS','UNRESOLVED_SURFACE','UNKNOWN','UNKNOWN'))
 need(len(result)==373,'373 distinct planned with controls')
 print('patch fine',len(p),'broad',len(w),'overlap',len(set(p)&set(w)),'root union',len(set(p)|set(w)),'wind parents',len(C),'overlap',len(set(C)&(set(p)|set(w))),'GOLD union',len(S))
 print('finite conditional only',sum(r[5]=='CONDITIONAL_MARINE_HEAD' for r in result),'unresolved',sum(r[5]=='UNRESOLVED_SURFACE' for r in result),'actual water/actual air unknown',len(result))
 print('root range',min(p.values()),max(p.values()),'source',len(source),'actual positive faces',len(root['PATCH_FACE']),'extent open')
 print('true margin', [(k,m[k]) for k in sorted(m)],'partition SHA',marginSHA)
 print('route parent range',min(T[k][2] for k in paths),max(T[k][2] for k in paths),'actual T/p unknown')
 print('above datum centers',[(k,T[k][2]) for k in T if T[k][2]>=63])
 high=[k for k in T if T[k][2]>100];need(high==[(81,-38)],'unique high center needs plateau support')
 def four(k):return {(k[0]*2+x,k[1]*2+z) for x in (0,1) for z in (0,1)}
 def localcol(k):return (128*k[0]+64,128*k[1]+64)
 fourC={localcol(k) for k in four(high[0])}
 neighborhood={high[0],(80,-38),(82,-38),(81,-39),(81,-37)}
 contC={localcol(k) for p in neighborhood for k in four(p)}
 need(len(fourC)==4 and len(contC)==20 and not set(L)&contC and not set(S)&contC,'future true missing local H0 support not coarse PLANET')
 print('future unique high',high[0],'four plateau',sorted(fourC),'20 local continent support',sorted(contC))
 y=p[(21760,-9472)]
 for s in (1,12,16,22):
  # Pure diagnostic example of WRONG bed substitution, not an atmosphere calculation result.
  print('conditional position scenario only',s,'airY',63+2/s,'physical altitude 2m; false bed altitude',(y-63)*s,'counterfactual pressure Pa',101325*math.exp((63-y)*s/8400))
 print('ACTUAL_PRESSURE_AND_AIR_UNKNOWN; no numerical pressure output authorized')
 with zipfile.ZipFile(D) as old:
  need(old.testzip() is None,'D1 CRC')
  q=[]
  for l in old.read('native-inputs.log').decode().splitlines():
   if l.startswith('HEIGHT\t'):
    _,i,seed,raw,macro=l.split('\t');q.append((int(i),int(seed),F(raw),F(macro)))
  need(len(q)==37 and all(a[2]!=a[3] for a in q),'old actual raw/macro distinct')
  q.sort(key=lambda x:abs(x[2]-x[3]));print('old actual 37 height authority errors if replaced; max',q[-1],'abs delta',abs(q[-1][2]-q[-1][3]))
  need(sha(old.read('native-inputs.tsv'))=='f9f86aa75e72a796873eaa5c251902e48df8ec951da95c3603fef703e75c2c9e','old D1 actual data')
 # This is a PLANNED TSV oracle, not a generated air condition: all actual authority absent.
 out=Path(sys.argv[3])
 with out.open('w') as f:
  f.write('world\tx\tz\tactualH0\tsourceRole\tplannedConditionalSurfaceStatus\tactualWater\tactualAir\n')
  for v in result:f.write('\t'.join(map(str,v))+'\n')
 print('PLANNED_GEOMETRY_SCOPE_ONLY_PASS',len(result),sha(out.read_bytes()),'no runtime, candidate source changes or atmosphere implementation')
