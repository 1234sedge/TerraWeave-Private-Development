package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Legacy crust background after ocean LIP and passive submerged micro
 * continent (M2). No actual land/sea, elevation, thickness or lithology. */
public final class LateCrust {
    private LateCrust(){}
    public static final String STAGE="LATE_CRUST_BACKGROUND",VERSION="fluxdetail-lip-m2-v1";
    public enum Status { RESOLVED, UNRESOLVED_PAIR, UNRESOLVED_HOTSPOT }
    /** A source consumer may inspect but cannot inject this diagnostic
     * record into the privately-created authoritative Sample. */
    public record Values(double oceanLipRawProxy,double oceanLipWeight,double ridgeCoupledLipWeight,
            double passiveMicroRawProxy,double passiveMicroShelfWeight,double passiveMicroSpineWeight,
            double combinedRawProxy,double crustProxy){
        public Values{
            for(double v:new double[]{oceanLipRawProxy,oceanLipWeight,ridgeCoupledLipWeight,passiveMicroRawProxy,
                    passiveMicroShelfWeight,passiveMicroSpineWeight,combinedRawProxy,crustProxy})
                if(!Double.isFinite(v)||v<0)throw new IllegalArgumentException("nonfinite or negative late crust contribution");
            if(oceanLipWeight>1||ridgeCoupledLipWeight>oceanLipWeight||passiveMicroShelfWeight>1||
                    passiveMicroSpineWeight>1||crustProxy>1||
                    Double.doubleToRawLongBits(oceanLipRawProxy+passiveMicroRawProxy)!=Double.doubleToRawLongBits(combinedRawProxy))
                throw new IllegalArgumentException("inconsistent late crust values");
        }
    }
    public static final class Sample{
        private final PairCrust.Sample pair;
        private final Optional<PairCrust.OceanSupport> oceanSupport;
        private final Status status;
        private final Optional<Values> values;
        private Sample(PairCrust.SupportedPair supported,Status status,Values values){this.pair=supported.pair();this.oceanSupport=supported.oceanSupport();this.status=status;this.values=Optional.ofNullable(values);}
        public PairCrust.Sample pair(){return pair;}
        Optional<PairCrust.OceanSupport> oceanSupport(){return oceanSupport;}
        public WorldKey world(){return pair.world();}public Point position(){return pair.position();}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return VERSION;}
        public Status status(){return status;}public Optional<Values> values(){return values;}
        @Override public boolean equals(Object obj){return obj instanceof Sample s&&pair.equals(s.pair)&&oceanSupport.equals(s.oceanSupport)&&status==s.status&&values.equals(s.values);}
        @Override public int hashCode(){return Objects.hash(pair,oceanSupport,status,values);}
    }
    record Micro(double raw,double shelf,double spine){static final Micro ZERO=new Micro(0,0,0);}
    /** Original M2 five actual gates on early background and already
     * evaluated LIP weight. The same drifted type2 field is the sole source. */
    static Micro passiveMicro(long seed,double wx,double wz,double micro,double crust,PairCrust.OceanSupport support,double lipWeight){
        if(micro<=1e-4||crust>=.20)return Micro.ZERO;
        double gate=(1.0-smoothstep(.02,.20,crust))*(1.0-smoothstep(4.0,32.0,support.trench()))
                *(1.0-smoothstep(4.0,24.0,support.ridge()))*(1.0-smoothstep(.12,.42,support.backArcW()))
                *(1.0-smoothstep(.20,.55,lipWeight));
        if(gate<=1e-4)return Micro.ZERO;
        double mf=micro+.18*smoothstep(0.0,.14,micro)*perlinFbm(seed^0x31C22L,wx,wz,1350.0,2);
        double shelf=gate*smoothstep(.06,.42,mf);if(shelf<=1e-4)return Micro.ZERO;
        double spNoise=smoothstep(.18,.58,noise(seed^0x31C23L,wx,wz,1200.0,2));
        double spine=gate*smoothstep(.38,.75,mf)*spNoise;
        return new Micro(shelf*.38+spine*.22,shelf,spine);
    }
    static Values compose(double early,OceanLip.Result lip,Micro m){
        double combined=lip.raw()+m.raw();
        return new Values(lip.raw(),lip.weight(),lip.ridgeCoupledWeight(),m.raw(),m.shelf(),m.spine(),combined,
                combined>0.0?clamp01(early+combined):early);
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        return fromSupportedPair(PairCrust.sampleWithSupport(world,p,x,z,w),x,z,w);
    }
    record ElevationAux(double oceanExtraRel,double landLipRel,double landLipW,double lipOcThickKm,double landLipThickKm,
                        double oceanLipRel,double microM2Rel){}
    record ElevationSupported(Sample late,Optional<ElevationAux> aux){}
    static ElevationSupported withElevation(PairCrust.SagSupported sag,double x,double z,Scratch w){
        var supported=sag.base().supportedPair();var pair=supported.pair();
        if(pair.correctedCrustProxy().isEmpty()||supported.oceanSupport().isEmpty()||sag.morphology().isEmpty())
            return new ElevationSupported(new Sample(supported,Status.UNRESOLVED_PAIR,null),Optional.empty());
        double early=pair.correctedCrustProxy().orElseThrow();var support=supported.oceanSupport().orElseThrow();
        var extra=new OceanLip.ElevationExtra();
        var lip=OceanLip.evaluate(w,x,z,early,support,extra,sag.morphology().orElseThrow().mtn());
        if(lip.isEmpty())return new ElevationSupported(new Sample(supported,Status.UNRESOLVED_HOTSPOT,null),Optional.empty());
        var bg=pair.background();double wx=bg.frame().warpedXModel(),wz=bg.frame().warpedZModel();
        var m=passiveMicro(w.seed,wx,wz,bg.values().orElseThrow().submergedMicroProxy(),early,support,lip.orElseThrow().weight());
        double m2Rel=m.shelf()>1e-4?m.shelf()*(2.5*perlinFbm(w.seed^0x31C04L,wx,wz,520.0,2)):0.0;
        double combined=extra.oceanRel;combined+=m2Rel;
        var aux=new ElevationAux(combined,extra.landRel,extra.landW,extra.oceanThick,
                extra.landW*lerp(3.8,6.2,extra.landW),extra.oceanRel,m2Rel);
        return new ElevationSupported(new Sample(supported,Status.RESOLVED,compose(early,lip.orElseThrow(),m)),Optional.of(aux));
    }
    /** Internal same-call authority reuse; the next base stage must not
     * independently invoke pair or redefine early crust. */
    static Sample fromSupportedPair(PairCrust.SupportedPair supported,double x,double z,Scratch w){
        var pair=supported.pair();
        if(pair.correctedCrustProxy().isEmpty()||supported.oceanSupport().isEmpty())return new Sample(supported,Status.UNRESOLVED_PAIR,null);
        double early=pair.correctedCrustProxy().orElseThrow();
        var support=supported.oceanSupport().orElseThrow();
        var lip=OceanLip.evaluate(w,x,z,early,support);
        if(lip.isEmpty())return new Sample(supported,Status.UNRESOLVED_HOTSPOT,null);
        var before=pair.background();
        var m=passiveMicro(w.seed,before.frame().warpedXModel(),before.frame().warpedZModel(),
                before.values().orElseThrow().submergedMicroProxy(),early,support,lip.orElseThrow().weight());
        return new Sample(supported,Status.RESOLVED,compose(early,lip.orElseThrow(),m));
    }
}
