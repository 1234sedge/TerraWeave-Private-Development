from pathlib import Path
import csv,json
root=Path(__file__).parent
a=list(csv.DictReader(open(root/'evidence/author-replay.tsv'),delimiter='\t'))
h=lambda r,k:float.fromhex(r[k])
out={}
for tag in sorted({r['site'] for r in a}):
 b=[r for r in a if r['site']==tag]
 old=[h(r,'base_centerY') for r in b];new=[h(r,'candidate_centerY') for r in b]
 ds=[n-o for n,o in zip(new,old)]
 m=out[tag]=dict(n=len(b),range_old=max(old)-min(old),range_new=max(new)-min(new),delta_min=min(ds),delta_max=max(ds))
 if len(b)==49:
  coords={(h(r,'x'),h(r,'z')):(h(r,'base_centerY'),h(r,'candidate_centerY')) for r in b}
  diffs=[(abs(v[0]-coords[q][0]),abs(v[1]-coords[q][1])) for p,v in coords.items() for q in [(p[0]+1,p[1]),(p[0],p[1]+1)] if q in coords]
  m.update(edges=len(diffs),edge_abs_increase=sum(b-a>1e-10 for a,b in diffs),edge_abs_decrease=sum(a-b>1e-10 for a,b in diffs),max_abs_edge_change=max(abs(a-b) for a,b in diffs))
print(json.dumps(out,indent=2))
