#!/usr/bin/env python3
"""Only two additional research/verification sources; old source and class byte identity."""
from pathlib import Path
import json,hashlib,subprocess,runpy
d=Path(__file__).resolve().parent;p=d/'payload'
def h(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def need(ok,m):
 if not ok:raise SystemExit(m)
base=p/'source-lock.json'
need(h(base)==h(d/'exact-air-source-lock.json')=='1c3278aafc27bd2b9aebbb18b3587668767111c1f6820b5e5d89d52cb6849d43','prior exact air lock')
old=json.loads(base.read_text());lock=json.loads(base.read_text())
need(len(old['sources'])==99 and len(old['expected_classes'])==433 and len(old['fixtures'])==43,'old selection')
for s in old['sources']:need(h(p/'src'/s['role']/s['java'])==s['sha256'],'prior source '+s['java'])
for f in old['fixtures']:need(h(p/'fixtures'/f['target'])==f['sha256'],'prior fixture drift')
new={'tw/climate/ConditionalDryReferenceAtmosphere.java':('research','S2b3c.2 authentic AirReference conditional dry constant-g one-layer scientific reference only'),
     'tw/climate/DryReferenceActualGate.java':('verification','actual same 1492 scenario provenance, real nonroot, strict 11km exact and tiny gradient boundaries, concurrent read-only dense numeric sweep')}
for name,(role,reason) in new.items():
 loc=p/'src'/role/name;lock['sources'].append({'java':name,'role':role,'path':'s2b3c2-baseline/candidate/payload/src/'+role+'/'+name,'sha256':h(loc),'reason':reason})
entry=runpy.run_path(str(p/'research_entry.py'));empty=d/'empty-sourcepath';empty.mkdir()
common=entry['evidence_java']('java')+['-XX:-UsePerfData','-m','jdk.compiler/com.sun.tools.javac.Main','-source','21','-target','21','-encoding','UTF-8','-implicit:none','-sourcepath',str(empty)]
allclasses={}
for label,roles,dst in [('core',{'core'},d/'compiler-core-final'),('research-verification',{'research','verification'},d/'compiler-research-final')]:
 dst.mkdir();fs=[str(p/'src'/s['role']/s['java']) for s in lock['sources'] if s['role'] in roles]
 cmd=common+['-cp',str(d/'compiler-core-final'),'-d',str(dst)]+fs
 (d/'logs'/('DRY-WITNESS-'+label+'.command.json')).write_text(json.dumps(cmd)+'\n')
 with (d/'logs'/('DRY-WITNESS-'+label+'.stdout')).open('wb') as o,(d/'logs'/('DRY-WITNESS-'+label+'.stderr')).open('wb') as e:
  rc=subprocess.run(cmd,stdout=o,stderr=e).returncode
 need(rc==0,'fresh compile '+label)
 for q in dst.rglob('*.class'):
  n=q.relative_to(dst).as_posix();need(n not in allclasses,'unexpected shadow');allclasses[n]=h(q)
 print('DRY_FRESH_COMPILE',label,len(fs))
prev=old['expected_classes'];need(all(allclasses.get(n)==v for n,v in prev.items()),'prior class changed')
added=set(allclasses)-set(prev);want={'tw/climate/ConditionalDryReferenceAtmosphere.class','tw/climate/ConditionalDryReferenceAtmosphere$Result.class','tw/climate/ConditionalDryReferenceAtmosphere$Status.class','tw/climate/DryReferenceActualGate.class'}
need(added==want,'unexpected new classes '+str(added))
lines=['class\tpriorAirSHA256\tdrySHA256\tstatus']
for n in sorted(allclasses):lines.append('\t'.join([n,prev.get(n,'ABSENT'),allclasses[n],'NEW' if n in added else 'IDENTICAL']))
(d/'CLASS-DRY-TRANSITION.tsv').write_text('\n'.join(lines)+'\n')
lock['expected_classes']=allclasses
lock['research_id']='S2b3c2-dry-static-one-layer-conditional-reference'
lock['scope']='RESEARCH ONLY: byte-identical S2b3c1 sources/classes and previous tests. New dry static constant-g conditional mathematical atmosphere, real AirReference owner, no actual T/p/water/q/RH/phase/rain or Minecraft.'
base.write_text(json.dumps(lock,ensure_ascii=False,indent=2,sort_keys=True)+'\n',encoding='utf-8',newline='\n')
entry['verify_payload'](p)
witness=''.join(v+'  '+n+'\n' for n,v in sorted(allclasses.items())).encode()
(d/'candidate437-actual-classes.sha256').write_bytes(witness)
print('NEW_DRY_LOCK',h(base),'sources',len(lock['sources']),'classes',len(allclasses),'old_identical',len(prev),'witness',hashlib.sha256(witness).hexdigest())
