#!/usr/bin/env python3
"""Read-only independent design inventory and solar-math preregistration.
No Java, no candidate/production source changed, no weather output.
"""
from pathlib import Path
import csv,math,zipfile,hashlib,sys
from collections import Counter
D=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir(parents=True,exist_ok=True)
def need(ok,m):
    if not ok:raise SystemExit('DESIGN_FAIL '+str(m))
def sha(b):return hashlib.sha256(b).hexdigest()
def pick(g,h):
    p=next(D.glob(g));need(sha(p.read_bytes())==h,('identity',p.name));return p
dry=pick('*干态*zip','db763cefae6dd3a971a00d597382124a51fb9a7f1455489039c8e416a174ce1b')
air=pick('*空气参考面与高度权威*zip','ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6')
atlas=pick('*.pdf','317a42a5a3087345f884272f4818a3fa241982431e1a8b1825abb39a9d9c3d18')
d1=pick('*D1*zip','42618de901cc972fa7bffb62f39328cafa712486665e72d898e4e87b6ad5c6cf')
z=zipfile.ZipFile(dry);need(z.testzip() is None,'Dry CRC')
for s in z.read('SHA256SUMS').decode().splitlines():
    h,k=s.split('  ',1);need(sha(z.read(k))==h,('manifest',k))
print('DRY_ARCHIVE_348_MEMBERS_347_SHA_OK')
print('IDENTITIES',dry.name,air.name,atlas.name,d1.name)
def rows(n):return [r.split('\t') for r in z.read(n).decode().splitlines()]
def f(s):return float.fromhex(s)
def xy(a,b):return int(a),int(b)
def save(n,header,data):
    p=out/n
    with p.open('w',newline='') as w:
        x=csv.writer(w,delimiter='\t',lineterminator='\n');x.writerow(header);x.writerows(data)
    print(n,len(data),sha(p.read_bytes()))
W=rows('reference/wind.tsv');R=rows('reference/root.tsv')
wind={};planet={};ross={};wn={}
for a in W:
    if a[0]=='WIND':wind[tuple(map(int,a[1:4]))]=tuple(f(v) for v in a[4:])
    if a[0]=='PLANET':planet[xy(*a[1:3])]=tuple(f(v) for v in a[3:])
    if a[0]=='ROSSBY':ross[xy(*a[1:3])]=f(a[3])
    if a[0]=='H0_LEAF':wn[xy(*a[1:3])]=('WIND_H0',f(a[4]))
center={(256*x+128,256*y+128):('WIND_PARENT',v[2]) for (x,y,s),v in wind.items() if s==1}
root={}
for a in R:
    if a[0]=='WIDE_H0':root[xy(*a[1:3])]=('ROOT_WIDE',f(a[4]))
    if a[0]=='PATCH_H0':root[xy(*a[1:3])]=('ROOT_FINE',f(a[6]))
need(len(wind)==66 and len(planet)==381 and len(ross)==59 and len(wn)==321 and len(center)==33 and len(root)==337,'old scope')
need(set(center)<=set(wn) and all(wn[k][1]==v[1] for k,v in center.items()),'true wind parent source')
known=wn|root|center
need(len(known)==657 and len(set(wn)&set(root))==1,'same 657 old unique')
print('EXISTING_ACTUAL_H0_UNION',len(root),len(wn),len(known),'PLANET',len(planet),'ROSSBY',len(ross),'WIND',len(wind))
data=[];groups=[];requested=set();coast=[]
def land(y):
    t=max(0,min(1,(y-60)/6));return t*t*(3-2*t)
for x,z0 in ((81,-38),(85,-38)):
    p0=(x,z0);ps=[(x,z0),(x-1,z0),(x+1,z0),(x,z0-1),(x,z0+1)]
    # existing local support old 4 leaves each, no new formula.
    smooth=planet[p0][0];local_bounds={}
    for px,pz in ps:
        cols=sorted((128*(2*px+dx)+64,128*(2*pz+dz)+64) for dx in (0,1) for dz in (0,1))
        known_lands=[]
        for k in cols:
            need(k not in requested,('distinct two target footprints',k));requested.add(k)
            if k in known:
                owner,h=known[k];known_lands.append(land(h));s=h.hex();stat=owner
            else:stat='NEW_REQUIRED_NOT_SAMPLED';s='NA'
            data.append([x,z0,px,pz,*k,stat,s,'UNKNOWN'])
        lo=sum(known_lands)/4;hi=(sum(known_lands)+(4-len(known_lands)))/4
        local_bounds[(px,pz)]=(lo,hi)
        groups.append([x,z0,px,pz,len(known_lands),lo,hi,'GEOMETRIC_INPUT_BOUND_ONLY_NOT_ACTUAL_WATER'])
    # monotonic expression from existing D1 coefficient support; interval only
    # due to missing true local leaves. This must not enter actual climate.
    lh=local_bounds[p0];near_lo=sum(v[0] for v in local_bounds.values())*.2;near_hi=sum(v[1] for v in local_bounds.values())*.2
    def c(l,n):
        return min(1,max(0,smooth*(.55+.45*n)+.15*max(0,l-smooth)))
    sx=.5*(1-planet[x+1,z0][0]-(1-planet[x-1,z0][0]))
    sz=.5*(1-planet[x,z0+1][0]-(1-planet[x,z0-1][0]))
    extra=[(x+j,z0) for j in (-10,-6,-3,3,6,10)]
    need(all(q in planet for q in ps+extra) and p0 in ross and all((x,z0,s) in wind for s in (1,-1)),'old support for terms')
    wcoast=max(-1,min(1,-sx*2.4+.4*(planet[x+3,z0][0]-planet[x-3,z0][0])+.35*(planet[x+6,z0][0]-planet[x-6,z0][0])+.25*(planet[x+10,z0][0]-planet[x-10,z0][0])))
    v=wind[x,z0,1]
    cnum=sum(1 for q in data if q[0]==x and q[6]!='NEW_REQUIRED_NOT_SAMPLED')
    coast.append([x,z0,256*x+128,256*z0+128,v[2].hex(),v[0].hex(),90*v[0],smooth,ross[p0],sx,sz,wcoast,cnum,20-cnum,c(lh[0],near_lo),c(lh[1],near_hi),'UNKNOWN','UNKNOWN','UNKNOWN'])
    print('TARGET',p0,'actual H0',v[2],'geometric planetary L',smooth,'local existing',cnum,'new req',20-cnum,'cont interval only',c(lh[0],near_lo),c(lh[1],near_hi))
need(len(requested)==40 and len(set(requested)&set(known))==3,'40 unique, 37 required')
save('two-site-local-support-plan.tsv',['target_ix','target_iz','support_parent_ix','support_parent_iz','worldX','worldZ','source_state','verified_h0_hex_or_empty','actual_water'],data)
save('local-support-intervals.tsv',['target_ix','target_iz','parent_ix','parent_iz','true_local_leaves','local_geom_L_lower','local_geom_L_upper','status'],groups)
save('thermal-geography-summary.tsv',['parent_ix','parent_iz','worldX','worldZ','actual_h0_hex','actual_g_hex','folded_model_phi_degrees','planetary_geom_L','Rossby_proxy','geom_coast_dx','geom_coast_dz','geom_wCoast_proxy','actual_local_count','missing_local_count','geom_cont_lower','geom_cont_upper','actual_2m_T','actual_p','actual_water'],coast)

# Independent expectation for the existing pure astronomical geometry, with
# solar constant inferred exactly from the old 433.2197550961391 * pi constant.
# Uses exact latitude fraction from the OLD ACTUAL world parent table, not a
# new Java output or an actual heat budget. Integrate clipped cosine over day
# independently (midpoint) for every distinct g and four cardinal phase slots.
S0=1361.0;eps=math.radians(23.44)
need(433.2197550961391*math.pi==1361.0,'constant correspondence')
def toa(g,slot):
    phi=g*math.pi/2;sinp=math.sin(phi);cosp=math.cos(phi)
    sd=math.sin(eps)*math.cos(math.tau*slot/24);cd=math.sqrt(max(0,1-sd*sd))
    # Different formulation from legacy tan-based source (except period).
    a=sinp*sd;b=cosp*cd
    if b==0: H=math.pi if a>0 else 0.0
    else:H=math.acos(max(-1,min(1,-a/b)))
    return S0/math.pi*(H*a+b*math.sin(H)),a,b,H
def integrate(a,b,n=65536):
    # independent midpoint all-day integral of nonnegative zenith projection
    return S0*math.fsum(max(0,a+b*math.cos(-math.pi+math.tau*(i+.5)/n)) for i in range(n))/n
phase_rows=[];site_summary=[];uniq={};base={}
for (x,y,s),v in sorted(wind.items()):
    if s!=1:continue
    g=v[0];px,pz=256*x+128,256*y+128
    qvals=[]
    for k in range(24):
        q,a,b,h=toa(g,k);need(0<=q<=S0+1e-10,'physical bound')
        phase_rows.append([x,y,px,pz,g.hex(),k,format(q,'.12f'),'DESIGN_EXPECTATION_NOT_JAVA','UNKNOWN','UNKNOWN'])
        qvals.append(q)
        if k in (0,6,12,18):uniq[(g,k)]=(q,a,b)
    mean=math.fsum(qvals)/24
    # Existing inherited zonal albedo envelope. This is an estimated old-model
    # input, not actual local absorbed surface flux or skin/air temperature.
    site_summary.append([x,y,px,pz,g.hex(),format(qvals[0],'.12f'),format(qvals[6],'.12f'),format(qvals[12],'.12f'),format(mean,'.12f'),'MODEL_TOA_EXPECTATION_ONLY'])
    base[(x,y)]=qvals
save('same-world-33-parent-24-phase-toa-expected.tsv',['parent_ix','parent_iz','worldX','worldZ','old_actual_g_hex','local_phase_slot','expected_daily_mean_TOA_W_m2','status','actual_T','actual_p'],phase_rows)
save('same-world-33-parent-toa-season-summary.tsv',['parent_ix','parent_iz','worldX','worldZ','old_actual_g_hex','warm_solstice_TOA_W_m2','equinox_TOA_W_m2','cold_solstice_TOA_W_m2','24_slot_mean_TOA_W_m2','status'],site_summary)
maxerr=0
for (g,k),(q,a,b) in uniq.items():
    n=integrate(a,b);err=abs(n-q);need(err<1e-5,('integral',g,k,err));maxerr=max(maxerr,err)
print('ACTUAL_33_PARENT_G_VALUES_MODEL_EXPECTED_792_ROWS',len(uniq),'independent numerical integral max error W/m2',maxerr)
print('same g 81 and 85, 24 ToA identity',base[(81,-38)]==base[(85,-38)])
print('TARGET_WARM_EQ_COLD_MEAN',*base[(81,-38)][::6],math.fsum(base[(81,-38)])/24)
# Earth-like geometry control, extrapolated directions/latitude only. The
# folded model has no global synchronized hemispheric calendar yet.
control=[]
for g in (0,.25,.5,.75,1):
    for k in (0,6,12,18):
        q,a,b,h=toa(g,k);n=integrate(a,b)
        need(abs(n-q)<1e-5,'analytic edge')
        control.append([g,k,format(q,'.12f'),format(n,'.12f'),'SCALAR_ASTRONOMICAL_CONTROL_NOT_TW_ACTUAL_CLIMATE'])
save('solar-scalar-latitude-controls.tsv',['g_abs','local_phase_slot','analytical_W_m2','independent_midpoint_W_m2','status'],control)

# Conceptual seam probe: independently reproduce seed latitude phase from
# frozen 64-bit hash arithmetic, cross-check real WIND g outputs before
# planning root microscopic coordinates. No new macro/H0 queries or Java.
MASK=(1<<64)-1
def h01(seed,a,b):
    v=(seed*(-7046029254386353131)+a*(-4658895280553007687)+b)&MASK
    v^=v>>30;v=(v*(-7723592293110705685))&MASK
    v^=v>>27;v=(v*(-4658895280553007687))&MASK
    return (v>>11)*2**-53
def clamp(x):return min(1,max(0,x))
A=.477464829275686/math.sqrt(.31110000000000004)+.25
g0=.75*(math.asin(.83)/(math.pi/2))+.2075
dG=1-g0;m0=A*.17000000000000004
b=3*dG-2*m0;c=m0-2*dG
seed=6542668978087074185;phase=h01(seed,115,423)*16000
def derive_g(z):
    v=(z+phase)%16000;u=(v-8000)/8000;t=abs(u)
    if t<=.83:g=.75*(math.asin(t)/(math.pi/2))+.25*t
    else:
        a=(t-.83)/.17000000000000004;g=clamp(g0+a*(m0+a*(b+a*c)))
    return g,u
maxdiff=max(abs(derive_g(z0*512.0+256)[0]-v[0]) for (x,z0,s),v in wind.items())
need(maxdiff<2e-15,('independent seed g bridge',maxdiff))
print('INDEPENDENT_G_33_PARENT_BRIDGE_MAX_DIFF',maxdiff,'phaseModel',phase)
rootrows=[]
for wz in range(-9480,-9463):
    g,u=derive_g(2*wz)
    for k in range(24):
        q,*_=toa(g,k);rootrows.append([wz,(2*wz),g.hex(),k,format(q,'.12f'),'INDEPENDENT_G_EXPECTED_NOT_JAVA'])
save('root-17-z-rows-24-local-phase-expected.tsv',['worldZ','modelZ','expected_g_hex','local_phase_slot','expected_TOA_W_m2','status'],rootrows)
seam_model=-phase;seam_world=seam_model/2;pair=[math.floor(seam_world),math.ceil(seam_world)]
seam=[]
for wz in pair:
    g,u=derive_g(2*wz);warm=toa(g,0)[0];cold=toa(g,12)[0]
    # counterfactual: do NOT adopt global opposite hemisphere seasons
    would=warm if u>=0 else cold
    seam.append((wz,g,u,warm,cold,would))
print('COUNTERFACTUAL_SIGNED_GLOBAL_SEASON_SEAM_NOT_CURRENT_JAVA',seam,'jump_W_m2',abs(seam[0][-1]-seam[1][-1]))

# Engineering choice: retain the existing source's *same* 257 x 24 raw
# qDay samples, and use its same latitude interpolation for the new TOA
# field; no second physical law. Independent direct/quad reference above
# distinguishes discretization error from floating formula error.
def frozen_reference_grid(i,k):
    g=i/256.0;phi=g*(math.pi/2);sinp=math.sin(phi);cosp=math.cos(phi)
    tanp=sinp/cosp if cosp>1e-8 else 1e8
    lam=(math.pi*2)*k/24.0;sd=math.sin(eps)*math.cos(lam);cd=math.sqrt(max(0,1-sd*sd))
    td=sd/max(1e-8,cd);h=math.acos(max(-1,min(1,-tanp*td)))
    return 433.2197550961391*(h*sinp*sd+cosp*cd*math.sin(h))
raw=[[frozen_reference_grid(i,k) for i in range(257)] for k in range(24)]
def interpolate(values,g):
    u=max(0,min(1,g))*256;i=int(u)
    if i>=256:return values[256]
    return values[i]+(values[i+1]-values[i])*(u-i)
gridmax=0
for k in range(24):
    for i in range(257):
        q,*_=toa(i/256,k);gridmax=max(gridmax,abs(q-raw[k][i]))
need(gridmax<2e-9,('direct vs legacy raw grid tolerance',gridmax))
new=[];largest=0
for (x,y,ss),v in sorted(wind.items()):
    if ss!=1:continue
    for k in range(24):
        g=v[0];q=interpolate(raw[k],g);direct,*_=toa(g,k)
        largest=max(largest,abs(q-direct))
        new.append([x,y,g.hex(),k,format(q,'.12f'),format(direct,'.12f'),format(q-direct,'.12f'),'FINITE_LEGACY_GRID_INTERPOLATION_DESIGN_ONLY'])
save('legacy-grid-33-parent-24-phase-expected.tsv',['parent_ix','parent_iz','old_actual_g_hex','local_phase_slot','expected_interpolated_TOA_W_m2','independent_direct_TOA_W_m2','grid_interpolation_difference_W_m2','status'],new)
rt=[];rootmax=0
for wz in range(-9480,-9463):
    g,u=derive_g(2*wz)
    for k in range(24):
        q=interpolate(raw[k],g);direct,*_=toa(g,k);rootmax=max(rootmax,abs(q-direct))
        rt.append([wz,g.hex(),k,format(q,'.12f'),format(direct,'.12f'),format(q-direct,'.12f'),'DESIGN_ONLY_EXPECTED_ROOT_G'])
save('legacy-grid-root-17-z-24-phase-expected.tsv',['worldZ','expected_g_hex','local_phase_slot','expected_interpolated_TOA_W_m2','independent_direct_TOA_W_m2','grid_interpolation_difference_W_m2','status'],rt)
print('LEGACY_RAW_GRID_SIZE_BYTES_24x257x8',24*257*8,'max analytic grid difference W_m2',gridmax,'33 parent interp max',largest,'17 root interp max',rootmax)
print('REFERENCE_SOLAR_81_SLOT0_6_12_18_INTERPOLATED',*[interpolate(raw[k],wind[(81,-38,1)][0]) for k in (0,6,12,18)])

print('DESIGN_ONLY_NOT_RUN_ACTUAL_LOCAL_T_P_Q_RH_WATER_RAIN_UNKNOWN')
