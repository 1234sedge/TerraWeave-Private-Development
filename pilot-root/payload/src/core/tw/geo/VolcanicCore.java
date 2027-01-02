package tw.geo;

import java.util.OptionalDouble;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.VolcanicSources.*;

/** Original local volcanic core flattening. Uses only uncapped non-volcanic
 * center base, never a recursive full height. Old candidate order is retained;
 * geometrically impossible contributions may be skipped before center solve. */
final class VolcanicCore{
    private VolcanicCore(){}
    private static final class Accumulator{
        double sumB,sumW2,invProd=1.0;
        final WorldKey world;final Scratch owner;
        Accumulator(WorldKey world,Scratch owner){this.world=world;this.owner=owner;}
        boolean add(Descriptor v,double x,double z){
            if(v.age()>1.5||v.ocean()||v.kind()==2||v.peakY()<45.0)return true;
            double dx=x-v.xModel(),dz=z-v.zModel(),q=Math.sqrt(dx*dx+dz*dz)/v.radiusModel();
            if(q>=.72)return true;
            double ageW=v.age()<=.5?1.0:.70,wv=ageW*smoothstep(.72,.14,q);if(wv<=1e-5)return true;
            var b0=VolcanicMemo.guarded(world,owner,v.xModel(),v.zModel());if(b0.isEmpty())return false;
            double w2=wv*wv;sumB+=w2*b0.getAsDouble();sumW2+=w2;invProd*=1.0-wv;return true;
        }
        double finish(double nonVolc){
            if(sumW2<=1e-12)return 0.0;
            double raw=sumB/sumW2-nonVolc,adj=raw>=0.0?raw:-4.0*(-raw/(4.0-raw));
            return adj*(1.0-invProd);
        }
    }
    static OptionalDouble correction(WorldKey world,Scratch w,double x,double z,double nonVolc){
        if(world.seed()!=w.seed||!Double.isFinite(x)||!Double.isFinite(z)||!Double.isFinite(nonVolc)||Math.abs(x)>60_000_000||Math.abs(z)>60_000_000)throw new IllegalArgumentException("core public query outside domain");
        return correctionImpl(world,w,x,z,nonVolc);
    }
    static OptionalDouble correctionClimate(WorldKey world,Scratch w,MacroGrid4.SupportQuery q,double nonVolc){
        MacroGrid4.requireSupport(world,w,q);
        if(!Double.isFinite(nonVolc))throw new IllegalArgumentException("core support nonvolc");
        return correctionImpl(world,w,q.x,q.z,nonVolc);
    }
    private static OptionalDouble correctionImpl(WorldKey world,Scratch w,double x,double z,double nonVolc){
        long ax0=(long)Math.floor(x/ARC_GRID),az0=(long)Math.floor(z/ARC_GRID);
        double cx=(ax0+.5)*ARC_GRID,cz=(az0+.5)*ARC_GRID;
        long gx0=(long)Math.floor(cx/HotspotSource.GRID),gz0=(long)Math.floor(cz/HotspotSource.GRID);
        var win=HotspotSource.window(w,gx0,gz0,true);
        // Any required unresolved station within proven finite envelope holds.
        for(var h:win.unknown()){double dx=x-h.x(),dz=z-h.z();if(dx*dx+dz*dz<=10300.0*10300.0)return OptionalDouble.empty();}
        var out=new Accumulator(world,w);
        for(var h:win.reachableActive().orElseThrow()){
            double ox=h.x()-cx,oz=h.z()-cz,reach=h.maxChainDistance()+1.55*HS_R*HS_LAND_WIDEN*Math.max(1.0,CAL_W)*1.19+ARC_GRID;
            if(ox*ox+oz*oz>reach*reach)continue;
            boolean anyClose=false;
            for(var c:h.chain())if(Math.abs(c.x()-cx)<2126.0&&Math.abs(c.z()-cz)<2126.0){anyClose=true;break;}
            if(!anyClose)continue;
            long key=hotspotKey(w.seed,h.gx(),h.gz());
            for(int j=0;j<Math.min(2,h.chain().size());j++){
                var c=h.chain().get(j);
                // Caldera/ocean are excluded by original core gate. Upper
                // radius uses larger original land/caldera bound: safe skip.
                double maxR=.72*HS_R*Math.max(1.0,HS_LAND_WIDEN*CAL_W)*1.19;
                double dx=x-c.x(),dz=z-c.z();if(dx*dx+dz*dz>=maxR*maxR)continue;
                var g=VolcanicMemo.geo(world,w,c.x(),c.z());if(g.isEmpty())return OptionalDouble.empty();
                var v=hotspotDescriptor(h,key,j,g.orElseThrow());
                if(Math.abs(v.xModel()-cx)<1.55*v.radiusModel()+ARC_GRID&&Math.abs(v.zModel()-cz)<1.55*v.radiusModel()+ARC_GRID)
                    if(!out.add(v,x,z))return OptionalDouble.empty();
            }
        }
        for(long gz=az0-1;gz<=az0+1;gz++)for(long gx=ax0-1;gx<=ax0+1;gx++){
            var key=arcKey(w.seed,gx,gz);if(key.prob()>=.60)continue;
            double dx=x-key.xModel(),dz=z-key.zModel(),maxR=.72*270.0;
            if(dx*dx+dz*dz>=maxR*maxR)continue;
            var a=VolcanicMemo.arc(world,w,gx,gz);if(a.status()==Status.UNRESOLVED)return OptionalDouble.empty();
            if(a.descriptor().isPresent()&&!out.add(a.descriptor().orElseThrow(),x,z))return OptionalDouble.empty();
        }
        return OptionalDouble.of(out.finish(nonVolc));
    }
}
