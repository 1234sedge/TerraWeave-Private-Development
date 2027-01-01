#!/usr/bin/env python3
"""Portable equivalent of the 11 static gates using the actual payload bytes.

After a machine restart, historical source paths are provenance, not
available files. Make a clearly labelled, separate staging fixture lock:
each selected input is an actual validated payload byte copy, and one
same-content alternate is *synthetic test metadata*, not false history.
The actual payload source lock is consumed but never changed.
"""
from pathlib import Path
from tempfile import TemporaryDirectory
import copy,runpy,json,shutil,sys,hashlib
if len(sys.argv)!=2:raise SystemExit("usage: portable-static-negative-test.py <payload>")
payload=Path(sys.argv[1]).resolve()
entry=runpy.run_path(str(payload/"research_entry.py"))
parse=entry["parse"];verify=entry["verify_payload"];stage=entry["stage"];location=entry["location"]
blob=(payload/"source-lock.json").read_bytes(); d=verify(payload)
def bytesof(m):return json.dumps(m,ensure_ascii=False,sort_keys=True).encode()
def need(ok,msg):
    if not ok:raise SystemExit(msg)
count=0
def rejected(name,expected,f):
    global count
    try:f()
    except (ValueError,OSError) as e:
        if expected not in str(e):
            raise SystemExit("NEGATIVE FAILED FOR WRONG REASON "+name+" "+str(e))
        count+=1;print("REJECT",name,str(e))
    else:raise SystemExit("NEGATIVE ACCEPTED "+name)
def edit(name,expected,fn):
    m=copy.deepcopy(d);fn(m);rejected(name,expected,lambda:parse(bytesof(m)))
edit("duplicate logical across roles","duplicate logical Java source",lambda m:m["sources"].append(m["sources"][0]|{"role":"research"}))
edit("orphan bytecode witness","orphan class oracle",lambda m:m["expected_classes"].update({"tw/geo/Unrelated.class":"0"*64}))
edit("missing top-level class witness","class oracle lacks logical Java outer class",lambda m:m["expected_classes"].pop(m["sources"][0]["java"][:-5]+".class"))
edit("traversing source location","bad relative path",lambda m:m["sources"][0].update(path="../outside.java"))
edit("duplicate fixture","duplicate fixture",lambda m:m["fixtures"].append(m["fixtures"][0]))
rejected("duplicate JSON key","duplicate JSON key schema",lambda:parse(b'{"schema":1,'+blob.lstrip()[1:]))
with TemporaryDirectory(prefix="tw-portable-static-",dir=payload.parent) as tmp:
    t=Path(tmp);fixture=t/"workspace";fixture.mkdir()
    rebased=copy.deepcopy(d)
    # Test-only source-lock view. No original historical path or alternative
    # is reconstructed. Verify the real payload before copying each input.
    for s in rebased["sources"]:
        rel=location(s);q=fixture/"selected"/rel;q.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(payload/rel,q)
        s["path"]=q.relative_to(fixture).as_posix()
        need(hashlib.sha256(q.read_bytes()).hexdigest()==s["sha256"],"real selected byte copy mismatch")
    for f in rebased["fixtures"]:
        rel="fixtures/"+f["target"];q=fixture/"selected"/rel;q.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(payload/rel,q)
        f["path"]=q.relative_to(fixture).as_posix()
        need(hashlib.sha256(q.read_bytes()).hexdigest()==f["sha256"],"real selected fixture copy mismatch")
    first=rebased["sources"][0]
    alternate=fixture/"controlled-alternate"/"same-content.java";alternate.parent.mkdir()
    shutil.copyfile(fixture/first["path"],alternate)
    rebased["prior_alternatives"]={first["java"]:[{"path":alternate.relative_to(fixture).as_posix(),"sha256":first["sha256"]}]}
    need(hashlib.sha256(alternate.read_bytes()).hexdigest()==first["sha256"],"constructed valid alternate for negative")
    print("PORTABLE_STAGING_FIXTURE actual payload SHA-checked inputs; synthetic same-content alternate; no historical path claims")
    newlock=t/"fixture-lock.json";newlock.write_bytes(bytesof(rebased))
    valid=t/"valid"
    # A successful staging run proves every fixture path, including alternate,
    # exists before the negative. The wrong SHA must fail for its own reason.
    stage(fixture,newlock,valid);verify(valid)
    m=copy.deepcopy(rebased);m["sources"][0]["sha256"]="0"*64
    wrong=t/"wrong.json";wrong.write_bytes(bytesof(m));out=t/"missing-out"
    rejected("wrong winner SHA/no fallback","source or fixture SHA mismatch "+first["path"],lambda:stage(fixture,wrong,out))
    need(not out.exists(),"invalid staging produced output")
    sample=valid/location(rebased["sources"][0]);data=sample.read_bytes();sample.write_bytes(data+b"\n")
    rejected("staged changed source","staged SHA mismatch "+location(rebased["sources"][0]),lambda:verify(valid))
    sample.write_bytes(data)
    sample.unlink();rejected("staged missing source","missing/extra staged source/fixture",lambda:verify(valid));sample.write_bytes(data)
    shadow=valid/"src/research/Unexpected.java";shadow.write_text("class Unexpected {}")
    rejected("staged extra source","missing/extra staged source/fixture",lambda:verify(valid));shadow.unlink()
    f=valid/"fixtures"/rebased["fixtures"][0]["target"];data=f.read_bytes();f.write_bytes(data+b"\n")
    rejected("staged changed native fixture","staged SHA mismatch fixtures/"+rebased["fixtures"][0]["target"],lambda:verify(valid));f.write_bytes(data);verify(valid)
need((payload/"source-lock.json").read_bytes()==blob,"original source lock changed")
need(count==11,"wrong static negative count")
print("STATIC_NEGATIVES_PASS",count,"compiler not exercised; actual payload verified, historical external paths not required")
