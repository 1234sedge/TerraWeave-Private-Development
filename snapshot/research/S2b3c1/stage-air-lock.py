#!/usr/bin/env python3
"""Fresh compiled exact S2b3b-P2 source selection plus air reference research
and verification sources only. All prior 427 class bytes must remain exact."""
from pathlib import Path
import json,hashlib,subprocess,runpy
d=Path(__file__).resolve().parent;p=d/'payload'
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
def need(ok,msg):
 if not ok:raise SystemExit(msg)
base=p/'source-lock.json'
need(sha(base)==sha(d/'exact-p2-source-lock.json')=='690a064aa7473f293461f32767543c259d1c8731d9ceff417973b54e7fec8afe','incorrect prior source lock')
old=json.loads(base.read_text());lock=json.loads(base.read_text())
for row in lock['sources']:need(sha(p/'src'/row['role']/row['java'])==row['sha256'],'prior source drift '+row['java'])
for row in lock['fixtures']:need(sha(p/'fixtures'/row['target'])==row['sha256'],'fixture drift')
new={'tw/geo/AirReferenceScope.java':('research','S2b3c.1 finite once sampled H0+private model-root geometry reference, explicitly no actual weather/water'),
     'tw/geo/AirReferenceActualGate.java':('verification','Actual fixed 373-column, 1492-scenario plus owner/revision/datum/geometry controls')}
for name,(role,reason) in new.items():
 loc=p/'src'/role/name
 lock['sources'].append({'java':name,'role':role,'path':'s2b3c1-baseline-recovery/future-work/payload/src/'+role+'/'+name,'sha256':sha(loc),'reason':reason})
entry=runpy.run_path(str(p/'research_entry.py'))
common=entry['evidence_java']('java')+['-XX:-UsePerfData','-m','jdk.compiler/com.sun.tools.javac.Main','-source','21','-target','21','-encoding','UTF-8','-implicit:none','-sourcepath',str(d/'empty-sourcepath')]
byclass={}
for label,roles,dst in [('core',{'core'},d/'compiler-core-final'),('research-verification',{'research','verification'},d/'compiler-research-final')]:
 files=[str(p/'src'/s['role']/s['java']) for s in lock['sources'] if s['role'] in roles]
 cmd=common+['-cp',str(d/'compiler-core-final'),'-d',str(dst)]+files
 (d/'logs'/('FINAL-WITNESS-'+label+'.command.json')).write_text(json.dumps(cmd,ensure_ascii=False)+'\n')
 with (d/'logs'/('FINAL-WITNESS-'+label+'.stdout')).open('wb') as so,(d/'logs'/('FINAL-WITNESS-'+label+'.stderr')).open('wb') as se:r=subprocess.run(cmd,stdout=so,stderr=se)
 need(r.returncode==0,'fresh source compilation failed '+label)
 for q in dst.rglob('*.class'):
  name=q.relative_to(dst).as_posix();need(name not in byclass,'role shadow '+name);byclass[name]=sha(q)
 print('FRESH_COMPILE',label,len(files))
prev=old['expected_classes'];need(len(prev)==427 and all(byclass.get(n)==h for n,h in prev.items()),'previous class bytes drift')
added=set(byclass)-set(prev);wanted={'tw/geo/AirReferenceScope.class','tw/geo/AirReferenceScope$Scenario.class','tw/geo/AirReferenceScope$Status.class','tw/geo/AirReferenceScope$Reference.class','tw/geo/AirReferenceScope$MarineEvidence.class','tw/geo/AirReferenceActualGate.class'}
need(added==wanted,'unexpected new class hierarchy '+str(added))
rows=['class\tpriorP2SHA256\tairReferenceSHA256\tstatus']
for name in sorted(byclass):
 before=prev.get(name,'ABSENT');after=byclass[name]
 rows.append('\t'.join([name,before,after,'NEW_RESEARCH_OR_VERIFICATION' if before=='ABSENT' else 'IDENTICAL']))
(d/'CLASS-AIR-TRANSITION.tsv').write_text('\n'.join(rows)+'\n')
lock['expected_classes']=byclass
lock['research_id']='S2b3c1-finite-owned-air-reference'
lock['scope']='RESEARCH ONLY: unchanged S2b3b-P2 and previous 427 classes, new finite H0-bound conditional marine reference and real verification. Actual water/air/weather/T/p/humidity unknown. No phase change, precipitation, Minecraft or release.'
base.write_text(json.dumps(lock,ensure_ascii=False,indent=2,sort_keys=True)+'\n',encoding='utf-8',newline='\n')
entry['verify_payload'](p)
witness=''.join(h+'  '+n+'\n' for n,h in sorted(byclass.items())).encode()
print('NEW_AIR_LOCK',sha(base),'classes',len(byclass),'prior_identical',len(prev),'new',len(added),'sources',len(lock['sources']),'witness',hashlib.sha256(witness).hexdigest())
