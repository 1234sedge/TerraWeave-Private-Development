#!/usr/bin/env python3
"""Independent Decimal90 check actual H0 samples and previous fixture bits."""
from pathlib import Path
from decimal import Decimal as D, localcontext
import csv,hashlib,json,sys,collections,math,struct
def b(x):return struct.pack('>d',x)
def h(s):return float.fromhex(s)
def d(x):return D.from_float(x)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
root=Path('pilot-root')
old=root/'clean/s1b1-evidence/actual-h0-research.tsv'
macro=root/'payload/fixtures/macro-grid-native.tsv'
assert sha(old)=='ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650'
historical={}
for r in csv.DictReader(old.open(),delimiter='\t'):
 k=(int(r['seed']),int(r['x']),int(r['z']));val=(b(h(r['macroY'])),b(h(r['h0Y'])))
 if k in historical:assert historical[k]==val,k
 historical[k]=val
fixture={}
for r in csv.DictReader(macro.open(),delimiter='\t'):
 try:
  x=h(r['Xworld']);z=h(r['Zworld']);v=h(r['publicMacroY'])
  if x==int(x) and z==int(z):fixture[(int(r['seed']),int(x),int(z))]=b(v)
 except (ValueError,OverflowError):pass
def form(H,U):
 if H<=160:return H
 q=(D(U)-192)/252
 if H>=224:return 192+q*(H-192)
 t=(H-160)/64
 return 160+64*(t-(1-q)*t*t*t*(1-t/2))
def run(log,out):
 seen=set(); counts=collections.Counter();max_err=collections.defaultdict(D); windows=collections.defaultdict(list)
 with localcontext() as ctx:
  ctx.prec=90
  for line in Path(log).read_text().splitlines():
   fields=line.split('\t')
   if fields[0]!='POINT':continue
   seed,tag,x,z,raw,oldH,newH=fields[1:]
   k=(int(seed),int(x),int(z)); assert k not in seen, k;seen.add(k)
   raw,oldH,newH=map(h,(raw,oldH,newH));r=d(raw);a=d(oldH);v=d(newH)
   if k in historical:assert (b(raw),b(oldH))==historical[k],k;counts['historical_exact']+=1
   if k in fixture:assert b(raw)==fixture[k],k;counts['native_prior_exact']+=1
   expect0=form(r,304);expect1=form(r,280);de0=abs(a-expect0);de1=abs(v-expect1)
   assert de0<=d(math.ulp(oldH))*4 and de1<=d(math.ulp(newH))*4,k
   for tag1,val in [('H0old',de0),('H0new',de1),('delta',abs((v-a)-(expect1-expect0)))]:max_err[tag1]=max(val,max_err[tag1])
   if raw<=160:assert b(oldH)==b(newH)==b(raw);counts['low_exact']+=1
   else:assert newH<oldH;counts['high_changed']+=1
   assert -64<=newH<=280 and (raw>63)==(newH>63) and (raw<63)==(newH<63)
   counts['points']+=1;windows[(int(seed),tag)].append((raw,oldH,newH,newH-oldH))
 report={'point_counts':dict(counts),'max_abs_error_decimal':{k:str(v) for k,v in max_err.items()},'windows':{f'{k[0]}|{k[1]}':{'points':len(a),'raw_range':[min(x[0] for x in a),max(x[0] for x in a)],'delta_range':[min(x[3] for x in a),max(x[3] for x in a)]} for k,a in windows.items()},'old_fixture_sha256':sha(old),'log_sha256':sha(Path(log))}
 assert counts['points']==324 and counts['low_exact']==162 and counts['high_changed']==162,counts
 assert counts['historical_exact']==243 and counts['native_prior_exact']>=1,counts
 Path(out).write_text(json.dumps(report,indent=2)+'\n')
 print('ORACLE PASS',report)
if __name__=='__main__':run(sys.argv[1],sys.argv[2])
