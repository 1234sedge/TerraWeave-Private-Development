package tw.geo;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Original nominal pre-sediment isostatic base elevation only.
 * This continuous raw world-Y proxy is not complete macro relief, water
 * surface, terrain F-cap output, or actual geophysical material thickness. */
public final class IsostaticBase {
    private IsostaticBase(){}
    public static final String STAGE="ISOSTATIC_BASE_BEFORE_SEDIMENT",VERSION="fluxdetail-base-isostasy-v1";
    public enum Status { RESOLVED, UNRESOLVED_PAIR_SUPPORT, UNRESOLVED_AGE, UNRESOLVED_LATE_CRUST }
    public record Values(boolean coastRefined,double rawLateCrustProxy,double coastCrustProxy,
            double prepairCrustProxy,double coastBaseCrustProxy,double passiveMarginProxy,double effectivePassiveProxy,
            double shelfBreakProxy,double shelfGate,double backArcThinningProxy,double representationWeightSum,
            double arcRepresentationWeight,double nominalBaseThicknessKmProxy,double nominalDensityProxy,double nominalBuoyancyKmProxy,
            double oceanThermalMaskProxy,double blendedOceanAgeProxy,double thermalBuoyancyKmProxy,double preSedimentBaseY){
        public Values{
            for(double v:new double[]{rawLateCrustProxy,coastCrustProxy,prepairCrustProxy,coastBaseCrustProxy,passiveMarginProxy,
                    effectivePassiveProxy,shelfBreakProxy,shelfGate,backArcThinningProxy,representationWeightSum,arcRepresentationWeight,
                    nominalBaseThicknessKmProxy,nominalDensityProxy,nominalBuoyancyKmProxy,oceanThermalMaskProxy,
                    blendedOceanAgeProxy,thermalBuoyancyKmProxy,preSedimentBaseY})
                if(!Double.isFinite(v))throw new IllegalArgumentException("nonfinite base value");
        }
    }
    public static final class Sample{
        private final WorldKey world;private final Point point;private final PairCrust.BaseSupported source;
        private final LateCrust.Sample late;private final Status status;private final Optional<Values> values;
        private Sample(WorldKey world,Point p,PairCrust.BaseSupported source,LateCrust.Sample late,Status status,Values values){
            this.world=world;point=p;this.source=source;this.late=late;this.status=status;this.values=Optional.ofNullable(values);
        }
        public WorldKey world(){return world;}public Point position(){if(point==null)throw new IllegalStateException("internal model center not public");return point;}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return VERSION;}
        public PairCrust.Sample pair(){return source.supportedPair().pair();}
        public Optional<LateCrust.Sample> lateCrust(){return Optional.ofNullable(late);}
        public Status status(){return status;}public Optional<Values> values(){return values;}
        // Actual same-call source for subsequent stratified physical stages.
        PairCrust.BaseSupported baseSource(){return source;}
        @Override public boolean equals(Object obj){return obj instanceof Sample s&&world.equals(s.world)&&point.equals(s.point)&&source.equals(s.source)
                &&Objects.equals(late,s.late)&&status==s.status&&values.equals(s.values);}
        @Override public int hashCode(){return Objects.hash(world,point,source,late,status,values);}
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        return fromBaseSource(world,p,x,z,w,PairCrust.sampleWithBaseSupport(world,p,x,z,w));
    }
    static Sample fromBaseSource(WorldKey world,Point p,double x,double z,Scratch w,PairCrust.BaseSupported source){
        if(source.baseSupport().isEmpty()||source.supportedPair().oceanSupport().isEmpty())
            return new Sample(world,p,source,null,Status.UNRESOLVED_PAIR_SUPPORT,null);
        if(source.oceanAge().isEmpty())return new Sample(world,p,source,null,Status.UNRESOLVED_AGE,null);
        return fromBaseAndLate(world,p,w,source,LateCrust.fromSupportedPair(source.supportedPair(),x,z,w));
    }
    static Sample fromBaseAndLate(WorldKey world,Point p,Scratch w,PairCrust.BaseSupported source,LateCrust.Sample late){
        if(source.baseSupport().isEmpty()||source.supportedPair().oceanSupport().isEmpty())return new Sample(world,p,source,null,Status.UNRESOLVED_PAIR_SUPPORT,null);
        if(source.oceanAge().isEmpty())return new Sample(world,p,source,null,Status.UNRESOLVED_AGE,null);
        if(late.values().isEmpty())return new Sample(world,p,source,late,Status.UNRESOLVED_LATE_CRUST,null);
        return new Sample(world,p,source,late,Status.RESOLVED,calculate(w.seed,source,late));
    }
    /** Native source-world Y reference for this fixed geology/macro model.
     * The Airy proxy below and subsequent macro elevations retain this datum;
     * a requested target vertical profile is not this source sea plane. */
    public static final double NATIVE_SEA_DATUM_Y=63.0;
    static boolean belowNativeSea(double nativeY){return nativeY<NATIVE_SEA_DATUM_Y;}
    static final double RHO_MANTLE=3.30,RHO_OCEAN=2.95,RHO_CONT=2.80,RHO_MICRO_CONT=2.82;
    private static final double B_SEA_KM=((RHO_MANTLE-RHO_CONT)/RHO_MANTLE)*33.0;
    static final double GAMMA_LAND=1000.0/22.0,GAMMA_SEA=24.2,AIRY_DB_TRANS=.08;
    private static final double THERM_E180=Math.exp(-.38*Math.sqrt(181.0/25.0)-180.0/85.0);
    static double thermalBuoyancy(double age){
        double t=clamp01(age)*180.0;
        double e=Math.exp(-.38*Math.sqrt((t+1.0)/25.0)-t/85.0);
        return 2.45*Math.max(0.0,(e-THERM_E180)/(1.0-THERM_E180));
    }
    static double airyElevation(double buoy,double thermal){
        double db=buoy-B_SEA_KM+thermal,rad=Math.sqrt(db*db+AIRY_DB_TRANS*AIRY_DB_TRANS);
        return NATIVE_SEA_DATUM_Y+.5*(GAMMA_LAND+GAMMA_SEA)*db+.5*(GAMMA_LAND-GAMMA_SEA)*(rad-AIRY_DB_TRANS);
    }
    private static Values calculate(long seed,PairCrust.BaseSupported source,LateCrust.Sample late){
        var pair=source.supportedPair().pair();var bg=pair.background();
        var b=source.baseSupport().orElseThrow();var o=source.supportedPair().oceanSupport().orElseThrow();
        var l=late.values().orElseThrow();
        double wx=bg.frame().warpedXModel(),wz=bg.frame().warpedZModel(),coastN=bg.frame().coastShapeProxy(),
            crust=bg.values().orElseThrow().crustProxy(),cw=bg.frame().rawWeightTotal();
        // The old single-plate sentinel maps to passive 1; no invented distance.
        double passive=smoothstep(1500.0,3800.0,source.softE1Model().orElse(1e9));
        double early=pair.correctedCrustProxy().orElseThrow(),rawLate=l.combinedRawProxy();
        double c0=rawLate>0.0?early+rawLate:crust+pair.rawCorrectionProxy().orElseThrow();
        double crustS=0;boolean needCs=false;
        if(crust<1.0||c0<1.0){
            boolean near=false;
            for(var a:bg.contributions())if(a.rawWeight()>0&&a.source().orElseThrow().shiftedCoreProxy()>-.60){near=true;break;}
            if(near){
                needCs=true;
                double coastFine=lerp(.12,1.0,passive)*.45*perlinFbmP(seed^0xC0A57L,wx,wz,2000.0,5,.72);
                for(var a:bg.contributions())if(a.rawWeight()>0){
                    double fRaw=a.source().orElseThrow().shiftedCoreProxy();
                    double cf=coastFine*smoothstep(-.60,-.35,fRaw);
                    crustS+=a.rawWeight()*smoothstep(-.16,.16,fRaw+coastN+cf);
                }
            }
        }
        double cs=c0>=1.0?1.0:needCs?clamp01(c0+(crustS/cw-crust)*(1-smoothstep(.72,1.0,c0))):clamp01(c0);
        double microW=clamp01(Math.max(b.microM1W(),l.passiveMicroShelfWeight()));
        double effPass=Math.max(passive,Math.max(l.oceanLipWeight(),microW)),cb=lerp(.52,.34,effPass);
        double cBase=clamp01(crust),csBase=crust>=1.0?1.0:(needCs?clamp01(crust+(crustS/cw-crust)*(1.0-smoothstep(.72,1.0,crust))):cBase);
        double shelfGate=smoothstep(.04,cb,cBase);
        double tBase=7.0+(31.2-7.0)*shelfGate+(33.0-31.2)*smoothstep(cb,.56,csBase)*shelfGate
                +(33.44-33.0)*smoothstep(.53,.68,csBase)*shelfGate+(33.58-33.44)*smoothstep(.64,.95,cBase);
        double rho=lerp(RHO_OCEAN,RHO_CONT,smoothstep(.02,.52,cBase));
        double openThin=clamp01(b.openThinFactor());
        if(openThin>1e-4){tBase=lerp(tBase,7.0,openThin);rho=lerp(rho,RHO_OCEAN,openThin);}
        // Independent original signed horst and strait supports, not inferred
        // from the existing pair crust correction.
        double baThin=clamp01(o.backArcW()),horst=Math.max(-1.0,Math.min(1.0,b.baTransHorstKm()));
        double baActive=smoothstep(.24,.50,baThin);
        double baPos=smoothstep(.12,.52,horst)*(1.0-smoothstep(.68,.92,baThin));
        double baEff=baThin>1e-4?clamp01(baThin*(1.0-.92*baPos)+.28*Math.max(0.0,-horst)*baActive):0.0;
        double baLift=baPos*baActive*3.8,tBasePreBa=tBase;
        if(baEff>1e-4){tBase=lerp(tBase,Math.min(tBase,9.5),baEff);rho=lerp(rho,RHO_OCEAN,baEff);}
        if(baLift>1e-4)tBase=Math.min(tBase+baLift,tBasePreBa+1.5*baActive);
        if(b.baStraitThinW()>1e-4)tBase=lerp(tBase,Math.min(tBase,24.5),clamp01(b.baStraitThinW()));
        if(b.riftThinKm()>1e-4)tBase=Math.max(7.0,tBase-b.riftThinKm()*smoothstep(.30,.65,cBase));
        double cBaseThin=cBase*(1.0-openThin),ocSlot=1.0-smoothstep(.28,.58,cBaseThin);
        double uM1=clamp01(b.microM1W()*2.00),m1Rep=uM1*(2.0-uM1)*ocSlot;
        double uM2=clamp01(l.passiveMicroShelfWeight()*1.25),m2Rep=uM2*(2.0-uM2)*ocSlot;
        double microRep=Math.max(m1Rep,m2Rep);
        double tM1=32.5+9.5*clamp01(b.microM1SpineW()/Math.max(.06,b.microM1W()));
        double tM2=29.5+9.8*clamp01(l.passiveMicroSpineWeight()/Math.max(.08,l.passiveMicroShelfWeight()));
        double tMicro=m1Rep>=m2Rep?tM1:tM2;
        double uArc=clamp01(b.arcRepW()*1.35),arcRep=uArc*(2.0-uArc)*ocSlot;
        double tArc=arcRep>1e-4?(b.arcThickKm()/Math.max(1e-4,b.arcRepW())):7.0;
        double repSum=microRep+arcRep;
        if(repSum>1e-4){
            double repTot=Math.min(1.0,repSum),fMicro=microRep/repSum,fArc=arcRep/repSum;
            double tRep=fMicro*tMicro+fArc*tArc,rhoRep=fMicro*RHO_MICRO_CONT+fArc*2.83;
            tBase=lerp(tBase,Math.max(tBase,tRep),repTot);rho=lerp(rho,rhoRep,repTot);
        }
        double buoy=((RHO_MANTLE-rho)/RHO_MANTLE)*tBase;
        double oceanMask=(1.0-smoothstep(.15,.45,cBaseThin))*(1.0-baEff)*(1.0-Math.min(1.0,repSum));
        double age=source.oceanAge().orElseThrow().ageProxy(),thermal=0.0;
        if(oceanMask>0.0)thermal+=oceanMask*thermalBuoyancy(age);
        if(baEff>0.0)thermal+=baEff*thermalBuoyancy(.28);
        double base=airyElevation(buoy,thermal);
        return new Values(needCs,c0,cs,cBase,csBase,passive,effPass,cb,shelfGate,baEff,repSum,arcRep,tBase,rho,buoy,oceanMask,age,thermal,base);
    }
}
