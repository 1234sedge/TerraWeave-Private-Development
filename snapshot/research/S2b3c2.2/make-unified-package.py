#!/usr/bin/env python3
from pathlib import Path
import hashlib,json,zipfile,sys,subprocess
d=Path(__file__).resolve().parent
if len(sys.argv)!=5:raise SystemExit('usage <old .2.1 ZIP> <.2 ZIP> <Air ZIP> <P2 raw ZIP>')
inputs=list(map(Path,sys.argv[1:]));f=d/'full-reproduction';fl=f/'logs';u=f/'unified-tool';mut=u/'mutations';logs=d/'unified-logs'
def h(b):return hashlib.sha256(b).hexdigest()
def sha(p):return h(p.read_bytes())
def need(ok,m):
 if not ok:raise SystemExit('UNIFIED_PACK_REJECT '+m)
def fmap(p):return {q.relative_to(p).as_posix():sha(q) for q in p.rglob('*') if q.is_file()}
hashes=['00b09d3252474d6ea6be224c4cfb5e71ad9fdd3233f2c50e95ee1bb8e0c6835e','db763cefae6dd3a971a00d597382124a51fb9a7f1455489039c8e416a174ce1b','ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6','d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9']
for p,s in zip(inputs,hashes):need(sha(p)==s,'exact previous inputs')
def inventory(z):
 m={n:s for s,n in (r.split('  ',1) for r in z.read('SHA256SUMS').decode().splitlines())}
 need(z.testzip() is None and set(m)==set(z.namelist())-{'SHA256SUMS'},'prior CRC manifest')
 for n,s in m.items():need(h(z.read(n))==s,'prior member '+n)
 idx={}
 for l in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  k,size,s,n=l.split('\t');b=z.read(n);need(k not in idx and len(b)==int(size) and h(b)==s,'prior evidence '+k);idx[k]=(int(size),s,n)
 return m,idx
need(json.loads((logs/'FULL-UNIFIED.resource.json').read_text())['exit']==0 and 'S2B3C22_REPRODUCTION_PASS_REGISTERED_SOURCE_AND_DISCRETE_TOOL_ONLY' in (logs/'FULL-UNIFIED.stdout').read_text(),'full actual complete')
need(sum(l.startswith('GATE_PASS ') for l in (fl/'WARM-ALL47.stdout').read_text().splitlines())==47 and 'STATIC_NEGATIVES_PASS 11' in (fl/'WARM-PORTABLE-STATIC.log').read_text(),'old47/11')
lock=json.loads((d/'payload/source-lock.json').read_text());need(len(lock['sources'])==101 and len(lock['fixtures'])==43 and len(lock['expected_classes'])==437,'lock counts')
need(sha(d/'payload/source-lock.json')=='9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f' and sha(f/'baseline-clean/actual-classes.sha256')=='9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213' and all(sha(f/'baseline-clean/classes'/n)==s for n,s in lock['expected_classes'].items()),'437 original classes')
need(fmap(f/'payload')==fmap(d/'payload'),'fresh actual source selection')
need(sha(fl/'dry-forward.stdout')==sha(fl/'dry-reverse.stdout')=='2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9','original dry source rows')
need(sha(u/'real-three.stdout')=='02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5' and sha(u/'real-six.stdout')=='4920f8468a40b16385438c7f8ae7fb3f34dbfe2e371699a3f71b8ec3fb24d39e','authentic new probes')
need(sha(d/'verify-dry.py')=='50d4e8ecb79c4711a0ff12697af51ce64993648a5c3395ca7bf54a23949d09ce','frozen new verification source')
for n in ('base','three','six'):need((d/'authority'/f'{n}-source.tsv').read_bytes()==(u/'derived-projection'/f'{n}-source.tsv').read_bytes(),'registration regeneration '+n)
for name in ('forged-normal-height','forged-world-identity','forged-seed'):
 need('S2B3C2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' in (u/f'RED-{name}.stdout').read_text() and 'DRY_DECIMAL_REJECT' in (u/f'FIX-{name}.stderr').read_text(),'real red/green '+name)
report=(u/'UNIFIED-MUTATIONS.log').read_text();need('UNIFIED_P3_PASS registered_negative=189 numeric_negative=88 old_60=60 positive=16' in report,'all independent four-mode negatives and positives')
need(len(list(mut.glob('reject-*.stderr')))==277,'277 raw rejection logs')
for mode in ('normal','OO','env1','env2'):
 for label,expected in [('old','411dca6a9e61e03b0b630e66ae2f3a7fb47fad6b06d47e48b334bf9e536eaeac'),('three','e43e1ee6aea0b9628c61eb9f795c1968f66804b1ae010488b68cffc76455eb97'),('six','b090979ddaf455d2ab0ecf5de5e5feb37fa27ca5c304ab0935761f33ef89d75b')]:need(sha(mut/f'positive-{mode}-{label}.log')==expected,'positive exact '+mode+label)
 need('NOT_SOURCE_AUTHENTICATED' in (mut/f'positive-{mode}-external-math-only.log').read_text(),'external scope not authenticated')
for p in mut.glob('reject-*.stderr'):need('DRY_DECIMAL_REJECT' in p.read_text() and 'Traceback' not in p.read_text(),'explicit refusal '+p.name)
need(not subprocess.check_output(['git','-C',str(f/'checkout'),'status','--porcelain','--untracked-files=all']) and subprocess.check_output(['git','-C',str(f/'checkout'),'rev-parse','HEAD']).decode().strip()=='02d90ae61cdd623514692485db580074fa76ade3','detached unchanged git')
actual={}
for root,pref in [(fl,'final-logs'),(f/'baseline-clean/gate-logs','baseline47-gate-logs')]:
 for p in root.iterdir():
  if p.is_file():actual[pref+'/'+p.name]=p
for q in (f/'baseline-clean').glob('*-evidence'):
 for p in q.glob('*'):
  if p.is_file():actual['actual-geography-tables/'+p.relative_to(f/'baseline-clean').as_posix()]=p
zs=[zipfile.ZipFile(p) for p in inputs];invs=[inventory(z) for z in zs];prior=invs[0][0]
need({n.removeprefix('payload/'):s for n,s in prior.items() if n.startswith('payload/')}==fmap(d/'payload'),'whole locked original payload exact')
items={n:zs[0].read(n) for n in prior if n not in ('verify-dry.py','RAW-EVIDENCE-INDEX.tsv')}
items['PRIOR-P3-21-RAW-EVIDENCE-INDEX.tsv']=zs[0].read('RAW-EVIDENCE-INDEX.tsv')
items['verify-dry.py']=(d/'verify-dry.py').read_bytes()
cross=[];p2=[];retain={}
for name,p in sorted(actual.items()):
 b=p.read_bytes();s=h(b)
 if name.startswith(('final-logs/OLD-','final-logs/NEW-')) and p.suffix in ('.stdout','.stderr'):
  size,hs,m=invs[3][1][name];need(len(b)==size and s==hs and b==zs[3].read(m),'old P2 raw byte exact '+name);p2.append([name,str(size),s,m,hashes[3]]);continue
 matched=False
 for z,(_,idx),priorid in zip(zs,invs,hashes):
  if name in idx:
   size,hs,m=idx[name]
   if len(b)==size and s==hs:
    need(b==z.read(m),'actual bytes mismatch');cross.append([name,str(size),s,m,priorid]);matched=True;break
 if not matched:retain[name]=b
for z in zs:z.close()
need(len(p2)==22,'22 true P2 repeat')
for n in ['real-three.stdout','real-three.stderr','real-six.stdout','real-six.stderr','UNIFIED-MUTATIONS.log']:
 retain['unified-tool/'+n]=(u/n).read_bytes()
for p in u.iterdir():
 if p.is_file() and p.name.startswith(('RED-','FIX-')) and p.suffix!='.raw':retain['unified-tool/'+p.name]=p.read_bytes()
for p in mut.iterdir():
 if p.suffix in ('.stderr','.log'):retain['unified-tool/mutations/'+p.name]=p.read_bytes()
for p in logs.iterdir():
 if p.is_file() and p.suffix!='.tsv' and not p.name.startswith('actual'):retain['author-unified/'+p.name]=p.read_bytes()
for sub in ('authority','unified-controls'):
 for p in (d/sub).rglob('*'):
  if p.is_file():items[p.relative_to(d).as_posix()]=p.read_bytes()
for n in ('REPRODUCE-DRY-REGISTERED-BASE.sh','REPRODUCE-DRY-UNIFIED.sh','make-unified-package.py','UNIFIED-DRY-VERIFICATION-CONTRACT.zh-CN.md'):items[n]=(d/n).read_bytes()
def table(rs):return ('newActualLogicalPath\tbytes\tSHA256\tpriorMember\tpriorZipSHA256\n'+''.join('\t'.join(r)+'\n' for r in rs)).encode()
items['UNIFIED-PRIOR-EXACT-REPLAY.tsv']=table(cross);items['UNIFIED-P2-EXACT-REPLAY.tsv']=table(p2)
metadata={'status':'RESEARCH_HOLD_P3_2_2_TOOL_ONLY','prior21ZIP':hashes[0],'sourceLockSHA256':sha(d/'payload/source-lock.json'),'classWitnessSHA256':sha(f/'baseline-clean/actual-classes.sha256'),'javaSources':101,'fixtures':43,'classes':437,'payloadChanges':0,'old47':47,'old11':11,'actualBaseRecords':6157,'newRegisteredRecords':6166,'oldProbeThree':3,'independentAdjacentSix':6,'registeredNegatives':189,'numericNegatives':88,'oldNegativeInvocationsIncluded':60,'positiveInvocations':16,'replayRawExactPrior':len(cross),'P2RawReplays':22,'oldOracleSHA256':sha(mut/'positive-OO-old.log'),'oldThreeOracleSHA256':sha(mut/'positive-OO-three.log'),'unifiedSixOracleSHA256':sha(mut/'positive-OO-six.log'),'newRealSourceScopeSHA256':sha(mut/'real-tool22.stdout'),'actualWeather':'UNKNOWN','game':'NOT_RUN','git':'UNMODIFIED'}
items['METADATA-UNIFIED.json']=(json.dumps(metadata,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
items['REPORT-UNIFIED.zh-CN.md']=f'''# TerraWeave S2b3c.2.2｜统一来源与离散发布验证工具（研究HOLD）
前冻结 .2.1 原包SHA {hashes[0]}。Windows Codex和两个独立Agent发现两个工具P3，实际Java从来正确。本修订在真实旧类上独立复现六真实临界、旧伪MIN_NORMAL/错world identity/seed假绿；统一来源与状态合同，不改生产算法或气候事实，不逐例添加例外。完整来源注册及两种模式合同见UNIFIED-DRY-VERIFICATION-CONTRACT.zh-CN.md。
实际Java从完整原源码重建：101份源、43fixture、437类全逐字原样，源锁 {metadata["sourceLockSHA256"]}，真实class见证 {metadata["classWitnessSHA256"]}。原47/11、28地理输出、旧P2/P3/Air/Dry实际完整重跑，原Dry场景输出2a7127af…、原两口径oracle{metadata["oldOracleSHA256"]}及原3扩展{metadata["oldThreeOracleSHA256"]}均逐byte。新增独立真六相邻正规控制重新实际Java签发，完整登记6166记录的来源验证和连续数值通过 {metadata["unifiedSixOracleSHA256"]}。旧真实注册基线原SHA及独立真行来源SHA先验固定，仅提取不含模型结果的源字段投影；显式numeric-only完全不充当来源认证。
四Python模式同真实正16调用；189注册负包括原60、88独立纯数值负，共277明确语义拒（不是parser异常）；错height是否存在、T/p状态与正常连续误差分别验，完整世界、revision/producer、column、scene、缺额/重复及注册证据篡改皆拒。外部未注册world数学可通过但标NOT_SOURCE_AUTHENTICATED，完整注册若同样篡身份即拒。所有真负、正结果及复现脚本随附。证明合同来源与离散字段先验是新的单一验证规则，不是改生产。
完整真实回归用时/资源 { (logs/'FULL-UNIFIED.resource.json').read_text().strip() }；{len(cross)}个旧实际逻辑记录及P2的22实际探针重算与精确档案逐byte；旧大表可用本次SHA和前版成员索引恢复，任何不同的资源/命令/竞态顺序日志按实际保留。源与原历史证据保留；云中断前曾丢失上一阶段临时目录，此版本真实检查点已保存，当前验收只使用本次实跑完备证据。
复现：bash REPRODUCE-DRY-UNIFIED.sh <原精确02d90ae bundle> <新空目录>；原2.1及更早脚本仅适用其原件，当前旧47全门复建在注册验证版本的REPRODUCE-DRY-REGISTERED-BASE.sh。仍无真实局地空气、水体、压湿、相变或降雨，未跑实际Minecraft/FULL/TPS/兼容/视觉。研究HOLD，等待独立复核，不自行加分或推送，不发JAR。
'''.encode()
bysha={h(b):n for n,b in items.items()};idx=['logicalPath\tbytes\tSHA256\tstoredMember']
for key,b in sorted(retain.items()):
 s=h(b);n=bysha.get(s)
 if n is None:n='raw-by-sha/'+s;items[n]=b;bysha[s]=n
 idx.append('\t'.join([key,str(len(b)),s,n]))
items['RAW-EVIDENCE-INDEX.tsv']=('\n'.join(idx)+'\n').encode()
items['SHA256SUMS']=''.join(h(b)+'  '+n+'\n' for n,b in sorted(items.items())).encode()
out=d/'TerraWeave-S2b3c2.2-统一来源与离散发布验证合同-Research-HOLD.zip'
need(not out.exists(),'no archive overwrite')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
 for n,b in sorted(items.items()):z.writestr(n,b)
need(out.stat().st_size<=5_000_000,'5MB')
with zipfile.ZipFile(out) as z:
 need(z.testzip() is None and len(z.namelist())==len(items) and all(z.read(n)==b for n,b in items.items()),'archive exact')
 for l in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  k,size,s,n=l.split('\t');b=z.read(n);need(len(b)==int(size) and h(b)==s,'raw member '+k)
print(json.dumps(metadata,ensure_ascii=False,sort_keys=True))
print(json.dumps({'file':out.name,'bytes':out.stat().st_size,'sha256':sha(out),'entries':len(items),'manifestEntries':len(items)-1},ensure_ascii=False))
