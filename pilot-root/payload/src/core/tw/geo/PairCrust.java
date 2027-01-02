package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** The legacy soft pair correction of the drifted crust proxy. No hard
 * boundary certification, physical thickness, relief or late hot-spot fields. */
public final class PairCrust {
    private PairCrust(){}
    /** Legacy ocean gating proxies, not altitude or an actual ridge. The
     * axis is the original unnormalised double-angle weighted accumulator. */
    record OceanSupport(double ridge,double trench,double backArcW,double axisC,double axisS,double axisN){
        static final OceanSupport ZERO=new OceanSupport(0,0,0,0,0,0);
    }
    public static final String STAGE="SOFT_PAIR_CRUST";
    public static final String VERSION="fluxdetail-pair-crust-v1";
    public enum Status {NOT_APPLIED_SINGLE_PLATE,RESOLVED,UNRESOLVED_PREPAIR,UNRESOLVED_PAIR_DEPENDENCY}
    public record PairTerm(long plateA,long plateB,double eModel,double fade,double weight,
            double normalXProxy,double normalZProxy,double convergenceProxy,double shearProxy,double sideModel,
            double collisionUsedAProxy,double collisionUsedBProxy,double doubleArcShiftAProxy,double doubleArcShiftBProxy,
            double doubleArcProxy,double andesProxy,double oceanMiscProxy,double signedProxy){
        public PairTerm{
            if(plateA>=plateB||eModel<0||eModel>=4000||fade<=0||fade>1||weight<1e-5
                ||shearProxy<0||collisionUsedAProxy<0||collisionUsedBProxy<0
                ||doubleArcShiftAProxy<0||doubleArcShiftAProxy>1||doubleArcShiftBProxy<0||doubleArcShiftBProxy>1)
                throw new IllegalArgumentException("pair term shape");
            for(double v:new double[]{eModel,fade,weight,normalXProxy,normalZProxy,convergenceProxy,shearProxy,sideModel,
               collisionUsedAProxy,collisionUsedBProxy,doubleArcShiftAProxy,doubleArcShiftBProxy,doubleArcProxy,andesProxy,oceanMiscProxy,signedProxy})
                if(!Double.isFinite(v))throw new IllegalArgumentException("nonfinite pair term");
            double sum=0;sum+=doubleArcProxy;sum+=andesProxy;sum+=oceanMiscProxy;
            if(Double.doubleToRawLongBits(sum)!=Double.doubleToRawLongBits(signedProxy))throw new IllegalArgumentException("pair subtotal mismatch");
        }
    }
    /** Privately constructed, exact query lineage via the authoritative prepair. */
    public static final class Sample {
        private final CrustBackground.Sample background;private final Status status;
        private final OptionalDouble raw,corrected;private final double denominatorWeight;
        private final List<PairTerm> terms;
        private Sample(CrustBackground.Sample bg,Status status,OptionalDouble raw,OptionalDouble corrected,double weight,List<PairTerm> terms){
            this.background=bg;this.status=status;this.raw=raw;this.corrected=corrected;this.denominatorWeight=weight;this.terms=List.copyOf(terms);
        }
        public CrustBackground.Sample background(){return background;}public WorldKey world(){return background.world();}
        public Point position(){return background.position();}public String sourceStage(){return STAGE;}
        public String sourceVersion(){return VERSION;}public Status status(){return status;}
        public OptionalDouble rawCorrectionProxy(){return raw;}public OptionalDouble correctedCrustProxy(){return corrected;}
        public double denominatorWeight(){return denominatorWeight;}public List<PairTerm> evaluatedTerms(){return terms;}
        @Override public boolean equals(Object o){return o instanceof Sample s&&background.equals(s.background)&&status==s.status&&raw.equals(s.raw)&&corrected.equals(s.corrected)&&Double.doubleToLongBits(denominatorWeight)==Double.doubleToLongBits(s.denominatorWeight)&&terms.equals(s.terms);}
        @Override public int hashCode(){return Objects.hash(background,status,raw,corrected,denominatorWeight,terms);}
    }
    private record State(PlateInfluence geometry,PlateMotion.Record motion,PlateMotion.Vector v,double raw,double c,double core){}
    private record Weighted(PairDistance geometry,double fade,double weight){}
    private record Overlap(double a,double b){}
    private record Arc(double pc,double shiftA,double shiftB){}
    private static final class Unresolved extends RuntimeException {}
    private static final class Evaluation{
        final Scratch w;final InfluenceFrame frame;final CrustBackground.Evidence bg;
        final long seed;final double wx,wz,coast;
        final SupportAccumulator support;
        final State[] states;RidgeAge.Field ridge;List<Fine> tracking;
        Evaluation(Scratch w,InfluenceFrame f,CrustBackground.Evidence bg,SupportAccumulator support){
            this.support=support;this.w=w;this.frame=f;this.bg=bg;seed=w.seed;wx=f.background().hard().wx();wz=f.background().hard().wz();coast=bg.frame().coastShapeProxy();
            states=new State[f.influences().size()];
        }
        State state(int i){
            State out=states[i];if(out!=null)return out;
            var g=frame.influences().get(i);var motion=PlateMotion.at(w,g.plate());
            if(!motion.known())throw new Unresolved();
            var v=PlateMotion.velocity(motion,wx,wz);
            var supplied=bg.contributions().get(i).source();
            double raw,crust;
            if(supplied.isPresent()){
                var s=supplied.orElseThrow();raw=s.shiftedCoreProxy();crust=s.crustProxy();
            }else{raw=raw(v,wx,wz);crust=smoothstep(-.16,.16,raw+coast);}
            return states[i]=new State(g,motion,v,raw,smoothstep(.2,.75,crust),clamp01(raw));
        }
        double raw(PlateMotion.Vector v,double x,double z){
            return ContinentalField.evaluate(w,x-1500*v.x(),z-1500*v.z(),false).scalar()-PANGAEA_THRESHOLD;
        }
        double fraction(State s,double x,double z,double shape){return fraction(raw(s.v,x,z),shape);}
        double fraction(double raw,double shape){return smoothstep(.20,.75,smoothstep(-.16,.16,raw+shape));}
        double age(State s,double x,double z){
            if(ridge==null)ridge=w.pairRidge(frame);
            var age=ridge.age(s.geometry.plate().id(),x,z);if(age.isEmpty())throw new Unresolved();
            return age.getAsDouble();
        }
        double strike(State over,State down,double nx,double nz,int side,double cap){
            double n2=nx*nx+nz*nz,nGate=smoothstep(.05,.22,n2);
            if(nGate<=0)return 0;
            if(tracking==null)tracking=w.pairTracking(frame);
            var sites=PairTracking.sides(tracking,over.geometry.plate().id(),down.geometry.plate().id());
            boolean canTrack=!sites.over().isEmpty()&&!sites.down().isEmpty();
            double initX=side==0?nx:-nx,initZ=side==0?nz:-nz;
            double err0=600*fastTanh((down.geometry.dPModel()-over.geometry.dPModel())/1200);
            double px0=wx+err0*initX,pz0=wz+err0*initZ,best=0;
            for(int sgn=0;sgn<2;sgn++){
                double tx=sgn==0?nz:-nz,tz=sgn==0?-nx:nx;
                double px=px0+1150*tx,pz=pz0+1150*tz,bnx,bnz;
                if(canTrack){
                    var u=PairTracking.track(sites.over(),px,pz); var d=PairTracking.track(sites.down(),px,pz);
                    bnx=u.gx()-d.gx();bnz=u.gz()-d.gz();
                    double nl=Math.sqrt(bnx*bnx+bnz*bnz+.25);bnx/=nl;bnz/=nl;
                    double err=600*fastTanh((d.distance()-u.distance())/1200);
                    px+=err*bnx;pz+=err*bnz;
                }else{bnx=initX;bnz=initZ;}
                double co=fraction(over,px-320*bnx,pz-320*bnz,coast);
                if(co>1e-4){
                    double cd=fraction(down,px+320*bnx,pz+320*bnz,coast);
                    double prox=.90*nGate*co*(.5+.5*cd);
                    if(prox>best)best=prox;
                    if(best>=cap||best>=.90*nGate)return best;
                }
            }
            return best;
        }
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        return sample(world,Objects.requireNonNull(p),x,z,w,null);
    }
    record SupportedPair(Sample pair,Optional<OceanSupport> oceanSupport){}
    static SupportedPair sampleWithSupport(WorldKey world,Point p,double x,double z,Scratch w){
        var support=new SupportAccumulator();
        Sample pair=sample(world,Objects.requireNonNull(p),x,z,w,support);
        OceanSupport values=pair.status()==Status.NOT_APPLIED_SINGLE_PLATE?OceanSupport.ZERO:
                pair.status()==Status.RESOLVED?support.finish(pair.denominatorWeight()):null;
        return new SupportedPair(pair,Optional.ofNullable(values));
    }
    /** The actual original pair supports for nominal base column physics.
     * Backarc thinning is the very same OceanSupport.backArcW. */
    record BaseSupport(double openThinFactor,double baTransHorstKm,double baStraitThinW,
            double riftThinKm,double microM1W,double microM1SpineW,double arcRepW,double arcThickKm){
        static final BaseSupport ZERO=new BaseSupport(0,0,0,0,0,0,0,0);
    }
    record BaseSupported(SupportedPair supportedPair,Optional<BaseSupport> baseSupport,
            Optional<RidgeAge.Blended> oceanAge,OptionalDouble softE1Model,
            Optional<LegacySuture.Values> suture){}
    static BaseSupported sampleWithBaseSupport(WorldKey world,Point p,double x,double z,Scratch w){
        return baseQuery(world,Objects.requireNonNull(p),x,z,w,new BaseAccumulator());
    }
    record MorphologySupport(double mtn,double foreland,double farComp){static final MorphologySupport ZERO=new MorphologySupport(0,0,0);}
    record SagSupported(BaseSupported base,Optional<MorphologySupport> morphology){}
    static SagSupported sampleWithSagSupport(WorldKey world,Point p,double x,double z,Scratch w){
        return sagQuery(world,Objects.requireNonNull(p),x,z,w,new MorphologyAccumulator());
    }
    record StructureSupport(double thickRidgeKm,double thickPlatKm,double accrThickKm,double accrW,double accrLift,double accrShift,
                            double trThickKm,double arcWedgeDb,double plateau,double shoulder){
        static final StructureSupport ZERO=new StructureSupport(0,0,0,0,0,0,0,0,0,0);
    }
    record StructureSupported(SagSupported sag,Optional<StructureSupport> structure){}
    static StructureSupported sampleWithStructureSupport(WorldKey world,Point p,double x,double z,Scratch w){
        return structureQuery(world,Objects.requireNonNull(p),x,z,w,new StructureAccumulator());
    }
    record ReliefSupport(double fold,double foldEnv,double brAcc,double brW,double forearc,double transform,double microM1Rel){
        static final ReliefSupport ZERO=new ReliefSupport(0,0,0,0,0,0,0);
    }
    record ReliefSupported(StructureSupported structure,Optional<ReliefSupport> relief){}
    static ReliefSupported sampleWithReliefSupport(WorldKey world,Point p,double x,double z,Scratch w){
        return reliefQuery(world,Objects.requireNonNull(p),x,z,w);
    }
    static ReliefSupported sampleWithReliefSupportModel(WorldKey world,double x,double z,Scratch w){
        requireInternalModel(world,x,z,w);return reliefQuery(world,null,x,z,w);
    }
    private static ReliefSupported reliefQuery(WorldKey world,Point p,double x,double z,Scratch w){
        var r=new ReliefAccumulator();var st=structureQuery(world,p,x,z,w,new StructureAccumulator(r));
        var pair=st.sag().base().supportedPair().pair();
        return new ReliefSupported(st,pair.status()==Status.NOT_APPLIED_SINGLE_PLATE?Optional.of(ReliefSupport.ZERO):pair.status()==Status.RESOLVED?Optional.of(r.finish(pair.denominatorWeight())):Optional.empty());
    }
    private static StructureSupported structureQuery(WorldKey world,Point p,double x,double z,Scratch w,StructureAccumulator st){
        var sag=sagQuery(world,p,x,z,w,new MorphologyAccumulator(st));
        var pair=sag.base().supportedPair().pair();
        return new StructureSupported(sag,pair.status()==Status.NOT_APPLIED_SINGLE_PLATE?Optional.of(StructureSupport.ZERO):pair.status()==Status.RESOLVED?Optional.of(st.finish(pair.denominatorWeight())):Optional.empty());
    }
    private static SagSupported sagQuery(WorldKey world,Point p,double x,double z,Scratch w,MorphologyAccumulator morph){
        var base=baseQuery(world,p,x,z,w,new BaseAccumulator(morph));
        var pair=base.supportedPair().pair();
        return new SagSupported(base,pair.status()==Status.NOT_APPLIED_SINGLE_PLATE?Optional.of(MorphologySupport.ZERO):pair.status()==Status.RESOLVED?Optional.of(morph.finish(pair.denominatorWeight())):Optional.empty());
    }
    private static BaseSupported baseQuery(WorldKey world,Point p,double x,double z,Scratch w,BaseAccumulator base){
        var support=new SupportAccumulator(base);
        Sample pair=sample(world,p,x,z,w,support);
        boolean single=pair.status()==Status.NOT_APPLIED_SINGLE_PLATE,known=single||pair.status()==Status.RESOLVED;
        OceanSupport os=single?OceanSupport.ZERO:known?support.finish(pair.denominatorWeight()):null;
        BaseSupport bs=single?BaseSupport.ZERO:known?base.finish(pair.denominatorWeight()):null;
        var age=known?RidgeAge.blended(w,base.frame,pair.background()):Optional.<RidgeAge.Blended>empty();
        return new BaseSupported(new SupportedPair(pair,Optional.ofNullable(os)),Optional.ofNullable(bs),age,
                known?base.frame.softE1Model():OptionalDouble.empty(),known?Optional.of(base.suture):Optional.empty());
    }
    private static Sample sample(WorldKey world,Point p,double x,double z,Scratch w,SupportAccumulator support){
        InfluenceFrame frame=influenceFrame(w,x,z);
        var bg=p==null?CrustBackground.modelSample(world,x,z,frame.background(),w):CrustBackground.sample(world,p,frame.background(),w);
        var v=solve(frame,bg,w,support);
        return result(bg,v.status,v.sum,v.terms,v.raw);
    }
    /** No public Point is generated for nested physical source centers.
     * Exact original unwarped model coordinates, finite source halo only.
     * The returned scalars do not expose an internally sampled public Sample. */
    static final double INTERNAL_MODEL_BOUND=60_000_000.0+10_300.0;
    static void requireInternalModel(WorldKey world,double x,double z,Scratch w){
        Objects.requireNonNull(world);
        if(world.seed()!=w.seed||!Double.isFinite(x)||!Double.isFinite(z)||Math.abs(x)>INTERNAL_MODEL_BOUND||Math.abs(z)>INTERNAL_MODEL_BOUND)
            throw new IllegalArgumentException("internal source center outside finite model halo or wrong world seed");
    }
    record CenterEarly(double xModel,double zModel,double crustProxy,double shiftedCoreProxy){}
    static Optional<CenterEarly> earlyAtModel(WorldKey world,double x,double z,Scratch w){
        requireInternalModel(world,x,z,w);
        var frame=influenceFrame(w,x,z);var bg=CrustBackground.internal(frame.background(),w);
        var v=solve(frame,bg,w,null);
        if(v.raw==null||bg.values().isEmpty())return Optional.empty();
        var b=bg.values().orElseThrow();
        return Optional.of(new CenterEarly(x,z,clamp01(b.crustProxy()+v.raw),b.shiftedCoreProxy()));
    }
    record ArcCenter(double eModel,int kind,double sideModel,double convergence,double crust,double slabAge,
                     double accrW,double accrShift,double backArcW,double platAndes,boolean far){}
    static Optional<ArcCenter> arcCenterAtModel(WorldKey world,double x,double z,Scratch w){
        requireInternalModel(world,x,z,w);
        var frame=influenceFrame(w,x,z);double e=frame.softE1Model().orElse(Double.MAX_VALUE);
        if(e>=2450.0)return Optional.of(new ArcCenter(e,-1,0,0,0,0,0,0,0,0,true));
        var bg=CrustBackground.internal(frame.background(),w);var a=new ArcSelector();var support=new SupportAccumulator(a);
        var v=solve(frame,bg,w,support);
        if(v.raw==null||bg.values().isEmpty())return Optional.empty();
        double den=Math.max(v.sum,Double.MIN_NORMAL);
        return Optional.of(new ArcCenter(e,a.kind,a.side,a.conv,clamp01(bg.values().orElseThrow().crustProxy()+v.raw),a.slabAge,
                a.accrSum/den,a.shiftSum/den,support.backArcSum/den,a.platSum/den,false));
    }
    private record Outcome(Status status,double sum,List<PairTerm> terms,Double raw){}
    private static Outcome solve(InfluenceFrame frame,CrustBackground.Evidence bg,Scratch w,SupportAccumulator support){
        if(bg.values().isEmpty())return new Outcome(Status.UNRESOLVED_PREPAIR,0,List.of(),null);
        if(support!=null&&support.base!=null)support.base.beginQuery(frame,bg);
        if(frame.influences().isEmpty())return new Outcome(Status.NOT_APPLIED_SINGLE_PLATE,0,List.of(),0.0);
        Evaluation ev=new Evaluation(w,frame,bg,support);
        double e1=frame.softE1Model().orElseThrow(),tau=260+.45*e1,sum=0,total=0;
        var kept=new ArrayList<Weighted>();
        for(var pDist:frame.pairs()){
            double e=pDist.eModel();if(e>=4000)continue;
            double fade=1-smoothstep(.6*4000,4000,e);if(fade<=0)continue;
            double wt=(e==e1?1:Math.exp(-(e-e1)/tau))*fade;sum+=wt;
            if(wt>=1e-5)kept.add(new Weighted(pDist,fade,wt));
        }
        var terms=new ArrayList<PairTerm>();
        try{
            for(var k:kept){PairTerm t=evaluatePair(ev,k);terms.add(t);total+=k.weight*k.fade*t.signedProxy;}
        }catch(Unresolved e){return new Outcome(Status.UNRESOLVED_PAIR_DEPENDENCY,sum,terms,null);}
        return new Outcome(Status.RESOLVED,sum,terms,total/Math.max(sum,Double.MIN_NORMAL));
    }
    private static Sample result(CrustBackground.Sample bg,Status s,double sum,List<PairTerm> terms,Double raw){
        OptionalDouble dv=raw==null?OptionalDouble.empty():OptionalDouble.of(raw);
        OptionalDouble corrected=raw==null?OptionalDouble.empty():OptionalDouble.of(clamp01(bg.values().orElseThrow().crustProxy()+raw));
        return new Sample(bg,s,dv,corrected,sum,terms);
    }
    private static PairTerm evaluatePair(Evaluation ev,Weighted k){
        int a=k.geometry.a(),b=k.geometry.b();
        if(ev.frame.influences().get(a).plate().id()>ev.frame.influences().get(b).plate().id()){int t=a;a=b;b=t;}
        State A=ev.state(a),B=ev.state(b);
        double nx=A.geometry.gxProxy()-B.geometry.gxProxy(),nz=A.geometry.gzProxy()-B.geometry.gzProxy();
        double nl=Math.sqrt(nx*nx+nz*nz+.25);nx/=nl;nz/=nl;
        double rvx=A.v.x()-B.v.x(),rvz=A.v.z()-B.v.z();
        double conv=rvx*nx+rvz*nz+.10*noise(ev.seed^0x5A1E7L,ev.wx,ev.wz,7000,2);
        double shear=Math.abs(rvx*nz-rvz*nx),sA=(B.geometry.dPModel()-A.geometry.dPModel())*.5;
        double cA=A.c,cB=B.c,ratio=shear/Math.max(.18,conv+shear);
        double obl=conv>.12?smoothstep(.16,.62,shear/Math.max(.22,conv+shear)):0.0;
        double convW=smoothstep(.05,.45,conv),divA=Math.max(0,-conv),divW=smoothstep(.05,.35,divA),open=smoothstep(.35,.85,divA);
        double convPos=Math.max(0,conv),collGate=smoothstep(.05,.50,convPos);
        double wColl=collGate*cA*cB,andesA=convW*cA*(1-cB),andesB=convW*cB*(1-cA);
        double wArc=smoothstep(.30,.72,conv)*(1-cA)*(1-cB),wOpen=divW*open;
        double ageA=.5,ageB=.5;
        boolean need=andesA>0||andesB>0||wArc>0||(conv>.14&&obl>.05&&Math.abs(sA)<2360&&(cA<1||cB<1));
        if(need){
            double sc=Math.max(-3600,Math.min(3600,sA)),tx=ev.wx+sc*nx,tz=ev.wz+sc*nz;
            if(cA<1||andesB>0||wArc>0)ageA=ev.age(A,tx,tz);
            if(cB<1||andesA>0||wArc>0)ageB=ev.age(B,tx,tz);
        }
        if(ev.support!=null)ev.support.beginPair();
        var relief=relief(ev);if(relief!=null)relief.prepareFold(ev.seed,ev.wx,ev.wz,conv,convPos,shear);
        Overlap overl=new Overlap(0,0);double collUnder=0;
        if(wColl>0||collGate*Math.max(cA,cB)>0){
            double under=smoothstep(-.25,.25,push(A,B));collUnder=under;
            overl=collision(ev,A,B,nx,nz,sA,conv,convPos,collGate,obl,shear,ratio,under);
        }
        Arc arc=new Arc(0,0,0);double arcUnder=-1.0;
        if(conv>.14&&obl>.05&&Math.abs(sA)<2360&&(cA<1||cB<1)&&(wArc>0||andesA>0||andesB>0||(1-cA)*(1-cB)>0)){
            arcUnder=smoothstep(-.14,.14,(ageA-ageB)+.35*push(A,B));
            arc=doubleArc(ev,A,B,nx,nz,sA,conv,obl,arcUnder,wArc,andesA,andesB);
        }
        double andes=andesA>0||andesB>0?andes(ev.support,A,B,sA,ageA,ageB,conv,convW,obl,overl,andesA,andesB,arc):0;
        double ocean=(wOpen>0||(shear>.30&&(1-cA)*(1-cB)>0)||(conv>.28&&k.geometry.eModel()>1450&&k.geometry.eModel()<3950))
                ?ocean(ev,sA,k.geometry.eModel(),cA,cB,conv,shear,divW,open,wOpen):0;
        if(ev.support!=null){
            if(ev.support.selector!=null&&arcUnder<0&&wArc>0&&1.0-smoothstep(1900.0,2500.0,k.geometry.eModel())>0)
                arcUnder=smoothstep(-.14,.14,(ageA-ageB)+.35*push(A,B));
            ev.support.accept(ev,k,A,B,nx,nz,sA,ageA,ageB,arcUnder,wArc,divA,divW,conv,open,shear,ratio);
        }
        double pc=0;pc+=arc.pc;pc+=andes;pc+=ocean;
        if(ev.support!=null&&ev.support.selector!=null)
            ev.support.selector.finish(k,pc,sA,conv,shear,cA,cB,wColl,andesA,andesB,wArc,divW,open,convW,collUnder,arcUnder,ageA,ageB);
        return new PairTerm(A.geometry.plate().id(),B.geometry.plate().id(),k.geometry.eModel(),k.fade,k.weight,nx,nz,conv,shear,sA,overl.a,overl.b,arc.shiftA,arc.shiftB,arc.pc,andes,ocean,pc);
    }
    /** Late-only accumulator. No object or extra public result fields are
     * created on the legacy pair-only call. */
    private static final class SupportAccumulator{
        final BaseAccumulator base;final ArcSelector selector;
        SupportAccumulator(){this((BaseAccumulator)null);}
        SupportAccumulator(BaseAccumulator base){this.base=base;selector=null;}
        SupportAccumulator(ArcSelector selector){this.base=null;this.selector=selector;}
        double ridgeSum,trenchSum,backArcSum,axisC,axisS,axisN;
        double arcTrench,andesTrench,andesBackArc;
        void beginPair(){arcTrench=0;andesTrench=0;andesBackArc=0;if(base!=null)base.beginPair();if(selector!=null)selector.begin();}
        OceanSupport finish(double weight){
            double denominator=Math.max(weight,Double.MIN_NORMAL);
            return new OceanSupport(ridgeSum/denominator,trenchSum/denominator,backArcSum/denominator,axisC,axisS,axisN);
        }
        void accept(Evaluation ev,Weighted k,State A,State B,double nx,double nz,double sA,double ageA,double ageB,
                    double arcUnder,double wArc,double divA,double divW,double conv,double open,double shear,double ratio){
            if(base!=null&&base.morph!=null)base.morph.beforeArc();
            double pt=0;pt+=arcTrench;pt+=andesTrench;
            double e=k.geometry.eModel();
            double arcEGate=wArc>0?1.0-smoothstep(1900.0,2500.0,e):0.0;
            if(wArc>0&&arcEGate>0.0){
                if(arcUnder<0)arcUnder=smoothstep(-.14,.14,(ageA-ageB)+.35*push(A,B));
                double wArcEff=wArc*arcEGate;
                if(base!=null)base.prepareArc(conv,ageA,ageB,arcUnder);
                for(int side=0;side<2;side++){
                    double sw=side==0?1-arcUnder:arcUnder;if(sw<=0)continue;
                    double ss=side==0?sA:-sA;
                    pt+=wArcEff*sw*46*bell((ss+240)/300);
                    if(base!=null)base.arcSide(side,ss,sw,wArcEff);
                    if(selector!=null)selector.arcSide(side,sw,wArcEff);
                }
            }
            double pr=0;
            if(divW>0){
                double fastRate=smoothstep(.35,1.05,divA),flankW=lerp(2400,3600,fastRate),crestW=lerp(620,880,fastRate);
                double crest=.45*bell(e/crestW)+.55*(1.0-smoothstep(0.0,flankW,e));
                pr+=divW*52*crest;
            }
            if(divW>0&&pr>0){
                double rq=k.weight*k.fade*divW*pr;
                double nn=nx*nx+nz*nz+1e-12,tx=-nz,tz=nx;
                axisC+=rq*(tx*tx-tz*tz)/nn;
                axisS+=rq*(2.0*tx*tz)/nn;
                axisN+=rq;
            }
            trenchSum+=k.weight*k.fade*pt;
            ridgeSum+=k.weight*k.fade*pr;
            backArcSum+=k.weight*k.fade*andesBackArc;
            if(base!=null){
                double wRift=divW*(1-open)*A.c*B.c;
                if(wRift>0){base.riftThin=wRift*6.2*bell(e/460.0);
                    if(base.morph!=null&&base.morph.structure!=null)base.morph.structure.shoulder=wRift*16*bell((e-880.0)/560);
                }
                base.accumulate(k);
                if(base.morph!=null){
                    if(base.morph.structure!=null&&base.morph.structure.relief!=null){
                        var r=base.morph.structure.relief;
                        r.finishPair(k,divA,divW,conv,shear,sA,wRift,A.core,B.core);
                    }
                    base.morph.accept(k,base.seed,base.wx,base.wz,sA,A.c,B.c,conv,shear,ratio);
                }
            }
        }
    }
    /** Original mode3 site classification only, distinct from hard contact.
     * Exact highest raw pair wt and source-order tie, no extra geological query. */
    private static final class ArcSelector{
        double bestW,side,conv,slabAge=.5,accrSum,shiftSum,platSum,accrW,accrShift,platAndes,shiftA,shiftB;
        int kind=-1;
        void begin(){accrW=accrShift=platAndes=shiftA=shiftB=0;}
        void arcSide(int side,double sw,double w){accrShift=Math.max(accrShift,w*sw*(side==0?shiftA:shiftB));}
        void andes(double ww,double baOpen,double plat,double offSh){
            platAndes+=ww*(1.0-baOpen)*plat;accrShift=Math.max(accrShift,ww*offSh);
        }
        void finish(Weighted k,double pc,double sA,double conv,double shear,double cA,double cB,double wColl,double andesA,double andesB,
                    double wArc,double divW,double open,double convW,double collUnder,double arcUnder,double ageA,double ageB){
            accrSum+=k.weight*k.fade*accrW;shiftSum+=k.weight*k.fade*accrShift;platSum+=k.weight*k.fade*platAndes;
            if(k.weight<=bestW)return;
            bestW=k.weight;this.conv=conv;kind=-1;double best=.15;
            double pcThin=Math.min(0.0,pc),cMean=.5*(Math.max(0.0,cA+pcThin)+Math.max(0.0,cB+pcThin));
            double wRidge=divW*(1.0-smoothstep(.28,.58,cMean));
            double wRift=Math.max(divW*(1-open)*cA*cB,divW*smoothstep(.28,.58,cMean));
            double wTrans=smoothstep(.3,.8,shear)*(1-convW)*(1-divW);
            double arcEGate=wArc>0?1.0-smoothstep(1900.0,2500.0,k.geometry.eModel()):0.0;
            double[] ks={wColl,andesA+andesB,wRidge,wTrans,0,wRift,0,wArc*arcEGate};
            for(int i=0;i<ks.length;i++)if(ks[i]>best){best=ks[i];kind=i;}
            side=kind==0?(collUnder<.5?sA:-sA):kind==1?(andesA>=andesB?sA:-sA):kind==7?(arcUnder<.5?sA:-sA):sA;
            slabAge=kind==1?(andesA>=andesB?ageB:ageA):kind==7?(arcUnder<.5?ageB:ageA):.5;
        }
    }
    /** This opt-in state serves only the future nominal base column.
     * All per-pair contributions originate in the real common helpers. */
    private static final class BaseAccumulator{
        final MorphologyAccumulator morph;
        BaseAccumulator(){this(null);}
        BaseAccumulator(MorphologyAccumulator morph){this.morph=morph;}
        InfluenceFrame frame;LegacySuture.Values suture;long seed;double wx,wz;
        double openSum,horstSum,straitSum,riftSum,m1Sum,spineSum,arcRepSum,arcThickSum;
        double openThin,horst,strait,riftThin,m1,spine,arcRep,arcThick,shiftA,shiftB,tArcBase,tArcSeg,arcStrength,arcSegCore;
        void beginQuery(InfluenceFrame f,CrustBackground.Evidence bg){
            frame=f;seed=f.seed();wx=f.background().hard().wx();wz=f.background().hard().wz();
            suture=LegacySuture.evaluate(seed,wx,wz,bg.values().orElseThrow());
        }
        void beginPair(){openThin=horst=strait=riftThin=m1=spine=arcRep=arcThick=shiftA=shiftB=0;if(morph!=null)morph.beginPair();}
        void prepareArc(double conv,double ageA,double ageB,double under){
            double strength=lerp(.40,1.0,smoothstep(.15,.9,conv));
            double downAge=lerp(ageB,ageA,under);
            double diapirN=.65*noise(seed^0xA8C51L,wx,wz,1500.0,2)+.35*noise(seed^0xA8C52L,wx,wz,820.0,2);
            double segCore=smoothstep(-.20,.26,diapirN),ageS=smoothstep(.15,.85,downAge);
            if(morph!=null){arcStrength=strength;arcSegCore=segCore;}
            tArcBase=lerp(26.0,28.5,ageS)*(.90+.10*strength);
            tArcSeg=segCore*lerp(11.5,14.0,.5*strength+.5*ageS);
        }
        void arcSide(int side,double s,double sw,double wArcEff){
            double aShift=side==0?shiftA:shiftB;
            double arcBand0=bell((s-600.0)/560.0),arcBand1=bell((s-1420.0)/430.0);
            double arcBand=lerp(arcBand0,arcBand1,aShift);
            double rep=wArcEff*sw*arcBand;
            if(morph!=null){
                morph.pm+=wArcEff*sw*(12.0+26.0*arcSegCore)*arcStrength*arcBand;
                if(morph.structure!=null){morph.structure.arcWedge+=rep*(.55+.30*arcSegCore)*(.72+.28*arcStrength);
                    morph.structure.accrShift=Math.max(morph.structure.accrShift,wArcEff*sw*aShift);}
            }
            arcRep+=rep;arcThick+=rep*(tArcBase+tArcSeg);
        }
        void andes(double s,double baOpen,double baStr,double baStart,double offSh,double obl,double ww,double young,double core,double conv,double plat){
            double straitDamp=1.0;
            if(baOpen>.05&&baOpen<.95){
                double baTrans=4.0*baOpen*(1.0-baOpen);
                double hWave1=cosP(2.0*Math.PI*(s/720.0+.45*noise(seed^0xAE6E1L,wx,wz,1400.0,2)));
                double hWave2=Math.max(-1.0,Math.min(1.0,1.55*noise(seed^0xAE6E2L,wx,wz,950.0,2)));
                horst+=baTrans*(.55*hWave1+.45*hWave2);
            }
            if(baStr>1e-4&&baStr>.15&&s>250.0&&s<baStart+450.0){
                double arcCtr=lerp(740.0,1120.0,offSh);
                double stN=noise(seed^0x57A17L,wx,wz,1750.0,2);
                double weakDrive=Math.min(1.0,(.5+.5*stN)*(.65+.35*obl)+.40*suture.wide());
                double straitBand=bell((s-arcCtr)/520.0);
                double straitW=smoothstep(.18,.60,baStr)*smoothstep(.50,.80,weakDrive)*straitBand;
                strait+=straitW;straitDamp=1.0-.88*straitW;
            }
            if(morph!=null)morph.andes(s,baOpen,baStr,offSh,ww,young,core,conv,straitDamp,plat);
        }
        void accumulate(Weighted k){
            openSum+=k.weight*k.fade*openThin;
            horstSum+=k.weight*k.fade*horst;straitSum+=k.weight*k.fade*strait;
            riftSum+=k.weight*k.fade*riftThin;m1Sum+=k.weight*k.fade*m1;spineSum+=k.weight*k.fade*spine;
            arcRepSum+=k.weight*k.fade*arcRep;arcThickSum+=k.weight*k.fade*arcThick;
        }
        BaseSupport finish(double sum){
            double d=Math.max(sum,Double.MIN_NORMAL);
            return new BaseSupport(openSum/d,horstSum/d,straitSum/d,riftSum/d,m1Sum/d,spineSum/d,arcRepSum/d,arcThickSum/d);
        }
        private static double cosP(double t){
            double tp=2*Math.PI;t-=tp*Math.floor(t/tp+.5);
            double hh=.5*t,h2=hh*hh;
            double s=hh*(1-h2/6*(1-h2/20*(1-h2/42*(1-h2/72*(1-h2/110)))));
            double c=1-h2/2*(1-h2/12*(1-h2/30*(1-h2/56*(1-h2/90*(1-h2/132)))));
            return c*c-s*s;
        }
    }
    // Original weighted relief prerequisites, not a new terrain solver.
    static final double AIRY_B_PER_KM=(500.0/3300.0)*(1000.0/22.0);
    private static final class MorphologyAccumulator {
        final StructureAccumulator structure;
        MorphologyAccumulator(){this(null);}
        MorphologyAccumulator(StructureAccumulator structure){this.structure=structure;}
        double collMtn,andesMtn,pm,pf,farComp,mtnSum,forelandSum,farSum;
        void beginPair(){collMtn=andesMtn=pm=pf=farComp=0;if(structure!=null)structure.begin();}
        void beforeArc(){pm=0;pm+=collMtn;pm+=andesMtn;}
        private static double asymBell(double s,double c,double wl,double wr){return s<c?bell((c-s)/wl):bell((s-c)/wr);}
        void collision(double s,double ww,double wScale,double asym,double collSat,double headOn,double obl,double coreA,double coreB,double convPos){
            double oblMod=1.0-.26*obl,coreMean=.5*(coreA+coreB);
            double cCenter=560*wScale*(.20+.80*asym);
            double thickPeakKm=collSat*lerp(24.0,41.0,smoothstep(.05,.55,coreMean)*oblMod)
                *(.72+.28*headOn)*(1.0+.18*smoothstep(.5,.9,convPos));
            double hc=thickPeakKm*AIRY_B_PER_KM;
            double prof=.84*asymBell(s,cCenter,1500*wScale,2250*wScale)
                +.16*asymBell(s,cCenter+120.0*wScale,1650.0*wScale,2700.0*wScale);
            collMtn+=ww*hc*prof;
            if(structure!=null)structure.collRidge+=ww*thickPeakKm*prof;
            pf+=ww*14*bell((-s-2100.0*wScale)/(950.0*wScale));
        }
        void andes(double s,double baOpen,double baStr,double offSh,double ww,double young,double core,double conv,double straitDamp,double plat){
            double cp=Math.max(0.0,conv),convSat=Math.sqrt(cp/(cp+.14));
            double baDamp=1.0-.96*baOpen;
            double thick=lerp(20.5,31.5,.65*young+.35*smoothstep(.05,.45,core))*(.48+.52*convSat);
            double ha=thick*AIRY_B_PER_KM,sShift=s-280.0*offSh*(1.0-baStr);
            double prof=(1.0-.20)*asymBell(sShift,1080,1220,1850)+.20*asymBell(sShift,1080+180.0,1420,2450);
            if(baStr>1e-4){double arcCtr=lerp(740.0,1120.0,offSh);
                double festoon=.72*bell((s-arcCtr)/360.0)*straitDamp;
                prof=lerp(prof,festoon,baStr);
            }
            andesMtn+=ww*baDamp*ha*prof;
            if(structure!=null){
                structure.andesRidge+=ww*baDamp*thick*prof;
                double altThick=plat*12.2*(.65+.35*convSat),ah=altThick*AIRY_B_PER_KM;
                double altProf=smoothstep(1450,2250,s)*(1-smoothstep(2950,3850,s));
                structure.andesPlateau+=ww*baDamp*ah*altProf;
                structure.andesPlatKm+=ww*baDamp*altThick*altProf;
                structure.accrShift=Math.max(structure.accrShift,ww*offSh);
                if(structure.relief!=null)structure.relief.andes(ww,baDamp,s,baOpen);
            }
        }
        void far(double e,double sA,double cA,double cB,double conv){
            double cHere=lerp(cB,cA,smoothstep(-250.0,250.0,sA));
            if(cHere>.45)farComp+=bell((e-2650.0)/1050.0)*smoothstep(.28,.68,conv)
                *smoothstep(.45,.82,cHere)*(1.0-smoothstep(1.5,5.5,pf));
        }
        void accept(Weighted k,long seed,double wx,double wz,double sA,double cA,double cB,double conv,double shear,double ratio){
            double pmPrev=pm;
            double tp=conv>.16&&shear>.30&&ratio>.56?smoothstep(.16,.45,conv)*smoothstep(.30,.72,shear)*smoothstep(.56,.78,ratio):0.0;
            if(tp>0){
                double hdPh=.6*noise(seed^0x4D12L,wx,wz,4500,2);
                double hh=lerp(142,182,smoothstep(.70,1.45,conv+shear))*lerp(.8,1.0,smoothstep(.4,1.2,shear));
                for(int side=0;side<2;side++){
                    double ww=tp*(2-tp)*(side==0?cA:cB);if(ww<=0)continue;
                    double s=side==0?sA:-sA;
                    double band=smoothstep(150,550,s)*(1-smoothstep(1900,2600,s));if(band<=0)continue;
                    double phi=s/460+hdPh,c1=BaseAccumulator.cosP(2*Math.PI*phi),q=.5*(1-c1),r=1-q*q;
                    long kRange=(long)Math.floor(phi+.5);
                    double segA=.15+(1-.15)*smoothstep(-.35,.35,noise(mix(seed^0x4D13L,kRange*0x9E37L),wx,wz,1700,2));
                    double hdAdd=ww*hh*band*(.26+(1-.26)*r*segA);
                    double hdDamp=1.0-.36*Math.min(1.0,ww*band)*smoothstep(95.0,240.0,pm);
                    pm=pm*hdDamp+hdAdd;
                }
            }
            if(structure!=null)structure.accept(k,tp>0?Math.max(0.0,pm-pmPrev)/AIRY_B_PER_KM:0.0);
            mtnSum+=k.weight*k.fade*pm;forelandSum+=k.weight*k.fade*pf;farSum+=k.weight*k.fade*farComp;
        }
        MorphologySupport finish(double sum){
            double d=Math.max(sum,Double.MIN_NORMAL);return new MorphologySupport(mtnSum/d,forelandSum/d,farSum/d);
        }
    }
    /** Optional same-pair nominal column ledger; no inferred rock volume. */
    private static final class StructureAccumulator{
        final ReliefAccumulator relief;
        StructureAccumulator(){this(null);}
        StructureAccumulator(ReliefAccumulator relief){this.relief=relief;}
        double collRidge,andesRidge,collPlatKm,andesPlatKm,collPlateau,andesPlateau,accrW,accrLift,accrShift,trThick,arcWedge,shoulder;
        double ridgeSum,platSum,accrThickSum,accrWSum,accrLiftSum,shiftSum,trSum,wedgeSum,plateauSum,shoulderSum;
        void begin(){collRidge=andesRidge=collPlatKm=andesPlatKm=collPlateau=andesPlateau=accrW=accrLift=accrShift=trThick=arcWedge=shoulder=0;if(relief!=null)relief.begin();}
        void collisionPlateau(double s,double pScale,double ww,double platColl,double collSat,double coreA,double coreB,double obl,double headOn){
            if(ww<=0)return;
            double coreMean=.5*(coreA+coreB),oblMod=1.0-.26*obl;
            double platFac=collSat*lerp(10.5,16.5,smoothstep(.15,.70,coreMean)*oblMod)*(.65+.35*headOn);
            double prof=smoothstep(1050*pScale,2150*pScale,s)*(1.0-smoothstep(2900*pScale,3950*pScale,s));
            double thick=platColl*platFac,ph=thick*AIRY_B_PER_KM;
            collPlateau+=ww*ph*prof;
            collPlatKm+=ww*thick*prof;
        }
        void doubleArc(long seed,double wx,double wz,double s,double wDouble,double band,double plunge){
            double phi=(s-440.0)/145.0+.55*noise(seed^0xACC1L,wx,wz,2200.0,2);
            double wave=.5+.5*BaseAccumulator.cosP(2.0*Math.PI*phi),ridge=wave*wave;
            long col=(long)Math.floor(phi+.5);
            double seg=.14+.86*smoothstep(-.18,.42,noise(mix(seed^0xACC2L,col*0x9E37L),wx,wz,1400.0,2));
            accrLift+=wDouble*band*(lerp(12.0,20.0,plunge)+lerp(48.0,80.0,plunge)*ridge*seg);
            accrW+=wDouble*band;
        }
        void accept(Weighted k,double hdThick){
            double ridge=0;ridge+=collRidge;ridge+=andesRidge;ridge+=hdThick;
            double plat=0;plat+=collPlatKm;plat+=andesPlatKm;
            double plateau=0;plateau+=collPlateau;plateau+=andesPlateau;
            double accrThick=accrW*18.0+accrLift/AIRY_B_PER_KM;
            ridgeSum+=k.weight*k.fade*ridge;platSum+=k.weight*k.fade*plat;
            accrThickSum+=k.weight*k.fade*accrThick;
            accrWSum+=k.weight*k.fade*accrW;accrLiftSum+=k.weight*k.fade*accrLift;
            shiftSum+=k.weight*k.fade*accrShift;trSum+=k.weight*k.fade*trThick;
            wedgeSum+=k.weight*k.fade*arcWedge;plateauSum+=k.weight*k.fade*plateau;shoulderSum+=k.weight*k.fade*shoulder;
        }
        StructureSupport finish(double sum){
            double d=Math.max(sum,Double.MIN_NORMAL);
            return new StructureSupport(ridgeSum/d,platSum/d,accrThickSum/d,accrWSum/d,accrLiftSum/d,shiftSum/d,trSum/d,wedgeSum/d,plateauSum/d,shoulderSum/d);
        }
    }
    private static StructureAccumulator structure(Evaluation ev){
        return ev.support==null||ev.support.base==null||ev.support.base.morph==null?null:ev.support.base.morph.structure;
    }
    private static ReliefAccumulator relief(Evaluation ev){var st=structure(ev);return st==null?null:st.relief;}
    /** Shape contributions consumed by original macro(false) after isoFull.
     * Distinct from nominal thickness; original fine derivatives excluded. */
    private static final class ReliefAccumulator {
        long seed;double wx,wz,foldOrog,foldDev;
        double collFold,collFoldEnv,andesFold,andesFoldEnv,doubleArcForearc,andesForearc,andesTransform,oceanTransform,microM1Rel;
        double foldSum,foldEnvSum,brAccSum,brWSum,forearcSum,transformSum,m1RelSum;
        void begin(){collFold=collFoldEnv=andesFold=andesFoldEnv=doubleArcForearc=andesForearc=andesTransform=oceanTransform=microM1Rel=0;}
        void prepareFold(long seed,double wx,double wz,double conv,double convPos,double shear){
            this.seed=seed;this.wx=wx;this.wz=wz;
            foldOrog=smoothstep(.14,.36,convPos);foldDev=0;
            if(foldOrog>0){
                double cv=noise(seed^0xC8A70L,wx,wz,11000,2);
                double cover=.40+.60*(1-smoothstep(-.30,.45,cv)),rate=smoothstep(.20,.80,conv+.5*shear);
                foldDev=smoothstep(.18,.46,cover*lerp(.68,1,rate));
            }
        }
        void collisionFold(long seed,double wx,double wz,double t,double wf,double band){
            collFold+=wf*foldDev*band*foldWave(seed,wx,wz,t);collFoldEnv+=wf*foldDev*band;
        }
        void andes(double ww,double baDamp,double s,double baOpen){
            if(baOpen>0)andesTransform+=smoothstep(.38,.85,baOpen)*16.0*bell((s-2350.0)/360.0);
            if(foldDev>0){
                double band=smoothstep(1200,1420,s)*(1-smoothstep(2620,2900,s))*(1-.30*smoothstep(1200,2900,s))*foldOrog;
                if(band>0){andesFold+=ww*baDamp*foldDev*band*foldWave(seed,wx,wz,s);andesFoldEnv+=ww*baDamp*foldDev*band;}
            }
            andesForearc+=ww*22*bell((s-250)/650);
        }
        void finishPair(Weighted k,double divA,double divW,double conv,double shear,double sA,double wRift,double coreA,double coreB){
            double e=k.geometry.eModel(),fold=0,foldEnv=0,forearc=0,transform=0,brAcc=0,brW=0;
            fold+=collFold;fold+=andesFold;foldEnv+=collFoldEnv;foldEnv+=andesFoldEnv;
            forearc+=doubleArcForearc;forearc+=andesForearc;
            transform+=andesTransform;
            if(divW>0){
                double fastRate=smoothstep(.35,1.05,divA),axialD=lerp(12.5,1.5,fastRate),axialW=lerp(145.0,105.0,fastRate);
                transform-=divW*axialD*bell(e/axialW);
            }
            transform+=oceanTransform;
            if(wRift>0&&e>250.0&&e<2600){
                double cv=noise(seed^0xC8A70L,wx,wz,11000,2),wlN=perlinFbm(seed^0x4B29L,wx,wz,2600.0,2);
                double coreMean=.5*(coreA+coreB),warmLith=.525+.24*wlN+.10*cv;
                double weakLith=(1.0-.68*smoothstep(.16,.54,coreMean))*smoothstep(.24,.78,warmLith);
                double bd=smoothstep(.30,.64,weakLith),band=bd*(1-smoothstep(1800,2600,e))*smoothstep(250,700,e);
                if(band>0){
                    double brPh=1+.55*noise(seed^0x4B21L,wx,wz,1600,2),brSeg=smoothstep(-.15,.35,noise(seed^0x4B22L,wx,wz,1100,2));
                    double u=sA/560+brPh;
                    double u2=u+.16*sinCosP(2*Math.PI*u,true),r=.5+.5*BaseAccumulator.cosP(2*Math.PI*u2);
                    brAcc=wRift*band*r*r*brSeg;brW=wRift*band;
                }
            }
            double convW=smoothstep(.05,.45,conv),wTrans=smoothstep(.3,.8,shear)*(1-convW)*(1-divW);
            if(wTrans>0)transform-=wTrans*7*bell(e/190);
            foldSum+=k.weight*k.fade*fold;foldEnvSum+=k.weight*k.fade*foldEnv;
            brAccSum+=k.weight*k.fade*brAcc;brWSum+=k.weight*k.fade*brW;
            forearcSum+=k.weight*k.fade*forearc;transformSum+=k.weight*k.fade*transform;m1RelSum+=k.weight*k.fade*microM1Rel;
        }
        ReliefSupport finish(double sum){
            double d=Math.max(sum,Double.MIN_NORMAL);return new ReliefSupport(foldSum/d,foldEnvSum/d,brAccSum/d,brWSum/d,forearcSum/d,transformSum/d,m1RelSum/d);
        }
        private static double foldWave(long seed,double wx,double wz,double t){
            double phase=.9*noise(seed^0xF01D1L,wx,wz,3200,2)+.45*noise(seed^0xF01D3L,wx,wz,800,2);
            double plunge=smoothstep(-.10,.25,noise(seed^0xF01D2L,wx,wz,1900,2));if(plunge<=0)return 0;
            double tw=t+60*noise(seed^0xF01D4L,wx,wz,600,2),u=tw/230+phase;
            double r=.5+.5*sinCosP(2*Math.PI*u,false);
            long k=(long)Math.floor(u+.5);double amp=.84+.16*hash01(seed,k,0xF01D7L);
            double whale=.65+.35*smoothstep(-.2,.3,noise(mix(seed^0xF01D5L,k),wx,wz,350,2));
            double g=1.25*plunge*whale*amp;return g*r*r;
        }
        // Original sinCosP expression order is intentionally distinct from the
        // old cosP division-form polynomial. This returns one requested component.
        static double sinCosP(double t,boolean sin){
            double tp=2.0*Math.PI,inv=1.0/tp;t-=tp*Math.floor(t*inv+.5);
            double hh=.5*t,h2=hh*hh;
            double s=hh*(1.0-h2*(1.0/6.0)*(1.0-h2*(1.0/20.0)*(1.0-h2*(1.0/42.0)*(1.0-h2*(1.0/72.0)*(1.0-h2*(1.0/110.0))))));
            double c=1.0-h2*.5*(1.0-h2*(1.0/12.0)*(1.0-h2*(1.0/30.0)*(1.0-h2*(1.0/56.0)*(1.0-h2*(1.0/90.0)*(1.0-h2*(1.0/132.0))))));
            return sin?2.0*s*c:c*c-s*s;
        }
    }
    // Remaining individual legacy formulas are strictly their original pc
    // dependencies, not old relief computations.
    private static double push(State a,State b){
        var pa=a.geometry.plate();var pb=b.geometry.plate();
        double nx=pb.cx()-pa.cx(),nz=pb.cz()-pa.cz(),l=Math.sqrt(nx*nx+nz*nz);
        if(l<1e-9)return 0;nx/=l;nz/=l;
        var av=PlateMotion.velocity(a.motion,pa.cx(),pa.cz());var bv=PlateMotion.velocity(b.motion,pb.cx(),pb.cz());
        return (av.x()*nx+av.z()*nz)+(bv.x()*nx+bv.z()*nz);
    }
    private static Overlap collision(Evaluation ev,State A,State B,double nx,double nz,double sA,
            double conv,double convPos,double gate,double obl,double shear,double ratio,double under){
        double cA=A.c,cB=B.c,collSat=Math.sqrt(convPos/(convPos+.22));
        double headOn=1-.65*smoothstep(.42,.72,ratio),asym=(2*under-1)*(2*under-1);
        double mega=smoothstep(.08,.65,gate*collSat*(.35+.65*Math.max(A.core,B.core))*(.45+.55*headOn));
        double wScale=lerp(.38,.96,mega),fIn=.42*1500*wScale,fOut=fIn+lerp(950,1850,wScale);
        double pScale=lerp(.70,1,mega),pStart=1050*pScale,pFadeHi=3950*pScale;
        double foldOrog=smoothstep(.14,.36,convPos),foldDev=0;
        var rel=relief(ev);
        if(rel!=null){foldOrog=rel.foldOrog;foldDev=rel.foldDev;}
        else if(foldOrog>0){
            double cv=noise(ev.seed^0xC8A70L,ev.wx,ev.wz,11000,2);
            double cover=.40+.60*(1-smoothstep(-.30,.45,cv)),rate=smoothstep(.20,.80,conv+.5*shear);
            foldDev=smoothstep(.18,.46,cover*lerp(.68,1,rate));
        }
        double usedA=0,usedB=0;
        for(int side=0;side<2;side++){
            double sw=side==0?1-under:under;if(sw<=0)continue;
            double s=side==0?sA:-sA;State over=side==0?A:B,down=side==0?B:A;
            double platColl=1-(1-smoothstep(.45,.84,conv))*(1-.92*smoothstep(.18,.48,conv)*smoothstep(.05,.36,over.core)*headOn);
            double memo=Double.NaN;
            // Fold and plateau outputs are not needed; their raw source memo
            // nevertheless changes the original collision overlap consumer.
            if(foldDev>0&&foldOrog>0&&-s>fIn&&-s<fOut){
                double t=-s;
                double band=smoothstep(fIn,fIn+200,t)*(1-smoothstep(fOut-260,fOut,t))*(1-.30*smoothstep(fIn,fOut,t))*foldOrog;
                double share=sw*asym+.78*(1-asym);
                if(band>0&&share*down.c>0){
                    double maxD=.0026*(t+300),h=over.raw;
                    double top=ev.coast>0?h+ev.coast:h,bot=ev.coast<0?h+ev.coast:h;
                    if(!(top+maxD<=-.07)&&!(bot-maxD>=.06)){
                        double sg=side==0?-1:1,bx=ev.wx+sg*nx*(t+300),bz=ev.wz+sg*nz*(t+300);memo=ev.raw(over.v,bx,bz);
                    }
                    if(rel!=null){
                        double cOver=top+maxD<=-.07?0.0:bot-maxD>=.06?1.0:ev.fraction(memo,ev.coast);
                        double wf=share*down.c*cOver;
                        if(wf>0)rel.collisionFold(ev.seed,ev.wx,ev.wz,t,wf,band);
                    }
                }
            }
            if(s>pStart&&s<pFadeHi&&platColl>0&&gate*sw*over.c>0){
                var st=structure(ev);
                if(!Double.isNaN(memo)){
                    if(st!=null)st.collisionPlateau(s,pScale,gate*sw*over.c*ev.fraction(memo,ev.coast),platColl,collSat,A.core,B.core,obl,headOn);
                }else{
                    double maxD=.0026*(s+300),h=down.raw;
                    double top=ev.coast>0?h+ev.coast:h,bot=ev.coast<0?h+ev.coast:h;
                    if(!(top+maxD<=-.07)&&!(bot-maxD>=.06)){
                        double sg=side==0?1:-1,bx=ev.wx+sg*nx*(s+300),bz=ev.wz+sg*nz*(s+300);memo=ev.raw(down.v,bx,bz);
                        if(st!=null)st.collisionPlateau(s,pScale,gate*sw*over.c*ev.fraction(memo,ev.coast),platColl,collSat,A.core,B.core,obl,headOn);
                    }else if(st!=null&&!(top+maxD<=-.07))
                        st.collisionPlateau(s,pScale,gate*sw*over.c,platColl,collSat,A.core,B.core,obl,headOn);
                }
            }
            if(s<=-3900||s>=4000)continue;
            boolean isA=(side==0)==(s>=0);
            State local=isA?A:B,opp=isA?B:A;
            if(gate*sw*local.c<=0)continue;
            double absS=Math.abs(s),ww;
            if(absS<=220||absS>=3900)ww=gate*sw*local.c*opp.c;
            else{
                double cBack;
                if(!Double.isNaN(memo))cBack=ev.fraction(memo,0);
                else{
                    double dist=absS+300,maxDelta=.0026*dist,h=opp.raw;
                    if(h-maxDelta>=.06)cBack=1;
                    else if(h+maxDelta<=-.07)cBack=0;
                    else{
                        double sg=isA?1:-1,bx=ev.wx+sg*nx*dist,bz=ev.wz+sg*nz*dist;cBack=ev.fraction(opp,bx,bz,0);
                    }
                }
                double bBack=smoothstep(220,650,absS);ww=gate*sw*local.c*(opp.c+(cBack-opp.c)*bBack);
            }
            if(ww<=0)continue;
            if(isA)usedA+=ww;else usedB+=ww;
            if(ev.support!=null&&ev.support.base!=null&&ev.support.base.morph!=null)
                ev.support.base.morph.collision(s,ww,wScale,asym,collSat,headOn,obl,A.core,B.core,convPos);
        }
        return new Overlap(usedA,usedB);
    }
    private static Arc doubleArc(Evaluation ev,State A,State B,double nx,double nz,double sA,
             double conv,double obl,double under,double wArc,double andesA,double andesB){
        double pc=0,shiftA=0,shiftB=0;
        for(int side=0;side<2;side++){
            State over=side==0?A:B,down=side==0?B:A;
            double cOver=over.c,cDown=down.c;if(cDown>=1)continue;
            double offshore=1-smoothstep(.12,.44,cOver),shiftOff=1-smoothstep(.08,.56,cOver);
            double swOver=lerp(side==0?1-under:under,1,cOver);if(swOver<=0)continue;
            double s=side==0?sA:-sA;if(s<=-550||s>=2360)continue;
            double wwSide=side==0?andesA:andesB;
            if(offshore<=0&&wArc<=0&&(wwSide<=0||shiftOff<=0))continue;
            if(s>=1260&&wArc<=0&&(wwSide<=0||shiftOff<=0))continue;
            double marginSed=.78*cOver*obl,scale=.35+.65*obl;
            double prox=marginSed<.56?ev.strike(over,down,nx,nz,side,.56/scale):0.0;
            double sedSource=Math.max(prox*scale,marginSed);
            double drv=smoothstep(.04,.56,sedSource)*smoothstep(.14,.44,conv)*smoothstep(.05,.18,obl);
            double sFade=smoothstep(-550,-350,s)*(1-smoothstep(1850,2350,s));
            double shift=drv*shiftOff*sFade;if(side==0)shiftA=shift;else shiftB=shift;
            if(ev.support!=null){
                if(ev.support.base!=null){if(side==0)ev.support.base.shiftA=drv*sFade;else ev.support.base.shiftB=drv*sFade;}
                if(ev.support.selector!=null){if(side==0)ev.support.selector.shiftA=drv*sFade;else ev.support.selector.shiftB=drv*sFade;}
            }
            double wDouble=drv*(1-cDown)*swOver*offshore;if(wDouble<=0)continue;
            if(ev.support!=null){
                double extra=Math.max(0.0,wDouble-wArc*swOver);
                if(extra>0&&s<70.0&&s>-550.0)ev.support.arcTrench+=extra*46*bell((s+240)/300);
            }
            if(s>120&&s<1260){
                double band=bell((s-440)/240);if(band>0){double plunge=smoothstep(.06,.72,drv);pc+=wDouble*band*lerp(.48,.72,plunge);
                    if(ev.support!=null&&ev.support.selector!=null)ev.support.selector.accrW+=wDouble*band;
                    var st=structure(ev);if(st!=null)st.doubleArc(ev.seed,ev.wx,ev.wz,s,wDouble,band,plunge);}
            }
            double band=bell((s-940)/260);if(band>0){pc-=wDouble*.12*bell((s-940)/220);var rel=relief(ev);if(rel!=null)rel.doubleArcForearc+=wDouble*36.0*band;}
        }
        return new Arc(pc,shiftA,shiftB);
    }
    private static double andes(SupportAccumulator support,State A,State B,double sA,double ageA,double ageB,double conv,double convW,double obl,
            Overlap overlap,double andesA,double andesB,Arc arc){
        double pc=0;
        for(int side=0;side<2;side++){
            double wwRaw=side==0?andesA:andesB,c=side==0?A.c:B.c;
            double ww=Math.max(0,Math.min(wwRaw,convW*c-(side==0?overlap.a:overlap.b)));if(ww<=0)continue;
            double s=side==0?sA:-sA,slabAge=side==0?ageB:ageA,core=side==0?A.core:B.core;
            double young=1-smoothstep(.26,.74,slabAge);
            double plat=smoothstep(.24,.62,conv)*(.28+.72*young)*(1-.42*obl)*smoothstep(.03,.28,core);
            double retreat=1-.72*smoothstep(.65,.95,conv);
            double rollback=smoothstep(.24,.68,slabAge)*retreat,pull=smoothstep(.22,.62,obl)*retreat*(.45+.55*slabAge);
            double drive=Math.max(rollback,.95*pull)*(1-.65*plat),coreGate=1-smoothstep(.32,.64,core);
            double str=smoothstep(.08,.42,ww*drive*coreGate),offSh=side==0?arc.shiftA:arc.shiftB,baStart=lerp(1100,1380,offSh);
            double baOpen=0.0;
            if(str>1e-4&&s>baStart&&s<3700){
                double band=smoothstep(baStart,baStart+900,s)*(1-smoothstep(2900,3700,s));baOpen=str*band;
                if(baOpen>0){pc-=baOpen*.80;if(support!=null)support.andesBackArc+=baOpen;}
            }
            if(support!=null){
                support.andesTrench+=ww*46*bell((s+240)/300);
                if(support.selector!=null)support.selector.andes(ww,baOpen,plat,offSh);
                if(support.base!=null)support.base.andes(s,baOpen,str,baStart,offSh,obl,ww,young,core,conv,plat);
            }
        }
        return pc;
    }
    private static double ocean(Evaluation ev,double sA,double e,double cA,double cB,double conv,double shear,double divW,double open,double wOpen){
        double pc=0;
        if(wOpen>0){
            double openW=500+2200*open,jit=perlinFbm(ev.seed^0x0BE41L,ev.wx,ev.wz,2600,3);
            double eJ=e+900*jit,mask=1-smoothstep(.25*openW,openW,eJ);
            pc-=wOpen*1.0*mask;
            if(ev.support!=null&&ev.support.base!=null)ev.support.base.openThin=wOpen*mask;
            double cHere=lerp(cB,cA,smoothstep(-240,240,sA)),wide=smoothstep(.28,.68,open);
            double rift=wOpen*wide*smoothstep(.32,.72,cHere);
            if(rift>1e-4&&eJ>.24*openW&&eJ<.94*openW){
                double cPre=Math.max(0,cHere-wOpen*1.0*mask),off=1-smoothstep(.08,.28,cPre);
                if(off>0){
                    double seg=smoothstep(-.04,.42,noise1(ev.seed^0x31C11L,ev.wx,ev.wz,5400));
                    if(seg>0){
                        double ribBand=bell((eJ-.44*openW)/(.18*openW)),trough=bell((eJ-.68*openW)/(.14*openW));
                        double ribW=rift*seg*ribBand*off;
                        double sp=smoothstep(-.10,.34,noise(ev.seed^0x31C12L,ev.wx,ev.wz,1300,2))*bell((eJ-.44*openW)/(.13*openW));
                        double target=.37+.19*sp,dLift=Math.max(0,target-cPre);
                        pc+=ribW*dLift-rift*seg*trough*off*.78;
                        if(ev.support!=null&&ev.support.base!=null){
                            ev.support.base.m1+=ribW;ev.support.base.spine+=ribW*sp;
                            var rel=relief(ev);if(rel!=null)rel.microM1Rel+=ribW*(2.5*perlinFbm(ev.seed^0x31C13L,ev.wx,ev.wz,520.0,2)+4.0*sp);
                        }
                    }
                }
            }
        }
        double oc=(1-cA)*(1-cB);
        if(shear>.30&&oc>0){
            double w=smoothstep(.30,.76,shear)*(1-divW)*oc;
            if(w>1e-4){
                double comp=smoothstep(-.08,.36,conv),seg=.22+.78*smoothstep(-.24,.44,noise1(ev.seed^0x7A451L,ev.wx,ev.wz,1850));
                var rel=relief(ev);if(rel!=null)rel.oceanTransform-=w*9.0*bell(e/155.0);
                double asym=.86+.14*StrictMath.tanh(sA/160),band=bell((Math.abs(sA)-265)/185)*asym;
                if(band>0){pc+=w*comp*seg*.38*band;var st=structure(ev);if(st!=null){double trStr=w*(.35+.65*comp)*seg*band;st.trThick+=trStr*12.0;}}
            }
        }
        if(ev.support!=null&&ev.support.base!=null&&ev.support.base.morph!=null&&conv>.28&&e>1450&&e<3950)
            ev.support.base.morph.far(e,sA,cA,cB,conv);
        return pc;
    }
    static double bell(double t){
        double a=Math.abs(t);if(a>=1)return 0;double q=1-a*a;return q*q;
    }
    private static double fastTanh(double x){
        if(x>=18)return 1;if(x<=-18)return -1;
        double ax=Math.abs(x);if(ax<.02){double x2=x*x;return x*(1-x2*(.3333333333333333-x2*.13333333333333333));}
        double e2=Math.exp(2*x);return (e2-1)/(e2+1);
    }
}
