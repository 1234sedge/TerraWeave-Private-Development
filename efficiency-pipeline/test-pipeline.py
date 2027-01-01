#!/usr/bin/env python3
"""Preflight negative controls: real wrapper invocations, no old input mutation."""
import hashlib,json,subprocess,sys,tempfile
from pathlib import Path
w=Path.cwd().resolve()
base=Path(__file__).resolve().parent
task=base/"task.json"
d=json.loads(task.read_text())
sha=lambda b:hashlib.sha256(b).hexdigest()
with tempfile.TemporaryDirectory(prefix="negative-", dir=base) as raw:
    r=Path(raw)
    cmd=[sys.executable,str(base/"pipeline.py"),"--workspace",str(w),"--jdk",str(w/"TW009/toolchain/jdk21")]
    def run(name,data=None,hash_override=None,mode="full",out=None):
        p=r/(name+".json")
        p.write_bytes(task.read_bytes() if data is None else data if isinstance(data,bytes) else json.dumps(data).encode())
        dest=r/(name+"-out") if out is None else out
        q=subprocess.run([*cmd,"--task",str(p),"--task-sha",hash_override or sha(p.read_bytes()),"--out",str(dest),"--mode",mode],capture_output=True,text=True)
        assert q.returncode==1 and "PIPELINE_HOLD preflight" in q.stderr,(name,q.returncode,q.stdout,q.stderr)
        if out is None:assert not dest.exists(),name
        print(name,"PASS",q.stderr.strip())
    run("bad-sha",hash_override="0"*64)
    run("wrong-writer",{**d,"writer":"real_thermal_model_review"})
    run("scope-drift",{**d,"scope":"ANY"})
    run("bad-authority",{**d,"authorization":"RUN_EVERYTHING"})
    run("arbitrary-command",{**d,"command":["sh","-c","exit 0"]})
    run("bool-schema",{**d,"schema":True})
    run("unknown-adapter",{**d,"adapter":"other"})
    run("missing-review",{**d,"review_receipt":"missing.json"})
    rr=json.loads((w/d["review_receipt"]).read_text())
    forged=r/"forged-receipt.json";forged.write_text(json.dumps({**rr,"reviewer":d["writer"]}))
    run("forged-reviewer",{**d,"review_receipt":forged.relative_to(w).as_posix()})
    forged.write_text(json.dumps({**rr,"candidate_lock":"0"*64}))
    run("wrong-review-lock",{**d,"review_receipt":forged.relative_to(w).as_posix()})
    forged.write_text(json.dumps({**rr,"disposition":"PASS_RELEASE"}))
    run("release-forgery",{**d,"review_receipt":forged.relative_to(w).as_posix()})
    run("path-escape",{**d,"geography":"../foo"})
    run("path-control",{**d,"geography":"foo\nbar"})
    run("geo-missing",{**d,"geography":"missing.tsv"})
    q=r/"forged-geo.tsv";q.write_text((w/d["geography"]).read_text().splitlines()[0]+"\n")
    run("truncated-geography",{**d,"geography":q.relative_to(w).as_posix()})
    run("duplicate-json",data=task.read_bytes().rstrip()[:-1]+b',"schema":1}')
    run("overlap-candidate",out=w/d["candidate"]/"new-forbidden",mode="quick")
    assert not (w/d["candidate"]/"new-forbidden").exists()
    q=r/"existing";q.mkdir();(q/"keep").write_bytes(b"retain")
    run("no-overwrite",out=q,mode="quick")
    assert (q/"keep").read_bytes()==b"retain"
    symlink=r/"symlink";symlink.symlink_to(w/d["candidate"],target_is_directory=True)
    run("candidate-symlink",{**d,"candidate":symlink.relative_to(w).as_posix()})
    print("TOTAL 19 PASS")
