package tw.geo;

import java.util.*;
import tw.core.WorldKey;

/**
 * Pure geometric extraction from FluxDetail MacroTerrain source
 * SHA256 ceb69671ca7afe2f80280cbf34ddba1b5b7f5aec56be694fca4df394fc56adaf.
 * Preserves old weighted plate/cell and continental-coupling formulas, row
 * order, noise warp and smooth-distance arithmetic. Removes unrelated
 * plate velocities, mantle, climate, relief and old mutable cache/recursion.
 */
final class PlateGeometry {
    private PlateGeometry(){}
    static final double FINE_GRID=4000;
    private static final double FINE_JITTER=.90;
    private static final int FINE_SEARCH=5, FINE_COUNT=121, MAX_PLATES=24;
    static final double PLATE_GRID=8500,PLATE_JITTER=.85,PLATE_WEIGHT_MAX=1.15;
    private static final double MICRO_GRID=6000,MICRO_PROB=.10,MICRO_WEIGHT=-1500;
    private static final double WARP_A_AMP=2200,WARP_A_WL=9000,WARP_B_AMP=420,WARP_B_WL=2400,WARP_C_AMP=90,WARP_C_WL=640;
    private static final double E_CUT=4000,SOFT_D=500,SOFT_E=400;
    static final double PANGAEA_GRID=11500,PANGAEA_JITTER=.70,PANGAEA_R_MIN=.24,PANGAEA_R_MAX=.55,PANGAEA_EXIST=.92;
    private static final int PANGAEA_LOBES=2,AGG_CELL=3;
    static final double LOBE_KINK=-.45,LOBE_M_MIN=.2,AGG_PROB=.65,AGG_PULL=.30,AGG_MAX=.30,PANGAEA_TAPER_MAX=.75;
    private static final double PEN_PROB=.55,PEN_R_MIN=.35,PEN_R_MAX=.55,PEN_EL_MIN=.45,PEN_EL_MAX=.60;
    private static final double PANGAEA_LOBE_DIST_MIN=.6,PANGAEA_LOBE_DIST_MAX=1.1,PANGAEA_LOBE_R_MIN=.35,PANGAEA_LOBE_R_MAX=.70;
    static final double PANGAEA_SHAPE=.46,PANGAEA_SHAPE_WL=7000,PANGAEA_THRESHOLD=-.12,PANGAEA_CORE_FLOOR=-.95;
    static final double PANGAEA_FLOOR=-.75,SOFT_PANGAEA=.06,SEA_DEPTH=.32;
    private static final double SEA_PROB=.45,SEA_R_MIN=.24,SEA_R_MAX=.42;
    /** Conservative finite upper bound derived from candidate cutoff and
     * worst-case 121 soft contributors, not a geophysical threshold. */
    static final double MAX_E1=(2*E_CUT+SOFT_D+16+SOFT_D*(FINE_COUNT-1)/6)/2+SOFT_E/4;
    private static final double CONT_SPLIT_PROB=.25,CONT_ASSIGN_MARGIN=.08;
    private static final int MEMO_LIMIT=1024;
    record Geometry(Fine winner,double wx,double wz,double rawE1){
        long plateId(){return winner.plate.id;}boolean micro(){return winner.plate.micro;}
    }
    record Warped(double x,double z){}
    record Hard(Fine winner,double wx,double wz,double distance2){
        long plateId(){return winner.plate.id;}
    }
    private record Grid(long x,long z){}
    /** Exact two-long continent key identity shared by immutable stored keys
     * and a Scratch-owned query-only probe. Hash matches the original Grid;
     * neither signed high bits nor collisions encode key identity. */
    private static abstract sealed class ContinentKey permits StoredGrid,GridProbe {
        abstract long x();
        abstract long z();
        @Override public final int hashCode(){return 31*Long.hashCode(x())+Long.hashCode(z());}
        @Override public final boolean equals(Object other){
            return other instanceof ContinentKey k&&x()==k.x()&&z()==k.z();
        }
    }
    private static final class StoredGrid extends ContinentKey {
        private final long x,z;
        StoredGrid(long x,long z){this.x=x;this.z=z;}
        @Override long x(){return x;}
        @Override long z(){return z;}
    }
    private static final class GridProbe extends ContinentKey {
        private long x,z;
        void set(long x,long z){this.x=x;this.z=z;}
        @Override long x(){return x;}
        @Override long z(){return z;}
    }
    record Plate(long id,boolean micro,double cx,double cz,double weight){}
    record Fine(double x,double z,Plate plate){}
    record Lobe(double x,double z,double r,double cs,double sn,double el,double taper,double referenceRadius,
                double coreReach2,double pangReach2,double qMaxPang,int type){
        boolean sea(){return type==1;} boolean positive(){return type==0;}
    }
    record Core(double val,double x,double z,long sourceGx,long sourceGz){}
    /** Bounded per-call/batch memo of immutable deterministic objects.
     * On budget boundary clear only acceleration; no authoritative quantity
     * depends on retention or visitation order. Never escapes call scope. */
    static final class Scratch {
        final long seed;
        final Map<Grid,Fine> fine=new HashMap<>();
        // The map's key type excludes the mutable probe from all puts.
        final Map<StoredGrid,List<Lobe>> continent=new HashMap<>();
        private final GridProbe continentProbe=new GridProbe();
        final Map<Plate,PlateMotion.Record> motions=new HashMap<>();
        // Exactly one immutable site window; bounded independent of map
        // retention. Numeric work arrays never escape an owning invocation.
        final Fine[] window=new Fine[FINE_COUNT];
        long windowX,windowZ;boolean windowValid;
        // Lazy immutable data for precisely the current source window.
        List<Fine> pairFineSnapshot;
        RidgeAge.Field pairRidgeGeometry;
        List<Fine> pairTrackingGeometry;
        // One owner-confined shared hotspot mother-grid source-window slot.
        HotspotSource.Window hotspotWindow;
        MacroGrid4.Memo macroGrid;
        // Macro authority is owner-confined, unlike pure seed-only geometry.
        // Bind on the first legal macro request, even one bypassing its memo.
        private WorldKey macroGridOwner;
        void bindMacroGridOwner(WorldKey world){
            if(world.seed()!=seed||(macroGridOwner!=null&&!macroGridOwner.equals(world)))
                throw new IllegalArgumentException("macro world owner");
            if(macroGridOwner==null)macroGridOwner=world;
        }
        boolean ownsMacroGrid(WorldKey world){return world.equals(macroGridOwner);}
        VolcanicMemo volcanicMemo;
        final double[] q2=new double[FINE_COUNT],minimum=new double[FINE_COUNT],
                bD=new double[FINE_COUNT],bS=new double[FINE_COUNT],delta=new double[MAX_PLATES],
                dP=new double[MAX_PLATES],
                pairs=new double[MAX_PLATES*(MAX_PLATES-1)/2];
        final long[] ids=new long[FINE_COUNT];
        final int[] byPlate=new int[FINE_COUNT],slots=new int[FINE_COUNT];
        // One immutable candidate window, owned by this Scratch's seed and thread scope.
        ContinentalField.Plan continentalPlan;
        // Only the second drifted query entry in this same window enables
        // a bounded LRU bank. Stateless/first/changed-window and old-only API
        // retain original one-slot behavior. Mixed calls can share active bank.
        static final int DRIFT_PLAN_CAPACITY=32,DRIFT_PLAN_REF_BUDGET=192;
        ContinentalField.Plan[] driftPlans;
        int driftPlanCount,driftPlanRefs,driftedQueries;
        long continentalPlanBuilds,continentalPlanHits; // diagnostics only; never affect output
        Scratch(long seed){this.seed=seed;}
        void window(long gx0,long gz0){
            if(windowValid&&windowX==gx0&&windowZ==gz0)return;
            windowValid=false;pairFineSnapshot=null;pairRidgeGeometry=null;pairTrackingGeometry=null;
            driftPlans=null;driftPlanCount=0;driftPlanRefs=0;driftedQueries=0;int k=0;
            for(long gz=gz0-FINE_SEARCH;gz<=gz0+FINE_SEARCH;gz++)
                for(long gx=gx0-FINE_SEARCH;gx<=gx0+FINE_SEARCH;gx++)window[k++]=fine(gx,gz);
            windowX=gx0;windowZ=gz0;windowValid=true;
        }
        void beginDriftedQuery(){
            if(!windowValid)throw new IllegalStateException("unsettled drifted source");
            if(driftedQueries<2&&++driftedQueries==2){
                driftPlans=new ContinentalField.Plan[DRIFT_PLAN_CAPACITY];
                if(continentalPlan!=null&&continentalPlan.candidates().size()<=DRIFT_PLAN_REF_BUDGET){
                    driftPlans[0]=continentalPlan;driftPlanCount=1;driftPlanRefs=continentalPlan.candidates().size();
                }
            }
        }
        ContinentalField.Plan cachedPlan(long gx,long gz,int sx,int sz){
            if(matches(continentalPlan,gx,gz,sx,sz))return continentalPlan;
            if(driftPlans!=null)for(int i=0;i<driftPlanCount;i++){
                ContinentalField.Plan p=driftPlans[i];
                if(matches(p,gx,gz,sx,sz)){
                    System.arraycopy(driftPlans,0,driftPlans,1,i);driftPlans[0]=p;
                    return continentalPlan=p;
                }
            }
            return null;
        }
        private boolean matches(ContinentalField.Plan p,long gx,long gz,int sx,int sz){
            return p!=null&&p.seed()==seed&&p.gx()==gx&&p.gz()==gz&&p.subX()==sx&&p.subZ()==sz;
        }
        void rememberPlan(ContinentalField.Plan p){
            continentalPlan=p;
            if(driftPlans!=null){
                int refs=p.candidates().size();
                if(refs>DRIFT_PLAN_REF_BUDGET){
                    // Keep the original single current Plan only, not an
                    // extra collection of other plans beside an oversized one.
                    Arrays.fill(driftPlans,null);driftPlanCount=0;driftPlanRefs=0;return;
                }
                while(driftPlanCount>=DRIFT_PLAN_CAPACITY||driftPlanRefs+refs>DRIFT_PLAN_REF_BUDGET){
                    ContinentalField.Plan victim=driftPlans[--driftPlanCount];
                    driftPlanRefs-=victim.candidates().size();driftPlans[driftPlanCount]=null;
                }
                System.arraycopy(driftPlans,0,driftPlans,1,driftPlanCount);
                driftPlans[0]=p;driftPlanCount++;driftPlanRefs+=refs;
            }
        }
        List<Fine> pairFineSnapshot(){
            if(!windowValid)throw new IllegalStateException("unsettled source window");
            if(pairFineSnapshot==null)pairFineSnapshot=List.of(window);
            return pairFineSnapshot;
        }
        private boolean ownsFrame(InfluenceFrame f){
            return windowValid&&f.seed()==seed&&f.windowX()==windowX&&f.windowZ()==windowZ&&f.fineWindow()==pairFineSnapshot;
        }
        RidgeAge.Field pairRidge(InfluenceFrame f){
            if(!ownsFrame(f))return RidgeAge.build(this,f);
            if(pairRidgeGeometry!=null)return pairRidgeGeometry;
            RidgeAge.Field next=RidgeAge.build(this,f);
            // An incomplete/unknown source cannot become reusable authority.
            if(next.complete()&&next.unresolvedPlateIds().isEmpty())pairRidgeGeometry=next;
            return next;
        }
        List<Fine> pairTracking(InfluenceFrame f){
            if(!ownsFrame(f))return PairTracking.compact(f);
            if(pairTrackingGeometry==null)pairTrackingGeometry=PairTracking.compact(f);
            return pairTrackingGeometry;
        }
        Fine fine(long gx,long gz){
            Grid k=new Grid(gx,gz);Fine f=fine.get(k);if(f!=null)return f;
            f=fineSite(this,gx,gz);if(fine.size()>=MEMO_LIMIT)fine.clear();fine.put(k,f);return f;
        }
        List<Lobe> continent(long gx,long gz){
            continentProbe.set(gx,gz);List<Lobe> ls=continent.get(continentProbe);if(ls!=null)return ls;
            ls=continentSite(seed,gx,gz);if(continent.size()>=MEMO_LIMIT)continent.clear();
            // Use this invocation's original coordinates, never the probe's
            // fields: nested lookup or failure cannot change a stored key.
            continent.put(new StoredGrid(gx,gz),ls);return ls;
        }
    }
    /** Old mode5 hard membership and mode6 soft boundary proxy originate
     * from the same complete 11x11 site set, not two independent answers.
     * Old block-level pruning excludes no query candidate; here the small
     * bounded full set makes this proof visible and avoids mutable blocks. */
    static Warped warp(long seed,double x,double z){
        double wx=x+WARP_A_AMP*noise(seed^0xA0FA1L,x,z,WARP_A_WL,2)
                +WARP_B_AMP*noise(seed^0xA17E9L,x,z,WARP_B_WL,2)
                +WARP_C_AMP*noise(seed^0xA2C11L,x,z,WARP_C_WL,1);
        double wz=z+WARP_A_AMP*noise(seed^0xA1EB2L,x,z,WARP_A_WL,2)
                +WARP_B_AMP*noise(seed^0xA28EFL,x,z,WARP_B_WL,2)
                +WARP_C_AMP*noise(seed^0xA3D07L,x,z,WARP_C_WL,1);
        return new Warped(wx,wz);
    }
    /** One hard winner scan for both full geometry and hard-only contacts.
     * The contact solver does not consume any soft-distance field. */
    private static Hard scan(Scratch w,double x,double z,boolean distances){
        Warped warped=warp(w.seed,x,z);double wx=warped.x,wz=warped.z;
        long gx0=(long)Math.floor(wx/FINE_GRID),gz0=(long)Math.floor(wz/FINE_GRID);
        w.window(gx0,gz0);double dmin2=Double.MAX_VALUE;int imin=0;
        for(int k=0;k<FINE_COUNT;k++){
            Fine f=w.window[k];double dx=wx-f.x,dz=wz-f.z,d2=dx*dx+dz*dz;
            if(d2<dmin2){dmin2=d2;imin=k;}
            if(distances)w.q2[k]=d2;
        }
        return new Hard(w.window[imin],wx,wz,dmin2);
    }
    static Hard hardAt(Scratch w,double x,double z){return scan(w,x,z,false);}
    private static int prepareCandidateDistances(Scratch w,Hard h){
        // Same stable first occurrence plate order, without allocating
        // a boxed LinkedHashMap for every sample. Fixed 121-site maximum.
        int n=0;
        for(int k=0;k<FINE_COUNT;k++){
            long id=w.window[k].plate.id;int b=0;
            while(b<n&&w.ids[b]!=id)b++;
            if(b==n){w.ids[n++]=id;w.minimum[b]=Double.MAX_VALUE;}
            w.byPlate[k]=b;double d2=w.q2[k];if(d2<w.minimum[b])w.minimum[b]=d2;
        }
        double dminHard=Math.sqrt(h.distance2),lim=dminHard+2*E_CUT+SOFT_D+16.0;
        int m=0;
        for(int b=0;b<n;b++){
            w.bS[b]=0;w.slots[b]=-1;
            double bd=Math.sqrt(w.minimum[b]);w.bD[b]=bd;
            if(bd<lim){
                if(m>=MAX_PLATES)throw new ArithmeticException("plate candidate budget exceeded");
                w.slots[b]=m++;
            }
        }
        if(m==1){w.delta[0]=0.0;return m;}
        if(m<1)throw new ArithmeticException("missing nearest plate");
        double softLim=dminHard+SOFT_D,sAll=0;
        for(int k=0;k<FINE_COUNT;k++){
            int b=w.byPlate[k];double d=Math.sqrt(w.q2[k]);
            if(d<softLim)sAll+=softTerm(d-dminHard,SOFT_D);
            if(w.slots[b]>=0){double t=d-w.bD[b];if(t<SOFT_D)w.bS[b]+=softTerm(t,SOFT_D);}
        }
        double dmin=softMinFinish(dminHard,sAll,SOFT_D);
        for(int b=0;b<n;b++)if(w.slots[b]>=0){
            int a=w.slots[b];
            w.dP[a]=softMinFinish(w.bD[b],w.bS[b],SOFT_D);
            w.delta[a]=(w.dP[a]-dmin)*.5;
        }
        return m;
    }
    /** Both old soft geometry and the new pre-pair path consume exactly
     * the same row-major candidate distances. Old geometry allocates no
     * new frame and only computes its own pair distance proxy. */
    static Geometry at(Scratch w,double x,double z){
        Hard h=scan(w,x,z,true);int m=prepareCandidateDistances(w,h);
        return new Geometry(h.winner,h.wx,h.wz,pairDistances(w,m));
    }
    /** One row-major soft pair distance calculation used by both stages. */
    private static double pairDistances(Scratch w,int m){
        if(m==1)return Double.MAX_VALUE;
        int np=0;double e1=Double.MAX_VALUE;
        for(int a=0;a<m;a++)for(int b=a+1;b<m;b++){
            double e=softMax(w.delta[a],w.delta[b],SOFT_E);w.pairs[np++]=e;if(e<e1)e1=e;
        }
        double se=0;for(int i=0;i<np;i++)se+=softTerm(w.pairs[i]-e1,SOFT_E);
        e1=Math.max(0,softMinFinish(e1,se,SOFT_E));
        return e1;
    }
    record PlateDelta(Plate plate,double deltaModel){}
    record CandidateFrame(Hard hard,List<PlateDelta> candidates){
        CandidateFrame{ candidates=List.copyOf(candidates); }
    }
    /** Immutable new-query frame; no stored Scratch arrays escape and no
     * second plate-distance authority. Copy first observed plate per group,
     * before any caller performs nested continental/motion queries. */
    static CandidateFrame candidateFrame(Scratch w,double x,double z){
        Hard h=scan(w,x,z,true);int m=prepareCandidateDistances(w,h);
        Plate[] plate=new Plate[m];
        for(int k=0;k<FINE_COUNT;k++){
            int a=w.slots[w.byPlate[k]];if(a>=0&&plate[a]==null)plate[a]=w.window[k].plate;
        }
        var controls=new ArrayList<PlateDelta>(m);
        for(int a=0;a<m;a++){if(plate[a]==null)throw new ArithmeticException("missing candidate plate");controls.add(new PlateDelta(plate[a],w.delta[a]));}
        return new CandidateFrame(h,controls);
    }
    /** Explicitly separate soft influence geometry from certified hard contacts.
     * No gradient is fabricated for the legacy single-plate early return. */
    record PlateInfluence(Plate plate,double dPModel,double deltaModel,double gxProxy,double gzProxy){}
    record PairDistance(int a,int b,double eModel){}
    record InfluenceFrame(long seed,CandidateFrame background,List<PlateInfluence> influences,List<PairDistance> pairs,
                          OptionalDouble softE1Model,List<Fine> fineWindow,long windowX,long windowZ){
        InfluenceFrame{influences=List.copyOf(influences);pairs=List.copyOf(pairs);fineWindow=List.copyOf(fineWindow);}
    }
    static InfluenceFrame influenceFrame(Scratch w,double x,double z){
        CandidateFrame frame=candidateFrame(w,x,z);
        int m=frame.candidates().size();
        // Immutable window references are shared with the one existing fine source;
        // copy before any nested query can move the Scratch window.
        var fine=w.pairFineSnapshot();
        if(m==1)return new InfluenceFrame(w.seed,frame,List.of(),List.of(),OptionalDouble.empty(),fine,w.windowX,w.windowZ);
        double[] gx=new double[m],gz=new double[m],gw=new double[m];
        double wx=frame.hard().wx(),wz=frame.hard().wz();
        for(int k=0;k<FINE_COUNT;k++){
            int b=w.byPlate[k],a=w.slots[b];
            if(a<0)continue;
            double bd=w.bD[b],bl=bd+3000.0+1.0;
            // Same legacy distance support. A site discarded by old block
            // boxing cannot lie within bl (box distance <= point distance).
            if(w.q2[k]>=bl*bl)continue;
            double dk=Math.sqrt(w.q2[k]),dd=Math.max(0,dk-w.dP[a]);
            if(dd>=3000.0)continue;
            double t=1-dd/3000.0,q=t*t*t,inv=q/Math.sqrt(dk*dk+700.0*700.0);
            gx[a]+=inv*(wx-w.window[k].x);
            gz[a]+=inv*(wz-w.window[k].z);
            gw[a]+=q;
        }
        var controls=new ArrayList<PlateInfluence>(m);
        for(int a=0;a<m;a++){
            if(gw[a]>0){gx[a]/=gw[a];gz[a]/=gw[a];}
            controls.add(new PlateInfluence(frame.candidates().get(a).plate(),w.dP[a],w.delta[a],gx[a],gz[a]));
        }
        double e1=pairDistances(w,m);int pi=0;
        var pairs=new ArrayList<PairDistance>(m*(m-1)/2);
        for(int a=0;a<m;a++)for(int b=a+1;b<m;b++)pairs.add(new PairDistance(a,b,w.pairs[pi++]));
        return new InfluenceFrame(w.seed,frame,controls,pairs,OptionalDouble.of(e1),fine,w.windowX,w.windowZ);
    }
    private static Fine fineSite(Scratch w,long gx,long gz){
        long seed=w.seed,key=mix(mix(seed^0xF1E5L,gx),gz);
        double x=(gx+.5+FINE_JITTER*(hash01(seed,key,1)-.5))*FINE_GRID;
        double z=(gz+.5+FINE_JITTER*(hash01(seed,key,2)-.5))*FINE_GRID;
        double ax=x,az=z;
        double shape=PANGAEA_SHAPE*perlinFbm(seed^0x9A27L,x,z,PANGAEA_SHAPE_WL,3);
        Core core=pangaeaCore(w,x,z);
        // An unsplit continental payload follows its own dominant core plate.
        if(core!=null&&core.val+shape-PANGAEA_THRESHOLD>-CONT_ASSIGN_MARGIN
                &&hash01(seed,mix(Double.doubleToLongBits(core.x),Double.doubleToLongBits(core.z)),77)>=CONT_SPLIT_PROB){
            ax=core.x;az=core.z;
        }
        return new Fine(x,z,assignPlate(seed,ax,az));
    }
    static Plate assignPlate(long seed,double x,double z){
        double best=Double.MAX_VALUE;long bid=0;boolean micro=false;double bcx=0,bcz=0,bw=0;
        long gx0=(long)Math.floor(x/PLATE_GRID),gz0=(long)Math.floor(z/PLATE_GRID);
        for(long gz=gz0-2;gz<=gz0+2;gz++)for(long gx=gx0-2;gx<=gx0+2;gx++){
            long id=mix(mix(seed^0x91A7EL,gx),gz);
            double cx=(gx+.5+PLATE_JITTER*(hash01(seed,id,11)-.5))*PLATE_GRID;
            double cz=(gz+.5+PLATE_JITTER*(hash01(seed,id,12)-.5))*PLATE_GRID;
            double u=hash01(seed,id,13),wt=PLATE_WEIGHT_MAX*PLATE_GRID*u*u*u;
            double c=Math.sqrt((x-cx)*(x-cx)+(z-cz)*(z-cz))-wt;
            if(c<best){best=c;bid=id;micro=false;bcx=cx;bcz=cz;bw=wt;}
        }
        long mx0=(long)Math.floor(x/MICRO_GRID),mz0=(long)Math.floor(z/MICRO_GRID);
        for(long gz=mz0-1;gz<=mz0+1;gz++)for(long gx=mx0-1;gx<=mx0+1;gx++){
            long id=mix(mix(seed^0x3C40EL,gx),gz);
            if(hash01(seed,id,10)>=MICRO_PROB)continue;
            double cx=(gx+.5+.8*(hash01(seed,id,11)-.5))*MICRO_GRID;
            double cz=(gz+.5+.8*(hash01(seed,id,12)-.5))*MICRO_GRID;
            double c=Math.sqrt((x-cx)*(x-cx)+(z-cz)*(z-cz))-MICRO_WEIGHT;
            if(c<best){best=c;bid=id;micro=true;bcx=cx;bcz=cz;bw=0;}
        }
        return new Plate(bid,micro,bcx,bcz,bw);
    }
    /** Positive land lobes supply both old core assignment and PR motion.
     * Negative sea and detached submerged micro lobes share the mother grid.
     * Special lobes do not participate in the hard core. */
    private static List<Lobe> continentSite(long seed,long gx,long gz){
        long id=mix(gx*0x2545F4914F6CDD1DL,gz^0x9A26EAL);
        if(hash01(seed,id,6)>=PANGAEA_EXIST)return List.of();
        double sx=(gx+.5+PANGAEA_JITTER*(hash01(seed,id,1)-.5))*PANGAEA_GRID;
        double sz=(gz+.5+PANGAEA_JITTER*(hash01(seed,id,2)-.5))*PANGAEA_GRID;
        long cgx=Math.floorDiv(gx,AGG_CELL),cgz=Math.floorDiv(gz,AGG_CELL),cid=mix(mix(seed^0xA66C1L,cgx),cgz);
        if(hash01(seed,cid,1)<AGG_PROB){
            double ccx=(cgx+.25+.5*hash01(seed,cid,2))*AGG_CELL*PANGAEA_GRID;
            double ccz=(cgz+.25+.5*hash01(seed,cid,3))*AGG_CELL*PANGAEA_GRID;
            double ddx=AGG_PULL*(ccx-sx),ddz=AGG_PULL*(ccz-sz);
            double dl=Math.sqrt(ddx*ddx+ddz*ddz),lim=AGG_MAX*PANGAEA_GRID;
            if(dl>lim){ddx*=lim/dl;ddz*=lim/dl;}
            sx+=ddx;sz+=ddz;
        }
        double ur=hash01(seed,id,3),r=lerp(PANGAEA_R_MIN,PANGAEA_R_MAX,ur*ur)*PANGAEA_GRID;
        ArrayList<Lobe> ls=new ArrayList<>(5);
        for(int l=0;l<=PANGAEA_LOBES;l++){
            double lx=sx,lz=sz,lr=r;
            if(l>0){
                double la=2*Math.PI*hash01(seed,id,50+l);
                double ld=lerp(PANGAEA_LOBE_DIST_MIN,PANGAEA_LOBE_DIST_MAX,hash01(seed,id,60+l))*r;
                lx+=ld*StrictMath.cos(la);lz+=ld*StrictMath.sin(la);
                lr=lerp(PANGAEA_LOBE_R_MIN,PANGAEA_LOBE_R_MAX,hash01(seed,id,70+l))*r;
            }
            double ang=2*Math.PI*hash01(seed,id,4+10*l),el=lerp(.6,1.0,hash01(seed,id,5+10*l));
            double tk=PANGAEA_TAPER_MAX*hash01(seed,id,8+10*l);
            ls.add(lobe(lx,lz,lr,StrictMath.cos(ang),StrictMath.sin(ang),el,tk,r,0));
        }
        for(int pn=0;pn<2;pn++){
            if(hash01(seed,id,90+pn)>=PEN_PROB)continue;
            double pa=2*Math.PI*hash01(seed,id,92+pn);
            double pr=lerp(PEN_R_MIN,PEN_R_MAX,hash01(seed,id,94+pn))*r;
            double pel=lerp(PEN_EL_MIN,PEN_EL_MAX,hash01(seed,id,96+pn));
            double len=pr/pel,off=lerp(.70,.95,hash01(seed,id,98+pn))*r;
            double cx=sx+(off+.55*len)*StrictMath.cos(pa),cz=sz+(off+.55*len)*StrictMath.sin(pa);
            double ang=pa+.6*(hash01(seed,id,100+pn)-.5);
            ls.add(lobe(cx,cz,pr,StrictMath.cos(ang),StrictMath.sin(ang),pel,.55,r,0));
        }
        if(hash01(seed,id,110)<SEA_PROB){
            double qa=2*Math.PI*hash01(seed,id,111),qd=lerp(.45,.95,hash01(seed,id,112))*r;
            double qr=lerp(SEA_R_MIN,SEA_R_MAX,hash01(seed,id,113))*r;
            double qang=2*Math.PI*hash01(seed,id,114),qel=lerp(.55,1.0,hash01(seed,id,115));
            ls.add(lobe(sx+qd*StrictMath.cos(qa),sz+qd*StrictMath.sin(qa),qr,
                    StrictMath.cos(qang),StrictMath.sin(qang),qel,0,r,1));
        }
        if(hash01(seed,id,120)<.48){
            double ma=2.0*Math.PI*hash01(seed,id,121),mr=lerp(.24,.42,hash01(seed,id,122))*r;
            double mel=lerp(.48,.76,hash01(seed,id,123)),md=lerp(1.58,2.05,hash01(seed,id,124))*r;
            double mang=ma+.5*Math.PI+.45*(hash01(seed,id,125)-.5);
            ls.add(lobe(sx+md*StrictMath.cos(ma),sz+md*StrictMath.sin(ma),mr,
                    StrictMath.cos(mang),StrictMath.sin(mang),mel,0,r,2));
        }
        return List.copyOf(ls);
    }
    private static Lobe lobe(double x,double z,double lr,double cs,double sn,double el,double tk,double rref,int type){
        double perpScale=1.0/(el*(1.0+tk)),qf=Math.min(el,perpScale);
        double mm=lr*el*(1.0-tk)/rref;
        double mMin=Math.sqrt(mm*mm+LOBE_M_MIN*LOBE_M_MIN);
        double qMaxCore=type!=0?0.0:1.0-LOBE_KINK/mMin+(LOBE_KINK-PANGAEA_CORE_FLOOR);
        double reachCore=qMaxCore*lr/qf;
        double qMaxPang=type!=0?1.0:1.0-LOBE_KINK/mMin+(LOBE_KINK-PANGAEA_FLOOR+SOFT_PANGAEA);
        double reachPang=qMaxPang*lr/qf;
        return new Lobe(x,z,lr,cs,sn,el,tk,rref,reachCore*reachCore*1.000002,reachPang*reachPang,qMaxPang,type);
    }
    static Core pangaeaCore(Scratch w,double x,double z){
        long gx0=(long)Math.floor(x/PANGAEA_GRID),gz0=(long)Math.floor(z/PANGAEA_GRID);
        double best=PANGAEA_CORE_FLOOR,bestCx=0,bestCz=0;boolean found=false;long bestGx=0,bestGz=0;
        for(long gz=gz0-4;gz<=gz0+4;gz++)for(long gx=gx0-4;gx<=gx0+4;gx++){
            List<Lobe> ls=w.continent(gx,gz);
            for(Lobe l:ls){
                if(!l.positive())continue;
                double dx=x-l.x,dz=z-l.z;if(dx*dx+dz*dz>=l.coreReach2)continue;
                double val=lobeVal(dx,dz,l.r,l.cs,l.sn,l.el,l.taper,l.referenceRadius);
                if(val>best){best=val;bestCx=ls.getFirst().x;bestCz=ls.getFirst().z;bestGx=gx;bestGz=gz;found=true;}
            }
        }
        return found?new Core(best,bestCx,bestCz,bestGx,bestGz):null;
    }
    /** Minimum distance to any third station in same finite complete
     * neighborhood; A/B identities include exact cell coordinates. */
    static double nearestOther(Scratch w,Warped at,Fine a,Fine b){
        long gx0=(long)Math.floor(at.x/FINE_GRID),gz0=(long)Math.floor(at.z/FINE_GRID);
        w.window(gx0,gz0);double best=Double.MAX_VALUE;
        for(Fine f:w.window){
            if(f.equals(a)||f.equals(b))continue;
            double dx=at.x-f.x,dz=at.z-f.z,d2=dx*dx+dz*dz;if(d2<best)best=d2;
        }
        return Math.sqrt(best);
    }
    private static double lobeVal(double dx,double dz,double r,double cs,double sn,double el,double tk,double rref){
        double proj=dx*cs+dz*sn,perp=-dx*sn+dz*cs,u=proj*el,wf=1;
        if(tk>0){double t=u/r;wf=1-tk*t/Math.sqrt(1+t*t);}
        double v=perp/(el*wf),q=Math.sqrt(u*u+v*v)/r;
        double m0=r*el*wf/rref,m=Math.sqrt(m0*m0+LOBE_M_MIN*LOBE_M_MIN),val=m*(1-q);
        if(q<1){double u1=1-q;val+=(1-m)*smoothstep(.35,.6,m)*u1*u1*u1;}
        if(val<LOBE_KINK)val=LOBE_KINK-(q-(1-LOBE_KINK/m));return val;
    }
    // Exact old bounded geometry/hash/interpolation primitives.
    static double softTerm(double t,double k){if(t>=k)return 0;double u=1-Math.max(0,t)/k;return u*u*u;}
    static double softMinFinish(double hardMin,double sum,double k){return hardMin-k*(Math.max(1,sum)-1)/6;}
    static double softMax(double a,double b,double k){double h=Math.max(k-Math.abs(a-b),0)/k;return Math.max(a,b)+h*h*k*.25;}
    static double smoothstep(double a,double b,double t){double x=clamp01((t-a)/(b-a));return x*x*(3.0-2.0*x);}
    static double clamp01(double v){return v<0.0?0.0:Math.min(1.0,v);}
    static double lerp(double a,double b,double t){return a+(b-a)*t;}
    private static double quintic(double t){return t*t*t*(t*(t*6-15)+10);}
    static long mix(long a,long b){long h=a*0x9E3779B97F4A7C15L+b;h^=h>>>30;h*=0xBF58476D1CE4E5B9L;h^=h>>>27;h*=0x94D049BB133111EBL;return h^(h>>>31);}
    static double hash01(long seed,long a,long b){long h=mix(mix(seed,a),b);return(h>>>11)*(1.0/(1L<<53));}
    private static double lat01(long os,long ix,long iz){return(mix(os,ix*0x9E3779B97F4A7C15L^iz)>>>11)*(1.0/(1L<<53));}
    static double noise(long seed,double x,double z,double baseWavelength,int octaves){
        double sum=0,amp=1,norm=0,invWl=1.0/baseWavelength;
        for(int o=0;o<octaves;o++){sum+=amp*noise1Inv(mix(seed,7777L+o),x,z,invWl);norm+=amp;amp*=.55;invWl*=2.0;}
        return sum/norm;
    }
    static double noise1(long os,double x,double z,double wl){return noise1Inv(os,x,z,1.0/wl);}
    private static double noise1Inv(long os,double x,double z,double invWl){
        double xw=x*invWl,zw=z*invWl,gx=Math.floor(xw),gz=Math.floor(zw);
        double fx=quintic(xw-gx),fz=quintic(zw-gz);long ix=(long)gx,iz=(long)gz;
        double v00=lat01(os,ix,iz),v10=lat01(os,ix+1,iz),v01=lat01(os,ix,iz+1),v11=lat01(os,ix+1,iz+1);
        return lerp(lerp(v00,v10,fx),lerp(v01,v11,fx),fz)*2.0-1.0;
    }
    private static final double[] GX=new double[16],GZ=new double[16];
    static{for(int i=0;i<16;i++){double a=2*Math.PI*(i+.5)/16;GX[i]=StrictMath.cos(a);GZ[i]=StrictMath.sin(a);}}
    private static double grad(long os,long ix,long iz,double dx,double dz){int g=(int)(mix(os,ix*0x9E3779B97F4A7C15L^iz)>>>60);return GX[g]*dx+GZ[g]*dz;}
    static double perlin(long os,double x,double z,double wl){return perlinInv(os,x,z,1.0/wl);}
    private static double perlinInv(long os,double x,double z,double invWl){
        double px=x*invWl,pz=z*invWl,gx=Math.floor(px),gz=Math.floor(pz),fx=px-gx,fz=pz-gz;
        long ix=(long)gx,iz=(long)gz;
        double n00=grad(os,ix,iz,fx,fz),n10=grad(os,ix+1,iz,fx-1,fz),n01=grad(os,ix,iz+1,fx,fz-1),n11=grad(os,ix+1,iz+1,fx-1,fz-1);
        double u=quintic(fx),v=quintic(fz);return lerp(lerp(n00,n10,u),lerp(n01,n11,u),v)*1.42;
    }
    /** Original unnormalised geometric variation, distinct from normalised FBM. */
    static double perlinFbmP(long seed,double x,double z,double wl,int octaves,double persist){
        double sum=0,amp=1,invWl=1.0/wl;
        for(int o=0;o<octaves;o++){sum+=amp*perlinInv(mix(seed,9191L+o),x,z,invWl);amp*=persist;invWl*=2.0;}
        return sum;
    }
    static double perlinFbm(long seed,double x,double z,double wl,int octaves){
        double sum=0,amp=1,norm=0,invWl=1.0/wl;
        for(int o=0;o<octaves;o++){sum+=amp*perlinInv(mix(seed,9191L+o),x,z,invWl);norm+=amp;amp*=.5;invWl*=2.0;}
        return sum/norm;
    }
}
