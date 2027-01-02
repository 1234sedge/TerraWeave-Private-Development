"""Only read actual H5 H0 and finite exterior witness; never draw physical water."""
import csv, pathlib, numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.colors import Normalize
from matplotlib.ticker import MaxNLocator
r=pathlib.Path(__file__).resolve().parents[1]
with (r/'experiment/final/ea-forward/nodes.tsv').open() as f: rows=list(csv.DictReader(f,delimiter='\t'))
with (r/'experiment/final/ea-forward/paths.tsv').open() as f: paths=list(csv.DictReader(f,delimiter='\t'))
seeds=['6542668978087074185','42']
fig,axes=plt.subplots(2,3,figsize=(14,8.8),layout='constrained')
for i,seed in enumerate(seeds):
    group=[x for x in rows if x['seed']==seed and x['cut']=='primary25']
    v=[float.fromhex(x['H0Hex']) for x in group]
    norm=Normalize(min(v),max(v))
    for j,n in enumerate([9,17,25]):
        ax=axes[i,j];cut=f'primary{n}'
        cells=[x for x in rows if x['seed']==seed and x['cut']==cut]
        assert len(cells)==n*n
        x0,z0=int(cells[0]['x0']),int(cells[0]['z0'])
        mat=np.full((n,n),np.nan)
        for x in cells: mat[int(x['z'])-z0,int(x['x'])-x0]=float.fromhex(x['H0Hex'])
        assert np.isfinite(mat).all()
        im=ax.imshow(mat,extent=[x0-.5,x0+n-.5,z0+n-.5,z0-.5],cmap='cividis',norm=norm,interpolation='nearest')
        route=sorted([p for p in paths if p['seed']==seed and p['cut']==cut],key=lambda p:int(p['index']))
        points=np.array([list(map(int,p['column'].split(','))) for p in route])
        e=float.fromhex(route[0]['EHex'])
        ax.plot(points[:,0],points[:,1],color='#171717',lw=3.5)
        ax.plot(points[:,0],points[:,1],color='#ffae32',lw=2,label='finite D8 path')
        ax.scatter(*points[0],s=72,c='black',edgecolor='white',marker='o',zorder=5,label='anchor')
        ax.scatter(*points[-1],s=74,c='white',edgecolor='black',marker='s',zorder=5,label='sample edge')
        ax.set_title(f'{("GOLD" if i==0 else "Seed 42")} | {n}×{n} | E8={e:.3f}')
        ax.set_xlabel('absolute x (block)');ax.set_ylabel('absolute z (block)')
        ax.xaxis.set_major_locator(MaxNLocator(4,integer=True));ax.yaxis.set_major_locator(MaxNLocator(4,integer=True))
        ax.ticklabel_format(style='plain',useOffset=False)
    fig.colorbar(im,ax=axes[i,:],shrink=.8,label='original H0 candidate bed (block Y)')
fig.suptitle('H5 | Same actual terrain, different finite sample boundaries\nOrange: geometric path witness to UNKNOWN sample edge; not a river, lake or water level',fontsize=15)
axes[0,0].legend(loc='lower right',fontsize=8)
fig.savefig(r/'root-visual/H5-finite-escape-actual.png',dpi=150)
