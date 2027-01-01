package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** One query of all current physically motivated legacy macro inputs:
 * shared pair, late, sediment and thermal sources. Not a macro Y generator. */
final class ElevationSources {
    private ElevationSources(){}
    record Sample(PairCrust.ReliefSupported pair,SedimentBase.Sample sediment,
                  Optional<LateCrust.ElevationAux> lip,OptionalDouble thermalSwell){}
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        return fromSource(world,Objects.requireNonNull(p),x,z,w,PairCrust.sampleWithReliefSupport(world,p,x,z,w));
    }
    static Sample model(WorldKey world,double x,double z,Scratch w){
        return fromSource(world,null,x,z,w,PairCrust.sampleWithReliefSupportModel(world,x,z,w));
    }
    private static Sample fromSource(WorldKey world,Point p,double x,double z,Scratch w,PairCrust.ReliefSupported r){
        var sag=r.structure().sag();
        var late=LateCrust.withElevation(sag,x,z,w);
        var base=IsostaticBase.fromBaseAndLate(world,p,w,sag.base(),late.late());
        var sed=SedimentBase.fromBaseAndSag(base,sag,w);
        OptionalDouble thermal=OptionalDouble.empty();
        if(sed.values().isPresent()&&late.aux().isPresent()&&r.relief().isPresent()){
            double early=sag.base().supportedPair().pair().correctedCrustProxy().orElseThrow();
            thermal=HotspotThermal.evaluate(world,w,x,z,early);
        }
        return new Sample(r,sed,late.aux(),thermal);
    }
}
