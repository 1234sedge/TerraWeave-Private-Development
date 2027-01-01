#!/usr/bin/env python3
"""Actual isolated static input rejection checks; no compiler, no game."""
from pathlib import Path
from tempfile import TemporaryDirectory
import copy,runpy,json,shutil,sys
here=Path(__file__).resolve().parent
entry=runpy.run_path(str(here/"research_entry.py"))
parse=entry["parse"];verify=entry["verify_payload"];stage=entry["stage"]
blob=(here/"source-lock.json").read_bytes(); d=parse(blob)
def bytesof(m):return json.dumps(m,ensure_ascii=False).encode()
count=0
def rejected(name,f):
    global count
    try:f()
    except (ValueError,OSError) as e:
        count+=1;print("REJECT",name,str(e))
    else:raise SystemExit("NEGATIVE ACCEPTED "+name)
def edit(name,fn):
    m=copy.deepcopy(d);fn(m);rejected(name,lambda:parse(bytesof(m)))
edit("duplicate logical across roles",lambda m:m["sources"].append(m["sources"][0]|{"role":"research"}))
edit("orphan bytecode witness",lambda m:m["expected_classes"].update({"tw/geo/Unrelated.class":"0"*64}))
edit("missing top-level class witness",lambda m:m["expected_classes"].pop(m["sources"][0]["java"][:-5]+".class"))
edit("traversing source location",lambda m:m["sources"][0].update(path="../outside.java"))
edit("duplicate fixture",lambda m:m["fixtures"].append(m["fixtures"][0]))
rejected("duplicate JSON key",lambda:parse(blob.replace(b'"schema": 1',b'"schema": 1, "schema": 1',1)))
with TemporaryDirectory(prefix="static-neg-",dir=here) as tmp:
    t=Path(tmp)
    # Actual stage SHA mismatch in prior/winner: even though alternate still
    # exists, selection must fail and create no staged destination.
    m=copy.deepcopy(d);m["sources"][0]["sha256"]="0"*64
    wrong=t/"wrong.json";wrong.write_bytes(bytesof(m));out=t/"missing-out"
    rejected("wrong winner SHA/no fallback",lambda:stage(here.parent.parent,wrong,out))
    if out.exists():raise SystemExit("invalid staging produced output")
    stage(here.parent.parent,here/"source-lock.json",t/"valid")
    src=t/"valid"; verify(src)
    sample=src/entry["location"](d["sources"][0]);data=sample.read_bytes();sample.write_bytes(data+b"\n")
    rejected("staged changed source",lambda:verify(src));sample.write_bytes(data)
    sample.unlink();rejected("staged missing source",lambda:verify(src));sample.write_bytes(data)
    shadow=src/"src/research/Unexpected.java";shadow.write_text("class Unexpected {}")
    rejected("staged extra source",lambda:verify(src));shadow.unlink()
    f=src/"fixtures"/d["fixtures"][0]["target"];data=f.read_bytes();f.write_bytes(data+b"\n")
    rejected("staged changed native fixture",lambda:verify(src));f.write_bytes(data);verify(src)
print("STATIC_NEGATIVES_PASS",count,"compiler not exercised")
