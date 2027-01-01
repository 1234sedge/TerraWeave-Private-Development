#!/usr/bin/env python3
from pathlib import Path
import hashlib,json,zipfile,subprocess
d=Path(__file__).resolve().parent;inputs=d.parent/'inputs';f=d/'final-reproduction';fl=f/'logs';logs=d/'logs'
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
def need(v,msg):
 if not v:raise SystemExit(msg)
def filemap(root):return {p.relative_to(root).as_posix():sha(p) for p in root.rglob('*') if p.is_file()}
priorzip=next(inputs.glob('*暖容量*.zip'));preczip=next(inputs.glob('*实际精度红绿*.zip'));designzip=next(inputs.glob('*Air-Reference-Independent-Design*.zip'));bundle=next(inputs.glob('*.bundle'))
need(sha(priorzip)=='5b3f87db8bcd4e9cbaaccd006b4fa3cd455a40cf62d3c983bebdcdab78fffe14','prior warm P2 changed')
need(sha(preczip)=='d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9','prior numeric raw changed')
need(sha(designzip)=='1a8dcc6370395815ce7043478e4dda1b11a15f22be1ec7edc6ef5d03628d02ab','design identity')
need(sha(bundle)=='a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd','bundle identity')
def index(z):
 need(z.testzip() is None,'prior archive CRC')
 rows={}
 for line in z.read('SHA256SUMS').decode().splitlines():
  h,n=line.split('  ',1);need(n not in rows,'duplicate manifest');rows[n]=h
 need(set(rows)==set(z.namelist())-{'SHA256SUMS'},'manifest coverage')
 for n,h in rows.items():need(hashlib.sha256(z.read(n)).hexdigest()==h,'prior member SHA '+n)
 idx={}
 for line in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
  logical,size,h,member=line.split('\t');b=z.read(member)
  need(logical not in idx and len(b)==int(size) and hashlib.sha256(b).hexdigest()==h,'prior raw evidence '+logical)
  idx[logical]=(int(size),h,member)
 return idx
with zipfile.ZipFile(priorzip) as z:
 pi=index(z)
 prior={n.removeprefix('payload/'):hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.startswith('payload/')}
 original_overlay={n.removeprefix('overlay/'):hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.startswith('overlay/')}
 p2oracle=z.read(pi['final-logs/P2-PRECISION-DECIMAL-OO.log'][2])
scope=d/'payload';current=filemap(scope)
need({k for k in prior if prior[k]!=current.get(k)}=={'source-lock.json'},'prior source/fixture modified')
need(set(current)-set(prior)=={'src/research/tw/geo/AirReferenceScope.java','src/verification/tw/geo/AirReferenceActualGate.java'},'unplanned source additions')
need(filemap(f/'payload')==current and filemap(f/'overlay')==filemap(d/'overlay')==original_overlay,'final input drift')
need(sha(scope/'source-lock.json')=='1c3278aafc27bd2b9aebbb18b3587668767111c1f6820b5e5d89d52cb6849d43','new source lock')
need(sha(f/'baseline-clean/actual-classes.sha256')=='6746c69b390a392b30121b2e7760fdee73b57af9735ea31334c200b23b6b2bc2','new 433class witness')
need('S2B3C1_REPRODUCTION_PASS_CONDITIONAL_AIR_REFERENCE_ONLY' in (logs/'AIR-REPRODUCE.stdout').read_text(),'final wrapper incomplete')
need(sum(l.startswith('GATE_PASS ') for l in (fl/'WARM-ALL47.stdout').read_text().splitlines())==47,'prior47 incomplete')
need('STATIC_NEGATIVES_PASS 11' in (fl/'WARM-PORTABLE-STATIC.log').read_text(),'portable11 incomplete')
need('P3_OVERLAY_NEGATIVES_PASS 8' in (fl/'WARM-OVERLAY-LOCK-NEGATIVES.log').read_text(),'P3 lock negatives incomplete')
need('P3_RUN_LOCAL_OUTPUT_AND_COUNTERS_PASS' in (fl/'P3-SAME-JVM-REGRESSION.log').read_text(),'P3 owner regression')
need('OLD_EXACT_9_AND_NESTED_7_LINE_MAP_ONLY_PASS' in (fl/'P2-OLD-CLASS-ID-AND-DEBUG-MAP.log').read_text(),'P2 old class validation')
need((fl/'P2-PRECISION-DECIMAL-OO.log').read_bytes()==(fl/'P2-PRECISION-DECIMAL.log').read_bytes()==p2oracle,'P2 exact numeric summary drift')
need('S2B3B_P2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' in (fl/'P2-PRECISION-DECIMAL-OO.log').read_text(),'P2 gate incomplete')
for label,h in [('warm-final','549b045633672613427884fb4645a1861d7f31e3dc6fca733b2a5f3d256623f4'),('capacity','e1284a771d7e6937f0e772ffa82c5e6699ce16b201593cd440f619d194d52ff7'),('actual','a38bf96c3d6fcbe770afd2a5beb9e5a9c07fb99a65cbd85f15c117e12b5c59e7'),('old-wind-overlay','fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08')]:
 for mode in ('forward','reverse'):need(sha(fl/f'{label}-{mode}.stdout')==h,'old actual output drift '+label)
need(sha(fl/'legacy-sweep-old.stdout')==sha(fl/'legacy-sweep-new.stdout')=='66e73b9fad692d91cc7f852f9d2f0b574a681294810c81effc7216f4f405a4fa','legacy649 unchanged')
need('PACKET_ORACLE_PASS' in (fl/'ORIGINAL-TAG-ORACLE.log').read_text(),'old tag 2808 oracle')
need(len((fl/'P2-PRIOR-GEOGRAPHY-28-EXACT.log').read_text().splitlines())==28,'20+8 actual geography match')
for mode in ('forward','reverse'):
 h='f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e'
 need(sha(fl/f'air-{mode}.stdout')==sha(logs/f'air-targeted-{mode}.stdout')==h,'new actual evidence differs')
need((fl/'AIR-INDEPENDENT-OO.log').read_bytes()==(fl/'AIR-INDEPENDENT.log').read_bytes()==(logs/'AIR-INDEPENDENT-OO.log').read_bytes(),'new independent verifier drift')
need('INDEPENDENT_AIR_REFERENCE_SCOPE_ORACLE_PASS 373 1492 1156 336' in (fl/'AIR-INDEPENDENT-OO.log').read_text(),'new air oracle incomplete')
for n,msg in [('FakeAirMarineEvidence','compiler.err.report.access'),('RawMarineCellNotProof','compiler.err.cant.apply.symbol'),('RawBedNotActualAir','compiler.err.cant.apply.symbol')]:
 need(msg in (fl/f'negative-{n}.stderr').read_text(),'genuine compile-type negative '+n)
need(subprocess.check_output(['git','-C',str(f/'checkout'),'rev-parse','HEAD']).decode().strip()=='02d90ae61cdd623514692485db580074fa76ade3' and not subprocess.check_output(['git','-C',str(f/'checkout'),'status','--porcelain','--untracked-files=all']),'detached clean repo invariant')
# Verify actual new full P2 raw replay byte for byte against the already
# durably archived independent predecessor evidence; index points to that
# exact immutable ZIP and member instead of duplicating unchanged rows.
raw_p2=[p for p in sorted(fl.iterdir()) if p.name.startswith(('OLD-','NEW-')) and p.name.endswith(('.stdout','.stderr'))]
p2cross=['newActualLogicalPath\tbytes\tSHA256\tpriorMember\tpriorLibraryId\tpriorZipSHA256']
with zipfile.ZipFile(preczip) as z:
 idx=index(z)
 need(len(raw_p2)==22,'old five probes twice plus new endpoint =22 stdout/stderr')
 for p in raw_p2:
  size,h,member=idx['final-logs/'+p.name];actual=p.read_bytes()
  need(len(actual)==size and sha(p)==h and actual==z.read(member),'prior numeric raw actual output mismatch '+p.name)
  p2cross.append('\t'.join(['final-logs/'+p.name,str(size),h,member,'[PRIVATE_ARCHIVE_REFERENCE_USE_SHA256]',sha(preczip)]))
(d/'P2-RAW-EXACT-REPLAY.tsv').write_text('\n'.join(p2cross)+'\n')
meta={'status':'RESEARCH_HOLD_AIR_REFERENCE_ONLY','priorP2ZIP':sha(priorzip),'designZIP':sha(designzip),'bundleSHA256':sha(bundle),'gitCommit':'02d90ae61cdd623514692485db580074fa76ade3','sourceLockSHA256':sha(scope/'source-lock.json'),'classWitnessSHA256':sha(f/'baseline-clean/actual-classes.sha256'),'coreSources':36,'researchSources':9,'verificationSources':54,'totalSources':99,'fixtures':43,'priorClassesExact':427,'newClasses':6,'totalClasses':433,'prior47GroupsPassed':47,'portable11Passed':11,'prior20GeoTablesExact':20,'prior8GeoOutputsExact':8,'resourceObservationTables':4,'priorP2RawRepeatFilesBytewise':len(raw_p2),'priorP3StrictNegatives':8,'priorP3SameJvmActualInvocations':10,'priorLegacyBitSweep':649,'priorTagOraclePackets':2808,'newActualPositionRows':373,'newGoldFine289':289,'newGoldWide48':48,'windParent33':33,'true42Margin3':3,'conditionalScenes':1156,'unresolvedScenes':336,'newTypedRejections':3,'newAssertionCountPerOrder':7767,'newRuntimeIllegalInputRejections':37,'newAirEvidenceSHA256':sha(fl/'air-forward.stdout'),'actualWaterAirTemperaturePressureHumidityRhRainRunoff':'UNKNOWN','gitMergeOrPush':'NONE'}
(d/'METADATA-AIR.json').write_text(json.dumps(meta,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
(d/'REPORT-AIR.zh-CN.md').write_text(f'''# TerraWeave A′ S2b3c.1｜空气参考面/高度权威绑定 — 研究HOLD
以已获Geo/Eng及Windows Codex原95/100专项复评的S2b3b-P2冻结主包SHA{sha(priorzip)}及完整Git02d90ae61cdd623514692485db580074fa76ade3为唯一基础，云重启后实际从Library恢复并校验完整历史和99源新选择。不改旧研究/生产源码、共同Git、用户游戏、存档或协议，不合并推送，不启动实际游戏，不派Codex。旧95分为暖数值专项，本次不自行加分、不称总工程或视觉进展。
## 最小实际成果
只新增一个有限同源空气参考研究类和验证类；原36个core、前97源码、427类全逐位不变，现99源（36/9/54）、43测试fixture、433类。真实全源码编译见证SHA{sha(f/'baseline-clean/actual-classes.sha256')}，来源锁SHA{sha(scope/'source-lock.json')}。既有地理算法、H0、MarinePotential、风向、原标签/warm P2与P3 owner的overlay未改。新局部scope真生成一次真实H0图并内部使用同源5真地质/49宽/289细原资格和有限图，私构证据绑定实际scope；裸公开Cell/Result/BedCandidate不能转空气权威。跨world/rev/epoch/坐标/profile/producer/同rev另一scope/预算128或无proof明确拒或未决。派生Reference无需保留整proof/owner图，只保本列真实Sample及授权条件root key/head。明示场景2m offset +候选1/12/16/22 m/block，Y不做水平×2；海床不能作空气。模型海根只是条件无限储水头，未赋实际水面。完整数学、单位、有效范围及资源所有权见AIR-REFERENCE-CONTRACT.zh-CN.md。
## 实际证据
冻结原373位置: GOLD370（完整289细+48宽+33旧风父中心），独立seed42三真实边缘。37真实非法拒绝，7767断言每序，正逆实际数据SHA{sha(fl/'air-forward.stdout')}完全一致；独立Python普通/-OO逐字段与旧a38/根a220/风fdd/42 golden fixture及预注册373规划同时核对同一真实H0/raw/mode/WorldKey/revision，旧8高25低风父及11实际经过父中心不因低床/higher H0假设干或湿。实际建出1156条件参考位置和336未决场景；289真实条件head63，72原标签来源仍仅原单位列，全部373×4的actual water/air/T/p/q/RH空。真实544正深四邻共享面和68开放边界；实际预算128及无proof全289引用未决而几何路径证据仍保，独立BFS验证完整、预算、实际−104合法移datum三份每289真实列及面深度。真实移基准head−41，四场景维持2m偏移；不全局钳零，候选Y未进真实温压。不允许低于datum海床直接算p。三个真正Java负编译：私构MarineEvidence、裸Cell、公开BedCandidate。真实seed42薄与高边缘未决；真实窄profile UNREPRESENTABLE空床未决，另外使用旧纯合成NO_SOLID床契约；实际冻结已见位置未发现真实H0等于整格最低边界，NO_SOLID实际发证NOT_RUN，不假称真实。
## 全旧门与资源
从精确bundle、新空目录以完整统一入口实际重跑原47/47+portable11，原20地理表+8旧关键正逆stdout完全逐位，4资源表新测独立。原649旧接口、暖42/6/4、联合117/27/132/44、2808真实标签及原fdd、P3严格2/17/8负例和实际10同JVM保持一致。P2旧五原始数值探针、22份重跑stdout/stderr逐条与原独立红绿证据包的准确原始成员字节 **完全相同**，新Decimal100汇总普通/-OO及先前都相同。为避免重复制成超5MB，新包P2-RAW-EXACT-REPLAY.tsv列当前实际逻辑记录path,size,SHA、上版同字节冻结原始member/Library及ZIP hash；上版原始数据包 [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA{sha(preczip)}保留，所有相同原始字节可复查，当前真实重新执行非继承。完整统一新入口实际{(logs/'AIR-REPRODUCE.time').read_text().strip()}。新实际air位置门资源记录{(fl/'air-forward.resource.json').read_text().strip()}/{(fl/'air-reverse.resource.json').read_text().strip()}，只为有限研究采样性能，不代表MC TPS。
## 真实输出边界
原有气候参考代理仍不可变真实T/p，真实空气垂直位置与独立陆水界面权威未成，背景总汽、真实风速/湿源/实际蒸发、相变/潜热预算、雨量、河湖补水、连续时程/跨域结算、Hn变化后重新确定空气参考、实际游戏FULL/视觉未验证。下一阶段应在已证同源位置上明确热力与气压模型的真实输入或进一步保持未知，不能借另一seed旧局地热力，不能由任何ASSUMED_HEAD转实际海水、水汽或降雨。研究HOLD；不发安装JAR，待独立审查。
复现：`bash REPRODUCE-AIR.sh <精确02d90ae bundle> <新空目录>`。完整源及全部原门、新门、独立核对工具/冻结参考、真实原始证据目录含SHA索引（重复字节按索引复用）。共同Git bundle Library [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA{sha(bundle)}；Geo独立只读设计包 [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA{sha(designzip)}（设计从未冒称执行新候选，本次已独立实际运行）。所有旧冻结和稳定回滚未动。
''',encoding='utf-8')
items={}
def add(p,n):items[n]=p.read_bytes()
for n in ['REPORT-AIR.zh-CN.md','AIR-REFERENCE-CONTRACT.zh-CN.md','METADATA-AIR.json','REPRODUCE-AIR.sh','run-air.py','verify-air.py','run-overlay.py','verify-packets.py','verify-warm.py','verify_overlay.py','verify_overlay_negative.py','verify-precision.py','verify-p2-old-classes.py','OVERLAY-SOURCE-SHA256.tsv','OVERLAY-CLASS-SHA256.tsv','exact47-source-lock.json','exact-warm-source-lock.json','exact-p2-source-lock.json','CLASS-AIR-TRANSITION.tsv','EXACT-PRIOR-GEOGRAPHY.sha256','PRIOR-RESOURCE-TABLES.txt','P2-RAW-EXACT-REPLAY.tsv','stage-air-lock.py','make-air-package.py']:
 add(d/n,n)
for dirname in ['payload','overlay','oracle','reference','controls','independent-review-controls','warm-before','independent-design','negative-compile']:
 for p in (d/dirname).rglob('*'):
  if p.is_file():add(p,p.relative_to(d).as_posix())
add(f/'baseline-clean/actual-classes.sha256','candidate433-actual-classes.sha256')
evidence={}
for base,label in [(logs,'author-logs'),(fl,'final-logs'),(f/'baseline-clean/gate-logs','baseline47-gate-logs')]:
 for p in sorted(base.iterdir()):
  if p.is_file() and p not in raw_p2 and p.name!='AIR-ARCHIVE-SHA.log':evidence[label+'/'+p.name]=p
for q in sorted((f/'baseline-clean').glob('*-evidence')):
 for p in q.glob('*'):
  if p.is_file():evidence['actual-geography-tables/'+p.relative_to(f/'baseline-clean').as_posix()]=p
def assemble(logs_map,base):
 members=dict(base);bysha={hashlib.sha256(v).hexdigest():n for n,v in members.items()};idx=['logicalPath\tbytes\tSHA256\tstoredMember']
 for logical,p in sorted(logs_map.items()):
  data=p.read_bytes();h=hashlib.sha256(data).hexdigest();stored=bysha.get(h)
  if stored is None:stored='raw-by-sha/'+h;members[stored]=data;bysha[h]=stored
  idx.append('\t'.join([logical,str(len(data)),h,stored]))
 members['RAW-EVIDENCE-INDEX.tsv']='\n'.join(idx).encode()+b'\n'
 return members
def writezip(path,members):
 members=dict(members);members['SHA256SUMS']=''.join(hashlib.sha256(v).hexdigest()+'  '+n+'\n' for n,v in sorted(members.items())).encode()
 with zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
  for n,v in sorted(members.items()):z.writestr(n,v)
 with zipfile.ZipFile(path) as z:
  need(z.testzip() is None and len(z.namelist())==len(members) and all(z.read(n)==v for n,v in members.items()),'CRC/actual member bytes')
  for row in z.read('RAW-EVIDENCE-INDEX.tsv').decode().splitlines()[1:]:
   logical,size,h,member=row.split('\t');b=z.read(member);need(len(b)==int(size) and hashlib.sha256(b).hexdigest()==h,'raw index '+logical)
 return {'file':path.name,'bytes':path.stat().st_size,'SHA256':sha(path),'entries':len(members),'manifestEntries':len(members)-1}
main=d/'TerraWeave-S2b3c1-空气参考面与高度权威-Research-HOLD.zip';need(not main.exists(),'frozen package already exists')
trial=d/'AIR-combined-size-check.zip'
t=writezip(trial,assemble(evidence,items));print('COMBINED_SIZE',t['bytes'])
if t['bytes']<=5_000_000:
 trial.rename(main);out=[{**t,'file':main.name}]
else:
 # If complete new source + raw logs still exceeds cap, split only large
 # actually generated old geography tables; main retains authoritative source
 # and all new tests. No new source or new air evidence omitted.
 bulk={n:p for n,p in evidence.items() if n.startswith('actual-geography-tables/')}
 other={n:p for n,p in evidence.items() if n not in bulk}
 ext=d/'TerraWeave-S2b3c1-实际旧地理再验证原始证据.zip'
 out2=writezip(ext,assemble(bulk,{}));need(out2['bytes']<=5_000_000,'appendix too large')
 items['GEO-RAW-APPENDIX.json']=json.dumps(out2,ensure_ascii=False,indent=2).encode()+b'\n'
 out=[writezip(main,assemble(other,items)),out2]
need(all(q['bytes']<=5_000_000 for q in out),'archive >5MB')
print(json.dumps(meta,ensure_ascii=False))
print(json.dumps(out,ensure_ascii=False))
