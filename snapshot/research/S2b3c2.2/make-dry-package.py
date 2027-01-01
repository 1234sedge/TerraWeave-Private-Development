#!/usr/bin/env python3
from pathlib import Path
import hashlib,json,zipfile,subprocess,sys
d=Path(__file__).resolve().parent
if len(sys.argv)!=5:raise SystemExit('usage make-dry-package.py <exact AirZIP> <exact P2 rawZIP> <exact GitBundle> <exact designZIP>')
oldzip,p2raw,bundle,design=map(Path,sys.argv[1:]);f=d/'final-reproduction';fl=f/'logs';logs=d/'logs'
def h(b):return hashlib.sha256(b).hexdigest()
def sha(p):return h(p.read_bytes())
def need(v,m):
 if not v:raise SystemExit(m)
for p,s in [(oldzip,'ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6'),
 (p2raw,'d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9'),(bundle,'a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd'),
 (design,'4b7b2eaa5a6484e0bbfc21d7fd6bb5fda1479a6bdd2a7722da71ff13588d000b')]:need(sha(p)==s,'exact previous '+p.name)
def inventory(z):
 need(z.testzip() is None,'CRC');m={}
 for l in z.read('SHA256SUMS').decode().splitlines():
  s,n=l.split('  ',1);need(n not in m,'duplicate source member');m[n]=s
 need(set(m)==set(z.namelist())-{'SHA256SUMS'},'archive manifest coverage')
 for n,s in m.items():need(h(z.read(n))==s,'prior manifest '+n)
 idx={}
 for r in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  logical,size,hash_,member=r.split('\t');b=z.read(member)
  need(len(b)==int(size) and h(b)==hash_ and logical not in idx,'prior raw index '+logical);idx[logical]=(int(size),hash_,member)
 return m,idx
def text(p):return p.read_text()
def fmap(p):return {q.relative_to(p).as_posix():sha(q) for q in p.rglob('*') if q.is_file()}
need(json.loads(text(logs/'DRY-REPRODUCE.resource.json'))['exit']==0 and 'S2B3C2_REPRODUCTION_PASS_CONDITIONAL_DRY_REFERENCE_ONLY' in text(logs/'DRY-REPRODUCE.stdout'),'full gate not finished')
need(sum(l.startswith('GATE_PASS ') for l in text(fl/'WARM-ALL47.stdout').splitlines())==47,'old47')
need('STATIC_NEGATIVES_PASS 11' in text(fl/'WARM-PORTABLE-STATIC.log'),'11 portable')
need('P3_OVERLAY_NEGATIVES_PASS 8' in text(fl/'WARM-OVERLAY-LOCK-NEGATIVES.log'),'P3 strict')
need('P3_RUN_LOCAL_OUTPUT_AND_COUNTERS_PASS' in text(fl/'P3-SAME-JVM-REGRESSION.log'),'P3 owner')
need('PACKET_ORACLE_PASS' in text(fl/'ORIGINAL-TAG-ORACLE.log'),'old packet oracle')
need('OLD_EXACT_9_AND_NESTED_7_LINE_MAP_ONLY_PASS' in text(fl/'P2-OLD-CLASS-ID-AND-DEBUG-MAP.log'),'P2 old class')
need(len(text(fl/'P2-PRIOR-GEOGRAPHY-28-EXACT.log').splitlines())==28,'20+8 prior actual')
need('INDEPENDENT_AIR_REFERENCE_SCOPE_ORACLE_PASS 373 1492 1156 336' in text(fl/'AIR-INDEPENDENT-OO.log'),'previous air')
need(fmap(f/'payload')==fmap(d/'payload') and fmap(f/'overlay')==fmap(d/'overlay'),'actual fresh input selection exactly')
need(sha(d/'payload/source-lock.json')=='9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f','new lock')
need(sha(f/'baseline-clean/actual-classes.sha256')==sha(d/'candidate437-actual-classes.sha256')=='9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213','437 actual class witness')
old=json.loads(text(d/'exact-air-source-lock.json'));new=json.loads(text(d/'payload/source-lock.json'))
need(len(old['sources'])==99 and len(new['sources'])==101 and len(new['expected_classes'])==437 and all(old['expected_classes'][n]==new['expected_classes'][n] and sha(f/'baseline-clean/classes'/n)==v for n,v in old['expected_classes'].items()),'all previous classes')
for m in ('forward','reverse'):
 need(sha(fl/f'air-{m}.stdout')=='f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e','actual old air preserved')
 need(sha(fl/f'dry-{m}.stdout')==sha(logs/f'targeted-{m}.stdout')=='2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9','new data exact')
 need('PASS_S2B3C2_DRY_REFERENCE_ONLY\tchecks=43029\trejections=17' in text(fl/f'dry-{m}.stdout'),'new actual scope')
need(text(fl/'DRY-DECIMAL.log')==text(fl/'DRY-DECIMAL-OO.log')==text(logs/'DRY-DECIMAL-OO.log'),'both Decimal modes')
need(sha(fl/'DRY-UNGUARDED-RED.stdout')==sha(d/'dry-controls/RED.stdout'),'actual naive unguarded red control')
need('S2B3C2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' in text(fl/'DRY-DECIMAL-OO.log'),'new numeric oracle')
type_names=['DryRawBedNotReference','DryRawRootNotReference','DryCannotForgeReference','DryCannotForgeResult','DryResultNotWarmInput','DryReferenceNotWarmInput']
for n in type_names:
 t=text(fl/f'negative-{n}.stderr');need(('compiler.err.report.access' if 'Forge' in n else 'compiler.err.cant.apply.symbol') in t,'genuine typed rejection '+n)
need(subprocess.check_output(['git','-C',str(f/'checkout'),'rev-parse','HEAD']).decode().strip()=='02d90ae61cdd623514692485db580074fa76ade3' and not subprocess.check_output(['git','-C',str(f/'checkout'),'status','--porcelain','--untracked-files=all']),'clean detached original')
actualmap={}
for base,prefix in [(logs,'author-logs'),(fl,'final-logs'),(f/'baseline-clean/gate-logs','baseline47-gate-logs')]:
 for p in base.iterdir():
  if p.is_file():actualmap[prefix+'/'+p.name]=p
for q in (f/'baseline-clean').glob('*-evidence'):
 for p in q.glob('*'):
  if p.is_file():actualmap['actual-geography-tables/'+p.relative_to(f/'baseline-clean').as_posix()]=p
exactcross=[];retain={};p2cross=[]
with zipfile.ZipFile(oldzip) as oz,zipfile.ZipFile(p2raw) as pz:
 om,oi=inventory(oz);pm,pi=inventory(pz)
 prior={n.removeprefix('payload/'):s for n,s in om.items() if n.startswith('payload/')}
 current=fmap(d/'payload');need({k for k in prior if current.get(k)!=prior[k]}=={'source-lock.json'},'old production/test byte drift')
 need(set(current)-set(prior)=={'src/research/tw/climate/ConditionalDryReferenceAtmosphere.java','src/verification/tw/climate/DryReferenceActualGate.java'},'only 2 planned new sources')
 for ln,p in sorted(actualmap.items()):
  b=p.read_bytes();s=h(b)
  if ln.startswith(('final-logs/OLD-','final-logs/NEW-')) and p.suffix in ('.stdout','.stderr'):
   size,sh,member=pi[ln];need(len(b)==size and s==sh and b==pz.read(member),'actual P2 repeat mismatch '+ln)
   p2cross.append([ln,str(size),s,member,'d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9']);continue
  # Preserve historical data and deterministic outputs via byte-verified member references.
  if ln in oi:
   size,sh,member=oi[ln]
   if len(b)==size and s==sh:
    need(b==oz.read(member),'same hash but bytes differ');exactcross.append([ln,str(size),s,member,'ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6']);continue
  retain[ln]=b
need(len(p2cross)==22,'all historical raw P2 22 verified')
def cross_file(n,rs):
 (d/n).write_text('newActualLogicalPath\tbytes\tSHA256\tpriorMember\tpriorZipSHA256\n'+''.join('\t'.join(r)+'\n' for r in rs))
cross_file('PRIOR-AIR-ACTUAL-EXACT-REPLAY.tsv',exactcross);cross_file('P2-RAW-EXACT-DRY-REPLAY.tsv',p2cross)
metadata={'status':'RESEARCH_HOLD_CONDITIONAL_DRY_REFERENCE_ONLY','sourceLockSHA256':sha(d/'payload/source-lock.json'),'classWitnessSHA256':sha(f/'baseline-clean/actual-classes.sha256'),'oldAirSHA256':sha(oldzip),'designSHA256':sha(design),'bundleSHA256':sha(bundle),'gitCommit':'02d90ae61cdd623514692485db580074fa76ade3','sources':101,'core':36,'research':10,'verification':55,'fixtures':43,'classes':437,'priorSourcesExact':99,'priorClassesExact':433,'graphs47':47,'portable11':11,'previousAir1492Exact':1492,'P2ActualRawFilesByteExact':22,'priorAirArchiveRawExactReplays':len(exactcross),'newFixedConditional':1156,'newFixedUnresolved':336,'nonrootUnresolved':1348,'denseControls':4096,'nonDyadicControls':512,'newChecksPerOrder':43029,'runtimeRejected':17,'newTypeRejections':6,'newRawSHA256':sha(fl/'dry-forward.stdout'),'actual':'UNKNOWN','formalGameIntegration':'NOT_RUN','gitMergeOrPush':'NONE'}
(d/'METADATA-DRY.json').write_text(json.dumps(metadata,indent=2,ensure_ascii=False,sort_keys=True)+'\n')
(d/'REPORT-DRY.zh-CN.md').write_text(f'''# TerraWeave A′ S2b3c.2｜干态静力空气温压参考柱（研究HOLD）
本轮真正完成的是在此前私构同源条件空气面上，一个1976标准常重力环境温降单层参考柱。只有2新增源，不改原99源/433类；总101源（36 core、10 research、55 verification）、43 fixture、437类。源锁 {metadata["sourceLockSHA256"]}，真实全源码编译类见证 {metadata["classWitnessSHA256"]}。原完整Git02d90ae精确、detached clean，未改用户游戏/正式世界/共同Git/权限，未派Codex，未跑游戏。作者实际验收不代替独立审查，不自行虚加工程分。
## 数学与真实权威
同一既有AirReference私构、scope中原sample真实身份、完整revision/WorldKey/column/scene校验，无新增地理查询或全局缓存。参考头不是实际海面，H0不是陆面。只采用明确干理想气体常重力环境温降模型；不等温生产分支、不假设actual湿度零、不生成真实T/p/q/RH或雨，不接暖容量/相变、河湖/地形。详细单位、常量、严格支持0<有效z≤11000m、精确边界、数值误差论证和当前限制见DRY-NUMERIC-CONTRACT.zh-CN.md。公开标准方程源原独立设计包；1/12/16/22m只是研究尺度，2m参考位移也非真实气象边界。实际条件位置约2m得到288.137K、101300.976030531649Pa仅数学对照。真实NoRoot低地仍未决。
## 已实跑红绿与新旧门
- 在现有真实GOLD参考面复现未防护公式两个红例（不是原Air已有温压实现）：普通z=11000但精确超过2.877e−13m；真实head0、MIN_NORMAL offset=scale，温压舍入原基准。新真实拒绝上界（含相邻与远超）或数值不可表示（极小两例），不会输出T/p。
- 373原实际位置1492个真实场景全字段对照冻结原Air f27b…709e 与预登记独立设计：1156条件/336未决；真seed42低非根337×4=1348均未决。旧预算1/128/288不足和无proof未决，290完整。原负41/0/63datum、四尺度、相邻浮点ties以及512个非二幂尺度控制；4096正高度实际条件样点密集水平与双线程同owner正逆读取逐值同。每序43,029 checks/17真参数拒，输出SHA {metadata["newRawSHA256"]} 一致；6真Java类型负编译禁止裸bed/root、伪造Reference/Result及直接传暖容量，旧三个类型门原样。
- 独立Decimal100公开十进制常量与精确binary64常量双口径：最大相对T 1.65176496u / p 6.84557598u，binary64 0.93037606u / 4.79229333u；保守门8u/64u不放宽。等温只做独立对照，18段积分数学控制通过。旧全部47真Java组和11 portable，以及18?不合称，28既有输出（20地理真表+8关键正逆摘要）逐byte；原标签2808、649旧饱和接口、暖42/6/4与联合117/27/132/44、P3严格2/17/8及10同JVM原样。P2 22真实旧新数值探针stdout/stderr加入准确原档案交叉SHA，与前版证据逐byte重验。旧Air373位置、1492全部输出亦逐byte重放。
- 完整统一入口资源 {text(logs/'DRY-REPRODUCE.resource.json').strip()}；实际新正逆参考门 {text(fl/'dry-forward.resource.json').strip()} / {text(fl/'dry-reverse.resource.json').strip()}。仅有限研究工作负载，不为真实游戏TPS/全世界性能背书。
## 复现、回滚与完整证据
`bash REPRODUCE-DRY.sh <原精确02d90ae bundle> <新空目录>`，Java21/Python3，本ZIP具完整研究选择源、测试、真实新输出以及全部重现工具。历史REPRODUCE-AIR.sh需原S2b3c1包而非此新锁。避免重复大型历史数值表，PRIOR-AIR-ACTUAL-EXACT-REPLAY.tsv 记录本次真实重算并逐byte一致的{len(exactcross)}个原始成员及原精确Air ZIP SHA；P2-RAW-EXACT-DRY-REPLAY.tsv记录22个原始探针且实际逐byte一致；未等同源的真实新日志均随RAW-EVIDENCE-INDEX.tsv及存档SHA。原Air ZIP {sha(oldzip)}、P2原真实红绿证据 {sha(p2raw)}、Git bundle {sha(bundle)}、独立Geo设计 {sha(design)} 均保留，不覆盖历史。
未完成/阻塞：实际陆/水面与气象温压真实边界、时空尺度、湿组分/真实蒸发及能量闭合、降雨、水量、后续自然地貌真实终端机制、真实MC FULL/NBT/服务端/视觉和存档兼容；本轮严格研究HOLD，非安装JAR、非正式合格版本，待独立Agent审查。下一步先补同源局地真实热力与气压边界证据，不通过参考干柱推湿度或雨。
'''.replace('以及18?不合称，','及'),encoding='utf-8')
items={}
def add(p,n):need(n not in items,'duplicate package name '+n);items[n]=p.read_bytes()
for n in ['REPORT-DRY.zh-CN.md','DRY-NUMERIC-CONTRACT.zh-CN.md','METADATA-DRY.json','REPRODUCE-DRY.sh','verify-dry.py','run-dry.py','stage-dry-lock.py','make-dry-package.py','exact-air-source-lock.json','candidate437-actual-classes.sha256','CLASS-DRY-TRANSITION.tsv','PRIOR-AIR-ACTUAL-EXACT-REPLAY.tsv','P2-RAW-EXACT-DRY-REPLAY.tsv',
  'REPORT-AIR.zh-CN.md','AIR-REFERENCE-CONTRACT.zh-CN.md','METADATA-AIR.json','REPRODUCE-AIR.sh','run-air.py','verify-air.py','run-overlay.py','verify-packets.py','verify-warm.py','verify_overlay.py','verify_overlay_negative.py','verify-precision.py','verify-p2-old-classes.py','OVERLAY-SOURCE-SHA256.tsv','OVERLAY-CLASS-SHA256.tsv','exact47-source-lock.json','exact-warm-source-lock.json','exact-p2-source-lock.json','CLASS-AIR-TRANSITION.tsv','EXACT-PRIOR-GEOGRAPHY.sha256','PRIOR-RESOURCE-TABLES.txt','P2-RAW-EXACT-REPLAY.tsv','candidate433-actual-classes.sha256']:
 add(d/n,n)
for sub in ['payload','overlay','oracle','reference','controls','independent-review-controls','warm-before','independent-design','negative-compile','dry-design','dry-controls','dry-negative-compile']:
 for p in (d/sub).rglob('*'):
  if p.is_file():add(p,p.relative_to(d).as_posix())
bysha={h(v):n for n,v in items.items()};idx=['logicalPath\tbytes\tSHA256\tstoredMember']
for n,b in sorted(retain.items()):
 s=h(b);member=bysha.get(s)
 if member is None:member='raw-by-sha/'+s;items[member]=b;bysha[s]=member
 idx.append('\t'.join([n,str(len(b)),s,member]))
items['RAW-EVIDENCE-INDEX.tsv']=('\n'.join(idx)+'\n').encode()
items['SHA256SUMS']=''.join(h(b)+'  '+n+'\n' for n,b in sorted(items.items())).encode()
out=d/'TerraWeave-S2b3c2-干态静力空气温压参考柱-Research-HOLD.zip';need(not out.exists(),'existing candidate')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
 for n,b in sorted(items.items()):z.writestr(n,b)
need(out.stat().st_size<=5_000_000,'pack exceeds user cap')
with zipfile.ZipFile(out) as z:
 need(z.testzip() is None and len(z.namelist())==len(items) and all(z.read(n)==b for n,b in items.items()),'archive integrity')
 for r in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  logical,size,s,member=r.split('\t');b=z.read(member);need(len(b)==int(size) and h(b)==s,'pack raw '+logical)
print(json.dumps(metadata,ensure_ascii=False,sort_keys=True))
print(json.dumps({'name':out.name,'bytes':out.stat().st_size,'sha256':sha(out),'entries':len(items),'manifestEntries':len(items)-1,'retainedRawReferences':len(retain),'priorExactCross':len(exactcross)},ensure_ascii=False))
