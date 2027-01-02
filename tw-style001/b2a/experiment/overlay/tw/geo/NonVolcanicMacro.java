package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Original macro(false) non-volcanic geometry and explicit uncapped
 * volcanic-center base. Source geometry excludes visible volcanic addends
 * only, retaining background thermal and other genuine macro mechanisms.
 * Not yet the final public interpolated macro height. */
public final class NonVolcanicMacro {
    private NonVolcanicMacro(){}
    public static final String STAGE="MACRO_NON_VOLCANIC_GEOMETRY",VERSION="fluxdetail-macro-nonvolcanic-v1";
    public enum Status { RESOLVED, UNRESOLVED_SOURCE }
    public record Geometry(double base,double sedimentSag,double nominalSialThicknessKm,double nominalTotalThicknessKm,
                           double buoyancyTotal,double thermalTotal,double wedgeDb,double isoFull,
                           double mountainEnvelope,double mountainDelta,double paleoThicknessKm,
                           double folds,double basinRange,double hillProvince,double hillRelief,
                           double dome,double domeWeight,double regionalRaw,double regionalDetail,
                           double trench,double forearc,double forearcGate,double transform,double foreland,
                           double oceanExtraRel,double landLipRel,double microM1Rel,double coastCrust){}
    public record Components(double base,double tect,double detail,double coastGate,double coastRelief,
                             double uncappedY,double queryWithoutVisibleVolcanoY){}
    public static final class Sample{
        private final ElevationSources.Sample source;private final Optional<Geometry> geometry;
        private final Optional<Components> centerBase;
        private Sample(ElevationSources.Sample source,Geometry g,Components base){this.source=source;geometry=Optional.ofNullable(g);centerBase=Optional.ofNullable(base);}
        public WorldKey world(){return source.sediment().world();}
        public Point position(){return source.sediment().position();}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return VERSION;}
        public Status status(){return geometry.isPresent()?Status.RESOLVED:Status.UNRESOLVED_SOURCE;}
        public Optional<Geometry> geometry(){return geometry;}
        /** True uncapped original vbase guard semantics (visible volcano inputs zero). */
        public Optional<Components> centerBase(){return centerBase;}
        public SedimentBase.Sample sediment(){return source.sediment();}
        ElevationSources.Sample source(){return source;}
        @Override public boolean equals(Object obj){return obj instanceof Sample s&&source.equals(s.source)&&geometry.equals(s.geometry)&&centerBase.equals(s.centerBase);}
        @Override public int hashCode(){return Objects.hash(source,geometry,centerBase);}
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        return fromSource(ElevationSources.sample(world,p,x,z,w),x,z,w);
    }
    // Private-chain support only; never returned to public callers.
    static Sample climateNodeGeometry(WorldKey world,MacroGrid4.SupportQuery q,Scratch w){
        MacroGrid4.requireSupport(world,w,q);
        return fromSource(ElevationSources.model(world,q.x,q.z,w),q.x,q.z,w);
    }
    private static Sample fromSource(ElevationSources.Sample src,double x,double z,Scratch w){
        if(src.sediment().values().isEmpty()||src.thermalSwell().isEmpty()||src.lip().isEmpty()||src.pair().relief().isEmpty()||src.pair().structure().structure().isEmpty())
            return new Sample(src,null,null);
        var g=calculate(w.seed,src);
        return new Sample(src,g,compose(w.seed,x,z,g,0.0,0.0));
    }
    /** Internal exact legacy guarded center; no public Point, cap or visible
     * volcanic call. Only the uncapped finite scalar leaves this chain. */
    static OptionalDouble guardedCenterModel(WorldKey world,double x,double z,Scratch w){
        PairCrust.requireInternalModel(world,x,z,w);
        var src=ElevationSources.model(world,x,z,w);
        if(src.sediment().values().isEmpty()||src.thermalSwell().isEmpty()||src.lip().isEmpty()||src.pair().relief().isEmpty()||src.pair().structure().structure().isEmpty())return OptionalDouble.empty();
        return OptionalDouble.of(compose(w.seed,x,z,calculate(w.seed,src),0.0,0.0).uncappedY());
    }
    private static Geometry calculate(long seed,ElevationSources.Sample src){
        var sag=src.sediment();var s=sag.values().orElseThrow();var b=sag.base().values().orElseThrow();
        var st=src.pair().structure().structure().orElseThrow();var rel=src.pair().relief().orElseThrow();
        var lip=src.lip().orElseThrow();var p=src.pair().structure().sag().base();var o=p.supportedPair().oceanSupport().orElseThrow();
        var bg=p.supportedPair().pair().background();double wx=bg.frame().warpedXModel(),wz=bg.frame().warpedZModel();
        var sut=p.suture().orElseThrow();var bs=p.baseSupport().orElseThrow();
        double c=sag.base().lateCrust().orElseThrow().values().orElseThrow().crustProxy(),cBase=b.prepairCrustProxy(),cs=b.coastCrustProxy();
        double land=s.land(),mtn=s.postReactMtn(),base=s.afterSagY(),sedSag=Math.max(0.0,b.preSedimentBaseY()-base);
        double sed=0,crat=0,cratH=0,upl=0,cratExt=0,forelandB=0,coastal=0,cv=0;
        if(s.landSag().isPresent()){var ls=s.landSag().orElseThrow();sed=ls.sed();crat=ls.crat();cratH=ls.cratH();upl=ls.upl();cratExt=ls.cratExt();forelandB=ls.forelandB();coastal=ls.coastal();cv=ls.cv();}
        double e1=p.softE1Model().orElse(1e9),baSeaMask=1.0-.96*clamp01(o.backArcW());
        double along=mtn>0?1+.30*noise(seed^0x3A11EL,wx,wz,3400,2):1;
        double mEnv=mtn*along*baSeaMask,mountain=mEnv>0?mEnv:0;
        double foldShelf=smoothstep(.36,.74,cBase)*lerp(.42,1.0,smoothstep(.48,.80,cBase));
        double folds=rel.fold()*76*foldShelf,basinRange=rel.brAcc()*65*land,hillProv=0,hillRel=0;
        if(land>0){
            double burial=1.0-.50*Math.max(forelandB,coastal),sutHills=smoothstep(.25,.75,sut.wide())*burial;
            double uplHills=.6*upl*(1-cratExt)*(1-sed),pv=Math.max(sutHills,uplHills);
            hillProv=pv*land*smoothstep(.62,.90,c)*(1-.5*crat)*(1-smoothstep(40,140,mtn));
            if(hillProv>0)hillRel=hillProv*100*.20;
        }
        double paleoThick=0.0,paleoShelf=smoothstep(.34,.72,cBase);
        if(paleoShelf>1e-4&&sut.wide()>1e-4){
            double burial=1.0-.55*Math.max(forelandB,coastal),eGate=smoothstep(550,1500,e1);
            double interior=eGate*paleoShelf*burial*(1.0-smoothstep(30,95,mtn));
            if(interior>1e-4){
                double seg=.12+.88*smoothstep(-.28,.36,perlin(seed^0x9A2F1L,wx,wz,2600.0));
                double shape=.72*sut.narrow()+.28*sut.wide()*smoothstep(.15,.65,sut.wide());
                paleoThick=interior*14.5*shape*seg;
            }
        }
        double sial=st.thickRidgeKm()*along*baSeaMask+st.thickPlatKm()*baSeaMask+s.reactThicknessKm()+paleoThick+lip.landLipThickKm();
        double total=b.nominalBaseThicknessKmProxy()+sial+st.accrThickKm()+lip.lipOcThickKm()+st.trThickKm();
        double buoy=b.nominalBuoyancyKmProxy()+((IsostaticBase.RHO_MANTLE-IsostaticBase.RHO_CONT)/IsostaticBase.RHO_MANTLE)*sial
                +((IsostaticBase.RHO_MANTLE-2.72)/IsostaticBase.RHO_MANTLE)*st.accrThickKm()
                +((IsostaticBase.RHO_MANTLE-2.92)/IsostaticBase.RHO_MANTLE)*(lip.lipOcThickKm()+st.trThickKm());
        double arcRep=b.arcRepresentationWeight(),wedge=arcRep>1e-4?(st.arcWedgeDb()/Math.max(1e-4,bs.arcRepW()))*arcRep:0.0;
        double thermal=b.thermalBuoyancyKmProxy()+wedge+src.thermalSwell().orElseThrow()+(st.shoulder()*land+cratH)/IsostaticBase.GAMMA_LAND;
        double iso=IsostaticBase.airyElevation(buoy,thermal)-sedSag;
        double reg=land>0?noise(seed^0xC7D8EL,wx,wz,6000,2):0.0;
        double dome=0,domeW=0;
        if(land>0){
            double clear=land*(1.0-smoothstep(30.0,95.0,mtn))*(1.0-.65*smoothstep(18.0,65.0,st.plateau()))*(1.0-.75*lip.landLipW());
            if(clear>1e-4){
                double sutDome=0,sutAct=smoothstep(.18,.68,sut.narrow())*smoothstep(.20,.72,upl)*smoothstep(.08,.38,cratExt);
                if(sutAct>1e-4){double mod=.45+.55*smoothstep(-.15,.45,noise1(seed^0xD03E2L,wx,wz,2600.0));sutDome=sutAct*mod*40.0;}
                double swellDome=0;
                if(cv>.20&&cratExt>.08){
                    double eGate=smoothstep(800.0,1800.0,e1);
                    if(eGate>1e-4){double peak=smoothstep(.24,.66,cv)*smoothstep(.18,.62,reg)*smoothstep(.08,.36,cratExt)*eGate;swellDome=peak*50.0;}
                }
                double raw=(sutDome+swellDome)*clear;if(raw>1e-4){dome=78.0*raw/(78.0+raw);domeW=clamp01(dome/38.0);}
            }
        }
        double fade=smoothstep(.18,.62,Math.max(c,smoothstep(50.0,68.0,iso)));
        double mountainDelta=fade*(mountain-mEnv)+paleoThick*PairCrust.AIRY_B_PER_KM*(1.0-1.0);
        double detail=0.0;
        if(land>0){
            double regional=26*reg;
            if(regional<0){double rLim=Math.max(.5,base-66);regional=-rLim*(1-Math.exp(regional/rLim));}
            double sedFlat=sed*(1.0-.45*sut.wide());
            detail+=land*(1-.85*sedFlat)*(regional*smoothstep(.55,.80,c)+0.0);
            detail*=1.0-.85*clamp01(o.backArcW());
        }
        return new Geometry(base,sedSag,sial,total,buoy,thermal,wedge,iso,mEnv,mountainDelta,paleoThick,folds,basinRange,hillProv,hillRel,dome,domeW,reg,detail,o.trench(),rel.forearc(),1-smoothstep(.48,.56,cs),rel.transform(),s.foreland(),lip.oceanExtraRel(),lip.landLipRel(),rel.microM1Rel(),cs);
    }
    /** Preserve original query addition and coastal gate before removing
     * visible volcanic contribution; centerBase is compose(0,0), not query
     * nonVolc after the latter's original coast gate. */
    static Components compose(long seed,double x,double z,Geometry g,double hs,double arcV){
        return compose(seed,x,z,g,hs,arcV,1.0);
    }
    /** B2a isolated diagnostic overload: no production caller changes.
     * Keep the original composition and its dependent coastal gate together. */
    static Components compose(long seed,double x,double z,Geometry g,double hs,double arcV,double hillScale){
        if(hillScale!=1.0&&hillScale!=0.75)throw new IllegalArgumentException("unsupported hill experiment factor");
        double tectRel=g.mountainDelta+g.folds+g.basinRange+(g.hillRelief*hillScale)-g.trench-g.forearc*g.forearcGate+g.transform-g.foreland
                +hs+g.dome+arcV+g.oceanExtraRel+g.landLipRel+g.microM1Rel;
        double base=g.base,tect=(g.isoFull-base)+tectRel,detail=g.regionalDetail;
        double cg=PairCrust.bell((base+tect+detail-IsostaticBase.NATIVE_SEA_DATUM_Y)/30)*PairCrust.bell((g.coastCrust-.55)/.42);
        double coastRel=0;
        if(cg>0){coastRel=cg*22*perlinFbmP(seed^0xC0A58L,x,z,1024,6,.78);detail+=coastRel;}
        return new Components(base,tect,detail,cg,coastRel,base+tect+detail,base+(tect-hs-arcV)+detail);
    }
    // Bounds of the existing capped macro authority, not final terrain Y.
    static final double CAPPED_MIN=-56.0,CAPPED_MAX=444.0;
    static boolean isCappedHeight(double h){return Double.isFinite(h)&&h>=CAPPED_MIN&&h<=CAPPED_MAX;}
    static double cap(double h){
        if(h>372){double d=h-372,span=CAPPED_MAX-372;h=372+span*d/Math.sqrt(span*span+d*d);}
        if(h<-36)h=-36-(-36-CAPPED_MIN)*StrictMath.tanh((-36-h)/(-36-CAPPED_MIN));
        return h;
    }
}
