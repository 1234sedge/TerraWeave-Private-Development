"""Illustrate only the two actual H7 continuous-obstruction examples."""
import pathlib,csv
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
r=pathlib.Path(__file__).resolve().parents[1]
with (r/'experiment/final/ea-forward/paths.tsv').open() as f:rows=list(csv.DictReader(f,delimiter='\t'))
fig,axes=plt.subplots(2,2,figsize=(12,8),layout='constrained')
for i,(x,z) in enumerate([(-9290,-6113),(-9298,-6110)]):
 rr=[a for a in rows if a['seed']=='42' and int(a['Sx'])==x and int(a['Sz'])==z];assert len(rr)==2
 for j in [0,1]:
  ax=axes[i,j]
  for k,a in enumerate(rr):
   assert a['continuousStatus']!='STRICT_BOTH'
   yy=[float.fromhex(a[b+'_H0Hex']) if j==0 else int(a[b+'_firstFree']) for b in ('S','M','T')]
   c=['#d35440','#4f82b5'][k]
   ax.plot([0,1,2],yy,'o-',linewidth=2,color=c,label=('Mx' if k==0 else 'Mz')+(' uphill' if j==0 else ' flat / nonincreasing'))
   ax.annotate(f'{yy[1]:.4f}' if j==0 else f'{yy[1]}',(1,yy[1]),xytext=(7,10 if k==0 else -18),textcoords='offset points',color=c)
   if k==0:
    fmt=lambda y:f'{y:.4f}' if j==0 else f'{y}'
    for q in [0,2]:ax.annotate(fmt(yy[q]),(q,yy[q]),xytext=(4,8),textcoords='offset points',color='#333')
  unit='continuous H0 candidate (block Y)' if j==0 else 'candidate first-free integer Y (not actual air)'
  ax.set_xticks([0,1,2],['Source','Cardinal middle','D8 target']);ax.set_ylabel(unit);ax.set_title(f'Seed 42 ({x},{z}) | '+('Continuous barrier' if j==0 else 'Integer quantization hides barrier'));ax.grid(alpha=.17);ax.legend(loc='best',fontsize=8)
  ax.margins(y=.24,x=.10)
fig.suptitle('H7 | Two actual D8 diagonal examples\nLocal candidate geometry only: NO actual water-head, voxel passage or flow claim',fontsize=15)
fig.savefig(r/'root-visual/H7-continuous-vs-integer.png',dpi=160)
