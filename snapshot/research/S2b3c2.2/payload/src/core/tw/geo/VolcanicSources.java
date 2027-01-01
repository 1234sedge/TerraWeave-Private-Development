package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import static tw.geo.PlateGeometry.*;

/** Finite legacy volcanic source descriptors. No elevation evaluation, final
 * climate, or recursive macro query. All center inputs use shared early kernel. */
final class VolcanicSources {
    private VolcanicSources(){}
    static final double ARC_GRID=1000,HS_R=456,HS_LAND_AMP=1.22,HS_LAND_WIDEN=.95,HS_ISL_W=1.95;
    static final double CAL_W=1.7*380/456*(.95/HS_LAND_WIDEN),CAL_H=.55,CAL_RC=.42,CAL_D=.50;
    static final int CAL_YELLOWSTONE=0,CAL_CRATER_LAKE=1,CAL_MEADOW=2,CAL_CONES=3;
    enum Status { ABSENT, RESOLVED, UNRESOLVED }
    record Descriptor(double xModel,double zModel,double radiusModel,double peakY,int age,boolean ocean,long key,int kind,int calderaType){}
    record CenterGeo(double crust,double core,double latitudePrecip){}
    record ArcKey(long gx,long gz,long key,double xModel,double zModel,double prob){}
    record ArcStation(long gx,long gz,double xModel,double zModel,double prob,Status status,Optional<PairCrust.ArcCenter> source,Optional<Descriptor> descriptor){}
    record Chain(Status status,List<Descriptor> descriptors){Chain{descriptors=List.copyOf(descriptors);}}
    static double unit(long h){return(h>>>11)*(1.0/(1L<<53));}
    static Optional<CenterGeo> centerGeo(WorldKey world,double x,double z,Scratch nested){
        return PairCrust.earlyAtModel(world,x,z,nested).map(e->centerGeo(world,e));
    }
    static CenterGeo centerGeo(WorldKey world,PairCrust.CenterEarly e){
        return new CenterGeo(e.crustProxy(),e.shiftedCoreProxy(),ZonalForcing.latitudePrecipAt(world.seed(),e.zModel()));
    }
    static int calderaKind(long key,CenterGeo g){
        double p=smoothstep(.15,.42,g.core)*smoothstep(.80,.95,g.crust);
        if(unit(mix(key,0xCA1DL))>=p)return -1;
        double wet=g.latitudePrecip*(1-.5*Math.max(0,g.core));
        if(wet>=.48)return CAL_CRATER_LAKE;if(wet<=.25)return CAL_MEADOW;
        long z=key+0x9E3779B97F4A7C15L*7;
        z=(z^(z>>>30))*0xBF58476D1CE4E5B9L;z=(z^(z>>>27))*0x94D049BB133111EBL;z^=z>>>31;
        return(z>>>11)*(1.0/(1L<<53))<.70?CAL_YELLOWSTONE:CAL_CONES;
    }
    static double volcSize(long key,int j){return .6+.8*unit(mix(key,0x51E0L+j));}
    /** Visible hotspot support in horizontal model units. The conservative
     * AABB margin belongs to its spatial query, not the actual relief;
     * legacy descriptors and arc/core radii retain their own semantics.
     * Preserve multiplication order for frozen double-precision results. */
    static double hotspotMaxSupport(){return 1.19*HS_R*Math.max(HS_LAND_WIDEN*CAL_W,HS_ISL_W);}
    static double hotspotAgeBase(int j){return HS_R*(1.0-.3*(j/5.0));}
    static double hotspotMaxScale(int j){return Math.max(j<=3?HS_ISL_W:1.0,HS_LAND_WIDEN*CAL_W);}
    static double hotspotPrescreen(double ageBase,double sizeScale,double maxScale){return ageBase*sizeScale*maxScale;}
    static double hotspotBaseRadius(double ageBase,double widen,double size){return ageBase*widen*Math.sqrt(size);}
    static double hotspotVisibleSupport(double baseRadius,boolean ocean,int j,boolean caldera){
        return baseRadius*(caldera?CAL_W:(ocean&&j<=3?HS_ISL_W:1.0));
    }
    static double subside(int j){
        double t=Math.max(0.0,Math.min(1.0,j/5.0));return 1.0-.72*Math.pow(t,1.15);
    }
    static long hotspotKey(long seed,long gx,long gz){return mix(mix(seed^0x7017CL,gx),gz);}
    static Optional<Descriptor> hotspotDescriptor(WorldKey world,HotspotSource.Station h,int j,Scratch nested){
        if(nested.seed!=world.seed()||h.status()!=HotspotSource.Status.RESOLVED||j<0||j>=h.chain().size()||h.seed()!=world.seed())throw new IllegalArgumentException("hotspot descriptor source");
        long key=hotspotKey(h.seed(),h.gx(),h.gz());
        var center=h.chain().get(j);var g=centerGeo(world,center.x(),center.z(),nested);if(g.isEmpty())return Optional.empty();
        return Optional.of(hotspotDescriptor(h,key,j,g.orElseThrow()));
    }
    static boolean ocean(CenterGeo g){return 1.0-smoothstep(.30,.50,g.crust)>0.5;}
    static Descriptor hotspotDescriptor(HotspotSource.Station h,long key,int j,CenterGeo g){
        double t=j/5.0;var c=h.chain().get(j);
        boolean ocean=ocean(g);
        double widen=ocean?1.0:HS_LAND_WIDEN,sz=volcSize(key,j);
        double peak=h.amplitude()*subside(j)*(ocean?1:HS_LAND_AMP)*sz;
        int ck=!ocean?calderaKind(key,g):-1;boolean cal=ck>=0;
        return new Descriptor(c.x(),c.z(),HS_R*widen*(1-.3*t)*Math.sqrt(sz)*(cal?CAL_W:1),peak*(cal?CAL_H:1),j,ocean,key,cal?2:0,ck);
    }
    static Chain chain(WorldKey world,HotspotSource.Station h,Scratch nested){
        if(h.seed()!=world.seed()||nested.seed!=world.seed())throw new IllegalArgumentException("chain source owner");
        if(h.status()==HotspotSource.Status.ABSENT)return new Chain(Status.ABSENT,List.of());
        if(h.status()!=HotspotSource.Status.RESOLVED)return new Chain(Status.UNRESOLVED,List.of());
        var out=new ArrayList<Descriptor>();for(int j=0;j<h.chain().size();j++){
            var d=hotspotDescriptor(world,h,j,nested);if(d.isEmpty())return new Chain(Status.UNRESOLVED,List.of());out.add(d.orElseThrow());
        }
        return new Chain(Status.RESOLVED,out);
    }
    static ArcKey arcKey(long seed,long gx,long gz){
        long key=mix(mix(seed^0xA2C0L,gx),gz);
        double prob=unit(mix(key,3));
        double cx=(gx+.2+.6*unit(mix(key,1)))*ARC_GRID,cz=(gz+.2+.6*unit(mix(key,2)))*ARC_GRID;
        return new ArcKey(gx,gz,key,cx,cz,prob);
    }
    static ArcKey checkedArcKey(WorldKey world,long gx,long gz,Scratch owner){
        var a=arcKey(world.seed(),gx,gz);
        PairCrust.requireInternalModel(world,a.xModel(),a.zModel(),owner);
        return a;
    }
    static ArcStation arcStation(WorldKey world,long gx,long gz,Scratch nested){
        var a=checkedArcKey(world,gx,gz,nested);
        long key=a.key();double prob=a.prob(),cx=a.xModel(),cz=a.zModel();
        if(prob>=.60)return new ArcStation(gx,gz,cx,cz,prob,Status.ABSENT,Optional.empty(),Optional.empty());
        var source=PairCrust.arcCenterAtModel(world,cx,cz,nested);
        if(source.isEmpty())return new ArcStation(gx,gz,cx,cz,prob,Status.UNRESOLVED,source,Optional.empty());
        var d=source.orElseThrow();if(d.far())return new ArcStation(gx,gz,cx,cz,prob,Status.ABSENT,source,Optional.empty());
        double sh=smoothstep(.04,.32,d.accrShift());
        double lo=lerp(940.0,520.0,smoothstep(.20,.80,d.slabAge()))+520.0*sh,hi=lo+800.0;
        boolean ocean=d.crust()<.5;double flatGap=ocean?1.0:1.0-smoothstep(.42,.72,d.platAndes());
        double flux=smoothstep(.12,.55,d.convergence())*flatGap,arcProb=(ocean?.56:.42)*flux;
        boolean ok=(d.kind()==1||d.kind()==7)&&d.sideModel()>0&&d.eModel()>lo&&d.eModel()<hi&&d.accrW()<.03&&d.backArcW()<.20&&prob<arcProb;
        boolean rift=!ok&&d.kind()==5&&d.crust()>=.45&&d.eModel()<650&&prob<.24;
        Descriptor v=null;
        if(ok){
            double r=ocean?(165.0+75.0*unit(mix(key,4))):(180.0+90.0*unit(mix(key,4)));
            double h=ocean?((90.0+55.0*unit(mix(key,5)))*(.75+.25*flux)):((46.0+38.0*unit(mix(key,5)))*(.72+.28*flux));
            int j=unit(mix(key,6))<.5?0:1;
            v=new Descriptor(cx,cz,r,h,j,ocean,key,1,-1);
        }else if(rift){
            double r=180.0+85.0*unit(mix(key,4)),h=52.0+38.0*unit(mix(key,5));
            int j=unit(mix(key,6))<.45?0:1;
            v=new Descriptor(cx,cz,r,h,j,false,key,3,-1);
        }
        return new ArcStation(gx,gz,cx,cz,prob,v!=null?Status.RESOLVED:Status.ABSENT,source,Optional.ofNullable(v));
    }
}
