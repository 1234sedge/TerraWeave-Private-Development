import pathlib,csv,collections,json,hashlib
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib import font_manager
import numpy as np
b=pathlib.Path(__file__).resolve().parents[1];p=b/'experiment/final/ea-forward.tsv';d=list(csv.DictReader(p.open(),delimiter='\t'));out=pathlib.Path(__file__).parent
font='/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc'
if pathlib.Path(font).exists():font_manager.fontManager.addfont(font);plt.rcParams['font.family']=font_manager.FontProperties(fname=font).get_name()
plt.rcParams['axes.unicode_minus']=False
fig,axs=plt.subplots(2,3,figsize=(10,7),layout='constrained',dpi=160);fig.suptitle('E1｜真实初始地形：单步坡面物料搬运实验\n假设活动层库存，蓝色＝降低，棕红＝堆积；没有实际水蚀或游戏方块',fontsize=14,fontweight='bold')
groups=collections.defaultdict(list)
for r in d:groups[r['seed']].append(r)
metrics={}
for i,(seed,rows) in enumerate(groups.items()):
 xs=sorted({int(q['x']) for q in rows});zs=sorted({int(q['z']) for q in rows});lookup={(int(q['x']),int(q['z'])):q for q in rows};assert len(rows)==len(xs)*len(zs)
 a=np.array([[float.fromhex(lookup[x,z]['H0hex']) for x in xs]for z in zs]);bb=np.array([[float.fromhex(lookup[x,z]['nexthex']) for x in xs]for z in zs]);delta=bb-a; mn=min(a.min(),bb.min());mx=max(a.max(),bb.max());
 for j,(v,title) in enumerate([(a,'初始地形'),(bb,'搬运后条件地形'),(delta,'高程变化')]):
  im=axs[i,j].imshow(v,origin='lower',cmap='terrain' if j<2 else 'RdBu_r',vmin=mn if j<2 else -1,vmax=mx if j<2 else 1,interpolation='nearest');axs[i,j].set_title(f'{title}\n{v.min():.3f} ～ {v.max():.3f} 格',fontsize=10);axs[i,j].set_xticks([]);axs[i,j].set_yticks([]);fig.colorbar(im,ax=axs[i,j],fraction=.046,pad=.03)
 axs[i,0].set_ylabel(('黄金种子' if seed!='42' else '独立种子42')+f'\n{len(xs)}×{len(zs)}格',fontsize=11);metrics[seed]={'n':len(rows),'min_delta':float(delta.min()),'max_delta':float(delta.max()),'changed':int(np.count_nonzero(delta)),'source':'real H0; assumed mobile solid layer only'}
fig.savefig(out/'E1-真实地形坡面搬运示意.png',bbox_inches='tight');plt.close(fig);(out/'METRICS.json').write_text(json.dumps({'sourceSHA256':hashlib.sha256(p.read_bytes()).hexdigest(),'scope':'one-step assumed stock transport from actual H0; not final natural terrain; actual water UNKNOWN','windows':metrics},indent=2)+'\n');print(metrics)
