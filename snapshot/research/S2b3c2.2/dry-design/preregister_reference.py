#!/usr/bin/env python3
"""Pre-registered mathematical *design expectation* only, not a TW model implementation.
Requires verified S2b3c1 package. Derives coordinates from frozen actual Air rows.
No Java or production code invoked. No observation or actual air state is produced.
"""
from decimal import Decimal as D, localcontext
from pathlib import Path
from collections import Counter
import sys, csv, hashlib, zipfile
if len(sys.argv)!=3:
    raise SystemExit("usage: python preregister_reference.py <frozen Air zip> <new output directory>")
src=Path(sys.argv[1]);out=Path(sys.argv[2])
def check(x,m):
    if not x:raise SystemExit("FAIL "+str(m))
def sha(b):return hashlib.sha256(b).hexdigest()
check(sha(src.read_bytes())=="ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6","frozen Air SHA")
z=zipfile.ZipFile(src);check(z.testzip() is None,"CRC")
digest="f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e"
raw=z.read("raw-by-sha/"+digest);check(sha(raw)==digest,"actual Air source")
rows=[r.split('\t') for r in raw.decode().splitlines()]
a=[r for r in rows if r[0]=='AIR_SCENE']
check(len(a)==1492,"source scenes")
# Standard Earth reference constants, adopted only as stated dry constant-g
# effective-metre test assumptions. Physically actual climate is not inferred.
# R* / M mean molecular dry standard value, not an extra weather parameter.
Tb=D("288.15");Pb=D("101325");g=D("9.80665");Rstar=D("8314.32");M=D("28.9644")
lapse=D("0.0065")
def ref(h,mode,T=Tb,P=Pb):
    # Both constant dry layers have analytic hydrostatic solution.
    with localcontext() as c:
        c.prec=100
        R=Rstar/M
        if mode=="ISO":
            return T,P*(-g*h/(R*T)).exp()
        t=T-lapse*h
        check(t>0,"temperature domain")
        return t,P*((g/(R*lapse))*(t/T).ln()).exp()
def exact(s):
    return D.from_float(float.fromhex(s))
def fmt(d):return format(d,'.24f')
def make_tsv(name,header,data):
    p=out/name
    with p.open('w',newline='') as f:
        w=csv.writer(f,delimiter='\t',lineterminator='\n');w.writerow(header);w.writerows(data)
    print(name,len(data),sha(p.read_bytes()))
out.mkdir(parents=True,exist_ok=True)
table=[];counts=Counter();errors=[];deltas=[]
for r in a:
    check(r[12]=="UNKNOWN" and r[13:16]==["NA"]*3 and r[-4:]==["UNKNOWN"]*4,"actual all unknown")
    mode=r[8]
    for model in ("ISO","LINEAR_6P5K_PER_KM"):
        if mode=="CONDITIONAL_MARINE_HEAD":
            with localcontext() as c:
                c.prec=100
                sc=exact(r[6]);off=exact(r[7]);dy=(exact(r[11])-exact(r[10]))*sc
            check(r[9]=="42:-19" and abs(dy-off)/off<=D("1e-9") and dy>0,"genuine conditional location")
            t,p=ref(dy,model)
            table.append([r[1],r[2],r[3],r[4],r[6],r[7],r[9],r[10],r[11],model,
                "CONDITIONAL_DRY_REFERENCE_EXPECTATION_NOT_RUN",fmt(dy),fmt(t),fmt(p),"UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN"])
            counts[(model,"conditional")]+=1
            errors.append(abs(dy-off));deltas.append(dy)
        else:
            check(r[9:12]==["NA"]*3,"unresolved upstream")
            table.append([r[1],r[2],r[3],r[4],r[6],r[7],"NA","NA","NA",model,
                "UNRESOLVED_EXPECTATION_NOT_RUN","NA","NA","NA","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN"])
            counts[(model,"unresolved")]+=1
make_tsv("fixed-actual-position-conditional-expectations.tsv",
 ["identity","worldX","worldZ","role","effective_m_per_block_hex","requested_offset_m_hex","conditional_root","surface_worldY_hex","air_worldY_hex","model","status","represented_dz_m","conditional_T_K","conditional_p_Pa","actual_T","actual_p","actual_q","actual_RH","actual_rain"],table)
print("counts",sorted(counts.items()),"max_abs_offset_error_m",max(errors),"represented_delta_min_max",min(deltas),max(deltas))
# Higher/lower altitudes are explicit scalar controls only, not actual Air refs.
levels=[]
for h in map(D,("0","2","80","1000","1760","2400","3300","5000")):
    isoT,isoP=ref(h,"ISO");linT,linP=ref(h,"LINEAR_6P5K_PER_KM")
    check((h==0)==(linP==Pb) and isoP<=Pb and linP<=isoP and linT<=isoT,"analytical monotonic reference")
    levels.append([str(h),fmt(isoT),fmt(isoP),fmt(linT),fmt(linP),fmt(isoP-linP),"DESIGN_CONTROL_NOT_RUN"])
make_tsv("standard-reference-level-controls.tsv",["effective_height_m","iso_T_K","iso_p_Pa","linear_T_K","linear_p_Pa","iso_minus_linear_p_Pa","status"],levels)
# V1.8 relative mountain dimensions as sensitivity only. No actual mountains
# measured here and no altitude scale decision or climate/snow prediction.
sens=[]
for relief in (80,100,150):
    for s in (1,12,16,22):
        h=D(relief*s);T,P=ref(h,"LINEAR_6P5K_PER_KM")
        sens.append([relief,s,str(h),str(Tb-T),fmt(P),"SCALAR_SENSITIVITY_NOT_TW_CLIMATE"])
make_tsv("relief-scale-sensitivity.tsv",["hypothetical_relief_blocks","effective_m_per_block","hypothetical_height_m","reference_lapse_cooling_K","reference_p_Pa","status"],sens)
for h in (D("2"),D("1000"),D("2400"),D("3300")):
    it,ip=ref(h,"ISO");lt,lp=ref(h,"LINEAR_6P5K_PER_KM")
    print("REF",h,"ISO",fmt(it),fmt(ip),"LINEAR",fmt(lt),fmt(lp))
print("S2B3C2_PRE_REGISTERED_DESIGN_NOT_RUN; NO_ACTUAL_AIR_T_P_Q_RH_RAIN")
