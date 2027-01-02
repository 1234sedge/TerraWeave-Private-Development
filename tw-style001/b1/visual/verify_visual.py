#!/usr/bin/env python3
"""Independent evidence reader and diagnostic plotting. Never invokes terrain generation.
Actual inputs: author TSV, frozen replay, preregistered grid definitions. No game visuals.
"""
import argparse,csv,hashlib,json,math,re,struct
from pathlib import Path
from collections import defaultdict
from decimal import Decimal,localcontext
import numpy as np
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.colors import Normalize,TwoSlopeNorm
from matplotlib.cm import ScalarMappable
from matplotlib.ticker import MaxNLocator

ROOT=Path.cwd()
D=ROOT/'tw-style001/b1/visual'
HIST=ROOT/'pilot-root/clean/s1b1-evidence/actual-h0-research.tsv'
LOCK=ROOT/'pilot-root/payload/source-lock.json'
ANCHOR=ROOT/'pilot-root/payload/fixtures/macro-grid-native.tsv'
ANCHOR_SHA='3daded098440d248f63e0d6066ed67da9e96b8b4eeae49196f7b92c7b4ded021'
ANCHOR_BLOB='d044cc2ddabcbba6dc304e592e8541705385a410'
HIST_SHA='ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650'
LOCK_SHA='b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3'
HIST_WINDOWS=('s1b1-gold-expanded65-p32','42-volcano','s1a-lowland-32-v5')
OLD=(160.,64.,304.)
DATUM=63.
DOMAIN_END=444.

def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def read_tsv(path):
    with path.open() as f:
        reader=csv.DictReader(f,delimiter='\t')
        rows=list(reader)
        if not rows or not reader.fieldnames: raise ValueError(f'empty TSV {path}')
        if len(set(reader.fieldnames))!=len(reader.fieldnames) or any(None in r or None in r.values() for r in rows): raise ValueError('bad TSV shape')
        return rows

def number(s):
    if s.startswith(('0x','-0x','+0x')): y=float.fromhex(s)
    else:y=float(s)
    if not math.isfinite(y): raise ValueError(f'not finite {s!r}')
    return y

def bits(y): return struct.pack('>d',y)
def require(ok,why):
    if not ok:raise ValueError(why)

def map_oracle(h,params):
    """Independent integral polynomial of linearly-ending C1 slope, high precision.
    Inputs are exact representations of source doubles; result is not Minecraft/H0 generation.
    """
    start,width,end=params
    if h<=start: return h
    with localcontext() as ctx:
        ctx.prec=85
        d=Decimal.from_float
        s,w,e,h,N=(d(float(v)) for v in (start,width,end,h,DOMAIN_END))
        # area under slope transition: mean of 1 and q over width; plateau to domain end.
        q=(e-s-w/2)/(N-s-w/2)
        require(Decimal(0)<q<=Decimal(1),'oracle invalid terminal slope')
        if h<s+w:
            t=(h-s)/w
            # Integral of 1 - (1-q)*(3t^2-2t^3).
            return float(s+w*(t-(1-q)*(t**3-t**4/2)))
        return float(s+w*(1+q)/2+q*(h-s-w))

def stats(arr):
    require(np.isfinite(arr).all(),'nonfinite arrays')
    return {k:float(v) for k,v in zip(['min','p05','median','p95','max'],np.quantile(arr,[0,.05,.5,.95,1]))}|{'p95_minus_p05':float(np.quantile(arr,.95)-np.quantile(arr,.05))}

def inclines(h,pitch):
    edges=np.concatenate((np.diff(h,axis=0).ravel(),np.diff(h,axis=1).ravel()))
    deg=np.rad2deg(np.arctan(np.abs(edges/pitch)))
    return {'edge_count':int(deg.size),'p50':float(np.quantile(deg,.5)),'p95':float(np.quantile(deg,.95)),'p99':float(np.quantile(deg,.99)),'max':float(deg.max()),'gt40_count':int(np.count_nonzero(deg>40)),'gt40_fraction':float(np.mean(deg>40)),'max_abs_axis_edge_height_delta':float(np.max(np.abs(edges)))}

def resolve_grid(rows):
    xs=np.array(sorted({int(r['x']) for r in rows}));zs=np.array(sorted({int(r['z']) for r in rows}))
    require(len(xs)>1 and len(zs)>1,'nonrectangular range')
    require(len(set(np.diff(xs)))==1 and len(set(np.diff(zs)))==1 and int(xs[1]-xs[0])==int(zs[1]-zs[0]),'pitch changed')
    pitch=int(xs[1]-xs[0]);require(pitch>0,'invalid pitch')
    require(len(rows)==len(xs)*len(zs),'missing/duplicate grid points')
    require(len({(r['x'],r['z']) for r in rows})==len(rows),'duplicate coordinates')
    require(len(set(r['seed'] for r in rows))==1,'seed mismatch')
    ordered=sorted(rows,key=lambda r:(int(r['z']),int(r['x'])))
    require([(int(r['z']),int(r['x'])) for r in ordered]==[(int(z),int(x)) for z in zs for x in xs],'wrong contiguous coords')
    def arr(field):return np.array([number(r[field]) for r in ordered]).reshape(len(zs),len(xs))
    return xs,zs,pitch,arr('baselineY'),arr('candidateY')

def summarize_grid(rows):
    xs,zs,p,a,b=resolve_grid(rows);d=b-a
    m={'seed':int(rows[0]['seed']),'x':[int(xs[0]),int(xs[-1])],'z':[int(zs[0]),int(zs[-1])],'pitch':p,'shape':[len(xs),len(zs)],'count':int(a.size),'old':stats(a),'candidate':stats(b),'delta':stats(d),'nonzero':int(np.count_nonzero(d)),'nonzero_fraction':float(np.count_nonzero(d)/d.size),'max_abs_delta':float(np.abs(d).max()),'p95_abs_delta':float(np.quantile(np.abs(d),.95)),'ceil_changed':int(np.count_nonzero(np.ceil(a)!=np.ceil(b))),'datum_class_changed':int(np.count_nonzero(np.sign(a-DATUM)!=np.sign(b-DATUM))),'old_axis_slope':inclines(a,p),'candidate_axis_slope':inclines(b,p),'max_abs_axis_slope_change_degrees':float(max(np.max(np.abs(np.rad2deg(np.arctan(np.abs(np.diff(a,axis=k)/p)))-np.rad2deg(np.arctan(np.abs(np.diff(b,axis=k)/p))))) for k in [0,1]))}
    return (xs,zs,p,a,b),m

def render(groups,tag,diagnostic):
    N=len(groups); grids={}; metrics={}
    for k,rs in groups.items():grids[k],metrics[k]=summarize_grid(rs)
    bound=24.0 # preregistered change of upper endpoint; same across real and historical plots
    require(max(m['max_abs_delta'] for m in metrics.values())<=bound+1e-12,'plot delta bound exceeded')
    labels={'gold_high':'Gold high','gold_low':'Gold low','seed42_high':'Seed 42 high','seed42_low':'Seed 42 low/datum','s1b1-gold-expanded65-p32':'Gold regional','42-volcano':'Seed 42 volcano','s1a-lowland-32-v5':'Gold lowland'}
    hnorm=Normalize(-64,320);dnorm=TwoSlopeNorm(vmin=-bound,vcenter=0,vmax=bound)
    plt.rcParams.update({'font.family':'DejaVu Sans','font.size':8,'axes.edgecolor':'#87949d','figure.facecolor':'white','axes.facecolor':'#f4f4f2'})
    f,axes=plt.subplots(N,3,figsize=(10.6,3.5*N+1.1),squeeze=False,layout='constrained')
    for i,(k,(x,z,p,a,b)) in enumerate(grids.items()):
        m=metrics[k]
        vals=(a,b,b-a)
        for j,(ax,mat) in enumerate(zip(axes[i],vals)):
            ax.pcolormesh(x-x[0],z-z[0],mat,cmap='cividis' if j<2 else 'RdBu_r',norm=hnorm if j<2 else dnorm,shading='nearest')
            ax.set_aspect('equal');ax.invert_yaxis();ax.xaxis.set_major_locator(MaxNLocator(4));ax.yaxis.set_major_locator(MaxNLocator(4));ax.set_xlabel(f'X offset from {x[0]} [blocks]');ax.set_ylabel(f'Z offset from {z[0]} [blocks]')
            if j<2 and mat.min()<DATUM<mat.max():ax.contour(x-x[0],z-z[0],mat,[DATUM],colors='#fff7dc',linestyles='--',linewidths=.8)
            tit=('Old H0','Candidate H0' if not diagnostic else 'Oracle mapped H0','Candidate − old')[j]
            ax.set_title(f'{labels[k]} | {tit}\n{mat.min():.3f} … {mat.max():.3f} Y; pitch {p}',fontsize=9,fontweight='bold')
            if j==2:
                ax.text(.03,.03,f'{m["nonzero"]}/{m["count"]} changed',transform=ax.transAxes,fontsize=8,bbox={'fc':'white','ec':'none','alpha':.9})
    f.colorbar(ScalarMappable(norm=hnorm,cmap='cividis'),ax=axes[:,:2].ravel().tolist(),orientation='horizontal',shrink=.76,label='Absolute candidate Y; shared numeric colors (NOT biomes or land cover)')
    f.colorbar(ScalarMappable(norm=dnorm,cmap='RdBu_r'),ax=axes[:,2].ravel().tolist(),orientation='horizontal',shrink=.9,label='Delta Y (negative blue, positive red)')
    title='FROZEN PRIOR ORACLE ONLY • not newly sampled candidate' if diagnostic else 'ACTUAL AUTHOR H0 SAMPLES • coordinate-paired'
    f.suptitle('TerraWeave A′ · B1 mapping sensitivity\n'+title+'\nNO game blocks / water / forest / final Western-Europe style; datum Y63 is NOT water',fontsize=12,fontweight='bold')
    f.savefig(D/(tag+'-overview.png'),dpi=128,bbox_inches='tight',pad_inches=.12);plt.close(f)
    f,axes=plt.subplots(N,2,figsize=(10.6,2.9*N+1),squeeze=False,layout='constrained')
    for i,(k,(x,z,p,a,b)) in enumerate(grids.items()):
        # Matched same axes per profile (not stretched individually to conceal changes).
        for j,ax in enumerate(axes[i]):
            idx=(len(z) if j==0 else len(x))//2
            v=(x-x[0]) if j==0 else (z-z[0]);y0=a[idx,:] if j==0 else a[:,idx];y1=b[idx,:] if j==0 else b[:,idx]
            line=f'Z={z[idx]}' if j==0 else f'X={x[idx]}'
            ax.plot(v,y0,'.-',lw=1.4,ms=2.5,color='#59636a',label='Old H0');ax.plot(v,y1,'.--',lw=1.3,ms=2.5,color='#d15b20',label=('Oracle mapped H0' if diagnostic else 'Actual candidate H0'));ax.set_title(f'{labels[k]} | {line}; pitch {p}',fontweight='bold');ax.set_xlabel(('X' if j==0 else 'Z')+' offset [blocks]');ax.set_ylabel('Y [candidate units]');ax.grid(alpha=.23)
            if min(y0.min(),y1.min())<DATUM<max(y0.max(),y1.max()):ax.axhline(DATUM,ls=':',color='#969074',label='Datum Y63 (not water)')
            vmin=min(y0.min(),y1.min());vmax=max(y0.max(),y1.max());pad=max(.15,(vmax-vmin)*.05);ax.set_ylim(vmin-pad,vmax+pad);ax.legend(loc='best',fontsize=7)
    f.suptitle('TerraWeave A′ · B1 exact recorded center-line profiles\n'+title+'\nNumeric axes independently fitted per profile | pixel angles NOT measured slope',fontsize=12,fontweight='bold')
    f.savefig(D/(tag+'-profiles.png'),dpi=128,bbox_inches='tight',pad_inches=.12);plt.close(f)
    return metrics,{'delta_color_limit':bound,'delta_color_reason':'all real and oracle maps share ±24 blocks (configured upper endpoint reduction)','height_color_range':[-64,320],'sample_cells':'nearest, no new evaluations or missing values filled','profiles':'two central axis lines at exact sampled coordinates; different vertical fit per profile; same limits for pair','label':'frozen-prior oracle only' if diagnostic else 'actual author TSV; not game/survival/style result'}

def main():
    p=argparse.ArgumentParser();p.add_argument('--tsv',type=Path,required=True);p.add_argument('--prereg',type=Path,required=True);p.add_argument('--params',type=float,nargs=3,required=True,metavar=('IDENTITY','WIDTH','UPPER'));p.add_argument('--history-oracle',action='store_true');opts=p.parse_args()
    require(sha(HIST)==HIST_SHA,'frozen evidence SHA mismatch');require(sha(LOCK)==LOCK_SHA,'frozen lock mismatch')
    params=tuple(opts.params);require(params==(160.,64.,280.),'preregistered params changed');require(63<=params[0]<444 and params[1]>0 and params[0]+params[1]<=444 and params[2]<=320,'parameter contract mismatch')
    require(sha(ANCHOR)==ANCHOR_SHA and hashlib.sha1(f'blob {ANCHOR.stat().st_size}\0'.encode()+ANCHOR.read_bytes()).hexdigest()==ANCHOR_BLOB,'frozen macro anchor hash mismatch')
    anchor_rows=[r for r in read_tsv(ANCHOR) if r['tag']=='OLD_REFERENCE' and r['seed']=='42' and number(r['Xworld'])==12288 and number(r['Zworld'])==-10752]
    require(len(anchor_rows)==1,'independent raw anchor missing or duplicated')
    anchor=anchor_rows[0];anchor_matches=0;
    historical_rows=read_tsv(HIST);historical_by_key={};hist_groups=defaultdict(list)
    for r in historical_rows:
        require(r['waterState']=='UNKNOWN' and r['peakFootStatus']=='OPEN_NOT_RECOGNIZED' and r['h0Status']=='RESOLVED_H0','historical invalid state')
        key=(int(r['seed']),int(r['x']),int(r['z']));y=(number(r['macroY']),number(r['h0Y']))
        if key in historical_by_key:require(tuple(map(bits,y))==tuple(map(bits,historical_by_key[key])),'frozen overlapping samples mismatch')
        historical_by_key[key]=y
        if r['region'] in HIST_WINDOWS:hist_groups[r['region']].append(r)
    rows=read_tsv(opts.tsv);plan=json.loads(opts.prereg.read_text());groups=defaultdict(list);exact_default=0;history_matches=0;history_missing=0;worst_old=0.;worst_new=0.;below_identity_unchanged=0;identity_count=0
    seen=set();config_ids=set();base_revisions=set();candidate_revisions=set();modes=defaultdict(int)
    for r in rows:
        kd=(r['window'],int(r['seed']),int(r['x']),int(r['z']));require(kd not in seen,f'duplicate {kd}');seen.add(kd)
        for s in ['baselineStatus','defaultStatus','candidateStatus']:require(r[s]=='RESOLVED_H0',f'invalid status {kd} {s}={r[s]}')
        h=number(r['macroY']);a=number(r['baselineY']);de=number(r['defaultY']);b=number(r['candidateY'])
        require(-56<=h<=444,'native macro range invalid');require(bits(a)==bits(de),f'default mismatch {kd}');exact_default+=1
        require(np.sign(a-DATUM)==np.sign(b-DATUM),f'datum side changed {kd}');require(-64<=b<=params[2],f'candidate outside domain {kd}');require(b<=a,f'upper-only reduction amplified height {kd}')
        oldoracle=map_oracle(h,OLD);neworacle=map_oracle(h,params)
        worst_old=max(worst_old,abs(oldoracle-a));worst_new=max(worst_new,abs(neworacle-b))
        require(abs(oldoracle-a)<=max(2e-12,8*math.ulp(a)),f'baseline formula disagreement {kd}');require(abs(neworacle-b)<=max(2e-12,8*math.ulp(b)),f'candidate formula disagreement {kd}')
        if h<=min(OLD[0],params[0]):
            identity_count+=1;require(bits(a)==bits(b)==bits(h),f'identity lowland changed {kd}');below_identity_unchanged+=1
        key=kd[1:]
        if key in historical_by_key:
            h0,y0=historical_by_key[key];require(bits(h)==bits(h0) and bits(a)==bits(y0),f'frozen raw value disagreement {kd}');history_matches+=1
        else:history_missing+=1
        if key==(42,12288,-10752):
            require(bits(h)==bits(number(anchor['publicMacroY'])) and r['macroMode']==anchor['mode'],'independent anchor mismatch');anchor_matches+=1
        require(r['candidateRevision']!=r['baseRevision'],'revision not distinct');require(re.fullmatch(r'[0-9a-f]{64}',r['candidateConfigSha']),'invalid config SHA field')
        config_ids.add(r['candidateConfigSha']);base_revisions.add(r['baseRevision']);candidate_revisions.add(r['candidateRevision']);modes[r['macroMode']]+=1;groups[r['window']].append(r)
    require(anchor_matches==1,'independent anchor not included');require(len(config_ids)==1,'config not unique');
    for revisions,ps in [(base_revisions,OLD),(candidate_revisions,params)]:
        require(len(revisions)==1,'revision not unique');rev=next(iter(revisions));require(rev.startswith('s1b1-c1-sea-anchored-h0-v1|fluxdetail-macro-grid4-v1|'),'wrong source revisions');pairs=dict(term.split('=',1) for term in rev.split('|')[2:]);require(tuple(number(pairs[k]) for k in ['identity','width','upper'])==ps,'revision parameter mismatch')
    require(set(groups)==set(plan),'windows do not exactly match preregistration')
    for k,x in plan.items():
        _,m=summarize_grid(groups[k]);require(all(m[kk]==x[kk] for kk in ['seed','x','z','pitch','shape','count']),f'actual {k} window mismatch');require(m['nonzero']==x['expected_nonzero'],f'actual {k} sensitivity expectation mismatch')
    require(all(m in ('ALIGNED_EXACT','FRACTIONAL_EXACT','VOLCANO_EXACT','LINEAR_X','LINEAR_Z','BILINEAR') for m in modes),'invalid or unresolved macroMode')
    require(any(np.any(resolve_grid(v)[3]!=resolve_grid(v)[4]) for v in groups.values()),'candidate no numerical effect')
    non_amplification={}
    for k,rs in groups.items():
        xs,zs,p,a,b=resolve_grid(rs);raw=np.array([number(r['macroY']) for r in sorted(rs,key=lambda r:(int(r['z']),int(r['x'])))]).reshape(a.shape)
        n=0;max_new_minus_prior=0.;max_new_minus_old=0.;max_old_minus_prior=0.
        for axis in (0,1):
            pm=np.abs(np.diff(raw,axis=axis));pa=np.abs(np.diff(a,axis=axis));pb=np.abs(np.diff(b,axis=axis)); n+=pm.size
            max_new_minus_prior=max(max_new_minus_prior,float(np.max(pb-pm)));max_new_minus_old=max(max_new_minus_old,float(np.max(pb-pa)));max_old_minus_prior=max(max_old_minus_prior,float(np.max(pa-pm)))
        require(max(max_new_minus_prior,max_new_minus_old,max_old_minus_prior)<=2e-12,f'non-amplifying actual adjacency violation {k}')
        non_amplification[k]={'edges':n,'max_candidate_minus_macro_abs_edge_delta':max_new_minus_prior,'max_candidate_minus_old_abs_edge_delta':max_new_minus_old,'max_old_minus_macro_abs_edge_delta':max_old_minus_prior,'allowed_float_roundoff':2e-12}
    metrics,rendering=render({k:groups[k] for k in plan},'actual-H0',False)
    result={'scope':'independent review of actual H0 mapping research; no final geography or Minecraft world; style unknown','input':{'path':str(opts.tsv),'sha256':sha(opts.tsv),'rows':len(rows),'predeclared_windows':plan,'preregistration_sha256':sha(opts.prereg),'historical_sha256':HIST_SHA,'source_lock_sha256':LOCK_SHA,'old_params':OLD,'candidate_params':params,'configurationSHA_values':sorted(config_ids),'baseRevision':sorted(base_revisions),'candidateRevision':sorted(candidate_revisions),'macroMode_counts':dict(modes)},'verification':{'exact_default_vs_actual_baseline':exact_default,'raw_h0_and_macro_historical_matches':history_matches,'outside_historical_h0_exact_position':history_missing,'independent_native_anchor_raw_match':anchor_matches,'independent_native_anchor_sha256':ANCHOR_SHA,'old_formula_max_abs_error':worst_old,'candidate_formula_max_abs_error':worst_new,'below_or_at_common_identity_preserved':below_identity_unchanged,'below_or_at_common_identity_count':identity_count,'candidate_datum_crossing_changes':0,'actual_grid_match':True,'adjacent_height_delta_non_amplification':non_amplification,'independent_runtime_repeat_ND':'authentic macro double and generator order verified by author/independent code review evidence, not generated by this script; see separate receipts','candidate_water_status_ND':'author TSV does not provide water/peak state, source review needed; no visualization'},'actual_windows':metrics,'rendering':rendering}
    if opts.history_oracle:
        # Entirely separate demonstration on recorded, authentic macro values. It is NOT a rerun candidate.
        oracle_groups={}
        for k in HIST_WINDOWS:
            rs=[]
            for r in hist_groups[k]:
                h=number(r['macroY']);mapped=map_oracle(h,params)
                rs.append({'seed':r['seed'],'x':r['x'],'z':r['z'],'baselineY':r['h0Y'],'candidateY':mapped.hex()})
            oracle_groups[k]=rs
        mr,pr=render(oracle_groups,'historical-PRIOR-ORACLE',True)
        result['historical_oracle']={'source_sha256':HIST_SHA,'scope':'recorded authentic historical macro prior mapped independently by arithmetic only; no candidate re-generation and no runtime evidence','windows':mr,'rendering':pr}
    result['images']=[{'name':i.name,'bytes':i.stat().st_size,'sha256':sha(i)} for i in sorted(D.glob('*.png'))]
    (D/'VISUAL-METRICS.json').write_text(json.dumps(result,indent=2,ensure_ascii=False)+'\n')
    print(json.dumps({'verification':result['verification'],'actual_windows':metrics},indent=2))

if __name__=='__main__':main()
