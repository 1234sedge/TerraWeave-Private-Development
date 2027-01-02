"""Read-only historical owner/fixture and OB1–4 freeze checks."""
import runpy,hashlib
from pathlib import Path
runpy.run_path('phase03-reequilibrium-study/experiment/verify-frozen-parent.py')
p=Path('phase03-reequilibrium-study/experiment')
def check(f,sha):assert hashlib.sha256(f.read_bytes()).hexdigest()==sha,f
for f,s in (
 ('WarmCondensationExperiment.java','138c76d977cfa36badced4e63ea3ac81127b95efd71c222aee4d363d876a6dfb'),
 ('WarmReequilibriumExperiment.java','2abb36c0cff2cadc988c00d42f314ffc9f7925c42634f1b5a61fadbacf96bf70'),
 ('WarmReequilibriumActualGate.java','628d13114d66224082b7a61d56208690df95757b230cd6226d4033a0c31d442c')):
 check(p/'src/tw/experiment'/f,s)
check(p/'classes.sha256','89bbcbda21157a8b22c9005abfbe2aa6747ae0b2f259ed2cfa6747581079c347')
for f in ('ea-forward.stdout','ea-reverse.stdout','da-forward.stdout','da-reverse.stdout'):check(p/f,'3e9bb6d3cbf712135f135d989c238cb29bffe60d08869062d70dcbbdfdacd6da')
count=0
for line in (p/'classes.sha256').read_text().splitlines():
 h,f=line.split(None,1);check(p/'final-classes'/f.strip(),h);count+=1
assert count==38
print('OB4 3 sources,38 classes,4 historical stdout exact')
