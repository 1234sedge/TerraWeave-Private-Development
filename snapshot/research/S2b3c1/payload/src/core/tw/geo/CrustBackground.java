package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.ContinentalSource;
import static tw.geo.TectonicContext.Point;

/** Drifted, pre-pair legacy continental/crust background. This class does
 * not model physical crust composition/thickness, final land/sea, real
 * time/speed or pair tectonics; no downstream field calls it yet. */
public final class CrustBackground {
    private CrustBackground(){}
    public static final String STAGE="DRIFTED_CRUST_PREPAIR";
    public static final String SOURCE_VERSION="fluxdetail-prepair-background-v1";
    private static final double DRIFT=1500,TAU=300,JITTER=420,JITTER_WL=1700,
            SKIP_EXACT=TAU*11.512926,NEGLIGIBLE=1e-5,RAMP=.16;
    public enum Status { RESOLVED, UNRESOLVED_POSITIVE_WEIGHT, UNRESOLVED_NO_ACTIVE_WEIGHT }
    public enum Selection { OUTSIDE_PREFILTER, BELOW_WEIGHT_CUTOFF, ACTIVE_KNOWN, ACTIVE_UNRESOLVED }
    /** All coordinates in model units, except velocities dimensionless old
     * proxy and field terms dimensionless. Gap/sec are diagnostics ONLY. */
    public record SourceContribution(double velocityXProxy,double velocityZProxy,
             double sourceXModel,double sourceZModel,double shiftedCoreProxy,
             double legacyGapDiagnostic,double legacySecondaryDiagnostic,double submergedMicroProxy,
             double crustProxy,Optional<ContinentalSource> dominantSource,
             Optional<ContinentalSource> legacySecondarySource){
        public SourceContribution{
            finite(velocityXProxy,velocityZProxy,sourceXModel,sourceZModel,shiftedCoreProxy,
                    legacyGapDiagnostic,legacySecondaryDiagnostic,submergedMicroProxy,crustProxy);
            unit(submergedMicroProxy);unit(crustProxy);Objects.requireNonNull(dominantSource);Objects.requireNonNull(legacySecondarySource);
            if(legacySecondarySource.isPresent()&&(dominantSource.isEmpty()||legacySecondarySource.equals(dominantSource)))
                throw new IllegalArgumentException("secondary visited mother must be distinct");
        }
    }
    /** Candidate delta is explicitly zero only for actual legacy single
     * plate frame. Jitter absent if no jitter path was evaluated. */
    public record Contribution(long plateId,boolean microPlate,double deltaModel,
              OptionalDouble jitterModel,double rawWeight,Selection selection,
              Optional<SourceContribution> source){
        public Contribution{
            finite(deltaModel,rawWeight);Objects.requireNonNull(jitterModel);Objects.requireNonNull(selection);Objects.requireNonNull(source);
            if(jitterModel.isPresent())finite(jitterModel.getAsDouble());
            boolean active=selection==Selection.ACTIVE_KNOWN||selection==Selection.ACTIVE_UNRESOLVED;
            if(active!=(rawWeight>0)||(!active&&rawWeight!=0)||source.isPresent()!=(selection==Selection.ACTIVE_KNOWN))
                throw new IllegalArgumentException("inconsistent candidate weight or source status");
        }
    }
    /** Normalized old pre-pair values; legacy secondary/gap never drive
     * this field and have no continuity/physical distance contract. */
    public record Values(double crustProxy,double shiftedCoreProxy,
             double legacyGapDiagnostic,double legacySecondaryDiagnostic,double submergedMicroProxy,
             double mixedVelocityXProxy,double mixedVelocityZProxy){
        public Values{finite(crustProxy,shiftedCoreProxy,legacyGapDiagnostic,legacySecondaryDiagnostic,
           submergedMicroProxy,mixedVelocityXProxy,mixedVelocityZProxy);unit(crustProxy);unit(submergedMicroProxy);}
    }
    public record Frame(long winningPlateId,double warpedXModel,double warpedZModel,double coastShapeProxy,
                        int candidates,int prefiltered,int active,double rawWeightTotal){
        public Frame{
            finite(warpedXModel,warpedZModel,coastShapeProxy,rawWeightTotal);
            if(candidates<1||prefiltered<0||active<0||active>prefiltered||prefiltered>candidates||rawWeightTotal<0)
                throw new IllegalArgumentException("inconsistent frame counts");
        }
    }
    /** Only this stage creates authoritative sampled results. All
     * candidates/weights remain inspectable even when no aggregate exists. */
    interface Evidence { Frame frame(); Status status(); Optional<Values> values(); List<Contribution> contributions(); }
    private record InternalEvidence(Frame frame,Status status,Optional<Values> values,List<Contribution> contributions) implements Evidence {
        InternalEvidence {contributions=List.copyOf(contributions);}
    }
    private record ModelCenter(double xModel,double zModel){}
    public static final class Sample implements Evidence{
        private final WorldKey world;private final Object point;private final Frame frame;
        private final Status status;private final Optional<Values> values;private final List<Contribution> contributions;
        private Sample(WorldKey world,Object point,Frame frame,Status status,Values values,List<Contribution> contributions){
            this.world=world;this.point=point;this.frame=frame;this.status=status;this.values=Optional.ofNullable(values);this.contributions=List.copyOf(contributions);
        }
        public WorldKey world(){return world;}public Point position(){if(point instanceof Point p)return p;throw new IllegalStateException("internal model center is not a public Point");}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return SOURCE_VERSION;}
        public Frame frame(){return frame;}public Status status(){return status;}
        public Optional<Values> values(){return values;}public List<Contribution> contributions(){return contributions;}
        @Override public boolean equals(Object o){return o instanceof Sample s&&world.equals(s.world)&&point.equals(s.point)&&frame.equals(s.frame)&&status==s.status&&values.equals(s.values)&&contributions.equals(s.contributions);}
        @Override public int hashCode(){return Objects.hash(world,point,frame,status,values,contributions);}
    }
    private static void finite(double... v){for(double d:v)if(!Double.isFinite(d))throw new IllegalArgumentException("nonfinite crust evidence");}
    private static void unit(double d){if(d<0||d>1)throw new IllegalArgumentException("unit crust proxy");}
    static Sample sample(WorldKey world,Point point,double x,double z,Scratch w){
        return sample(world,point,candidateFrame(w,x,z),w);
    }
    static Sample sample(WorldKey world,Point point,CandidateFrame frame,Scratch w){
        Objects.requireNonNull(world);Objects.requireNonNull(point);
        return (Sample)compute(world,point,frame,w,false);
    }
    /** Same source kernel for a bounded, non-published model-center query.
     * No fake public world Point; model coordinates are owned by the caller. */
    static Evidence internal(CandidateFrame frame,Scratch w){return compute(null,null,frame,w,true);}
    static Sample modelSample(WorldKey world,double x,double z,CandidateFrame frame,Scratch w){
        PairCrust.requireInternalModel(world,x,z,w);
        var e=internal(frame,w);
        return new Sample(world,new ModelCenter(x,z),e.frame(),e.status(),e.values().orElse(null),e.contributions());
    }
    private static Evidence evidence(WorldKey world,Point point,Frame frame,Status status,Values v,List<Contribution> contributions,boolean internal){
        return internal?new InternalEvidence(frame,status,Optional.ofNullable(v),contributions):
            new Sample(world,point,frame,status,v,contributions);
    }
    private static Evidence compute(WorldKey world,Point point,CandidateFrame frame,Scratch w,boolean internal){
        w.beginDriftedQuery();
        double wx=frame.hard().wx(),wz=frame.hard().wz();
        double coast=PANGAEA_SHAPE*perlinFbm(w.seed^0x9A27L,wx,wz,PANGAEA_SHAPE_WL,5);
        int pre=0,active=0;
        boolean single=frame.candidates().size()==1;
        for(PlateDelta d:frame.candidates())if(single||d.deltaModel()-JITTER<=SKIP_EXACT)pre++;
        boolean onlyPrefilter=pre==1;
        double cw=0,crust=0,core=0,gap=0,sec=0,micro=0,vx=0,vz=0;boolean unresolved=false;
        var contributions=new ArrayList<Contribution>(frame.candidates().size());
        for(PlateDelta d:frame.candidates()){
            Plate p=d.plate();double delta=d.deltaModel(),om=0;
            OptionalDouble jit=OptionalDouble.empty();
            Selection selection=Selection.OUTSIDE_PREFILTER;
            SourceContribution source=null;
            if(single||delta-JITTER<=SKIP_EXACT){
                selection=Selection.BELOW_WEIGHT_CUTOFF;
                if(onlyPrefilter)om=1.0;
                else{
                    double j=JITTER*noise(mix(w.seed,p.id()),wx,wz,JITTER_WL,2),dj=delta+j;
                    jit=OptionalDouble.of(j);
                    if(dj<=SKIP_EXACT){double weight=Math.exp(-dj/TAU);if(weight>=NEGLIGIBLE)om=weight;}
                }
                if(om>0){
                    active++;
                    PlateMotion.Record motion=PlateMotion.at(w,p);
                    if(!motion.known()){
                        unresolved=true;selection=Selection.ACTIVE_UNRESOLVED;cw+=om;
                    }else{
                        selection=Selection.ACTIVE_KNOWN;
                        PlateMotion.Vector v=PlateMotion.velocity(motion,wx,wz);
                        double fx=wx-DRIFT*v.x(),fz=wz-DRIFT*v.z();
                        var f=ContinentalField.evaluate(w,fx,fz,true);
                        double raw=f.scalar()-PANGAEA_THRESHOLD,ci=smoothstep(-RAMP,RAMP,raw+coast);
                        source=new SourceContribution(v.x(),v.z(),fx,fz,raw,f.gap(),f.secondary(),f.micro(),ci,
                                 f.dominantSource().map(s->new ContinentalSource(s.gx(),s.gz())),
                                 f.secondarySource().map(s->new ContinentalSource(s.gx(),s.gz())));
                        if(onlyPrefilter){
                            cw=1;crust=ci;core=raw;gap=f.gap();sec=f.secondary();micro=f.micro();vx=v.x();vz=v.z();
                        }else{
                            crust+=om*ci;core+=om*raw;gap+=om*f.gap();sec+=om*f.secondary();
                            micro+=om*f.micro();vx+=om*v.x();vz+=om*v.z();cw+=om;
                        }
                    }
                }
            }
            contributions.add(new Contribution(p.id(),p.micro(),delta,jit,om,selection,Optional.ofNullable(source)));
        }
        Frame summary=new Frame(frame.hard().plateId(),wx,wz,coast,frame.candidates().size(),pre,active,cw);
        if(unresolved)return evidence(world,point,summary,Status.UNRESOLVED_POSITIVE_WEIGHT,null,contributions,internal);
        if(!(cw>0))return evidence(world,point,summary,Status.UNRESOLVED_NO_ACTIVE_WEIGHT,null,contributions,internal);
        if(!onlyPrefilter){crust/=cw;core/=cw;gap/=cw;sec/=cw;micro/=cw;vx/=cw;vz/=cw;}
        return evidence(world,point,summary,Status.RESOLVED,new Values(crust,core,gap,sec,micro,vx,vz),contributions,internal);
    }
}
