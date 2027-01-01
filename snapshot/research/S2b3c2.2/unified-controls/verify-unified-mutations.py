#!/usr/bin/env python3
"""Four real Python modes, registered scope/source mutations, independent
numerical publication mutations and explicitly untrusted numeric-only case."""
from pathlib import Path
import os,sys,math,hashlib,subprocess,tempfile,shutil
def h(b):return hashlib.sha256(b).hexdigest()
def need(ok,msg):
 if not ok:raise SystemExit('UNIFIED_TOOL_GATE_FAIL '+str(msg))
if len(sys.argv)!=6:raise SystemExit('usage <verifier> <old actual> <three actual> <six actual> <new out>')
v,base,three,six,out=map(Path,sys.argv[1:]);v=v.resolve();out.mkdir()
b0,b1,b2=map(Path.read_bytes,(base,three,six))
need(h(b0)=='2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9'
 and h(b1)=='02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5'
 and h(b2)=='4920f8468a40b16385438c7f8ae7fb3f34dbfe2e371699a3f71b8ec3fb24d39e','exact real source inputs')
rr=lambda b:[x.split('\t') for x in b.decode().splitlines()]
def bytes_(rs):return ''.join('\t'.join(r)+'\n' for r in rs).encode()
full21=rr(b0+b1);full22=rr(b0+b1+b2)
pos21=out/'real-tool21.stdout';pos21.write_bytes(b0+b1)
pos22=out/'real-tool22.stdout';pos22.write_bytes(b0+b1+b2)
a=rr(b1)[0];sixrows=rr(b2)
normal=next(r for r in rr(b0) if r[0]=='CONTROL' and r[1]=='level-2')
tiny=next(r for r in rr(b0) if r[0]=='CONTROL' and r[1]=='tiny-gradient-lost')
sweep=next(r for r in rr(b0) if r[0]=='SWEEP');fixed=next(r for r in rr(b0) if r[0]=='FIXED')
cases=[];numeric=[]
def replace(rs,old,new):
 indexes=[i for i,r in enumerate(rs) if r==old]
 need(len(indexes)==1,'real source unique exact row');x=rs.copy();x[indexes[0]]=new;return x
def make(label,old,changes,reason,scope='tool22',num_reason=None):
 r=old.copy()
 for i,val in changes.items():r[i]=val
 buf=bytes_(replace(full21 if scope=='tool21' else full22,old,r));path=out/(label+'.raw');path.write_bytes(buf)
 cases.append((label,path,scope,reason))
 if num_reason is not None:
  p=out/(label+'-numeric.raw');p.write_bytes(bytes_([r]));numeric.append((label,p,num_reason))
src='registered source identity/scope mismatch'
status='discrete publication status'
height='discrete height availability'
pair='discrete paired temperature/pressure availability'
unknown='unknown source has no root'
actual='actual state must remain all unknown'
issued='issued positive Air location'
norm='finite normal source scale and offset'
# Original 15 mutation categories, keep full registered input and replace the
# actual row rather than accepting a fabricated extra control. Independently
# check numeric-only failure where the error is meaningful absent provenance.
make('old-status-conditional',a,{23:'CONDITIONAL_DRY_REFERENCE'},status,'tool21',status)
make('old-status-unresolved',a,{23:'UNRESOLVED_SURFACE'},status,'tool21',status)
make('old-status-outside',a,{23:'OUTSIDE_SUPPORTED_HEIGHT'},status,'tool21',status)
make('old-T-not-empty',a,{25:'0x1.2p8'},pair,'tool21',pair)
make('old-p-not-empty',a,{26:'0x1.8p16'},pair,'tool21',pair)
make('old-forged-upstream-unknown',a,{21:'UNRESOLVED_SURFACE',23:'UNRESOLVED_SURFACE'},src,'tool21',unknown)
make('old-normal-no-height',normal,{23:'NUMERIC_UNREPRESENTABLE',24:'NA',25:'NA',26:'NA'},status,'tool21',status)
make('old-tiny-normal-no-height',tiny,{24:'NA'},height,'tool21',height)
make('old-fake-zero',a,{20:a[19]},src,'tool21',issued)
make('old-bad-source-scale',a,{16:'0x0.0000000000001p-1022'},src,'tool21',norm)
make('old-bad-source-offset',a,{17:'0x0.0000000000001p-1022'},src,'tool21',norm)
make('old-changed-sample-ulp',a,{20:math.nextafter(float.fromhex(a[20]),math.inf).hex()},src,'tool21',issued)
make('old-published-subnormal-height',a,{24:((float.fromhex(a[20])-float.fromhex(a[19]))*float.fromhex(a[16])).hex()},height,'tool21',height)
make('old-actual-temperature-forged',a,{27:'288.15'},actual,'tool21',actual)
make('old-wrong-root',a,{18:'43:-19'},src,'tool21')
# Three actual neighboring states on each side. 3u cannot permit fake field.
for i in (0,2,4):
 sub,nor=sixrows[i:i+2];head=sub[11]
 make('near-fake-normal-height-'+head,sub,{24:'0x1.0p-1022'},height,'tool22',height)
 make('near-normal-missing-height-'+head,nor,{24:'NA'},height,'tool22',height)
# Identity binding must cover all actual CONTROL and SWEEP source properties,
# not merely root number, and not create a new geo authority in Python.
r=sixrows[0]
for label,ix,val in [('identity',2,'wrong-world-identity'),('seed',3,'42'),('dimension',4,'wrong-dim'),('rules',5,'wrong-rules'),('profile',6,'wrong-profile'),('producer',7,'wrong-producer'),('epoch',8,'1'),('min',9,'-65'),('max',10,'321'),('sea',11,'62'),('x',12,'21761'),('z',13,'-9471'),('role',14,'WIND_PARENT'),('scene',15,'wrong-scene'),('scale',16,'0x1.0p-1021'),('offset',17,'0x1.0p-1021'),('head',19,'0x1.fcp5'),('source-state',21,'UNRESOLVED_SURFACE')]:
 make('registration-'+label,r,{ix:val},src)
make('registration-sweep-world',sweep,{2:'wrong-world-identity'},src)
make('registration-fixed-world',fixed,{2:'wrong-world-identity'},src)
# Three explicit missing, extra, and duplicate registered records.
for label,rs in [('registration-drop',full22[:-1]),('registration-extra',full22+[r]),('registration-duplicate-replace',full22[:-1]+[r])]:
 path=out/(label+'.raw');path.write_bytes(bytes_(rs));cases.append((label,path,'tool22','registered source identity/scope'))
# Numeric tolerances are still live after legal state and field shape.
make('legal-state-wrong-T',normal,{25:'0x1.2p8'},'analytical relative bound','tool22','analytical relative bound')
make('legal-state-wrong-p',normal,{26:'0x1.8b00p16'},'analytical relative bound','tool22','analytical relative bound')
# External numeric-only is explicitly not provenance; a syntactically valid
# alternative world can be audited mathematically but cannot pass registered.
external=r.copy();external[2]='not-a-registered-world'
ext=out/'external-numeric-only.raw';ext.write_bytes(bytes_([external]))
modes=[('normal',[],None),('OO',['-OO'],None),('env1',[],'1'),('env2',[],'2')]
def invoke(mode,path,authority=None,script=v):
 name,flags,opt=mode;env=dict(os.environ);env.pop('PYTHONOPTIMIZE',None)
 if opt:env['PYTHONOPTIMIZE']=opt
 extra=['--numeric-only'] if authority=='numeric' else (['--authority',authority] if authority else [])
 return subprocess.run([sys.executable,'-B',*flags,str(script),*extra,str(path.resolve())],env=env,capture_output=True)
positive={};neg=0;nneg=0;prior=0
def rejected(mode,label,p,scope,reason):
 proc=invoke(mode,p,scope);err=proc.stderr.decode()
 need(proc.returncode==1 and 'DRY_DECIMAL_REJECT '+reason in err and 'Traceback' not in err,'incorrect negative '+mode[0]+'/'+label+':'+err[-300:])
 (out/f'reject-{mode[0]}-{label}.stderr').write_bytes(proc.stderr)
 print('UNIFIED_EXPLICIT_REJECT',mode[0],label,reason,flush=True)
for mode in modes:
 for label,p,scope in [('old',base,'base'),('three',pos21,'tool21'),('six',pos22,'tool22'),('external-math-only',ext,'numeric')]:
  proc=invoke(mode,p,scope);need(proc.returncode==0 and not proc.stderr,'positive '+mode[0]+'/'+label+':'+proc.stderr.decode()[-200:])
  mark=b'NOT_SOURCE_AUTHENTICATED' if scope=='numeric' else b'DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS'
  need(mark in proc.stdout and (scope!='numeric' or b'DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' not in proc.stdout),'separate numeric/provenance output')
  if label in positive:need(positive[label]==proc.stdout,'mode-dependent positive '+label)
  else:positive[label]=proc.stdout
  (out/f'positive-{mode[0]}-{label}.log').write_bytes(proc.stdout)
 for label,p,scope,reason in cases:
  rejected(mode,label,p,scope,reason);neg+=1;prior+=label.startswith('old-')
 for label,p,reason in numeric:
  rejected(mode,label+'-numeric',p,'numeric',reason);nneg+=1
 # A standalone numeric audit of an unregistered world does not authorize
 # source provenance. A registered six-record scope cannot hide missing rows.
 rejected(mode,'external-required-registration',ext,'tool22','registered source identity/scope row count');neg+=1
# A tampered trusted source projection itself must fail BEFORE numeric audit.
with tempfile.TemporaryDirectory(dir=out) as tmp:
 q=Path(tmp);shutil.copy(v,q/'verify-dry.py');shutil.copytree(v.parent/'authority',q/'authority')
 p=q/'authority/base-source.tsv';s=p.read_bytes();p.write_bytes(s.replace(b'09-public-macro-map',b'wrong-controller',1))
 proc=invoke(modes[1],base,'base',q/'verify-dry.py')
 need(proc.returncode==1 and b'DRY_DECIMAL_REJECT authenticated source registration base' in proc.stderr and b'Traceback' not in proc.stderr,'tampered source projection fail closed')
 (out/'reject-OO-tampered-registration.stderr').write_bytes(proc.stderr);neg+=1
need(prior==60,'preserved original 60 negative calls')
print('UNIFIED_P3_PASS registered_negative='+str(neg),'numeric_negative='+str(nneg),'old_60='+str(prior),'positive=16','base='+h(positive['old']),'three='+h(positive['three']),'six='+h(positive['six']),flush=True)
