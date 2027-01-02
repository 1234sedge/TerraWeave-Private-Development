import csv, collections, hashlib, pathlib, json
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib import font_manager
import numpy as np
base=pathlib.Path(__file__).resolve().parents[1]; src=base/'experiment/ea-forward/actual.tsv'; out=pathlib.Path(__file__).parent
rows=list(csv.DictReader(src.open(),delimiter='\t')); grouped=collections.defaultdict(list)
for r in rows:
 if r['site']=='regional256':grouped[r['seed']].append(r)
font='/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc'
if pathlib.Path(font).exists():font_manager.fontManager.addfont(font);plt.rcParams['font.family']=font_manager.FontProperties(fname=font).get_name()
plt.rcParams['axes.unicode_minus']=False
fig,axs=plt.subplots(2,3,figsize=(10,6.6),layout='constrained',dpi=170)
fig.suptitle('B2b｜真实初始地形输出对照（非游戏风景）\n同一坐标；颜色表示高度，右侧蓝色表示降低',fontsize=15,fontweight='bold')
metrics={}
for i,(seed,g) in enumerate(grouped.items()):
 xs=sorted({float.fromhex(r['x']) for r in g});zs=sorted({float.fromhex(r['z']) for r in g});lookup={(float.fromhex(r['x']),float.fromhex(r['z'])):r for r in g};assert len(xs)==len(zs)==9 and len(g)==81
 a=np.array([[float.fromhex(lookup[x,z]['legacyH0']) for x in xs]for z in zs]); b=np.array([[float.fromhex(lookup[x,z]['candidateH0']) for x in xs]for z in zs]); delta=b-a
 vmin=min(a.min(),b.min());vmax=max(a.max(),b.max());
 for j,(mat,txt) in enumerate([(a,'旧规则'),(b,'新研究规则'),(delta,'高度差')]):
  im=axs[i,j].imshow(mat,origin='lower',cmap='terrain' if j<2 else 'Blues_r',vmin=vmin if j<2 else -5,vmax=vmax if j<2 else 0,interpolation='nearest')
  axs[i,j].set_title(txt+f'  {mat.min():.2f}～{mat.max():.2f} 格',fontsize=10);axs[i,j].set_xticks([]);axs[i,j].set_yticks([]);fig.colorbar(im,ax=axs[i,j],fraction=.045,pad=.025)
 axs[i,0].set_ylabel(('黄金种子' if seed!='42' else '独立种子42')+'\n1024格跨度',fontsize=11)
 metrics[seed]={'count':len(g),'changed':int(np.count_nonzero(delta)),'minDelta':float(delta.min()),'maxDelta':float(delta.max()),'oldRange':float(a.max()-a.min()),'newRange':float(b.max()-b.min()),'bounds':[xs[0],xs[-1],zs[0],zs[-1]],'pitch':128}
fig.savefig(out/'REGIONAL-H0-ACTUAL.png',bbox_inches='tight');plt.close(fig)
(out/'METRICS.json').write_text(json.dumps({'sourceSHA256':hashlib.sha256(src.read_bytes()).hexdigest(),'scope':'actual H0 samples, no water/material/biome; test two fixed windows, no aesthetics claim','windows':metrics},indent=2)+'\n')
print(metrics)
