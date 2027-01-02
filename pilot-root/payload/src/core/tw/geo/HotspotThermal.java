package tw.geo;

import java.util.OptionalDouble;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;

/** Original background thermal swell under finite transported source chains.
 * The center predicate is exclusively early crust, never full terrain or
 * climate. Nominal buoyancy km proxy, not a volcanic cone or magma volume. */
final class HotspotThermal {
    private HotspotThermal(){}
    private static final double[] DECAY={1.00,.80,.58,.35,.14,0.0};
    // Finite path 5200*1.45 plus jitter (<=275) and 1500 halo.
    private static final double UNKNOWN_REACH=10300.0;
    static OptionalDouble evaluate(WorldKey world,Scratch w,double x,double z,double early){
        if(early>=.35)return OptionalDouble.of(0.0);
        var win=HotspotSource.window(w,(long)Math.floor(x/HotspotSource.GRID),(long)Math.floor(z/HotspotSource.GRID),true);
        for(var h:win.unknown()){
            double dx=x-h.x(),dz=z-h.z();
            if(dx*dx+dz*dz<=UNKNOWN_REACH*UNKNOWN_REACH)return OptionalDouble.empty();
        }
        double best=0.0;
        for(var h:win.reachableActive().orElseThrow()){
            double ox=x-h.x(),oz=z-h.z(),siteReach=h.maxChainDistance()+1500.0;
            if(ox*ox+oz*oz>siteReach*siteReach)continue;
            for(int j=0;j<h.chain().size();j++){
                double dec=DECAY[j];if(dec<=0.0)continue;
                var center=h.chain().get(j);
                double t=j/5.0,rSw=lerp(1050.0,1400.0,h.amplitudeNorm())*(1.0-.18*t);
                double dx=x-center.x(),dz=z-center.z(),d2=dx*dx+dz*dz;if(d2>=rSw*rSw)continue;
                double cx=center.x(),cz=center.z();
                // Original unwarped center coordinates; shared early crust
                // scalar kernel with an explicit finite internal source halo.
                var c=VolcanicMemo.early(world,w,cx,cz);
                if(c.isEmpty())return OptionalDouble.empty();
                if(1.0-smoothstep(.30,.50,c.orElseThrow().crustProxy())<=.5)continue;
                double sw=dec*PairCrust.bell(Math.sqrt(d2)/rSw)*lerp(.80,1.15,h.amplitudeNorm());
                if(sw>best)best=sw;
            }
        }
        return OptionalDouble.of(best*(1.0-smoothstep(.15,.35,early)));
    }
}
