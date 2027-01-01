package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Actual original macro(false) raw evaluation. Public grid4/AABB sampling
 * is a separate next step; no terminal Minecraft terrain cap or water. */
public final class MacroHeight{
    private MacroHeight(){}
    public static final String STAGE="MACRO_HEIGHT_RAW_EVAL",VERSION="fluxdetail-macro-v1";
    public enum Status {RESOLVED,UNRESOLVED_SOURCE,UNRESOLVED_VOLCANO}
    public record Values(double hotspotRelief,double arcReliefRaw,double arcRelief,double coreBaseDelta,
                         double base,double tect,double detail,double queryWithoutVisibleVolcanoY,double uncappedY,double macroY){}
    public static final class Sample{
        private final NonVolcanicMacro.Sample geometry;private final Status status;private final Optional<Values> values;
        private Sample(NonVolcanicMacro.Sample g,Status status,Values v){geometry=g;this.status=status;values=Optional.ofNullable(v);}
        public WorldKey world(){return geometry.world();}public Point position(){return geometry.position();}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return VERSION;}
        public NonVolcanicMacro.Sample geometry(){return geometry;}public Status status(){return status;}public Optional<Values> values(){return values;}
        @Override public boolean equals(Object o){return o instanceof Sample s&&geometry.equals(s.geometry)&&status==s.status&&values.equals(s.values);}
        @Override public int hashCode(){return Objects.hash(geometry,status,values);}
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        return complete(world,NonVolcanicMacro.sample(world,p,x,z,w),x,z,w,null);
    }
    // Same complete height, including visible/core and macro cap; return
    // only scalar for internal support, not a Sample with fake Point.
    static OptionalDouble climateNodeY(WorldKey world,MacroGrid4.SupportQuery q,Scratch w){
        MacroGrid4.requireSupport(world,w,q);
        var v=complete(world,NonVolcanicMacro.climateNodeGeometry(world,q,w),q.x,q.z,w,q).values();
        return v.isPresent()?OptionalDouble.of(v.orElseThrow().macroY()):OptionalDouble.empty();
    }
    private static Sample complete(WorldKey world,NonVolcanicMacro.Sample g,double x,double z,Scratch w,MacroGrid4.SupportQuery support){
        if(g.geometry().isEmpty())return new Sample(g,Status.UNRESOLVED_SOURCE,null);
        var src=g.source().pair().structure();var b=src.sag().base();
        var hs=(support!=null?VolcanicRelief.hotspotsClimate(world,w,support):VolcanicRelief.hotspots(world,w,x,z));
        var arc=b.softE1Model().orElse(Double.MAX_VALUE)>4200?OptionalDouble.of(0.0):(support!=null?VolcanicRelief.arcClimate(world,w,support):VolcanicRelief.arcVolcanoes(world,w,x,z));
        if(hs.isEmpty()||arc.isEmpty())return new Sample(g,Status.UNRESOLVED_VOLCANO,null);
        double h=hs.getAsDouble(),aRaw=arc.getAsDouble(),av=aRaw*(1-smoothstep(.05,.23,src.structure().orElseThrow().accrW()))*(1-smoothstep(.24,.68,b.supportedPair().oceanSupport().orElseThrow().backArcW()));
        var comp=NonVolcanicMacro.compose(w.seed,x,z,g.geometry().orElseThrow(),h,av);
        double delta=0.0,tect=comp.tect();
        if(h>1e-4||av>1e-4){
            var dc=support!=null?VolcanicCore.correctionClimate(world,w,support,comp.queryWithoutVisibleVolcanoY()):VolcanicCore.correction(world,w,x,z,comp.queryWithoutVisibleVolcanoY());
            if(dc.isEmpty())return new Sample(g,Status.UNRESOLVED_VOLCANO,null);
            delta=dc.getAsDouble();tect+=delta;
        }
        double raw=comp.base()+tect+comp.detail();
        return new Sample(g,Status.RESOLVED,new Values(h,aRaw,av,delta,comp.base(),tect,comp.detail(),comp.queryWithoutVisibleVolcanoY(),raw,NonVolcanicMacro.cap(raw)));
    }
}
