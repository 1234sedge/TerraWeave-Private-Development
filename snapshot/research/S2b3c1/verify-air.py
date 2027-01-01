#!/usr/bin/env python3
"""Independent exact readback of the new scalar scope verification against
frozen actual H0/root/wind fixtures; no model data used to create samples.
Checks the *actual emitted* rows and both output directions. Runs with -OO.
No temperature, pressure, moisture, actual water or air computation."""
import csv, hashlib, math, sys
from collections import Counter,deque
from pathlib import Path
d=Path(__file__).resolve().parent
raw=Path(sys.argv[1]) if len(sys.argv)>1 else d/'logs/air-targeted-forward.stdout'
def need(ok,msg):
 if not ok:raise SystemExit('AIR_ORACLE_REJECT '+str(msg))
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def rows(p):
 return [x.split('\t') for x in p.read_text().splitlines()]
def f(x):return float.fromhex(x)
def location(s):return tuple(map(int,s.split(':')))
def k(r,i=0):return (int(r[i]),int(r[i+1]))
def exact(a,b):return f(a).hex()==f(b).hex()
def unique(seq, key, desc):
 m={}
 for r in seq:
  x=key(r);need(x not in m,('duplicate',desc,x));m[x]=r
 return m
planned=d/'independent-design/planned-air-reference-scope.tsv'
need(sha(planned)=='17a355e6c78d142162bac1a2d0bbfdfabae522ee90d6be34deb4ae1fb50ab55f','frozen planned coordinate set')
need(sha(d/'reference/s2b3a.tsv')=='a38bf96c3d6fcbe770afd2a5beb9e5a9c07fb99a65cbd85f15c117e12b5c59e7','original actual label')
need(sha(d/'reference/root.tsv')=='a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3','original actual root')
need(sha(d/'reference/wind.tsv')=='fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08','original actual wind')
plan=unique(rows(planned)[1:],lambda r:(r[0],*k(r,1)),'plan')
need(len(plan)==373,'plan size')
gold=[r for r in rows(d/'reference/s2b3a.tsv') if r[0] in ('H0','ROOT_PROOF','POTENTIAL','SOURCE','BOUND_WIND','IDENTITY')]
oldH=unique((r for r in gold if r[0]=='H0'),lambda r:k(r,1),'old actual H0')
oldRoot=unique((r for r in gold if r[0]=='POTENTIAL'),lambda r:k(r,1),'old actual root')
oldSource=unique((r for r in gold if r[0]=='SOURCE'),lambda r:k(r,1),'old label source')
oldWind={}
for r in [r for r in gold if r[0]=='BOUND_WIND']:
 c=(int(r[1])*256+128,int(r[2])*256+128);need(c not in oldWind or exact(oldWind[c],r[4]),'wind same target two seasons')
 oldWind[c]=r[4]
windrows=rows(d/'reference/wind.tsv');need(len(oldWind)==33,'parent map')
for r in windrows:
 if r[0]=='WIND':
  c=(int(r[1])*256+128,int(r[2])*256+128)
  need(c in oldWind and exact(oldWind[c],r[6]),'old independent actual center')
oldRootProof=next(r for r in gold if r[0]=='ROOT_PROOF');oldIdentity=next(r for r in gold if r[0]=='IDENTITY')
oldRootDetail=rows(d/'reference/root.tsv')
oldPatch=unique((r for r in oldRootDetail if r[0]=='PATCH_H0'),lambda r:k(r,1),'old patch')
oldWide=unique((r for r in oldRootDetail if r[0]=='WIDE_H0'),lambda r:k(r,1),'old broad')
oldBudget=unique((r for r in oldRootDetail if r[:2]==['POTENTIAL','root-budget-128']),lambda r:k(r,2),'old budget128')
oldFaces={}
for r in oldRootDetail:
 if r[0]=='PATCH_FACE':
  face=frozenset((k(r,1),k(r,3)));need(face not in oldFaces,'duplicate old face')
  oldFaces[face]=(f(r[5]),int(r[6]))
need(len(oldH)==657 and len(oldRoot)==len(oldPatch)==len(oldBudget)==289 and len(oldWide)==49 and len(oldSource)==72 and len(oldFaces)==544,'old witnesses')
need(set(oldPatch)==set(oldRoot) and len(set(oldPatch)|set(oldWide))==337
     and not (set(oldPatch)|set(oldWide))&set(oldWind),'registered domain decomposition')
margin={}
with (d/'payload/fixtures/s1b1-42-crossing64-p1.tsv').open() as src:
 for r in csv.DictReader(src,delimiter='\t'):
  c=(int(float(r['Xworld'])),int(float(r['Zworld'])))
  if c in [(-9280,-6175),(-9280,-6174),(-9280,-6173)]:margin[c]=r
need(len(margin)==3,'three actual independent historical margin values')
output=rows(raw);kind=Counter(r[0] for r in output)
need(kind['AIR_BED']==373 and kind['AIR_SCENE']==1492 and kind['CELL']==3*289 and kind['FORMER_LABEL_SOURCE']==72
     and kind['MARINE']==3 and kind['DATUM_SHIFT_CONTROL']==4 and kind['REJECT']==37,'scope/output coverage')
bed=unique((r for r in output if r[0]=='AIR_BED'),lambda r:(r[1],*k(r,2)),'actual returned bed')
scenes=unique((r for r in output if r[0]=='AIR_SCENE'),lambda r:(r[1],*k(r,2),int(f(r[6]))),'actual returned scene')
need(set(bed)==set(plan),'exact pre-registered actual source coordinates')
need(set(scenes)=={(*x,s) for x in plan for s in (1,12,16,22)},'exact 373x4 scene inventory')
counts=Counter();rolecounts=Counter();sea_sources=set();below_parent=above_parent=0
for ident,pr in plan.items():
 label,x,z=ident;c=(x,z);b=bed[ident]
 need(len(b)==9 and exact(b[7],pr[3]) and b[8]=='UNKNOWN','actual H0 bitwise vs independent design '+str(ident))
 if label=='GOLD':
  o=oldH[c];need(b[5:]==o[3:],'actual prior mode/raw/H0/water bits '+str(ident))
  if c in oldPatch:
   role='FINE';q=oldPatch[c];need(b[5]==q[3] and exact(b[6],q[4]) and exact(b[7],q[6]),'independent root patch source')
  elif c in oldWide:
   role='WIDE';q=oldWide[c];need(exact(b[6],q[3]) and exact(b[7],q[4]),'independent root broad source')
  else:
   role='WIND_PARENT';need(c in oldWind and exact(b[7],oldWind[c]),'wind center real H0 only')
   above_parent+=int(f(b[7])>=63);below_parent+=int(f(b[7])<63)
 else:
  role='MARGIN';q=margin[c];need(b[5]==q['mode'] and exact(b[6],q['macroY']) and exact(b[7],q['macroY']),'true seed42 margin')
 need(b[4]==role,'source role')
 rolecounts[role]+=1
 for s in (1,12,16,22):
  rr=scenes[(*ident,s)]
  need(len(rr)==22 and rr[4:8]==[role,'research-2m-reference-v1',rr[6],'0x1.0p1']
       and f(rr[6])==s and rr[8]==pr[5] and rr[12:]==['UNKNOWN','NA','NA','NA','ACTUAL_AIR_STATE_UNKNOWN','NO_ACTUAL_THERMODYNAMICS','UNKNOWN','UNKNOWN','UNKNOWN','UNKNOWN'],
       ('actual unknown/scene contract',ident,rr))
  if role=='FINE':
   y=63+2/s
   need(rr[9]=='42:-19' and f(rr[10])==63 and exact(rr[11],y.hex()) and abs((f(rr[11])-63)*s-2)<1e-10 and math.ceil(f(b[7]))<63,
       ('conditional root and units',ident,s,rr))
   if c in oldSource:sea_sources.add(c)
  else:need(rr[9:12]==['NA']*3,('invented air head on unresolved',ident))
  counts[rr[8]]+=1
need(dict(rolecounts)=={'WIND_PARENT':33,'WIDE':48,'FINE':289,'MARGIN':3} or rolecounts==Counter({'WIND_PARENT':33,'WIDE':48,'FINE':289,'MARGIN':3}),'role distribution')
need(above_parent==8 and below_parent==25 and sea_sources==set(oldSource),'true parent split/source cells')
need(counts==Counter({'CONDITIONAL_MARINE_HEAD':1156,'UNRESOLVED_SURFACE':336}),'conditional output count')
need({k(r,1) for r in output if r[0]=='FORMER_LABEL_SOURCE'}==set(oldSource) and all(r[3:]==['CONDITIONAL_HEAD_ONLY','ACTUAL_WATER_UNKNOWN'] for r in output if r[0]=='FORMER_LABEL_SOURCE'),'label source evidence only')
print('ACTUAL_POSITION_BITWISE_AND_SCENE_CONTRACT_PASS',len(bed),dict(sorted(rolecounts.items())),dict(sorted(counts.items())),'parent high/low',above_parent,below_parent,'same72 source')
# Compare root, partial result and shifted result field by field, and exact
# physical face geometry (independent initial heights, no new Java algorithm).
roots=unique((r for r in output if r[0]=='MARINE'),lambda r:r[1],'marine evidence label')
cells={lab:unique((r for r in output if r[:2]==['CELL',lab]),lambda r:k(r,2),'result '+lab) for lab in roots}
for label,head,visited in [('GOLD',63,289),('BUDGET128',63,128),('SHIFTED_CONTROL',-41,289)]:
 r=roots[label];need(r[2:12]==['42','-19',str(head),'21752','-9480','17','17','1',str(visited),'68']
    and r[12]==str(visited==289).lower() and r[16:]==oldRootProof[7:],
    ('root meta',label,r))
 need(set(cells[label])==set(oldRoot),'root snapshot coordinate identity')
 # Root source scalar bounds recalculated from historical exact old surface
 # with the explicit datum translation; every 544 old physical face remains.
 shift=head-63
 tops={c:f(bed[('GOLD',*c)][7])+shift for c in oldPatch}
 wide={c:f(r[4])+shift for c,r in oldWide.items()}
 minW=min(head-y for y in wide.values());faceDepth={}
 for face in oldFaces:
  aa,bb=tuple(face);need(abs(aa[0]-bb[0])+abs(aa[1]-bb[1])==1,'non-unit old face')
  y=max(tops[aa],tops[bb]);dep=head-y;whole=head-max(math.ceil(tops[aa]),math.ceil(tops[bb]))
  need(dep>0 and whole>0,'positive physical shared face')
  if not shift:need((dep,whole)==oldFaces[face],'old face bit mismatch')
  faceDepth[face]=(dep,whole)
 need(f(r[13])==minW and f(r[14])==min(v[0] for v in faceDepth.values()) and int(r[15])==min(v[1] for v in faceDepth.values()),('root scalar actual bounds',label))
 # Independently derive fixed-cardinal traversal from the true beds.
 seen={(21760,-9472)};parents={};q=deque(seen)
 while q:
  c=q.popleft()
  for dx,dz in [(0,-1),(1,0),(0,1),(-1,0)]:
   n=(c[0]+dx,c[1]+dz)
   if n not in tops or n in seen or len(seen)>=visited:continue
   need(frozenset((c,n)) in faceDepth,'missing independent cardinal face')
   seen.add(n);parents[n]=c;q.append(n)
 need(len(seen)==visited,'independent budget reach')
 for c,rr in cells[label].items():
  expect='SEA_CONNECTED_POTENTIAL' if c in seen else 'OPEN_UNKNOWN_BUDGET'
  extent='OPEN_UNKNOWN' if visited==289 else 'OPEN_UNKNOWN_BUDGET'
  need(rr[4:7]==[expect,extent,'42:-19' if c in seen else 'NA'],('root state',label,c))
  if c in parents:
   v=parents[c];dep,whole=faceDepth[frozenset((c,v))]
   need(rr[7]==str(v[0])+':'+str(v[1]) and f(rr[8])==dep and int(rr[9])==whole,('root predecessor one real face',label,c))
  else:need(rr[7:]==['NA']*3,('unproven predecessor',label,c))
  if label=='GOLD':need(rr[4:]==oldRoot[c][3:9],'old root result bitwise')
  if label=='BUDGET128':need(rr[4:]==oldBudget[c][4:10],'historical budget128 bitwise')
 print('REAL_ROOT_AND_FACE_SCOPE_PASS',label,'cells',len(cells[label]),'visited',visited,'positive_faces',len(faceDepth),'exterior_unknown',68)
revs=unique((r for r in output if r[0]=='REVISION'),lambda r:r[1],'revisions')
need(revs['GOLD'][2:8]==oldIdentity[1:7] and revs['GOLD'][8:]==oldIdentity[7:11],'full original H0 lineage')
need(revs['SEED42'][2:]==revs['GOLD'][2:3]+['42']+revs['GOLD'][4:],'complete independent seed lineage')
need(revs['SHIFTED_CONTROL'][2:7]==revs['GOLD'][2:7] and revs['SHIFTED_CONTROL'][7].endswith('|upper=0x1.9p7')
     and revs['SHIFTED_CONTROL'][8:]==['0','-168','216','-41'],'shifted exact profile')
center=bed[('GOLD',21760,-9472)]
shiftrows=unique((r for r in output if r[0]=='DATUM_SHIFT_CONTROL'),lambda r:int(r[1]),'shift scenes')
for s,r in shiftrows.items():
 need(f(r[2])==f(center[7])-104 and f(r[3])==-41 and f(r[4])==-41+2/s
      and abs(f(r[5])-2)<1e-10 and r[6]=='ACTUAL_UNKNOWN','shifted altitude/datum agreement')
need(set(shiftrows)=={1,12,16,22},'shifted scene count')
need([r[1:] for r in output if r[0]=='PARTIAL_PROOF']==[['128','289_ALL_UNRESOLVED','NO_PROOF_289_ALL_UNRESOLVED']],'failed partial declarations')
need([r[1:] for r in output if r[0]=='EMPTY_BED_CONTROL']==[['TRUE_PRIOR_UNREPRESENTABLE_UNKNOWN','SYNTHETIC_NO_SOLID_ONLY','NOT_ACTUAL_WATER_OR_AIR']],'empty contract')
need(len({r[1] for r in output if r[0]=='REJECT'})==37,'unique reject cases')
need(output[-1]==['PASS_S2B3C1_AIR_REFERENCE_ONLY','checks=7767','rejections=37','373_REAL_POSITION_ROWS','1156_CONDITIONAL_SCENES','336_UNRESOLVED_SCENES','ACTUAL_ALL_UNKNOWN'],'new gate completion')
print('EXPLICIT_OFFSET_DATUM_PASS',4,'shifted scene values; 37 exact illegal input reasons; scope only')
print('INDEPENDENT_AIR_REFERENCE_SCOPE_ORACLE_PASS 373 1492 1156 336; ACTUAL_T_P_q_RH_WATER_AIR_UNKNOWN; NO_RAIN_OR_PHASE')
