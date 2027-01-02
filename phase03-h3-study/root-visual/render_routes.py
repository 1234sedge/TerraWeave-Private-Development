import csv, pathlib, hashlib, json
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib import font_manager
import numpy as np
b=pathlib.Path(__file__).resolve().parents[1];src=b/'independent/evidence/actual-graph.tsv';orc=b/'independent/evidence/oracle-rows.tsv';out=pathlib.Path(__file__).parent
font='/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc'
if pathlib.Path(font).exists():font_manager.fontManager.addfont(font);plt.rcParams['font.family']=font_manager.FontProperties(fname=font).get_name()
plt.rcParams['axes.unicode_minus']=False
rows=list(csv.DictReader(src.open(),delimiter='\t')); o={(r['window'],int(r['x']),int(r['z'])):r for r in csv.DictReader(orc.open(),delimiter='\t') if r['case']=='uniform'}
fig,axs=plt.subplots(1,2,figsize=(11,6.9),layout='constrained',dpi=180)
fig.suptitle('H3｜真实初始地形上的汇流路径\n箭头＝候选流向；标记＝待决水量，不代表真实河湖或降雨',fontsize=16,fontweight='bold')
for ax,w,title in zip(axs,['gold9','basin25'],['黄金种子：开放边界','种子42：局地洼地与开放边界']):
 g=[r for r in rows if r['window']==w];assert len(g) in (81,625);xmin=min(int(r['x']) for r in g);zmin=min(int(r['z']) for r in g); n=round(len(g)**.5); mat=np.zeros((n,n)); openq=localq=0;openpts=[];locpts=[]
 for r in g:mat[int(r['z'])-zmin,int(r['x'])-xmin]=float.fromhex(r['height'])
 im=ax.imshow(mat,origin='lower',cmap='Greys',interpolation='nearest',alpha=.85,extent=[-.5,n-.5,-.5,n-.5]);maxq=max(int(o[w,int(r['x']),int(r['z'])]['throughput']) for r in g)
 for r in g:
  x,z=int(r['x']),int(r['z']);xx,zz=x-xmin,z-zmin; q=o[w,x,z];th=int(q['throughput']);typ=r['route'];
  if r['receiverX']!='NA':
   dx,dz=int(r['receiverX'])-x,int(r['receiverZ'])-z; ax.arrow(xx,zz,dx*.76,dz*.76,width=.013+.14*(th/maxq)**.5,head_width=.15+.23*(th/maxq)**.5,head_length=.23,color='#2497b4',length_includes_head=True,alpha=.8)
  elif typ.startswith('OPEN'):
   openq+=int(q['terminal']);openpts.append((xx,zz))
  elif typ=='LOCAL_NO_DESCENT':
   localq+=int(q['terminal']);locpts.append((xx,zz))
 if openpts:ax.scatter(*zip(*openpts),s=13,c='#ec9d22',marker='s',edgecolor='none',label='开放边界待决')
 if locpts:ax.scatter(*zip(*locpts),s=95,c='#e14f4f',marker='o',edgecolor='white',linewidth=.8,label='局地低点待决')
 ax.set_title(title+f'\n{n}×{n}格｜开放待决{openq/256:.3f}，低点待决{localq/256:.3f} 格³',fontsize=11);ax.set_xticks([]);ax.set_yticks([]);ax.set_xlim(-.65,n-.35);ax.set_ylim(-.65,n-.35);ax.legend(loc='lower right',fontsize=8,framealpha=.95);cb=fig.colorbar(im,ax=ax,fraction=.045,pad=.02);cb.set_label('初始高程（格）',fontsize=8)
fig.savefig(out/'H3-实际地形汇流路径示意.png',bbox_inches='tight');plt.close(fig)
(out/'SOURCES.json').write_text(json.dumps({'geometry_sha256':hashlib.sha256(src.read_bytes()).hexdigest(),'independent_assumed_budget_oracle_sha256':hashlib.sha256(orc.read_bytes()).hexdigest(),'scope':'true old H0/D8 geometry; explicit P4/L1 volume-quanta test; no actual water/precipitation/transport or waterhead'},indent=2)+'\n')
