#!/usr/bin/env python3
"""Source transition of one old core + one new verification class; fresh compile, no inherited binaries."""
from pathlib import Path
import json,hashlib,subprocess,runpy,sys
d=Path(__file__).resolve().parent;p=d/"payload";w=Path(sys.argv[1]).resolve()
def h(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def need(ok,m):
 if not ok:raise SystemExit("TOA_LOCK_REJECT "+m)
oldlock=d/"exact-dry22-source-lock.json";base=p/"source-lock.json"
need(h(base)==h(oldlock)=="9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f","pretransition old exact lock")
old=json.loads(oldlock.read_text());lock=json.loads(oldlock.read_text())
need(len(old["sources"])==101 and len(old["expected_classes"])==437 and len(old["fixtures"])==43,"old selection")
target="tw/core/ZonalForcing.java";new="tw/core/SolarForcingActualGate.java"
for s in lock["sources"]:
 f=p/"src"/s["role"]/s["java"]
 if s["java"]==target:
  need(s["sha256"]=="09826d0d8c54d8d53e134ec2d61f28544589018ed44c3f4ddd71105765bd5bb6","old Zonal source")
  before={"path":s["path"],"sha256":s["sha256"]}
  lock["prior_alternatives"].setdefault(target,[])
  if before not in lock["prior_alternatives"][target]:lock["prior_alternatives"][target].append(before)
  s.update(path="s2b3d1a-toa-candidate/candidate/payload/src/core/"+target,sha256=h(f),reason="S2b3d1a single original daily TOA source retention, no changes to old EBM/consumers")
 else:need(h(f)==s["sha256"],"old other source "+s["java"])
for f in old["fixtures"]:need(h(p/"fixtures"/f["target"])==f["sha256"],"old fixture drift")
lock["sources"].append({"java":new,"role":"verification","path":"s2b3d1a-toa-candidate/candidate/payload/src/verification/"+new,"sha256":h(p/"src/verification"/new),"reason":"daily TOA source nodes, independent solar geometry/quadrature, full latitude continuous model, real 1200 old-source anchors, concurrent query and invalid domain gates"})
entry=runpy.run_path(str(p/"research_entry.py"));w.mkdir();empty=w/"empty-sourcepath";empty.mkdir()
common=entry["evidence_java"]("java")+["-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-m","jdk.compiler/com.sun.tools.javac.Main","-source","21","-target","21","-encoding","UTF-8","-implicit:none","-sourcepath",str(empty)]
classes={}
for name,roles,dst in [("core",{"core"},w/"core"),("research-verification",{"research","verification"},w/"research")]:
 dst.mkdir()
 fs=[str(p/"src"/s["role"]/s["java"]) for s in lock["sources"] if s["role"] in roles]
 cmd=common+["-cp",str(w/"core"),"-d",str(dst)]+fs
 (w/(name+".command.json")).write_text(json.dumps(cmd)+"\n")
 with (w/(name+".stdout")).open("wb") as o,(w/(name+".stderr")).open("wb") as e:rc=subprocess.run(cmd,stdout=o,stderr=e).returncode
 need(rc==0,"fresh compile "+name)
 for f in dst.rglob("*.class"):
  n=f.relative_to(dst).as_posix();need(n not in classes,"unexpected shadow");classes[n]=h(f)
 print("TOA_FRESH_COMPILE",name,len(fs))
prior=old["expected_classes"]
changed={n for n in prior if classes.get(n)!=prior[n]}
need(changed=={"tw/core/ZonalForcing.class","tw/core/ZonalForcing$LatitudeBackground.class"},"unexpected prior classes changed "+str(changed))
added=set(classes)-set(prior)
need(added=={"tw/core/SolarForcingActualGate.class","tw/core/SolarForcingActualGate$Point.class"},"unexpected new classes "+str(added))
lines=["class\tpriorDry22SHA256\tnewSHA256\tstatus"]
for n in sorted(classes):
 status="NEW" if n in added else "ZONAL_TRANSITION" if n in changed else "IDENTICAL"
 lines.append("\t".join([n,prior.get(n,"ABSENT"),classes[n],status]))
(d/"CLASS-TOA-TRANSITION.tsv").write_text("\n".join(lines)+"\n")
lock["expected_classes"]=classes;lock["research_id"]="S2b3d1a-single-original-day-mean-toa-input"
lock["scope"]="RESEARCH ONLY: deliberate single ZonalForcing input source transition; same prior numerical outputs. Actual model daily mean TOA W/m² in local slots; no actual local surface radiation, air T/p, humidity, water, rain or Minecraft."
base.write_text(json.dumps(lock,ensure_ascii=False,indent=2,sort_keys=True)+"\n",encoding="utf-8",newline="\n")
entry["verify_payload"](p)
witness="".join(v+"  "+n+"\n" for n,v in sorted(classes.items())).encode()
(d/"candidate439-actual-classes.sha256").write_bytes(witness)
print("TOA_LOCK",h(base),"sources",len(lock["sources"]),"classes",len(classes),"old_identical",len(prior)-len(changed),"new",len(added),"witness",hashlib.sha256(witness).hexdigest())
