"""Actual H0 / D8 geometry, not physical water."""
import csv,pathlib,numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.colors import Normalize
from matplotlib.ticker import MaxNLocator
r=pathlib.Path(__file__).resolve().parents[1]
with (r/'experiment/final/ea-forward.tsv').open() as f: rows=list(csv.DictReader(f,delimiter='\t'))
fig,ax=plt.subplots(2,2,figsize=(12,10),layout='constrained')
for i,s in enumerate(['6542668978087074185','42']):
 a=[c for c in rows if c['seed']==s and c['layout']=='FOUR_CHUNKS'];assert len(a)==1024
 x0,z0=int(a[0]['fullX0']),int(a[0]['fullZ0']);h=np.zeros((32,32));cells={}
 for c in a:
  x,z=int(c['x']),int(c['z']);h[z-z0,x-x0]=float.fromhex(c['H0Hex']);cells[x,z]=c
 for j in [0,1]:
  p=ax[i,j];im=p.imshow(h,cmap='cividis',extent=[x0-.5,x0+31.5,z0+31.5,z0-.5],interpolation='nearest')
  p.axvline(x0+15.5,c='#eeeeee',ls='--',lw=1);p.axhline(z0+15.5,c='#eeeeee',ls='--',lw=1)
  bad=[(int(c['x']),int(c['z'])) for c in a if c['isolatedRoute']=='OPEN_BOUNDARY' and c['joinedRoute']!='OPEN_BOUNDARY']
  assert len(bad)==116
  if j==0:
   p.scatter(*np.array(bad).T,c='#ec5448',s=12,label='False internal OPEN')
   p.set_title(('GOLD' if i==0 else 'Seed 42')+' | Isolated tiles | 116 false internal OPEN')
  else:
   cross=[]
   for c in a:
    if c['joinedReceiver']=='NA':continue
    sx,sz=int(c['x']),int(c['z']);tx,tz=map(int,c['joinedReceiver'].split(','))
    if ((sx-x0)//16,(sz-z0)//16)!=((tx-x0)//16,(tz-z0)//16):cross.append((sx,sz,tx-sx,tz-sz))
   q=np.array(cross);p.quiver(q[:,0],q[:,1],q[:,2],q[:,3],angles='xy',scale_units='xy',scale=1,color='#ff7a27',width=.006,label='Cross-tile D8 receiver')
   p.set_title(('GOLD' if i==0 else 'Seed 42')+f' | Joined original solver | {len(cross)} cross-tile receivers')
  p.xaxis.set_major_locator(MaxNLocator(4,integer=True));p.yaxis.set_major_locator(MaxNLocator(4,integer=True));p.ticklabel_format(style='plain',useOffset=False)
  p.set_xlabel('absolute x');p.set_ylabel('absolute z');p.legend(loc='lower right',fontsize=8)
 fig.colorbar(im,ax=ax[i,:],label='original H0 bed Y',shrink=.75)
fig.suptitle('H6 | Real H0 geometry: isolated cuts vs joined finite domain\nD8 arrows are graph receivers, NOT actual water; outer domain remains UNKNOWN',fontsize=14)
fig.savefig(r/'root-visual/H6-artificial-cut-vs-joined.png',dpi=150)
