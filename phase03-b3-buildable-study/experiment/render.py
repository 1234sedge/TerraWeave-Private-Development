"""Read frozen actual numerical geometry; render no interpolated samples,
water, forest, material, or gameplay/placement claims."""
import argparse,csv
from pathlib import Path
import numpy as np
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
p=argparse.ArgumentParser();p.add_argument('actual',type=Path);p.add_argument('out',type=Path);a=p.parse_args()
a.out.mkdir(exist_ok=False,parents=True)
def read(n):
 with (a.actual/n).open(newline='',encoding='utf8') as f:return list(csv.DictReader(f,delimiter='\t'))
rows=read('actual-H0.tsv');anchors=read('all-square-anchors.tsv')
wins=[('6542668978087074185',20416,9152,'Gold/reference'),('42',-9328,-6240,'Seed 42/reference')]
def arr(seed,x0,z0):
 h=np.full((128,128),np.nan);q=h.copy()
 for r in rows:
  if r['seed']!=seed:continue
  i,j=int(r['x'])-x0,int(r['z'])-z0
  if r['continuousMetricStatus']=='VALID':h[j,i]=float.fromhex(r['H0Hex'])
  if r['wholeMetricStatus']=='VALID':q[j,i]=int(r['firstFreeSolidBoundary'])
 return h,q
def ext(x,z,n):return (x-.5,x+n-.5,z-.5,z+n-.5)
def gridplot(ax,arr,x,z,title,lo,hi,cmap):
 im=ax.imshow(arr,origin='lower',extent=ext(x,z,len(arr)),cmap=cmap,vmin=lo,vmax=hi,interpolation='nearest',aspect='equal')
 ax.set_title(title,fontsize=10);ax.set_xlabel('absolute X');ax.set_ylabel('absolute Z')
 ax.tick_params(labelsize=7);return im
h=[arr(seed,x,z) for seed,x,z,_ in wins]
fig,axs=plt.subplots(2,2,figsize=(10.8,9.8),layout='constrained')
for j,(seed,x,z,label) in enumerate(wins):
 v,_=h[j];im=gridplot(axs[0,j],v,x,z,f'{label} 128 x 128 p1 | {np.nanmin(v):.2f} to {np.nanmax(v):.2f}',-64,160,'cividis')
fig.colorbar(im,ax=axs[0,:].tolist(),shrink=.85,label='absolute H0 candidate height (blocks); same scale')
v=h[0][0];im0=gridplot(axs[1,0],v-np.nanmin(v),wins[0][1],wins[0][2],'Gold detail: local height above minimum (separate scale)',0,3,'viridis')
fig.colorbar(im0,ax=axs[1,0],shrink=.78,label='relative H0 (blocks)')
seed,x,z,_=wins[1];d=np.full((113,113),np.nan)
for r in anchors:
 if r['seed']==seed and r['size']=='16' and r['contStatus']!='UNKNOWN':d[int(r['z0'])-z,int(r['x0'])-x]=float.fromhex(r['contMaxHex'])-float.fromhex(r['contMinHex'])
im1=gridplot(axs[1,1],d,x,z,'42: 16 x 16 square relief at each complete anchor',0,float(np.nanmax(d)),'magma')
axs[1,1].set_xlim(x-.5,x+127.5);axs[1,1].set_ylim(z-.5,z+127.5)
fig.colorbar(im1,ax=axs[1,1],shrink=.78,label='max-min within square (blocks); threshold <=1')
axs[1,1].text(.02,.98,'0 / 12,769 anchors pass\nblank margin: square cannot fit',transform=axs[1,1].transAxes,va='top',fontsize=8,bbox={'facecolor':'white','alpha':.8,'edgecolor':'none'})
fig.suptitle('B3 sampled H0 candidate geometry only | no actual land, liquid, vegetation or material',fontsize=12)
fig.savefig(a.out/'heightmaps.png',dpi=145);plt.close(fig)

pr=read('center-profiles.tsv')
fig,axs=plt.subplots(2,2,figsize=(11,7),layout='constrained')
for j,(seed,x,z,label) in enumerate(wins):
 for axis,color in [('X','#006d77'),('Z','#b05a19')]:
  r=[r for r in pr if r['seed']==seed and r['axis']==axis]
  k=[int(t['index']) for t in r];v=[float.fromhex(t['H0Hex']) for t in r];q=[int(t['firstFreeSolidBoundary']) for t in r]
  axs[0,j].plot(k,v,label=f'{axis} continuous H0',color=color)
  axs[0,j].step(k,q,where='mid',label=f'{axis} candidate first-free',color=color,alpha=.45,linestyle='--')
  if j==0:
   axs[1,j].plot(k,v,label=f'{axis} continuous H0',color=color)
   axs[1,j].step(k,q,where='mid',color=color,alpha=.5,linestyle='--',label=f'{axis} candidate boundary')
  else:
   # complete square-anchor relief along two fixed center-origin rows/columns
   xx=[];rel=[]
   for t in anchors:
    if t['seed']!=seed or t['size']!='16':continue
    if axis=='X' and int(t['z0'])==z+64:xx.append(int(t['x0'])-x)
    elif axis=='Z' and int(t['x0'])==x+64:xx.append(int(t['z0'])-z)
    else:continue
    rel.append(float.fromhex(t['contMaxHex'])-float.fromhex(t['contMinHex']))
   axs[1,j].plot(xx,rel,color=color,label=f'{axis} fixed anchor line')
 axs[0,j].axhline(63,color='gray',ls=':',lw=1,label='reference plane only')
 axs[0,j].set_ylim(-64,160);axs[0,j].set_xlim(0,127);axs[0,j].set_title(label+' fixed index-64 center profiles')
 axs[0,j].set_xlabel('relative column index (p1)');axs[0,j].set_ylabel('absolute H0 / boundary (blocks)')
 axs[0,j].legend(fontsize=7,loc='best');axs[0,j].grid(alpha=.15)
axs[1,0].set_title('Gold local detail (zoom)');axs[1,0].set_ylim(65.8,69.3);axs[1,0].set_ylabel('height (blocks)');axs[1,0].set_xlim(0,127)
axs[1,1].axhline(1,color='red',ls=':',label='16-square threshold');axs[1,1].set_title('42 failed 16-square relief along fixed center-origin lines');axs[1,1].set_ylabel('continuous square max-min (blocks)');axs[1,1].set_xlim(0,112)
for ax in axs[1,:]:ax.set_xlabel('relative column / square anchor index');ax.legend(fontsize=7);ax.grid(alpha=.15)
fig.suptitle('Candidate geometry profiles; reference plane is not a confirmed water surface',fontsize=12)
fig.savefig(a.out/'profiles.png',dpi=145);plt.close(fig)

met=read('metrics.tsv');fig,axs=plt.subplots(1,2,figsize=(10,3.6),layout='constrained',sharey=True)
for j,(seed,_,_,label) in enumerate(wins):
 rr=[r for r in met if r['seed']==seed];k=np.arange(4)
 total=np.array([int(r['totalAnchors']) for r in rr]);cp=np.array([int(r['contPass']) for r in rr]);wp=np.array([int(r['wholePass']) for r in rr])
 axs[j].bar(k-.18,cp/total*100,width=.36,label='continuous range')
 axs[j].bar(k+.18,wp/total*100,width=.36,label='candidate integer range')
 for i in k:
  axs[j].text(i,cp[i]/total[i]*100+2,f'{cp[i]:,}/{total[i]:,}',ha='center',fontsize=8)
 axs[j].set_xticks(k,labels=['16 / 1','32 / 2','64 / 4','128 / 7']);axs[j].set_xlabel('square size / relief limit (blocks)')
 axs[j].set_title(label);axs[j].set_ylim(0,110);axs[j].legend(fontsize=8)
axs[0].set_ylabel('complete qualifying placements (%)')
fig.suptitle('Finite candidate footprint geometry only; not world area or actual buildability')
fig.savefig(a.out/'qualification.png',dpi=145);plt.close(fig)
