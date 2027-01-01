#!/usr/bin/env python3
"""Complete frozen real evidence plus strict independent mutation controls."""
from pathlib import Path
import hashlib,os,sys,subprocess,math
from fractions import Fraction
def need(ok,why):
 if not ok:raise SystemExit('TOOL_GATE_FAIL '+str(why))
def h(b):return hashlib.sha256(b).hexdigest()
if len(sys.argv)!=5:raise SystemExit('usage: verify-tool-mutations.py <verifier.py> <old-real.stdout> <3-real.stdout> <new-result-dir>')
v,oldp,probe,out=map(Path,sys.argv[1:]);v=v.resolve();out.mkdir()
old=oldp.read_bytes();need(h(old)=='2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9','old frozen real stdout')
need(h(probe.read_bytes())=='02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5','actual independently registered three rows')
true=[r.split('\t') for r in probe.read_text().splitlines()]
need(len(true)==3 and [int(r[11]) for r in true]==[63,-41,4159],'three true datum cases')
for r in true:
 yf,hf,sf,off=map(float.fromhex,(r[20],r[19],r[16],r[17]));x=(Fraction(yf)-Fraction(hf))*Fraction(sf);rounded=(yf-hf)*sf
 need(0<x<Fraction(sys.float_info.min) and 0<rounded<sys.float_info.min and off==sys.float_info.min and r[23:27]==['NUMERIC_UNREPRESENTABLE','NA','NA','NA'],'true independently verified subnormal')
 print('TRUE_SUBNORMAL',r[1],rounded.hex(),x.numerator.bit_length(),x.denominator.bit_length(),h(('\t'.join(r)+'\n').encode()),flush=True)
valid=old+probe.read_bytes();(out/'real-extended.stdout').write_bytes(valid)
a=true[0]
normal=next(r.split('\t') for r in old.decode().splitlines() if r.startswith('CONTROL\tlevel-2\t'))
tiny=next(r.split('\t') for r in old.decode().splitlines() if r.startswith('CONTROL\ttiny-gradient-lost\t'))
cases=[]
def case(name,row,changes,expected):
 r=row.copy();r[1]='tool-invalid-'+name
 for i,val in changes.items():r[i]=val
 b=old+('\t'.join(r)+'\n').encode();p=out/(name+'.raw');p.write_bytes(b);cases.append((name,p,expected))
case('status-conditional',a,{23:'CONDITIONAL_DRY_REFERENCE'},'empty represented height requires numeric-unrepresentable')
case('status-unresolved',a,{23:'UNRESOLVED_SURFACE'},'empty represented height requires numeric-unrepresentable')
case('status-outside',a,{23:'OUTSIDE_SUPPORTED_HEIGHT'},'empty represented height requires numeric-unrepresentable')
case('T-not-empty',a,{25:'0x1.2p8'},'empty represented height requires numeric-unrepresentable')
case('p-not-empty',a,{26:'0x1.8p16'},'empty represented height requires numeric-unrepresentable')
case('forged-upstream-unknown',a,{21:'UNRESOLVED_SURFACE',23:'UNRESOLVED_SURFACE'},'unknown empty')
case('normal-no-height',normal,{23:'NUMERIC_UNREPRESENTABLE',24:'NA',25:'NA',26:'NA'},'empty represented height requires positive subnormal represented product')
case('tiny-normal-no-height',tiny,{24:'NA'},'empty represented height requires positive subnormal represented product')
case('fake-zero',a,{20:a[19]},'empty represented height requires issued positive Air location')
case('bad-source-scale',a,{16:'0x0.0000000000001p-1022'},'empty represented height requires finite normal source scale')
case('bad-source-offset',a,{17:'0x0.0000000000001p-1022'},'empty represented height requires finite normal source scale')
case('changed-sample-ulp',a,{20:math.nextafter(float.fromhex(a[20]),math.inf).hex()},'empty represented height requires issued positive Air location')
case('published-subnormal-height',a,{24:((float.fromhex(a[20])-float.fromhex(a[19]))*float.fromhex(a[16])).hex()},'published represented height must be finite normal')
case('actual-temperature-forged',a,{27:'288.15'},'actual state must remain all unknown')
case('wrong-root',a,{18:'43:-19'},'real model root/datum')
modes=[('normal',[],None),('OO',['-OO'],None),('env1',[],'1'),('env2',[],'2')]
def invoke(mode,path):
 name,flags,opt=mode;env=dict(os.environ);env.pop('PYTHONOPTIMIZE',None)
 if opt is not None:env['PYTHONOPTIMIZE']=opt
 return subprocess.run([sys.executable,'-B',*flags,str(v),str(path.resolve())],env=env,capture_output=True)
positive={};fail=0
for mode in modes:
 name=mode[0]
 for label,path in [('old',oldp),('extended',out/'real-extended.stdout')]:
  proc=invoke(mode,path);need(proc.returncode==0 and not proc.stderr and b'S2B3C2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' in proc.stdout,'valid '+name+' '+label)
  if label in positive:need(positive[label]==proc.stdout,'optimization output drift '+label)
  else:positive[label]=proc.stdout
  (out/f'{label}-{name}.log').write_bytes(proc.stdout)
 for label,path,reason in cases:
  proc=invoke(mode,path);err=proc.stderr.decode()
  need(proc.returncode==1 and 'DRY_DECIMAL_REJECT '+reason in err and 'Traceback' not in err,'wrong mutation result '+name+'/'+label+': '+err[-200:])
  (out/f'reject-{name}-{label}.stderr').write_bytes(proc.stderr);fail+=1
  print('GENUINE_TOOL_MUTATION_REJECT',name,label,reason,flush=True)
print('DRY_TOOL_P3_PASS genuine_subnormal=3 old_modes=4 extended_modes=4 negative_cases='+str(len(cases))+' actual_negative_invocations='+str(fail),'old_oracle_sha='+h(positive['old']),'extended_oracle_sha='+h(positive['extended']),flush=True)
