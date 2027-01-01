#!/usr/bin/env python3
"""Exact explicit A-prime research assembly; no Java classpath fallback or installable mod."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import shutil
import subprocess
import sys

ROLES = ("core", "research", "verification")
# Verification evidence has a single on-wire text format. The final argument
# contains a REAL LF character, not two characters backslash+n. Set this at
# JVM startup (BufferedWriter.newLine/println/%n capture the runtime default).
# Do not normalize child output or loosen a frozen checksum afterward.
EVIDENCE_JAVA_FLAGS = (
    "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8",
    "-Dstderr.encoding=UTF-8", "-Dline.separator=\n",
)

def evidence_java(java):
    return [java, *EVIDENCE_JAVA_FLAGS]

def need(ok, message):
    if not ok:
        raise ValueError(message)

def digest(data):
    return hashlib.sha256(data).hexdigest()

def strict_evidence_bytes(data, label):
    # Preserve exact bytes. Make any transport/producer-format problem
    # explicit, rather than recasting CRLF as LF and weakening the oracle.
    try:
        data.decode("utf-8", errors="strict")
    except UnicodeDecodeError as e:
        raise ValueError(f"non-UTF-8 evidence {label}; raw bytes retained") from e
    need(not data.startswith(b"\xef\xbb\xbf"), f"unexpected UTF-8 BOM in evidence {label}")
    need(b"\r" not in data, f"non-LF evidence {label}; raw bytes retained")
    need(not data or data.endswith(b"\n"), f"unterminated evidence record {label}")
    return data

def read_evidence_bytes(path):
    return strict_evidence_bytes(path.read_bytes(), path)

def write_text_lf(path, text):
    path.write_bytes(strict_evidence_bytes(text.encode("utf-8"), path))

def safe(s):
    need(isinstance(s,str) and s and "\\" not in s and not PurePosixPath(s).is_absolute()
         and all(x not in ("", ".", "..") for x in s.split("/")), "bad relative path: " + repr(s))
    return s

def validsha(s):
    need(isinstance(s,str) and re.fullmatch(r"[0-9a-f]{64}",s) is not None, "bad SHA-256")

def strict_json(data):
    def pairs(items):
        result={}
        for k,v in items:
            need(k not in result,"duplicate JSON key "+k)
            result[k]=v
        return result
    return json.loads(data,object_pairs_hook=pairs)

def shape(d,keys,label):
    need(isinstance(d,dict) and set(d)==set(keys.split()),"bad "+label+" fields")

def parse(lock_bytes):
    d=strict_json(lock_bytes)
    shape(d,"schema research_id scope sources prior_alternatives fixtures expected_classes","lock")
    need(type(d["schema"]) is int and d["schema"]==1,"unsupported source lock")
    need(isinstance(d["research_id"],str) and "RESEARCH ONLY" in d["scope"],"missing research status")
    need(isinstance(d["sources"],list) and d["sources"],"missing source rows")
    logical=set()
    for s in d["sources"]:
        shape(s,"role java path sha256 reason","source")
        need(s["role"] in ROLES,"wrong source role")
        t=safe(s["java"]); safe(s["path"]);validsha(s["sha256"])
        need(t.endswith(".java"),"not a Java source")
        need(t not in logical,"duplicate logical Java source "+t)
        need(isinstance(s["reason"],str) and s["reason"].strip(),"source selection without reason")
        logical.add(t)
    need(all(any(s["role"]==r for s in d["sources"]) for r in ROLES),"missing source role")
    need(isinstance(d["prior_alternatives"],dict),"bad alternative table")
    for logical_name,refs in d["prior_alternatives"].items():
        need(logical_name in logical and isinstance(refs,list) and refs,"bad prior selection")
        for r in refs:
            shape(r,"path sha256","prior")
            safe(r["path"]);validsha(r["sha256"])
    fixture_targets=set()
    for f in d["fixtures"]:
        shape(f,"target path sha256","fixture")
        t=safe(f["target"]);safe(f["path"]);validsha(f["sha256"])
        need(t not in fixture_targets,"duplicate fixture "+t);fixture_targets.add(t)
    ec=d["expected_classes"]
    need(isinstance(ec,dict) and ec,"expected class bytes missing")
    outers={t[:-5]+".class" for t in logical}
    need(outers<=set(ec),"class oracle lacks logical Java outer class")
    for c,h in ec.items():
        safe(c);validsha(h);need(c.endswith(".class"),"not class")
        p=PurePosixPath(c);cls=p.name.split("$")[0].split(".class")[0]+".class"
        need(str(p.parent/cls) in outers,"orphan class oracle "+c)
    return d

def checked(root,ref):
    path=(root/ref["path"]).resolve()
    need(path.is_relative_to(root.resolve()) and path.is_file(),"source absent/outside root "+ref["path"])
    b=path.read_bytes()
    need(digest(b)==ref["sha256"],"source or fixture SHA mismatch "+ref["path"])
    return b

def check_java_identity(data,logical):
    # All selected sources are ordinary Java source files with one declared package.
    text=data.decode("utf-8")
    packages=re.findall(r"(?m)^\s*package\s+([\w.]+)\s*;",text)
    expected=".".join(PurePosixPath(logical).parts[:-1])
    need(packages==([expected] if expected else []),"Java package differs from its locked logical path "+logical)

def location(s):
    return "src/"+s["role"]+"/"+s["java"]

def stage(workspace, lock, dest):
    blob=lock.read_bytes(); d=parse(blob)
    # Resolve and hash the COMPLETE selection before touching output. Historical
    # alternatives are independently checked, never compiled or searched as fallback.
    all_data={}
    for s in d["sources"]:
        data=checked(workspace,s);check_java_identity(data,s["java"]);all_data[location(s)]=data
    for refs in d["prior_alternatives"].values():
        for ref in refs:checked(workspace,ref)
    for f in d["fixtures"]:all_data["fixtures/"+f["target"]]=checked(workspace,f)
    dest.mkdir(parents=False,exist_ok=False)
    for name,data in all_data.items():
        p=dest/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(data)
    (dest/"source-lock.json").write_bytes(blob)
    shutil.copyfile(Path(__file__).resolve(),dest/"research_entry.py")
    verify_payload(dest)
    print("STAGED",len(d["sources"]),"unique sources;",len(d["fixtures"]),"fixtures; prior choices checked, no class binaries copied")

def verify_payload(payload):
    blob=(payload/"source-lock.json").read_bytes();d=parse(blob)
    expected={location(s):s["sha256"] for s in d["sources"]}
    expected.update({"fixtures/"+f["target"]:f["sha256"] for f in d["fixtures"]})
    observed={p.relative_to(payload).as_posix() for zone in ("src","fixtures") for p in (payload/zone).rglob("*") if p.is_file()}
    need(observed==set(expected),"missing/extra staged source/fixture "+str(sorted(observed^set(expected))))
    for name,sha in expected.items():
        p=payload/name
        need(not p.is_symlink() and p.resolve().is_relative_to(payload.resolve()),"staged path escaped "+name)
        need(digest(p.read_bytes())==sha,"staged SHA mismatch "+name)
    return d

def run_logged(args, output, label, cwd, canonical_evidence=False):
    write_text_lf(output/(label+".command.json"), json.dumps([str(a) for a in args],ensure_ascii=False)+"\n")
    with (output/(label+".stdout")).open("wb") as stdout,(output/(label+".stderr")).open("wb") as stderr:
        r=subprocess.run([str(x) for x in args],cwd=cwd,stdout=stdout,stderr=stderr)
    write_text_lf(output/(label+".exit"), str(r.returncode)+"\n")
    need(r.returncode==0,label+" nonzero; first failure retained")
    reader=read_evidence_bytes if canonical_evidence else Path.read_bytes
    return reader(output/(label+".stdout")),reader(output/(label+".stderr"))

def compare_class_oracle(d,classes,output):
    actual={p.relative_to(classes).as_posix():digest(p.read_bytes()) for p in classes.rglob("*.class")}
    write_text_lf(output/"actual-classes.sha256", "".join(h+"  "+p+"\n" for p,h in sorted(actual.items())))
    expected=d["expected_classes"]
    diff=[p for p in sorted(set(actual)|set(expected)) if actual.get(p)!=expected.get(p)]
    if diff:
        write_text_lf(output/"class-diff.txt", "".join(p+" expected="+str(expected.get(p))+" actual="+str(actual.get(p))+"\n" for p in diff))
        raise ValueError("class oracle mismatch; "+str(len(diff))+" definitions differ, see retained output")
    print("CLASSES_MATCH",len(actual),"exact previously witnessed bytes")

def stable(blob,stage):
    strict_evidence_bytes(blob, f"stage {stage} input")
    out=[]
    for row in blob.splitlines(keepends=True):
        if row.startswith(b"M\t"):
            cols=row.split(b"\t")
            count,start,end=(15,5,8) if stage==913 else (18,3,6)
            need(len(cols)==count,"wrong metric row length")
            row=b"\t".join(cols[:start]+cols[end:])
        out.append(row)
    return b"".join(out)

def gates(payload, output, classes, java):
    raw=output/"gate-logs";raw.mkdir()
    def f(name):return payload/"fixtures"/name
    commands=[
        ("core-worldkey","WorldKeyContract",["tw.core.WorldKey"],"PASS checks="),
        ("macro-owner","tw.geo.MacroOwnerActualGate",[],"OWNER_GATE checks=82 violations=0 acceptedWarm=0"),
        ("public-grid","tw.geo.MacroGridGate",[f("macro-grid-native.tsv")],"rawDiff=246 checks=3110"),
        ("public-input","tw.geo.MacroInputGate",["green"],"PASS green accepted=0 rejected=5"),
        ("A2","tw.geo.ClimateSupportActualGate",[f("A2-native.tsv")],"checks=8420"),
        ("A2c","tw.geo.PlanetaryHaloActualGate",[f("planetary-native.tsv")],"checks=31738"),
        ("B1","tw.climate.RossbyActualGate",[f("rossby-native.tsv")],"checks=11401"),
        ("B2","tw.climate.WindActualGate",[f("wind-native.tsv")],"checks=5264"),
        ("volcanic-sources","tw.geo.VolcanicSourcesGate",[f("volcanic-sources-native.log")],"checks=2844"),
        ("volcanic-visible","tw.geo.VisibleVolcanicGate",[f("volcanic-visible-native.tsv"),f("volcanic-arc-ring-native.tsv")],"checks=592"),
        ("volcanic-raw","tw.geo.FullMacroRawGate",[f("volcanic-visible-native.tsv"),f("volcanic-macro-novel-native.tsv")],"checks=885"),
        ("volcanic-window","tw.geo.WindowEnvelopeGate",["reachable"],"checks=1601 reachable=true"),
        ("window-residency","tw.geo.LateWindowResidencyGate",[],"PASS late window owner/residency checks=5527"),
        ("late-novel","tw.geo.NovelLateGate",[f("late-novel-native.tsv")],"checks=2005"),
        ("late-crust","tw.geo.LateCrustGate",[f("late-crust-native-217.tsv"),f("late-crust-native-extra27.tsv")],"checks=6226"),
        ("independent-hotspot","tw.geo.IndependentHotspotGate",[f("hotspot-source-6542668978087074185-native.tsv"),f("hotspot-source-42-native.tsv"),f("hotspot-source--6139345139156314073-native.tsv")],"checks=4485"),
        ("volcanic-memo","tw.geo.VolcanicMemoGate",["B","strict"],"checks=207 bank=true"),
        ("memo-graph","tw.geo.MemoGraphResidencyGate",["4","64"],"PASS workers=4 points=256"),
        ("window-lifecycle","tw.geo.HotspotWindowLifecycleGate",[f("hotspot-window-independent.tsv")],"HOTSPOT_WINDOW_LIFECYCLE_PASS mothers=45 originSlots=1125 present=446 retained=137 consumers=3 empty=1 fullEmpty=1 checks=1362"),
        ("hotspot-law","tw.geo.HotspotSupportLawGate",[f("hotspot-static-independent.tsv")],"HOTSPOT_LAW_PASS synthetic=29160 native=147 descriptorDistinct=63"),
        ("hotspot-actual","tw.geo.HotspotSupportActualGate",[f("hotspot-map-native.tsv")],"HOTSPOT_ACTUAL_PASS map=4225 actualQueries=89 checks=8631"),
        ("coastal-law","tw.geo.CoastalSupportAuthorityGate",[],"COASTAL_SUPPORT_GATE checks=44467 heights=2063 contexts=7 physical=1089 digest=d97ab342e620831bce0a76fe9671747a10a464a8aae173f617df5904a1ffe000; literal V2 oracle; zero geographic rule changes"),
        ("receipt-seal","tw.geo.ReceiptSealActualGate",[],"RECEIPT_SEAL_GATE checks=28 violations=0"),
        ("receipt-height","tw.geo.ReceiptHeightDomainCumulativeGate",[],"HEIGHT_DOMAIN_GATE checks=2324 violations=0"),
        ("receipt-land","tw.geo.ReceiptLandFractionActualGate",[],"LAND_FRACTION_GATE checks=55 violations=0"),
        ("stage-owner","tw.geo.StageOwnerScopeActualGate",[],"STAGE_OWNER_GATE checks=35 violations=0"),
        ("stage-callback","tw.geo.StageCallbackCloseActualGate",[],"STAGE_CALLBACK_GATE checks=20 violations=0"),
        ("triple","tw.geo.PlanetaryReceiptPhysicalDomainGate",[],"PLANETARY_PHYSICAL_GATE checks=2716 violations=0"),
        ("parent-provenance","tw.geo.ParentProvenanceActualGate",[f("planetary-native.tsv")],"PASS actual parental provenance: 89 checks, 30 explicit negative rejections"),
        ("0913","tw.geo.BudgetExperiment114",[],"PASS actual finite chunk support 21 chunks / 5376 columns"),
        ("0914","tw.geo.StageCombo115",[f("stage-combo-native.tsv")],"PASS actual stage combination 12 parents/24 seasonal/216 real native role receipts/624 checks"),
        ("land","tw.land.LandCouplingRisk",[],"PASS land-coupling research probes assertions=146"),
        ("s1a-surface","tw.surface.SurfaceContractGate",[payload/"fixtures",output/"s1a-evidence"],
            "S1A_SURFACE_CONTRACT_PASS actualPriors=10498 controlledCases=12 checks=93597 rejected=75"),
        ("s1b1-h0","tw.surface.InitialSurfaceH0Gate",[payload/"fixtures",output/"s1b1-evidence"],
            "S1B1_H0_PASS actual=22915 checks=348670 rejected=24"),
        ("s1b2a-measurement","tw.surface.MountainFootMeasurementGate",[output/"s1b1-evidence"/"actual-h0-research.tsv",output/"s1b2a-evidence","with-ring"],
            "S1B2A_MEASUREMENT_PASS new=20413 previousRows=22915 unique=41967 controls=64 seam=512 rawAnchors=56 checks=219529"),
        ("s1b2b-source","tw.geo.ValleySourceMeasurementGate",[output/"s1b1-evidence"/"actual-h0-research.tsv",output/"s1b2a-evidence"/"actual-h0-additions.tsv",output/"s1b2b-evidence"],
            "S1B2B_VALLEY_SOURCE_PASS new=2519 totalUnique=44486 repeat=192 rawAnchors=15 checks=145038"),
        ("s2a-drainage","tw.hydro.SurfaceDrainageGate",[output/"s1b1-evidence"/"actual-h0-research.tsv",output/"s2a-evidence"],
            "S2A_DRAINAGE_PASS actual=18690 windows=6 checks=700439 rejected=21 declaredOutlets=0 trueOutlets=0 actualWater=UNKNOWN"),
        ("s2b1-basin","tw.hydro.BasinStorageGate",[output/"s1b1-evidence"/"actual-h0-research.tsv",output/"s2b1-evidence"],
            "S2B1_BASIN_PASS actual=625 overlapped=49 new=576 geometryCases=24 assumedTrials=20 checks=1202 rejected=22 realCapacityDiagnostics=2 unsupportedNested=2 actualWater=UNKNOWN"),
        ("s2b2a-h0-wind","tw.geo.H0ClimateSupportProbe",["-"],
            "PASS_RESEARCH_DIRECTION_ONLY\tchecks=1444\tNO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED"),
        ("s2b2b-local-thermal","tw.geo.H0ClimateSupportProbe",["-","local"],
            "PASS_RESEARCH_DIRECTION_ONLY\tchecks=1577\tNO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED"),
        ("s2b2c-marine-geology","tw.geo.MarineBasinGeologyProbe",[],
            "PASS_G1_GEOLOGY_SOURCE_PROVENANCE_ONLY\t5\t545\tMARINE_DOMAIN_UNKNOWN\tRESERVOIR_POLICY_UNKNOWN\tSHARED_FACE_PATH_UNKNOWN\tNO_WATER"),
        ("s2b2d-marine-model-root","tw.geo.MarinePotentialGate",
            [f("s2b2d-gold-root-native.tsv"),output/"s1b2a-evidence"/"actual-h0-additions.tsv"],
            "PASS_MARINE_MODEL_ROOT_RESEARCH_ONLY\t13141\t23\t1\t289\t544\t68\t128\tCORE_NEGATIVE_REAL\tOBSERVED_CLOSED_NOT_WITNESSED\tNO_ACTUAL_WATER"),
        ("s2b2e-gold-wind-funnel","tw.geo.GoldMarineWindFunnelProbe",
            [f("s2b2e-gold-prior-overlap.tsv"),"forward"],
            "PASS_RESEARCH_DIRECTIONS_ONLY\tchecks=3069\tNO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED"),
        ("s2-native-datum","tw.geo.MarineDatumTranslationGate",["fixed","forward"],
            "PASS_NATIVE_DATUM_TRANSLATION\tfixed\tchecks=34274\trejected=7\t5\t337\t544\tNO_ACTUAL_WATER"),
        ("s2-marine-partition-risk","tw.geo.MarinePartitionRiskGate",
            [raw/"s2b2d-marine-model-root.stdout",output/"s1b1-evidence"/"actual-h0-research.tsv","forward"],
            "PASS_FINITE_MARINE_PARTITION_RISK\tchecks=7013\trejected=23\t2_CUTS\t34_SHARED\t289_ACTUAL_PATCH\t3_ACTUAL_MARGIN\tNO_CROSS_DOMAIN_AUTHORITY\tACTUAL_WATER_UNKNOWN"),
    ]
    # One checkpoint compatibility group; separate fresh directories and
    # independent gate logs. Pure default classpath never includes JNA or
    # optional Windows platform/verification sources.
    for n in ("checkpoint-unix-compat","checkpoint-unix-protocol","checkpoint-recovery"):
        (output/n).mkdir()
    commands.append(("checkpoint-unix-compat","tw.land.CheckpointUnixCompatibilityGate",
        [output/"checkpoint-unix-compat"],"PASS_CHECKPOINT_UNIX_COMPATIBILITY\tchecks=47\trejections=5\tCORE_ONLY\tWINDOWS_NOT_RUN"))
    # Short transaction test targets the selected previous CheckpointStore, not separate provider candidate.
    store=output/"isolated-land-thread-test"; store.mkdir()
    commands.append(("land-threads","tw.land.Slice03Gate",[store,"threads"],"epoch=1"))
    for label,cls,args,marker in commands:
        stdout,stderr=run_logged(evidence_java(java)+["-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,cls,*args],raw,label,output,canonical_evidence=True)
        need(marker.encode() in stdout+stderr,"gate output missing exact expected marker "+label)
        if label in ("0913","0914"):
            compared=stable(stdout,int(label)); baseline=stable(read_evidence_bytes(f(label+"-original.tsv")),int(label))
            need(compared==baseline,"stable original rows/counters differ "+label)
            print("STABLE_MATCH",label,len(compared.splitlines()),digest(compared))
        if label in ("volcanic-window","window-residency","late-novel","late-crust","independent-hotspot","volcanic-memo","memo-graph","window-lifecycle"):
            reference=read_evidence_bytes(f("v4-"+label+".log"))
            need(stdout==reference,"actual V4 window/owner/native results or counters differ "+label)
            print("V4_WINDOW_MATCH",label,len(stdout.splitlines()),digest(stdout))
        if label=="hotspot-actual":
            reference=read_evidence_bytes(f("hotspot-v3-actual.log"))
            need(stdout==reference,"actual V3 hotspot results or cache counters differ")
            print("HOTSPOT_V3_MATCH",len(stdout.splitlines()),digest(stdout))
        if label=="s1a-surface":
            need(stdout==read_evidence_bytes(f("s1a-isolated-final-gate.log")),"S1a independent-overlay replay differs")
            for name,sha in (
                ("actual-macro-priors.tsv","58a660d54b3ce3f8db0faf193e7c8e84926d1c45b29fbadc2dc13c358c6d62bb"),
                ("controlled-candidate-columns.tsv","305913403cdca5c5994eea51fb10b28bfdbb8f93b5e5742b9297c6a3d33056c9")):
                need(digest(read_evidence_bytes(output/"s1a-evidence"/name))==sha,"S1a actual replay output differs "+name)
                print("S1A_OUTPUT_MATCH",name,sha)
        if label=="s1b1-h0":
            need(stdout==read_evidence_bytes(f("s1b1-isolated-h0-gate.log")),"S1b1 independent overlay replay differs")
            sha="ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650"
            need(digest(read_evidence_bytes(output/"s1b1-evidence"/"actual-h0-research.tsv"))==sha,"S1b1 actual H0 replay differs")
            print("S1B1_OUTPUT_MATCH actual-h0-research.tsv",sha)
        if label=="s1b2a-measurement":
            # Frozen independent overlay evidence. Timings/heap observations
            # intentionally excluded: only actual source values, exact plan,
            # original controls and aligned source diagnostics are bitwise.
            for name,expected in (
                ("actual-h0-additions.tsv","d7ef24999513e001309333a7bdc690f4f2b0daac80bfc654f5a794cf62534d8d"),
                ("sampling-ledger.tsv","43d7d12198325c82a0ef118b87c1ab2ea0f409051f563730a28a0e79080ea0e1"),
                ("control-seam-replays.tsv","7e00be957ee8ccae3014f14b91c8e7d9ef5426fe8665cf717103a38844236a05"),
                ("geology-anchors.tsv","96f478a81771dfabb2389f3d3cda91f2471f62ec82a62d73e7c3217e5af4deb5")):
                need(digest(read_evidence_bytes(output/"s1b2a-evidence"/name))==expected,"S1b2a overlay/clean actual replay differs "+name)
                print("S1B2A_OUTPUT_MATCH",name,expected)
            read_evidence_bytes(output/"s1b2a-evidence"/"resource-observations.tsv")
        if label=="s1b2b-source":
            # Actual independent overlay class witness; exclude only the
            # observation runtime log, not any source values/counters.
            for name,expected in (
                ("actual-h0-additions.tsv","ab1269911ed5e370dcff901f93e29319e6bfba3b125c84c7211567acd7388ddb"),
                ("sampling-ledger.tsv","23beb1ad2ac70fb7e21282da12059a9e695778559968f2c1d50d0b40b24eca91"),
                ("fixed-replays.tsv","d23f494906ca6a40bb798dc31393fcfc44d3804af64a64573a16ba29a6922d08"),
                ("source-ledger.tsv","6d61391b862edb5acbb212814538ca1d54c1bddfd98694f922f03b11009f2a29"),
                ("pair-terms.tsv","165f2d342408dd83516d07824ac41d89096faf671e52c4c6777cdec11ff7387d"),
                ("plate-contributions.tsv","a272ef58396647d4a44100f59b3321ac7b9d78b40e8d8ef951894851a2d16333")):
                need(digest(read_evidence_bytes(output/"s1b2b-evidence"/name))==expected,"S1b2b overlay/clean actual replay differs "+name)
                print("S1B2B_OUTPUT_MATCH",name,expected)
            read_evidence_bytes(output/"s1b2b-evidence"/"resource-observations.tsv")
        if label=="s2a-drainage":
            # Independent overlay oracle: exact UTF-8/LF before comparing
            # real route, original bed, scope, explicit assumptions and cases.
            for name,expected in (
                ("controlled-topology.tsv","e3faca77a85a06adde72775531c28cebc08ec6e55da1f743943a03ea7877b0aa"),
                ("actual-topology.tsv","210585499504a9ba4fa8f5862d880153c8ceedea0a2f4acab2dad2dbec7754ee"),
                ("actual-summary.tsv","c0b662ee67de219338cfed0cc883fe60b72bb20e78ec4bedb1b1ef750aa0beec")):
                need(digest(read_evidence_bytes(output/"s2a-evidence"/name))==expected,"S2a overlay/clean actual replay differs "+name)
                print("S2A_OUTPUT_MATCH",name,expected)
            read_evidence_bytes(output/"s2a-evidence"/"resource-observations.tsv")
        if label=="s2b1-basin":
            for name,expected in (
                ("actual-fine-h0.tsv","0a6e7a94c51c1a9910f5e0749d16321cae760349b30f4a7ce24be63461bc77d4"),
                ("actual-conditional-geometry.tsv","9a3f1809b57679b01560b9f84f06869b82f046da0a901221ed372342bb98a353"),
                ("controlled-geometry.tsv","f73b89f901c8a0213ce7d3d01abe539e832ef0075c68db3d4f2c75197b85ac4a"),
                ("assumed-volume-trials.tsv","db3278ebad765e8a60b1df3b883196e9f492fb71790f63044c408c9c307dad0e")):
                need(digest(read_evidence_bytes(output/"s2b1-evidence"/name))==expected,"S2b1 overlay/clean actual replay differs "+name)
                print("S2B1_OUTPUT_MATCH",name,expected)
            read_evidence_bytes(output/"s2b1-evidence"/"resource-observations.tsv")
        if label=="s2b2a-h0-wind":
            # The frozen, independently run Astra overlay is an actual data
            # oracle for this precise parent. Preserve its complete output,
            # including role order, missing-source rejection and original
            # long/short support counters. An independent JVM, reversed
            # fresh sampling, and original combo115 WorldKey provide the
            # additional native historical reference, never an H0 input.
            need(digest(stdout)=="873b081fd17ae62f9cb8eed612acc05fab86c7b8e79395ce76c111f4aa76adcc",
                 "S2b2a first independent actual forward output differs")
            rstdout,rstderr=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,
                cls,f("stage-combo-native.tsv"),"reverse"],raw,label+"-ref-reverse",output,canonical_evidence=True)
            need(digest(rstdout)=="9d6c297cc09ce282b20483b54f92e43ca1419fa30eff2f1b47e49e7f35660daa",
                 "S2b2a reverse/native WorldKey output differs")
            need(b"PASS_RESEARCH_DIRECTION_ONLY\tchecks=2068\tNO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED" in rstdout,
                 "S2b2a reference gate did not pass")
            def current_records(data):
                return b"".join(row for row in data.splitlines(keepends=True)
                                if row.startswith((b"H0_",b"B1",b"B2",b"SUPPORT")))
            a,b=current_records(stdout),current_records(rstdout)
            need(a==b and digest(a)=="55fddd541d22ce6bb334329fc6ece64e134e2d5a28bcfd3116a3c283aaf8bb45",
                 "S2b2a H0/current role replay differs under fresh reversed source order")
            print("S2B2A_ACTUAL_MATCH",digest(stdout),digest(rstdout),digest(a),
                  "184 actual H0; 183 independent native priors; no actual water/climate")
        if label=="s2b2b-local-thermal":
            # Explicit new local-only verification mode. Existing S2b2a
            # command, role data and historical comparator remain exact as
            # ensured by the previous independent gate above.
            reference="721178f8d2088789b51b9f89e39178aca614f7cbf970b6868558c6b0ddfcb2dd"
            need(digest(stdout)==reference,"S2b2b original Astra actual forward output differs")
            rstdout,rstderr=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,
                cls,"-","reverse","local"],raw,label+"-reverse",output,canonical_evidence=True)
            need(stdout==rstdout and digest(rstdout)==reference,
                 "S2b2b actual local original evidence differs under fresh reversed source order")
            old=read_evidence_bytes(raw/"s2b2a-h0-wind.stdout")
            def support(data):
                return b"".join(row for row in data.splitlines(keepends=True)
                                if row.startswith((b"H0_",b"B1",b"B2",b"SUPPORT")))
            need(support(stdout)==support(old) and
                 digest(support(stdout))=="55fddd541d22ce6bb334329fc6ece64e134e2d5a28bcfd3116a3c283aaf8bb45",
                 "S2b2b local mode modified frozen 184-H0 low-frequency role outputs")
            print("S2B2B_ACTUAL_MATCH",reference,digest(support(stdout)),
                  "20 real local H0, two explicit pressure scenarios, actual marine/temperature/P/runoff unknown")
        if label=="s2b2c-marine-geology":
            # All four real independent sample runs; the original 5 anchors
            # are an exact external oracle. The pre-registered 9 coarse
            # centers are new source-provenance observations, not a proof
            # of physical shared faces or a present marine reservoir.
            original="3026ffb160652d1d1a7c805cff8ce1098349588983d72b4961c32a5c474e8180"
            coarse="b4496d21d5900ec21d3bb3ef9aa8ec4832a3d37c979a1a5f37023cc4e34c43a6"
            need(digest(stdout)==original,"S2b2c prior real five-anchor ledger differs")
            def replay(suffix,args):
                return run_logged(evidence_java(java)+[
                    "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,cls,*args],
                    raw,label+suffix,output,canonical_evidence=True)[0]
            need(replay("-reverse",["reverse"])==stdout,"S2b2c old anchor reverse differs")
            a=replay("-coarse-forward",["coarse"])
            b=replay("-coarse-reverse",["coarse","reverse"])
            need(a==b and digest(a)==coarse,"S2b2c new real coarse anchor replay differs")
            need(b"PASS_G1_GEOLOGY_SOURCE_PROVENANCE_ONLY\t9\t988\tMARINE_DOMAIN_UNKNOWN\tRESERVOIR_POLICY_UNKNOWN\tSHARED_FACE_PATH_UNKNOWN\tNO_WATER" in a,
                 "S2b2c coarse anchor gate did not pass")
            print("S2B2C_ACTUAL_MATCH",original,coarse,
                  "5 previous real anchors, 9 new fixed coarse anchors, both orders; no real sea source or shared-face proof")
        if label=="s2b2d-marine-model-root":
            # True prior and raw source re-acquisition, not using the
            # independent native TSV as a producer. The previous actual
            # witness and original broad table are numeric verification
            # only. Compare every root/face/path/no-source/unknown record.
            expected="a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3"
            need(digest(stdout)==expected,"S2b2d actual model root/geometry/negative output differs")
            rstdout,rstderr=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,cls,*args,"reverse"],
                raw,label+"-reverse",output,canonical_evidence=True)
            need(stdout==rstdout and digest(rstdout)==expected,
                 "S2b2d root/face/path replay differs under fresh reversed source order")
            print("S2B2D_ACTUAL_MATCH",expected,
                  "model root 1, actual patch289/544, extent OPEN68, budget128, noncore real337; no actual water")
        if label=="s2b2e-gold-wind-funnel":
            # Actual fixed 33-parent experiment (and only this extension).
            # The shared H0 data are acquired fresh; the overlap fixture
            # is used only for exact verification, never as a source.
            expected="fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08"
            need(digest(stdout)==expected,"S2b2e independent original GOLD actual direction output differs")
            rstdout,rstderr=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,cls,
                f("s2b2e-gold-prior-overlap.tsv"),"reverse"],raw,label+"-reverse",output,canonical_evidence=True)
            need(rstdout==stdout and digest(rstdout)==expected,"S2b2e actual source reversal differs")
            print("S2B2E_ACTUAL_MATCH",expected,
                  "same GOLD H0, 321 actual supports, 33 parent dual-season directions; no actual water or climate")
        if label=="s2-native-datum":
            expected="b38d3527e402712642be306cdb7f5ea353b120cc8ba3de2454d21abb635c507c"
            need(digest(stdout)==expected,"actual native-datum translation differs from fixed overlay")
            rstdout,rstderr=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,cls,
                "fixed","reverse"],raw,label+"-reverse",output,canonical_evidence=True)
            need(stdout==rstdout and digest(rstdout)==expected,"actual datum reversal mismatch")
            print("S2_NATIVE_DATUM_ACTUAL_MATCH",expected,
                  "five legal complete profile translations, 337/544 true geometry, two budget states, same actual noncore, no cross-domain authority or actual water")
        if label=="s2-marine-partition-risk":
            expected="a32ef284ad07a1a4f9e0ae6d2e046cbacb6253a65c07976cb104000e4d43b43f"
            need(digest(stdout)==expected,"actual two marine cut/union and near-margin output differs")
            rstdout,rstderr=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,cls,
                raw/"s2b2d-marine-model-root.stdout",output/"s1b1-evidence"/"actual-h0-research.tsv",
                "reverse"],raw,label+"-reverse",output,canonical_evidence=True)
            need(stdout==rstdout and digest(rstdout)==expected,"actual partition risk reversal differs")
            print("S2_MARINE_PARTITION_ACTUAL_MATCH",expected,
                  "two true finite cuts, 34 distinct physical cut faces across both experiments, exact source union re-solve, three real margin columns; no cross-domain authority or actual water")
        if label=="checkpoint-unix-compat":
            expected="fe9956fff62ce5370ff901a94eab20199efc7567eb9106432de7e85c6ed7f026"
            need(digest(stdout)==expected,"actual default Unix transaction regression or old Slice03 output differs")
            proto=output/"checkpoint-unix-protocol"
            po,pe=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,
                "tw.land.UnixCheckpointProtocolGate",proto],raw,"checkpoint-unix-protocol",output,canonical_evidence=True)
            # The verified Unix OS exceptions print actual absolute fixture
            # paths. Require their exact scope and each expected reason, not
            # timestamps or arbitrary normalization of the raw evidence.
            expected_proto="".join("REJECTED "+label+" java.nio.file.NoSuchFileException: "+str(proto/rel)+"\n" for label,rel in (
                ("commit existing without lock","lost-sidecar/land.lock"),
                ("initialize existing without lock","lost-sidecar/land.lock"),
                ("later commit still rejected","lost-sidecar/land.lock"),
                ("nonregular target no creation authority","nonregular-target/land.lock"),
                ("commit before initialization no authority","not-initialized/land.lock")
            ))+"UNIX_CHECKPOINT_PROTOCOL_GATE_PASS assertions=17\n"
            need(po==expected_proto.encode("utf-8"),"actual Unix missing-sidecar protocol result/reason differs")
            target0=proto/"lost-sidecar"/"land.chk"
            need(digest(target0.read_bytes())=="db25c18d9308ae43974074b63a13f39126ebf8a7d61919594069fad54b5c182b"
                 and not (proto/"lost-sidecar"/"land.lock").exists(),"actual old authority or stable lock changed")
            for d in ("nonregular-target","not-initialized"):
                need(not (proto/d/"land.lock").exists(),"unexpected lock creation outside initial eligibility")
            ro,re=run_logged(evidence_java(java)+[
                "-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-Xmx768m","-cp",classes,
                "tw.land.CheckpointOutcomeRecoveryGate",output/"checkpoint-recovery"],raw,"checkpoint-recovery",output,canonical_evidence=True)
            need(b"LINUX_UNKNOWN_EXISTENCE_REAL_OBSERVED_AND_REJECTED" in ro,
                 "real Linux UNKNOWN existence not witnessed on this run; raw evidence retained, no claim of that gate")
            need(digest(ro)=="24b9e050dd9cceb7b88273485ba6e5c20b8f566bd9921c22630e23ffa5becddc","actual controlled recover/real Unix unknown-existence output differs")
            print("CHECKPOINT_UNIX_PLATFORM_GROUP_PASS","47 default checks/5 rejects + historical 16014; actual protocol 17; actual outcome/UNKNOWN 48; no Windows native or NeoForge runtime")
        if label=="land-threads":
            need(stdout.count(b"VALIDATED_CLOSED")==1,"two-thread publication count mismatch")
        print("GATE_PASS",label,marker)
    # Both ordinary type errors are deliberately invalid fixtures, never
    # compiled into production or verification classes. Preserve S1a's
    # distinct prior/bed type boundary and S1b1 no repeat projection.
    for label,fixture,diagnostic,marker in (
        ("s1a-prior-not-bed","s1a-prior-not-bed.java",
         b"compiler.misc.inconvertible.types: tw.surface.SurfaceContract.MacroPrior, tw.surface.SurfaceContract.BedCandidate",
         "S1A_TYPE_REJECTION_PASS prior cannot feed candidate bed; no class generated"),
        ("s1b1-h0-not-prior","s1b1-h0-not-prior.java",
         b"compiler.misc.inconvertible.types: tw.surface.SurfaceContract.BedCandidate, tw.surface.SurfaceContract.MacroPrior",
         "S1B1_TYPE_REJECTION_PASS previous bed cannot feed H0 macro prior; no class generated")):
        invalid=output/(label+"-negative");invalid.mkdir()
        neg=evidence_java(java)+["-XX:-UsePerfData","-XX:ActiveProcessorCount=2","-m","jdk.compiler/com.sun.tools.javac.Main","-XDrawDiagnostics","-source","21","-target","21","-encoding","UTF-8","-implicit:none","-sourcepath",output/"empty-sourcepath","-cp",classes,"-d",invalid,f(fixture)]
        write_text_lf(raw/(label+".command.json"), json.dumps([str(a) for a in neg],ensure_ascii=False)+"\n")
        r=subprocess.run([str(a) for a in neg],cwd=output,capture_output=True)
        (raw/(label+".stdout")).write_bytes(r.stdout)
        (raw/(label+".stderr")).write_bytes(r.stderr)
        write_text_lf(raw/(label+".exit"), str(r.returncode)+"\n")
        strict_evidence_bytes(r.stdout, label+" stdout")
        stderr=strict_evidence_bytes(r.stderr, label+" stderr")
        need(r.returncode!=0 and diagnostic in stderr and not list(invalid.rglob("*.class")),"wrong or missing type rejection "+label)
        print(marker)
    print("RESEARCH_GATES_PASS count="+str(len(commands))+"; no Minecraft runtime, no full world or performance gate")

def build(payload,output,run_gates):
    d=verify_payload(payload)
    java=shutil.which("java");need(java is not None,"Java21 required")
    version=subprocess.run([java,"-version"],capture_output=True,check=True).stderr
    need(re.search(rb'version "21(?:\.|")',version) is not None,"not Java21")
    output.mkdir(parents=False,exist_ok=False)
    (output/"java-version.txt").write_bytes(version)
    classes=output/"classes";classes.mkdir()
    core=output/"compiler-core";core.mkdir()
    experiments=output/"compiler-research";experiments.mkdir()
    empty=output/"empty-sourcepath";empty.mkdir()
    common=evidence_java(java)+["-XX:-UsePerfData","-m","jdk.compiler/com.sun.tools.javac.Main","-source","21","-target","21",
            "-encoding","UTF-8","-implicit:none","-sourcepath",empty]
    # Core has no experimental/test input. Research compiles only against this
    # fresh core, with a separate destination, so a hidden duplicate top-level
    # or nested Java class cannot silently shadow/replace the core's output.
    for label,roles,dest in (("core",{"core"},core),("research-verification",{"research","verification"},experiments)):
        paths=[payload/location(s) for s in d["sources"] if s["role"] in roles]
        run_logged(common+["-cp",core,"-d",dest]+paths,output,label,output)
        print("COMPILED",label,len(paths))
    by_core={p.relative_to(core).as_posix():p for p in core.rglob("*.class")}
    by_experiment={p.relative_to(experiments).as_posix():p for p in experiments.rglob("*.class")}
    need(not set(by_core)&set(by_experiment),"research/test bytecode shadows a core definition")
    for rel,origin in sorted((by_core|by_experiment).items()):
        dst=classes/rel;dst.parent.mkdir(parents=True,exist_ok=True)
        shutil.move(origin,dst)
    print("CLASS_ORIGINS_DISJOINT",len(by_core),len(by_experiment))
    compare_class_oracle(d,classes,output)
    if run_gates:gates(payload,output,classes,java)

def main():
    ap=argparse.ArgumentParser(description=__doc__);sp=ap.add_subparsers(dest="action",required=True)
    a=sp.add_parser("stage");a.add_argument("--workspace",type=Path,required=True);a.add_argument("--lock",type=Path,required=True);a.add_argument("--out",type=Path,required=True)
    a=sp.add_parser("verify");a.add_argument("--payload",type=Path,required=True)
    a=sp.add_parser("build");a.add_argument("--payload",type=Path,required=True);a.add_argument("--out",type=Path,required=True);a.add_argument("--gates",action="store_true")
    a=sp.add_parser("all");a.add_argument("--workspace",type=Path,required=True);a.add_argument("--lock",type=Path,required=True);a.add_argument("--out",type=Path,required=True);a.add_argument("--gates",action="store_true")
    a=ap.parse_args()
    if a.action=="stage":stage(a.workspace.resolve(),a.lock.resolve(),a.out.resolve())
    if a.action=="verify":
        d=verify_payload(a.payload.resolve());print("PAYLOAD_OK",len(d["sources"]),"sources",len(d["fixtures"]),"fixtures")
    if a.action=="build":build(a.payload.resolve(),a.out.resolve(),a.gates)
    if a.action=="all":
        out=a.out.resolve();out.mkdir(exist_ok=False)
        stage(a.workspace.resolve(),a.lock.resolve(),out/"payload")
        build(out/"payload",out/"build",a.gates)

if __name__=="__main__":
    sys.stdout.reconfigure(encoding="utf-8", errors="strict", newline="\n")
    sys.stderr.reconfigure(encoding="utf-8", errors="strict", newline="\n")
    try:main()
    except (ValueError,OSError,KeyError,TypeError,subprocess.SubprocessError) as e:
        print("RESEARCH_ENTRY_FAIL",e,file=sys.stderr);sys.exit(1)
