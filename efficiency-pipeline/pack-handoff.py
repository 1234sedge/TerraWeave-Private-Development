#!/usr/bin/env python3
"""Create an exact, size-bounded, reproducible ZIP from an explicit manifest.
Never follows symlinks, guesses file selection, or writes an existing ZIP.
The manifest maps archive paths to relative staging paths and frozen SHA256.
This is a transport guard, not engineering acceptance or source lock authority.
"""
import argparse
import hashlib
import json
import os
import re
import tempfile
from pathlib import Path, PurePosixPath
import zipfile

def sha(data):
    return hashlib.sha256(data).hexdigest()

def safe(name):
    if not isinstance(name,str) or not name or PurePosixPath(name).is_absolute():
        return False
    if any(ord(c)<32 or ord(c)==127 or c in '<>:"|?*\\' for c in name):
        return False
    parts=name.split('/')
    return all(p not in ('','.','..') and not p.endswith(('.', ' '))
               and not re.fullmatch(r'(con|prn|aux|nul|com[1-9¹²³]|lpt[1-9¹²³])',p.split('.')[0],re.I)
               for p in parts)

def distinct_names(names):
    # Case-insensitive filesystems and file-directory overlaps must not change ZIP meaning.
    files=set(); dirs={}
    for name in names:
        folded=name.casefold()
        if folded in files or folded in dirs:
            return False
        parts=name.split('/')
        for i in range(1,len(parts)):
            d='/'.join(parts[:i]); k=d.casefold()
            if k in files or (k in dirs and dirs[k]!=d): return False
            dirs[k]=d
        files.add(folded)
    return True

def unique(pairs):
    out={}
    for k,v in pairs:
        if k in out:
            raise ValueError(f'duplicate manifest key: {k}')
        out[k]=v
    return out

def package(root, manifest, output, limit):
    root=root.resolve()
    rows=json.loads(manifest.read_text('utf-8'),object_pairs_hook=unique)
    if not isinstance(rows,dict) or not rows or limit<1 or output.exists():
        raise ValueError('nonempty explicit manifest, positive limit and new output required')
    if not all(safe(n) for n in rows) or not distinct_names([*rows,'SHA256SUMS.txt']):
        raise ValueError('unsafe or ambiguous archive members')
    files={}
    for name,spec in sorted(rows.items()):
        if not safe(name) or name.casefold()=='sha256sums.txt' or not isinstance(spec,dict) or set(spec)!= {'path','sha256'} or not safe(spec['path']):
            raise ValueError(f'unsafe or unexpected manifest row: {name}')
        path=root/spec['path']
        if any(p.is_symlink() for p in [path,*path.parents] if p!=root and p.is_relative_to(root)):
            raise ValueError(f'symlink in source: {spec["path"]}')
        if not path.is_file() or not path.resolve().is_relative_to(root):
            raise ValueError(f'missing or escaped source: {spec["path"]}')
        data=path.read_bytes()
        if sha(data)!=spec['sha256']:
            raise ValueError(f'source SHA mismatch: {name}')
        files[name]=data
    files['SHA256SUMS.txt']=''.join(sha(data)+'  '+name+'\n' for name,data in sorted(files.items())).encode()
    # Stage in the same directory, then atomically publish without replacing.
    fd,tmp=tempfile.mkstemp(prefix='.'+output.name+'.',suffix='.tmp',dir=output.parent)
    os.close(fd)
    temp=Path(tmp)
    try:
        with zipfile.ZipFile(temp,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
            for name,data in sorted(files.items()):
                info=zipfile.ZipInfo(name,date_time=(1980,1,1,0,0,0))
                info.compress_type=zipfile.ZIP_DEFLATED
                info.external_attr=0o100644<<16
                z.writestr(info,data,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
        if temp.stat().st_size>limit:
            raise ValueError('ZIP exceeds size ceiling; split manifest without omitting required files')
        with zipfile.ZipFile(temp) as z:
            if z.testzip() is not None or set(z.namelist())!=set(files) or len(z.namelist())!=len(files):
                raise ValueError('ZIP CRC/member mismatch')
            for name,data in files.items():
                if sha(z.read(name))!=sha(data):
                    raise ValueError(f'ZIP SHA mismatch: {name}')
        os.link(temp,output)
    finally:
        temp.unlink(missing_ok=True)
    print(f'PACK_PASS members={len(files)} bytes={output.stat().st_size} sha256={sha(output.read_bytes())}')

if __name__=='__main__':
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('root',type=Path);ap.add_argument('manifest',type=Path);ap.add_argument('output',type=Path)
    ap.add_argument('--limit',type=int,default=5_000_000)
    a=ap.parse_args()
    package(a.root,a.manifest,a.output,a.limit)
