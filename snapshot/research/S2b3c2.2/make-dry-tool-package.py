#!/usr/bin/env python3
from pathlib import Path
import json,hashlib,zipfile,sys,subprocess
d=Path(__file__).resolve().parent
if len(sys.argv)!=4:raise SystemExit('usage <prior Dry ZIP> <prior Air ZIP> <P2 original precision ZIP>')
dry,air,p2=map(Path,sys.argv[1:]);f=d/'full-reproduction';fl=f/'logs';t=f/'tool-only';mut=t/'mutations';tl=d/'tool-logs'
def h(b):return hashlib.sha256(b).hexdigest()
def sha(p):return h(p.read_bytes())
def need(x,msg):
 if not x:raise SystemExit('PACK_REJECT '+msg)
def fmap(root):return {p.relative_to(root).as_posix():sha(p) for p in root.rglob('*') if p.is_file()}
hashes=['db763cefae6dd3a971a00d597382124a51fb9a7f1455489039c8e416a174ce1b','ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6','d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9']
for a,s in zip((dry,air,p2),hashes):need(sha(a)==s,'prior exact archive')
def inventory(z):
 m={n:s for s,n in (l.split('  ',1) for l in z.read('SHA256SUMS').decode().splitlines())}
 need(z.testzip() is None and set(m)==set(z.namelist())-{'SHA256SUMS'},'prior CRC manifest')
 for n,s in m.items():need(h(z.read(n))==s,'prior member '+n)
 idx={}
 for l in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  k,size,s,n=l.split('\t');b=z.read(n);need(k not in idx and len(b)==int(size) and h(b)==s,'prior raw '+k);idx[k]=(int(size),s,n)
 return m,idx
need(json.loads((tl/'FULL-TOOL-REPRODUCE.resource.json').read_text())['exit']==0 and 'S2B3C2A_REPRODUCTION_PASS_TOOL_ONLY' in (tl/'FULL-TOOL-REPRODUCE.stdout').read_text(),'full real wrapper')
need(sum(q.startswith('GATE_PASS ') for q in (fl/'WARM-ALL47.stdout').read_text().splitlines())==47 and 'STATIC_NEGATIVES_PASS 11' in (fl/'WARM-PORTABLE-STATIC.log').read_text(),'47/11')
lock=json.loads((d/'payload/source-lock.json').read_text())
need(len(lock['sources'])==101 and len(lock['expected_classes'])==437 and len(lock['fixtures'])==43 and sha(d/'payload/source-lock.json')=='9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f','lock unchanged')
need(sha(f/'baseline-clean/actual-classes.sha256')=='9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213' and all(sha(f/'baseline-clean/classes'/n)==s for n,s in lock['expected_classes'].items()),'437 classes unchanged')
need(fmap(f/'payload')==fmap(d/'payload'),'precise full candidate actual build')
need(sha(t/'genuine-three.stdout')=='02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5' and sha(t/'extended-real.stdout')=='2404cf32fbbb1ec9a2523e3fa64b7875aa66cb2d136a21ee376db83fbc21d5ff','actual three rows')
need('ValueError: invalid hexadecimal floating-point string' in (t/'OLD-VERIFIER-RED.stderr').read_text(),'actual old error')
need(sha(d/'dry-tool-controls/verify-dry-before.py')=='e4d333583bde5395b4becfb076db593496e7ce1ddf5ab3ed19c9e9f35ce4a405' and sha(d/'verify-dry.py')=='536a6e721ff87778005d7ccfe9942769ce369ceffb3e69b9e324fe4956f1b5c9','tool exact old/new')
need(len(list(mut.glob('reject-*.stderr')))==60 and 'actual_negative_invocations=60' in (t/'TOOL-MUTATIONS.log').read_text(),'all real 60')
for mode in ('normal','OO','env1','env2'):
 need(sha(mut/f'old-{mode}.log')=='411dca6a9e61e03b0b630e66ae2f3a7fb47fad6b06d47e48b334bf9e536eaeac' and sha(mut/f'extended-{mode}.log')=='e43e1ee6aea0b9628c61eb9f795c1968f66804b1ae010488b68cffc76455eb97','old/extended modes '+mode)
need(not subprocess.check_output(['git','-C',str(f/'checkout'),'status','--porcelain','--untracked-files=all']) and subprocess.check_output(['git','-C',str(f/'checkout'),'rev-parse','HEAD']).decode().strip()=='02d90ae61cdd623514692485db580074fa76ade3','original git clean')
actual={};cross=[];pc=[];retain={}
for root,prefix in [(fl,'final-logs'),(f/'baseline-clean/gate-logs','baseline47-gate-logs')]:
 for p in root.iterdir():
  if p.is_file():actual[prefix+'/'+p.name]=p
for q in (f/'baseline-clean').glob('*-evidence'):
 for p in q.glob('*'):
  if p.is_file():actual['actual-geography-tables/'+p.relative_to(f/'baseline-clean').as_posix()]=p
with zipfile.ZipFile(dry) as dz,zipfile.ZipFile(air) as az,zipfile.ZipFile(p2) as pz:
 dm,di=inventory(dz);am,ai=inventory(az);pm,pi=inventory(pz)
 need({n.removeprefix('payload/'):s for n,s in dm.items() if n.startswith('payload/')}==fmap(d/'payload'),'every original payload byte unchanged')
 items={n:dz.read(n) for n in dm if n not in ('verify-dry.py','RAW-EVIDENCE-INDEX.tsv')}
 items['PRIOR-DRY-RAW-EVIDENCE-INDEX.tsv']=dz.read('RAW-EVIDENCE-INDEX.tsv');items['verify-dry.py']=(d/'verify-dry.py').read_bytes()
 for name,p in sorted(actual.items()):
  b=p.read_bytes();s=h(b)
  if name.startswith(('final-logs/OLD-','final-logs/NEW-')) and p.suffix in ('.stdout','.stderr'):
   size,hs,n=pi[name];need(len(b)==size and s==hs and b==pz.read(n),'P2 raw exact '+name);pc.append([name,str(size),s,n,hashes[2]]);continue
  found=False
  for idx,z,prev in [(di,dz,hashes[0]),(ai,az,hashes[1])]:
   if name in idx:
    size,hs,n=idx[name]
    if len(b)==size and s==hs:
     need(b==z.read(n),'byte mismatch');cross.append([name,str(size),s,n,prev]);found=True;break
  if not found:retain[name]=b
need(len(pc)==22,'22 P2 raw repeats')
for n in ('genuine-three.stdout','genuine-three.stderr','extended-real.stdout','OLD-VERIFIER-RED.stdout','OLD-VERIFIER-RED.stderr','TOOL-MUTATIONS.log'):retain['new-tool/'+n]=(t/n).read_bytes()
for p in mut.iterdir():
 if p.suffix in ('.stderr','.log'):retain['new-tool/mutations/'+p.name]=p.read_bytes()
for p in tl.iterdir():
 if p.is_file():retain['author-tool/'+p.name]=p.read_bytes()
for p in (d/'dry-tool-controls').iterdir():
 if p.is_file():items['dry-tool-controls/'+p.name]=p.read_bytes()
for n in ('REPRODUCE-DRY-TOOL.sh','make-dry-tool-package.py'):items[n]=(d/n).read_bytes()
def table(rs):return ('newActualLogicalPath\tbytes\tSHA256\tpriorMember\tpriorZipSHA256\n'+''.join('\t'.join(r)+'\n' for r in rs)).encode()
items['TOOL-PRIOR-EXACT-REPLAY.tsv']=table(cross);items['TOOL-P2-EXACT-REPLAY.tsv']=table(pc)
metadata={'status':'RESEARCH_HOLD_P3_TOOL_ONLY','priorDryZIP':hashes[0],'sourceLockSHA256':sha(d/'payload/source-lock.json'),'classWitnessSHA256':sha(f/'baseline-clean/actual-classes.sha256'),'oldSources':101,'oldClasses':437,'oldFixtures':43,'payloadChangedFiles':0,'old47':47,'old11':11,'actualOriginalDrySHA256':sha(fl/'dry-forward.stdout'),'oldOracleSHA256':sha(fl/'DRY-DECIMAL.log'),'newGenuineCases':3,'actualThreeSHA256':sha(t/'genuine-three.stdout'),'actualExtendedSHA256':sha(t/'extended-real.stdout'),'extendedOracleSHA256':sha(mut/'extended-normal.log'),'positiveModes':4,'negativeCases':15,'actualNegativeInvocations':60,'actualPriorRawExactReplays':len(cross),'P2RawExactReplays':22,'actual':'UNKNOWN','game':'NOT_RUN','git':'clean detached'}
items['METADATA-DRY-TOOL.json']=(json.dumps(metadata,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode()
items['REPORT-DRY-TOOL.zh-CN.md']=f'''# TerraWeave S2b3c.2.1｜P3验证器空高度合同（研究HOLD）
独立审计发现的实际错误属于工具，不是温压Java：真实GOLD完整289根证明下head 63、−41、4159，offset=Double.MIN_NORMAL，三个scale分别0x1.89ad4c2ca8e32p-1018、0x1.732e98ae78027p-1016、0x1.b55810d00645p-1017；精确差积正，普通产品次正规，原API已正确NUMERIC_UNREPRESENTABLE、height/T/p全空。旧独立验证器实际float.fromhex('NA')抛ValueError。只修verify-dry.py：按status/optional合同复核真正原Air发行数值规则、精确Fraction二进制差积、正常输入与正次正规普通产品、空高度且温压配对空、状态一致；不允许假的零产品（原Air禁止）、正常高度无值、错状态或虚假实际值，也不接受已发布次正规高度；原有效域/原误差门和真实地理输入均保留。
## 完整实际证据
- 本版原101 Java、43 fixture与437真实clean class逐byte；源锁 {metadata["sourceLockSHA256"]}，类见证 {metadata["classWitnessSHA256"]}。新增probe单独编译，不计入生产源码、没有新地理或温压算法。原47真Java/11静态、28既有地理输出、之前P2/P3/Air/Dry均真实重跑：历史{len(cross)}原始逻辑文件及P2 22原始探针与前版实际档案逐byte核对；原dry 2a7127af…c9和独立oracle 411dca6a…eac不变。
- 三真实行重新用原437类产生，三条SHA {metadata["actualThreeSHA256"]}，扩展原实际数据SHA {metadata["actualExtendedSHA256"]}；旧工具真红、修复绿。原普通/-OO/PYTHONOPTIMIZE=1/2四模式及扩展三例全部通过；15个完整原始记录突变×4模式＝60实际明确拒绝，不用parser偶然报错作为通过；全部拒绝日志、原真实三条及生成突变脚本随附。之前断线前一次测试写错期望诊断前缀（验证器已真实拒绝），修正匹配而不改变标准。云工作区一次临时丢失；以原精确Library ZIP和bundle恢复，已重新跑完整且实际记录在本包，未冒称丢失的旧临时证据仍在。
- 完整实际复现资源 {(tl/'FULL-TOOL-REPRODUCE.resource.json').read_text().strip()}。尚未独立复验这次修订，不因工具变更自行增加工程分。
## 复现
bash REPRODUCE-DRY-TOOL.sh <原精确02d90ae bundle> <新空目录>。完整原研究源、测试、历史原件SHA、独立新工具与日志。原版 {hashes[0]} 另存未覆盖。真实Air/T/p/湿度/雨与实际游戏、FULL、兼容性/视觉仍UNKNOWN/NOT_RUN，不发安装JAR，不改变共同main或正式存档。研究HOLD。
'''.encode()
bysha={h(b):n for n,b in items.items()};ix=['logicalPath\tbytes\tSHA256\tstoredMember']
for logical,b in sorted(retain.items()):
 s=h(b);n=bysha.get(s)
 if n is None:n='raw-by-sha/'+s;items[n]=b;bysha[s]=n
 ix.append('\t'.join([logical,str(len(b)),s,n]))
items['RAW-EVIDENCE-INDEX.tsv']=('\n'.join(ix)+'\n').encode()
items['SHA256SUMS']=''.join(h(b)+'  '+n+'\n' for n,b in sorted(items.items())).encode()
out=d/'TerraWeave-S2b3c2.1-P3-验证器空高度合同-Research-HOLD.zip'
need(not out.exists(),'no overwrite')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
 for n,b in sorted(items.items()):z.writestr(n,b)
need(out.stat().st_size<=5_000_000,'5MB cap')
with zipfile.ZipFile(out) as z:
 need(z.testzip() is None and len(z.namelist())==len(items) and all(z.read(n)==b for n,b in items.items()),'archive verify')
 for l in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  k,size,s,n=l.split('\t');b=z.read(n);need(len(b)==int(size) and h(b)==s,'actual raw '+k)
print(json.dumps(metadata,ensure_ascii=False,sort_keys=True))
print(json.dumps({'file':out.name,'bytes':out.stat().st_size,'sha256':sha(out),'entries':len(items),'manifestEntries':len(items)-1},ensure_ascii=False))
