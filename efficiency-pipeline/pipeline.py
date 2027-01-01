#!/usr/bin/env python3
"""Production-development gate adapter for the exact approved S2b3d.2a research pilot.
No source writer, release authority, arbitrary command generator, or remote actions.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import subprocess
import sys
import time
import zipfile

PARENT = "b3b1dc2ccacbdb899cfbcc938a79e95b3f1756493966899c7a70589e0457be8b"
CANDIDATE = "b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3"
PROFILE = "1a3253f919292ab93999878bb5db1479f149b4cf13672b6efd30b2db51d2da26"
ENTRY = "049961c5a0680dff1ed80ece335252ef5aaf2f11c1ce2c43049f5a0ffc660b83"
PACK = "cd98ff4763cce7cbe2334e6acc0947d3c510930b2beb93668a8213518cd69561"
PILOT_STDOUT = "7d403b9880b43856f3a775f3adb1c4a978b9ee93eaaf7bc5ec023eded46d819b"
GEO = "59638d4b32d985a25ce7469935efde5c7ea222db8688ead1242db47e805fab8a"
REVIEW_ZIP = "b773e0b453e3ec62aed618c587a0e6b0d19ce70b04353585d4a2da11417c0053"
ROOT_REF = "a220be333178c6b61546e77661e954640f017a391997c6af44b2adf050278de3"
WIND_REF = "fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08"
SOLAR_STDOUT = "0ec7bc08a1555cec83f7aa97989984bc6d47fad1f9a99a69abe31b124fb518f7"
LOCAL_STDOUT = "5e8b4078b1d31615f8690a2cb827fa8fbb6ab917d218049c99357eceb4e500ce"
JAVA_SHA = "75fc4bd3b528a2058a94fa2249a620c73c0717d652e9a072be1e13ba2fcc10dc"
JAVA_RELEASE_SHA = "6e5af5fd8dd18811f37933a8f9be2d27ef64884b32f6f63a1df24d7a6c1299e0"
ADDED = {"research/tw/climate/LocalThermalPilot.java", "verification/tw/climate/LocalThermalPilotActualGate.java"}
TASK_ID = "TW-MOBILE-S2b3d2a-PIPELINE-REPLAY"
ENV_DROP = {"JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH", "PYTHONPATH", "PYTHONHOME", "PYTHONSTARTUP", "LD_PRELOAD", "LD_LIBRARY_PATH", "JAVA_HOME"}

def need(ok, why):
    if not ok: raise ValueError(why)

def sha(data): return hashlib.sha256(data).hexdigest()
def fsha(path): return sha(path.read_bytes())
def unique(pairs):
    d = {}
    for k,v in pairs:
        need(k not in d, "duplicate JSON key "+k); d[k] = v
    return d
def read_json(path): return json.loads(path.read_text("utf-8"), object_pairs_hook=unique)
def write_json(path, data): path.write_text(json.dumps(data, ensure_ascii=False, sort_keys=True, indent=2)+"\n", encoding="utf-8", newline="\n")
def exact_keys(obj, keys):
    need(isinstance(obj,dict) and set(obj)==set(keys.split()), "unexpected/missing manifest fields")

def relpath(s):
    need(isinstance(s,str) and s and "\\" not in s and not PurePosixPath(s).is_absolute()
         and not any(ord(c)<32 or ord(c)==127 or c in '<>:"|?*' for c in s)
         and all(a not in ("",".","..") and not a.endswith((".", " "))
                 and not re.fullmatch(r"(con|prn|aux|nul|com[1-9¹²³]|lpt[1-9¹²³])",a.split(".")[0],re.I)
                 for a in s.split("/")), "unsafe relative path")
    return s
def within(root, rel, file=True):
    p = root / relpath(rel)
    need(p.resolve().is_relative_to(root), "path escape: "+str(rel))
    need(not any(x.is_symlink() for x in (p,*p.parents) if x!=root and x.is_relative_to(root)), "symlink input: "+str(rel))
    need(p.is_file() if file else p.is_dir(), "missing input: "+str(rel))
    return p
def fixed(root, rel, expected):
    p=within(root,rel); need(fsha(p)==expected,"frozen hash mismatch: "+rel);return p
def files_snapshot(directory):
    d={}
    for p in sorted(directory.rglob("*")):
        need(not p.is_symlink(),"symlink tree input")
        if p.is_file(): d[p.relative_to(directory).as_posix()]=fsha(p)
    return d
def payload(root, rel, lock_hash):
    p=within(root,rel,False)
    need(set(x.name for x in p.iterdir())=={"src","fixtures","research_entry.py","source-lock.json"}, "unexpected payload top-level")
    fixed(p,"source-lock.json",lock_hash); fixed(p,"research_entry.py",ENTRY)
    return p,files_snapshot(p)

def read_geography(path):
    result={}
    for line in path.read_text("utf-8").splitlines():
        st,before,after,name=line.split("\t")
        need(st=="PASS" and before==after and re.fullmatch("[0-9a-f]{64}",before) and relpath(name) not in result,"invalid frozen geography row")
        result[name]=before
    need(len(result)==28,"exact 28 geography rows required")
    return result

def check_scope(old,new):
    def bysrc(d): return {x["role"]+"/"+x["java"]:x for x in d["sources"]}
    a,b=bysrc(old),bysrc(new)
    need(set(b)-set(a)==ADDED and all(b.get(k)==v for k,v in a.items()), "unapproved source drift")
    need(old["fixtures"]==new["fixtures"] and len(old["fixtures"])==43,"fixture drift")
    need(len(a)==103 and len(b)==105,"source cardinality")
    ac,bc=old["expected_classes"],new["expected_classes"]
    need(len(ac)==443 and len(bc)==456 and all(bc.get(k)==v for k,v in ac.items()),"parent class drift")

def validate_review(root,task,infiles):
    # A local receipt is a structural link to an independently received report, not a signature.
    receipt=within(root,task["review_receipt"]); r=read_json(receipt)
    exact_keys(r,"schema task writer reviewer parent_lock candidate_lock disposition evidence sha256 provenance")
    need(type(r["schema"]) is int and r["schema"]==1 and r["task"]==TASK_ID and r["writer"]==task["writer"]
         and r["reviewer"]==task["reviewer"] and r["writer"]!=r["reviewer"] and r["parent_lock"]==PARENT
         and r["candidate_lock"]==CANDIDATE and r["disposition"]=="SCOPED_PASS_WHOLE_HOLD"
         and r["sha256"]==REVIEW_ZIP and r["provenance"]=="ROOT_TRANSCRIBED_INDEPENDENT_AGENT_RECEIPT_NOT_SIGNATURE","review mismatch")
    zpath=fixed(root,r["evidence"],REVIEW_ZIP); infiles.extend([receipt,zpath])
    with zipfile.ZipFile(zpath) as z:
        names=z.namelist()
        need(len(names)==len(set(names)) and all(relpath(x) for x in names) and z.testzip() is None,"review archive integrity")
        rows={}
        for line in z.read("SHA256SUMS.txt").decode("utf-8").splitlines():
            h,n=line.split("  ",1)
            need(n not in rows and relpath(n) and re.fullmatch("[0-9a-f]{64}",h),"review SHA manifest invalid")
            rows[n]=h
        need(set(rows)==set(names)-{"SHA256SUMS.txt"} and all(sha(z.read(n))==h for n,h in rows.items()),"review inner hash mismatch")
        need(sha(z.read("locks/parent-source-lock.json"))==PARENT and sha(z.read("locks/candidate-source-lock.json"))==CANDIDATE
             and sha(z.read("PROFILE-v1.md"))==PROFILE,"review lock mismatch")
        for mode in ("ea","da"):
            for direction in ("forward","reverse"):
                prefix="evidence/candidate-gate-"+mode+"-"+direction
                need(z.read(prefix+".exit")==b"0\n" and sha(z.read(prefix+".stdout"))==PILOT_STDOUT,"review final pilot witness mismatch")
        need(z.read("evidence/numeric-comparison.exit")==b"0\n" and z.read("evidence/lock.exit")==b"0\n","review independent result missing")
    return receipt,zpath

def execute(label,args,logs,cwd,env):
    write_json(logs/(label+".command.json"),[str(x) for x in args])
    t=time.monotonic()
    with (logs/(label+".stdout")).open("wb") as o,(logs/(label+".stderr")).open("wb") as e:
        code=subprocess.run([str(x) for x in args],cwd=cwd,env=env,stdout=o,stderr=e,check=False).returncode
    (logs/(label+".exit")).write_text(str(code)+"\n")
    write_json(logs/(label+".metrics.json"),{"wall_seconds":time.monotonic()-t})
    need(code==0,"gate execution failed: "+label)
    return (logs/(label+".stdout")).read_bytes()

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--workspace",type=Path,required=True);ap.add_argument("--task",type=Path,required=True)
    ap.add_argument("--task-sha",required=True,help="independently approved manifest SHA; not an authorization token")
    ap.add_argument("--jdk",type=Path,required=True);ap.add_argument("--out",type=Path,required=True)
    ap.add_argument("--mode",choices=("quick","full"),required=True)
    x=ap.parse_args(); out=None; stage="preflight"
    try:
        w=x.workspace.resolve(); task_path=x.task.resolve(); need(task_path.is_relative_to(w),"task outside workspace")
        # No outcome/status file can be written until the output is proved fresh and separate.
        need(x.task.absolute()==task_path and x.task.is_file(),"task path must be a direct regular file")
        need(fsha(task_path)==x.task_sha and re.fullmatch("[0-9a-f]{64}",x.task_sha),"task SHA mismatch")
        t=read_json(task_path)
        exact_keys(t,"schema task adapter writer designer reviewer authorization scope parent candidate profile geography root_ref wind_ref review_receipt")
        need(type(t["schema"]) is int and t["schema"]==1 and t["task"]==TASK_ID and t["adapter"]=="s2b3d2a-pilot"
             and t["authorization"]=="2027-01-02T02:25+08:00_OWNER_APPROVED_FINITE_RESEARCH_ONLY" and t["scope"]=="TWO_ADDED_RESEARCH_AND_VERIFICATION_SOURCES_ONLY", "task identity/scope")
        need(t["writer"]=="pilot_impl" and t["reviewer"]=="real_thermal_model_review" and t["designer"]=="real_thermal_energy","authority role mismatch")
        par,ps=payload(w,t["parent"],PARENT); cand,cs=payload(w,t["candidate"],CANDIDATE)
        profile=fixed(w,t["profile"],PROFILE); geo=fixed(w,t["geography"],GEO)
        rr=fixed(w,t["root_ref"],ROOT_REF); wr=fixed(w,t["wind_ref"],WIND_REF)
        need(rr.parent==wr.parent and rr.name=="root.tsv" and wr.name=="wind.tsv","reference authority shape")
        georows=read_geography(geo)
        check_scope(read_json(par/"source-lock.json"),read_json(cand/"source-lock.json"))
        pack=Path(__file__).resolve().with_name("pack-handoff.py");need(fsha(pack)==PACK,"pack tool integrity")
        jdk=x.jdk.resolve(); java=fixed(jdk,"bin/java",JAVA_SHA); release=fixed(jdk,"release",JAVA_RELEASE_SHA)
        infiles=[task_path,profile,geo,rr,wr,pack,java,release,Path(__file__).resolve()]
        review=validate_review(w,t,infiles) if x.mode=="full" else None
        original={str(p):fsha(p) for p in infiles}
        dest=x.out.resolve()
        need(x.out.absolute()==dest and not x.out.exists() and not x.out.is_symlink() and dest.is_relative_to(w), "output not a fresh direct workspace path")
        for p in (par,cand,jdk,*infiles):
            need(not (dest.is_relative_to(p) or p.is_relative_to(dest)),"output/input overlap")
        need(dest.parent.is_dir(),"output parent must exist")
        dest.mkdir();out=dest;logs=out/"logs";logs.mkdir()
        copy=out/"payload";shutil.copytree(cand,copy)
        need(files_snapshot(copy)==cs,"staged candidate bytes drift")
        env={k:v for k,v in os.environ.items() if k not in ENV_DROP};env.update(PATH=str(jdk/"bin")+os.pathsep+"/usr/bin:/bin",JAVA_HOME=str(jdk),PYTHONNOUSERSITE="1",PYTHONDONTWRITEBYTECODE="1")
        stage="build"
        execute("parent-verify",[sys.executable,"-I","-B",str(par/"research_entry.py"),"verify","--payload",str(par)],logs,out,env)
        execute("verify",[sys.executable,"-I","-B",str(copy/"research_entry.py"),"verify","--payload",str(copy)],logs,out,env)
        build=out/"build"
        execute("compile",[sys.executable,"-I","-B",str(copy/"research_entry.py"),"build","--payload",str(copy),"--out",str(build)],logs,out,env)
        classes=build/"classes"
        class_snapshot=files_snapshot(classes)
        need(class_snapshot==read_json(copy/"source-lock.json")["expected_classes"],"compiled classes differ")
        stage="targeted"
        jflags=[str(java),"-XX:ActiveProcessorCount=2","-XX:-UsePerfData","-Xmx512m","-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8","-Dstderr.encoding=UTF-8","-Dline.separator=\n"]
        for mode in ("ea","da"):
            for direction in ("forward","reverse"):
                result=execute("pilot-"+mode+"-"+direction,[*jflags,"-"+mode,"-cp",str(classes),"tw.climate.LocalThermalPilotActualGate",direction],logs,out,env)
                need(sha(result)==PILOT_STDOUT and b"checks=1752" in result,"targeted pilot evidence mismatch")
        if x.mode=="full":
            stage="legacy-regression"
            full=out/"legacy";full.mkdir();(full/"empty-sourcepath").mkdir()
            # Reuse the actual historical gate function with the exact same, already verified fresh classes.
            adapter="import runpy,sys; from pathlib import Path; sys.stdout.reconfigure(encoding='utf-8',newline='\\n'); sys.stderr.reconfigure(encoding='utf-8',newline='\\n'); g=runpy.run_path(sys.argv[1],run_name='tw_gates'); g['gates'](Path(sys.argv[2]),Path(sys.argv[3]),Path(sys.argv[4]),sys.argv[5])"
            fullstdout=execute("legacy-47",[sys.executable,"-I","-B","-c",adapter,str(copy/"research_entry.py"),str(copy),str(full),str(classes),str(java)],logs,full,env)
            lines=fullstdout.decode("utf-8").splitlines()
            need(sum(x.startswith("GATE_PASS ") for x in lines)==47 and any(x.startswith("RESEARCH_GATES_PASS count=47;") for x in lines),"47 gate markers absent")
            rows=[]
            for name,h in georows.items():
                actual=fsha(within(full,name));need(actual==h,"frozen geography mismatch "+name);rows.append("PASS\t"+h+"\t"+actual+"\t"+name+"\n")
            (out/"geography-28.tsv").write_text("".join(rows),encoding="utf-8",newline="\n")
            need(fsha(out/"geography-28.tsv")==GEO,"geography manifest drift")
            # Old flags are explicit for faithful replay; actual legacy marker must match the established byte witness.
            oldflags=[str(java),"-XX:ActiveProcessorCount=2","-XX:-UsePerfData","-Xmx768m","-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8","-Dstderr.encoding=UTF-8","-Dline.separator=\n","-ea","-cp",str(classes)]
            solar=execute("old-solar",[*oldflags,"tw.core.SolarForcingActualGate",str(wr),str(rr)],logs,out,env)
            local=execute("old-local",[*oldflags,"tw.geo.LocalTerrainSupportActualGate",str(rr.parent),str(copy/"fixtures/s2b2e-gold-prior-overlap.tsv"),"forward"],logs,out,env)
            need(sha(solar)==SOLAR_STDOUT and sha(local)==LOCAL_STDOUT,"historical solar/local witness mismatch")
        stage="postflight"
        need(files_snapshot(par)==ps and files_snapshot(cand)==cs and files_snapshot(copy)==cs and files_snapshot(classes)==class_snapshot and all(fsha(Path(p))==h for p,h in original.items()),"input or fresh class drift")
        verdict={"task":TASK_ID,"mode":x.mode,"task_sha256":x.task_sha,"parent_lock":PARENT,"candidate_lock":CANDIDATE,
                 "targeted_modes":4,"legacy_gates":47 if review else None,"frozen_geography":28 if review else None,"old_solar_local":bool(review),
                 "review":"STRUCTURAL_LINK_ONLY_NOT_AUTHENTICATED" if review else "NOT_REQUIRED_FOR_QUICK",
                 "release":"HOLD","minecraft": "NOT_RUN", "scope":"RESEARCH_ONLY","original_inputs_unchanged":True,
                 "status":"GATES_PASS_AWAIT_PACK" if review else "QUICK_PASS_HOLD"}
        write_json(out/"verification.json",verdict)
        if review:
            stage="package"; files={}
            # All command logs; exact 28 geography evidence; the independently generated review archive.
            def include(name,p):
                need(relpath(name)==name,"invalid generated archive name")
                spec={"path":p.relative_to(w).as_posix(),"sha256":fsha(p)}
                need(name not in files or files[name]==spec,"duplicate archive member "+name)
                files[name]=spec
            for p in sorted(logs.glob("*")): include("logs/"+p.name,p)
            for name,p in (("actual-classes.sha256",build/"actual-classes.sha256"),
                           ("geography-28.tsv",out/"geography-28.tsv"),("verification.json",out/"verification.json"),
                           ("task.json",task_path),("review-receipt.json",review[0]),
                           ("independent-review.zip",review[1]),("PROFILE-v1.md",profile),
                           ("candidate-lock.json",copy/"source-lock.json"),("parent-lock.json",par/"source-lock.json")):
                include(name,p)
            for p in sorted((full/"gate-logs").glob("*")):include("legacy/"+p.relative_to(full).as_posix(),p)
            for n in georows:include("legacy/"+n,within(full,n))
            manifest=out/"evidence-manifest.json";write_json(manifest,files)
            z=out/"evidence-HOLD.zip"
            packed=execute("package",[sys.executable,"-I","-B",str(pack),str(w),str(manifest),str(z),"--limit","5000000"],logs,out,env)
            need(b"PACK_PASS " in packed and z.is_file(),"package result missing")
            need(files_snapshot(par)==ps and files_snapshot(cand)==cs and files_snapshot(copy)==cs and files_snapshot(classes)==class_snapshot and all(fsha(Path(p))==h for p,h in original.items()),"input drift after packaging")
            verdict.update(status="RESEARCH_STAGE_GATES_PASS_HOLD",evidence_sha256=fsha(z),evidence_bytes=z.stat().st_size)
        write_json(out/"status.json",verdict)
        print(verdict["status"],"release=HOLD", "minecraft=NOT_RUN")
        return 0
    except (ValueError,OSError,KeyError,TypeError,zipfile.BadZipFile,subprocess.SubprocessError) as ex:
        if out:write_json(out/"status.json",{"status":"HOLD_FAILED","stage":stage,"release":"HOLD","reason":str(ex)})
        print("PIPELINE_HOLD",stage,str(ex),file=sys.stderr)
        return 1
if __name__=="__main__":sys.exit(main())
