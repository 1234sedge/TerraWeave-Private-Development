#!/usr/bin/env python3
"""Strict P3 overlay-only identity gate, following the existing exact source/class lock contract.
Frozen base is checked by the existing research_entry, not a second compiler.
No path fallback, no extra class or source; called before compilation/after class emission."""
from pathlib import Path,PurePosixPath
import argparse,hashlib,re
PIN={'source':('d26dcb4632bfed4254a2d2466a31c563a323e7babd6305a9dc31692335f9335b',2,'source\tbaselineSHA256\toverlaySHA256\trole','.java'),'class':('85dec52282c16da5debda36ea0b101547626a3880d5c0346b2b8e4a80d9fdc25',17,'class\tbaselineSHA256\toverlaySHA256\tstatus','.class')}
HEX=re.compile(r'[0-9a-f]{64}\Z')
def need(ok,why):
    if not ok:raise SystemExit('OVERLAY_LOCK_REJECT '+why)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def logical(n,suffix):
    p=PurePosixPath(n)
    return bool(n and p.as_posix()==n and not p.is_absolute() and '..' not in p.parts and '\\' not in n and n.startswith('tw/geo/') and n.endswith(suffix))
def files(root):
    need(root.is_dir() and not root.is_symlink(),'missing or linked overlay root')
    found={}
    for p in root.rglob('*'):
        need(not p.is_symlink(),'linked overlay entry')
        if p.is_dir():continue
        need(p.is_file(),'nonregular overlay entry')
        found[p.relative_to(root).as_posix()]=p
    return found
def verify(kind,root,base,lock):
    sig,count,header,suffix=PIN[kind]
    need(lock.is_file() and not lock.is_symlink() and sha(lock)==sig,'pinned manifest SHA mismatch '+kind)
    b=lock.read_bytes()
    need(b.endswith(b'\n') and b'\r' not in b,'manifest LF contract')
    try:lines=b.decode('utf-8',errors='strict').splitlines()
    except UnicodeError:raise SystemExit('OVERLAY_LOCK_REJECT invalid manifest UTF-8')
    need(lines[0]==header and len(lines)==count+1,'manifest header/count')
    entries={}
    for line in lines[1:]:
        cols=line.split('\t')
        need(len(cols)==4,'manifest column count')
        n,before,after,status=cols
        need(logical(n,suffix) and n not in entries,'manifest logical path/duplicate '+n)
        need((before=='ABSENT' or HEX.fullmatch(before)) and HEX.fullmatch(after),'manifest SHA field')
        expected='VERIFICATION_ONLY' if kind=='source' else 'NEW' if before=='ABSENT' else 'IDENTICAL' if before==after else 'CHANGED_ONLY_OVERLAY'
        need(status==expected,'manifest role/status '+n)
        entries[n]=(before,after)
    actual=files(root)
    need(set(actual)==set(entries),'missing/extra overlay '+kind+' '+str(sorted(set(actual)^set(entries))))
    for n,(before,after) in entries.items():
        p=actual[n];q=base/n
        need(not q.is_symlink(),'linked preexisting baseline entry '+n)
        if before=='ABSENT':
            need(not q.exists(),'unexpected baseline definition '+n)
        else:
            need(q.is_file() and sha(q)==before,'original baseline SHA mismatch '+n)
        need(sha(p)==after,'overlay SHA mismatch '+n)
    print('OVERLAY_LOCK_PASS '+kind+' '+str(count)+' exact paths and bytes, prior baseline and pinned manifest verified')
if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('kind',choices=PIN);p.add_argument('--overlay',required=True,type=Path);p.add_argument('--baseline',required=True,type=Path);p.add_argument('--lock',required=True,type=Path);a=p.parse_args()
    verify(a.kind,a.overlay,a.baseline,a.lock)
