"""Plot actual H0 and MODEL_ASSUMED H3 throughput, not actual water."""
import csv,sys
from pathlib import Path
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.colors import LogNorm
p,out=map(Path,sys.argv[1:])
rows=list(csv.DictReader(p.open(),delimiter='\t'))
fig,axs=plt.subplots(2,2,figsize=(10,8),layout='constrained')
norm=LogNorm(vmin=3,vmax=max(int(r['throughputQ']) for r in rows))
for i,name in enumerate(['gold_open','seed42_basin']):
    data=[r for r in rows if r['window']==name]
    xs=sorted({int(r['x']) for r in data});zs=sorted({int(r['z']) for r in data})
    xi={x:j for j,x in enumerate(xs)};zi={z:j for j,z in enumerate(zs)}
    bed=np.zeros((len(zs),len(xs)));flow=bed.copy()
    for r in data:
        x,z=xi[int(r['x'])],zi[int(r['z'])]
        bed[z,x]=float.fromhex(r['bedY']);flow[z,x]=int(r['throughputQ'])
    extent=[xs[0]-.5,xs[-1]+.5,zs[-1]+.5,zs[0]-.5]
    a=axs[i,0].imshow(bed,extent=extent,cmap='terrain',interpolation='nearest')
    fig.colorbar(a,ax=axs[i,0],label='H0 Y (blocks)',shrink=.82)
    axs[i,0].set_title(('GOLD 9 x 9' if i==0 else 'Seed 42 basin 25 x 25')+' — actual H0')
    b=axs[i,1].imshow(flow,extent=extent,cmap='magma',norm=norm,interpolation='nearest')
    fig.colorbar(b,ax=axs[i,1],label='Accumulated assumed quanta',shrink=.82)
    axs[i,1].set_title('Conditional D8 accumulation, NOT water')
    for r in data:
        x,z=int(r['x']),int(r['z'])
        if r['receiverX']!='NA' and int(r['throughputQ'])>=12:
            u,v=int(r['receiverX']),int(r['receiverZ'])
            axs[i,1].annotate('',xy=(u,z+(v-z)),xytext=(x,z),arrowprops=dict(arrowstyle='->',color='cyan',lw=.50,alpha=.65))
        elif r['disposition']=='LOCAL_MINIMUM_PENDING_POTENTIAL':
            axs[i,1].plot(x,z,'*',color='lime',markersize=11,markeredgecolor='black')
    for ax in axs[i]:
        ax.set_xlabel('Absolute X');ax.set_ylabel('Absolute Z')
        ax.ticklabel_format(style='plain',axis='both',useOffset=False)
        ax.set_aspect('equal')
fig.suptitle('H3 fixed actual bed + MODEL_ASSUMED integrated volume\nSource 4/loss 1 quanta per cell; 1 quantum = 1/256 world-block³\nOpen/pending terminals retain conditional volume; actual water UNKNOWN',fontsize=13)
fig.savefig(out,dpi=145)
