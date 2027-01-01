#!/usr/bin/env python3
"""Benign mutation controls in new temporary copies; no original sources/compiled classes touched."""
from pathlib import Path
from tempfile import TemporaryDirectory
import argparse,shutil,subprocess,sys
d=Path(__file__).resolve().parent
p=argparse.ArgumentParser();p.add_argument('--source',type=Path,required=True);p.add_argument('--classes',type=Path,required=True);p.add_argument('--base-source',type=Path,required=True);p.add_argument('--base-classes',type=Path,required=True);p.add_argument('--work',type=Path,required=True);a=p.parse_args()
a.work.mkdir(exist_ok=True)
def run(kind,root,base,lock,expected=None):
    r=subprocess.run([sys.executable,'-B','-OO',str(d/'verify_overlay.py'),kind,'--overlay',str(root),'--baseline',str(base),'--lock',str(lock)],capture_output=True,text=True)
    if expected is None:
        if r.returncode or 'OVERLAY_LOCK_PASS' not in r.stdout:raise SystemExit('positive rejected '+r.stderr)
    elif not r.returncode or expected not in r.stderr:raise SystemExit('wrong negative result '+r.stdout+' '+r.stderr)
    print((r.stdout+r.stderr).strip())
for kind,root,base in [('source',a.source,a.base_source),('class',a.classes,a.base_classes)]:
    lock=d/('OVERLAY-'+kind.upper()+'-SHA256.tsv')
    run(kind,root,base,lock)
    first=next(sorted(x for x in root.rglob('*') if x.is_file()).__iter__())
    rel=first.relative_to(root)
    for mutation in ('missing','extra','changed','manifest'):
        with TemporaryDirectory(prefix='p3-lock-test-',dir=a.work) as temp:
            t=Path(temp);copy=t/'overlay';shutil.copytree(root,copy);copied=copy/rel
            if mutation=='missing':
                copied.unlink();reason='missing/extra overlay '+kind
            elif mutation=='extra':
                suffix='.java' if kind=='source' else '.class'
                shutil.copyfile(copied,copy/'tw/geo'/('P3UnusedExtra'+suffix));reason='missing/extra overlay '+kind
            elif mutation=='changed':
                copied.write_bytes(copied.read_bytes()+b'\n');reason='overlay SHA mismatch'
            else:
                newlock=t/'changed-manifest.tsv';shutil.copyfile(lock,newlock)
                with newlock.open('ab') as f:f.write(b'\n')
                run(kind,copy,base,newlock,'pinned manifest SHA mismatch '+kind);continue
            run(kind,copy,base,lock,reason)
print('P3_OVERLAY_NEGATIVES_PASS 8 (source/class missing, extra, changed, pinned lock mutation), positive=2, Python -OO')
