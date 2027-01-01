#!/usr/bin/env python3
"""Independent Decimal60 physical-law oracle and checks against frozen authoritative data."""
from pathlib import Path
from decimal import Decimal as D,localcontext
from collections import Counter,defaultdict
import hashlib,sys,math,struct
p=Path(__file__).resolve().parent;log=p/'logs';ref=p/'reference'
def need(v,m):
 if not v:raise SystemExit('FAIL '+m)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def rows(p):return [l.split('\t') for l in p.read_text().splitlines()]
def hx(s):return D.from_float(float.fromhex(s))
def key(x):return tuple(map(int,x))
maxerr=D(0)
def close(h,expected,reason):
 global maxerr
 v=hx(h);e=abs(v-expected)
 if expected==0:need(e==0,reason)
 else:
  rel=e/abs(expected);maxerr=max(maxerr,rel);need(rel<=D('1e-12'),reason+' '+str(rel))
def calc(t,p,m):
 t,p,m=map(D,[t,p,m]);eps=D('.622')
 es=D('611.2')*(D('17.67')*t/(t+D('243.5'))).exp()
 r=eps*es/(p-es);q=r/(1+r)
 return es,r,q,m*r
def put(m,k,v):
 need(k not in m,'duplicate '+str(k));m[k]=v
with localcontext() as ctx:
 ctx.prec=60
 need(sha(ref/'s2b3a.tsv')=='a38bf96c3d6fcbe770afd2a5beb9e5a9c07fb99a65cbd85f15c117e12b5c59e7','old tag ledger SHA')
 need(sha(ref/'wind.tsv')=='fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08','old direction SHA')
 warm=log/'warm-final-forward.stdout';cap=log/'capacity-forward.stdout'
 need(warm.read_bytes()==(log/'warm-final-reverse.stdout').read_bytes(),'warm reverse differs')
 need(cap.read_bytes()==(log/'capacity-reverse.stdout').read_bytes(),'joint reverse differs')
 got=set();total=[];scales=set();summary=None
 for r in rows(warm):
  if r[0]=='WARM_CASE':
   t,pressure=key(r[1:3]);need((t,pressure) not in got,'duplicate warm grid');got.add((t,pressure))
   need(r[7:]==['CAPACITY_ONLY_ASSUMED','ACTUAL_RH_P_UNKNOWN'],'unknown total mislabeled')
   for h,v in zip(r[3:7],calc(t,pressure,100)):close(h,v,'warm grid '+str((t,pressure)))
  elif r[0]=='EXPLICIT_TOTAL':
   mt=hx(r[1]);es,rs,qs,c=calc(15,100000,100);rv=mt/100;q=mt/(100+mt);e=D(100000)*rv/(D('.622')+rv);rh=e/es
   for h,v in zip(r[2:6],[rv,q,e,rh]):close(h,v,'explicit synthetic total')
   need(abs(hx(r[6])-(mt-c))<D('2e-15'),'signed capacity difference')
   if abs(mt-c)<D('1e-12'):need(r[7]=='AT_OR_NUMERIC_BOUNDARY','near-equality no physical claim')
   else:need(r[7]==('BELOW_MODEL_CAPACITY' if mt<c else 'ABOVE_MODEL_CAPACITY'),'model comparison')
   need(r[8]=='NO_CONDENSATION_OR_RAIN','no real rain')
   total.append(mt)
  elif r[0]=='SCALE':
   s=int(r[1]);scales.add(s);need(hx(r[2])==D(s*s) and hx(r[3])==D(100*s*s),'equal area units')
   close(r[4],calc(15,100000,100*s*s)[3],'scale capacity')
  elif r[0]=='PASS_S2B3B_WARM_CAPACITY_ONLY':summary=r
  else:raise SystemExit('unexpected warm row '+r[0])
 need(got=={(t,p) for t in [0,5,10,15,20,30,35] for p in [50000,60000,80000,100000,101325,110000]} and scales=={1,12,16,22} and len(total)==6,'fixed 42 grid/6 totals/4 scale')
 need(summary[1:]==['checks=248','rejected=25','42_WARM_CASES','ACTUAL_HUMIDITY_WATER_RAIN_UNKNOWN'],'warm summary')
 # Candidate new diagnostic rows may be added only; all frozen underlying
 # geography, ray edges, positions, packets and existing controls are exact.
 old_rows=rows(ref/'s2b3a.tsv');new_rows=rows(cap)
 added={'CAPACITY_PACKET','CAPACITY_UNASSIGNED','CAPACITY_TRIAL','PRESSURE_REFERENCE','PRESSURE_PATH_SUMMARY','PASS_S2B3B_ASSUMED_CAPACITY_WITH_REAL_FINITE_TAG'}
 need([r for r in new_rows if r[0] not in added]==[r for r in old_rows if r[0]!='PASS_S2B3A_FINITE_TAG_RESEARCH_ONLY'],'old underlying joint data changed')
 trials={'short5:-1:12:600:8:1:33':(45,27),'expanded33:-1:12:600:8:1:33':(72,0)}
 original={}
 path=set()
 for r in old_rows:
  if r[0]=='PACKET':
   if r[1] in trials:put(original,(r[1],key(r[2:4])),r)
   if r[1].startswith(('short5','expanded33')):
    for el in r[13].split(','):
     if el:path.add(tuple(map(int,el.split('>')[0].split(':'))))
    if r[6]=='RETAINED':path.add(key(r[7:9]))
 centres={}
 for r in rows(ref/'wind.tsv'):
  if r[0]=='WIND':
   k=key(r[1:3]);v=hx(r[6]);need(k not in centres or centres[k]==v,'both seasons same H0');centres[k]=v
 need(len(path)==11 and all(centres[k]<63 for k in path),'actual path no known above-datum centre')
 capgot={};unassigned={};gtrials={};pressure={};psummary=None;final=None
 for r in new_rows:
  if r[0]=='CAPACITY_PACKET':
   k=(r[1],key(r[2:4]));old=original[k]
   need(old[6]=='RETAINED' and key(r[4:6])==key(old[7:9]) and key(r[6:8])==key(old[4:6]),'candidate assigned wrong retained packet')
   need(r[12]=='ASSUMED_T15C_P100KPA_TOTAL_UNKNOWN','actual total falsely known')
   for h,v in zip(r[8:12],calc(15,100000,int(r[7]))):close(h,v,'retained conditional capacity')
   put(capgot,k,r)
  elif r[0]=='CAPACITY_UNASSIGNED':
   k=(r[1],key(r[2:4]));old=original[k]
   need(old[6]==r[4]=='EXTERIOR_UNRESOLVED' and key(r[5:7])==key(old[4:6]) and r[7]=='UNKNOWN_ACTUAL_TOTAL_OR_CAPACITY','out of domain not silently returned')
   put(unassigned,k,r)
  elif r[0]=='CAPACITY_TRIAL':
   name=r[1];ret,na,tag,dry=key(r[2:6]);need((ret,na)==trials[name] and tag==ret*144 and dry==ret*14400,'conditional partition budget')
   for v in r[6:8]:close(v,calc(15,100000,dry)[3],'retained total estimated capacity')
   need(r[8]=='ASSUMED_T15C_P100KPA_TOTAL_UNKNOWN_NO_RAIN','no actual result')
   put(gtrials,name,(ret,na,tag,dry))
  elif r[0]=='PRESSURE_REFERENCE':
   k=key(r[1:3]);h0=hx(r[3]);s=int(r[4])
   need(k in centres and h0==centres[k] and s in [1,12,16,22] and r[6]=='H0_REFERENCE_ONLY_ACTUAL_AIR_LEVEL_UNKNOWN','actual H0 not true air reference')
   if h0<63:need(r[5]=='NA','subdatum pressure generated')
   else:close(r[5],D(101325)*(-(h0-63)*s/D(8400)).exp(),'conditional pressure Pa')
   put(pressure,(k,s),r[5])
  elif r[0]=='PRESSURE_PATH_SUMMARY':psummary=r
  elif r[0]=='PASS_S2B3B_ASSUMED_CAPACITY_WITH_REAL_FINITE_TAG':final=r
 need(len(capgot)==117 and len(unassigned)==27 and capgot.keys()|unassigned.keys()==original.keys() and not capgot.keys()&unassigned.keys(),'117 retained +27 unassigned exactly once')
 need(gtrials.keys()==trials.keys(),'partition diagnostics completeness')
 need(len(pressure)==132 and sum(v!='NA' for v in pressure.values())==32 and all(pressure[(k,s)]=='NA' for k in path for s in [1,12,16,22]),'8 high, 25 low, 11 path empty')
 need(psummary[1:]==['8','25','11','44','NO_ACTUAL_T_PRESSURE_HUMIDITY_RAIN'],'pressure scope summary')
 need(final[1:]==['checks=51121','rejected=29','2_PARTITION_TRIALS','44_PATH_PRESSURE_EMPTY','NO_ACTUAL_HUMIDITY_OR_RAIN'],'actual joint summary')
 print('PASS_WARM_DECIMAL60_ORACLE 42_TP_GRID 6_EXPLICIT_TOTAL 4_SCALES 117_RETAINED 27_UNASSIGNED 2_PARTITION_CAPACITY 132_PRESSURE_REFERENCES 44_PATH_UNKNOWN')
 print('MAX_RELATIVE_NUMERICAL_ERROR',maxerr,'(formula comparison only; not physical predictive accuracy)')
 print('OLD_GEOGRAPHIC_BODY_IDENTICAL; WARM_SHA',sha(warm),'CONDITIONAL_JOINT_SHA',sha(cap))
