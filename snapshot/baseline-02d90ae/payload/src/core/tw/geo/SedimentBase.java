package tw.geo;

import java.util.Optional;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Original craton/platform/foreland sag stage. The base is still not
 * full relief; sediment here is a shape proxy, not a material inventory. */
public final class SedimentBase {
    private SedimentBase(){}
    public static final String STAGE="BASE_AFTER_LEGACY_SEDIMENT_SAG",VERSION="fluxdetail-sag-v1";
    public enum Status {RESOLVED,UNRESOLVED_BASE}
    public record LandSag(double cv,double cratExt,double upl,double crat,double cratH,
                          double platform,double forelandB,double coastal,double marineSed,double sed){}
    public record Values(double pairMtn,double foreland,double farComp,double land,
                         double reactThicknessKm,double postReactMtn,Optional<LandSag> landSag,double afterSagY){}
    public static final class Sample {
        private final IsostaticBase.Sample base;
        private final Optional<Values> values;
        private Sample(IsostaticBase.Sample b,Values v){base=b;values=Optional.ofNullable(v);}
        public IsostaticBase.Sample base(){return base;}
        public WorldKey world(){return base.world();}
        public Point position(){return base.position();}
        public Status status(){return values.isPresent()?Status.RESOLVED:Status.UNRESOLVED_BASE;}
        public Optional<Values> values(){return values;}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return VERSION;}
        @Override public boolean equals(Object o){return o instanceof Sample s&&base.equals(s.base)&&values.equals(s.values);}
        @Override public int hashCode(){return java.util.Objects.hash(base,values);}
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        var source=PairCrust.sampleWithSagSupport(world,p,x,z,w);
        return fromBaseAndSag(IsostaticBase.fromBaseSource(world,p,x,z,w,source.base()),source,w);
    }
    static Sample fromBaseAndSag(IsostaticBase.Sample base,PairCrust.SagSupported source,Scratch w){
        if(base.values().isEmpty()||source.morphology().isEmpty())return new Sample(base,null);
        var m=source.morphology().orElseThrow();
        var b=base.values().orElseThrow();
        var bg=base.pair().background();var f=bg.frame();
        double core=bg.values().orElseThrow().shiftedCoreProxy(),c=base.lateCrust().orElseThrow().values().orElseThrow().crustProxy();
        double wx=f.warpedXModel(),wz=f.warpedZModel(),mtn=m.mtn(),far=m.farComp(),land=smoothstep(.50,.66,c),react=0.0,Y=b.preSedimentBaseY();
        var sut=source.base().suture().orElseThrow();
        if(land>0.0&&far>1e-4){
            double clear=1.0-smoothstep(35.0,110.0,mtn);
            if(clear>1e-4){
                double sutCore=smoothstep(.08,.48,Math.max(sut.narrow(),.70*sut.wide()));
                double shape=.04*smoothstep(.35,.75,far)+.96*sutCore;
                double seg=.20+.80*smoothstep(-.22,.42,noise(w.seed^0x9E4C1L,wx,wz,2200.0,2));
                react=land*smoothstep(.58,.86,c)*clear*far*shape*seg*24.5;
                if(react>1e-4)mtn+=react*PairCrust.AIRY_B_PER_KM;
            }
        }
        LandSag sag=null;
        if(land>0){
            // Same point/seed as the optional memo in the original pair pass.
            double cv=noise(w.seed^0xC8A70L,wx,wz,11000,2);
            double ext=smoothstep(.05,.30,core)*smoothstep(.70,.90,c)*(1-smoothstep(10,60,mtn));
            double upl=smoothstep(.10,.30,cv),crat=ext*upl,cratH=0;
            if(crat>0)cratH=crat*28*(.8+.4*(.5+.5*noise(w.seed^0xC8A71L,wx,wz,6000,1)));
            double platform=ext*(1-upl),forelandB=smoothstep(1.0,7.0,m.foreland());
            double coastal=b.passiveMarginProxy()*(1-smoothstep(.66,.82,c));
            double marineSed=land*Math.max(platform,coastal)*(1-smoothstep(10,90,mtn))*(1-crat);
            double sed=Math.max(marineSed,land*forelandB*(1-smoothstep(10,90,mtn))*(1-crat));
            Y-=sed*Math.max(0,Y-64.8);
            sag=new LandSag(cv,ext,upl,crat,cratH,platform,forelandB,coastal,marineSed,sed);
        }
        return new Sample(base,new Values(m.mtn(),m.foreland(),far,land,react,mtn,Optional.ofNullable(sag),Y));
    }
}
