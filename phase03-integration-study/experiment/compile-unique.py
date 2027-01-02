"""Build one disjoint experimental runtime from frozen original and selections.
Run from archive root; JAVA_HOME/bin/javac optional. No input modification."""
import subprocess,os,sys,hashlib,json
from pathlib import Path
from shutil import copyfile
root=Path.cwd(); d=root/'phase03-integration-study/experiment'
out=Path(sys.argv[1]).resolve();out.mkdir()
base=root/'pilot-root/payload'; b2=root/'tw-style001/b2b/experiment'
h3=root/'phase03-h3-study/experiment'; e1=root/'phase03-erosion-study/experiment'
javac=str(Path(os.environ['JAVA_HOME'])/'bin/javac') if 'JAVA_HOME' in os.environ else 'javac'
# Locked exact original source files are selected once. Overlays are sparse.
lock=json.loads((base/'source-lock.json').read_bytes())
core=[];research=[]
for s in lock['sources']:
    role=s['role']; name=s['java']; p=base/'src'/role/name
    assert hashlib.sha256(p.read_bytes()).hexdigest()==s['sha256'],p
    overlay=b2/'overlay'/name
    if overlay.is_file():
        assert role=='core',name
        p=overlay
    (core if role=='core' else research).append(p)
core.append(b2/'src/tw/core/HillResearchRule.java')
research += [b2/'src/tw/geo/HillRuleActualGate.java',*sorted((h3/'src').rglob('*.java')),*sorted((e1/'src').rglob('*.java'))]
# I1 itself a diagnostic gate only.
research += sorted((d/'src').rglob('*.java'))
for label,paths in [('core',core),('research',research)]:
    dst=out/label;dst.mkdir()
    cp=out/'core'; empty=out/'empty-sourcepath';empty.mkdir(exist_ok=True)
    command=[javac,'--release','21','-encoding','UTF-8','-implicit:none','-sourcepath',str(empty),'-cp',str(cp),'-d',str(dst),*map(str,paths)]
    proc=subprocess.run(command,capture_output=True)
    (out/f'{label}.stdout').write_bytes(proc.stdout);(out/f'{label}.stderr').write_bytes(proc.stderr);(out/f'{label}.exit').write_text(f'{proc.returncode}\n')
    if proc.returncode:sys.stderr.buffer.write(proc.stderr);sys.exit(proc.returncode)
    print('COMPILED',label,len(paths))
runtime=out/'runtime';runtime.mkdir()
seen=set()
for label in ['core','research']:
    dst=out/label
    for p in dst.rglob('*.class'):
        n=p.relative_to(dst).as_posix()
        if n in seen:raise SystemExit(f'duplicate class {n}')
        seen.add(n);q=runtime/n;q.parent.mkdir(parents=True,exist_ok=True);copyfile(p,q)
print('UNIQUE_CLASSES',len(seen))
(out/'runtime.sha256').write_text(''.join(f'{hashlib.sha256((runtime/n).read_bytes()).hexdigest()}  {n}\n' for n in sorted(seen)))
