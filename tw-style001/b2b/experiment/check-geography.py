"""Verify all pre-existing 28 geographic raw witnesses in a fresh replay."""
import hashlib,sys
from pathlib import Path
expected=Path(sys.argv[1]);root=Path(sys.argv[2]);o=Path(sys.argv[3])
rows=[]
for line in expected.read_text(encoding='utf-8').splitlines():
    state,h,previous,path=line.split('\t')
    assert state=='PASS' and h==previous and not Path(path).is_absolute() and '..' not in Path(path).parts
    actual=hashlib.sha256((root/path).read_bytes()).hexdigest()
    assert h==actual,(path,h,actual)
    rows.append(f'PASS\t{h}\t{actual}\t{path}\n')
assert len(rows)==28
o.write_text(''.join(rows),encoding='utf-8',newline='\n')
assert o.read_bytes()==expected.read_bytes()
print('GEOGRAPHY_28_EXACT')
