package tw.core;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * S2b3b research-only scalar equilibrium capacity of an explicitly assumed
 * warm liquid-water reference parcel. Not a source of T, p, humidity, water,
 * condensation, latent heat or rain. No geography lookup, storage or cache.
 */
public final class WarmSaturationCapacity {
    private static final double EPSILON=0.622;
    private WarmSaturationCapacity(){}
    public enum Phase { LIQUID_WATER_REFERENCE, ICE, MIXED, UNKNOWN }
    public enum Status { UNKNOWN_INPUT, UNSUPPORTED_RANGE_OR_PHASE, UNREPRESENTABLE, CAPACITY_ONLY_ASSUMED, EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED }
    public enum RelativeToCapacity { BELOW_MODEL_CAPACITY, ABOVE_MODEL_CAPACITY, AT_OR_NUMERIC_BOUNDARY }
    public record AssumedParcel(Phase phase, OptionalDouble temperatureC, OptionalDouble totalPressurePa,
                                OptionalDouble dryAirKg, OptionalDouble taggedVaporKg, OptionalDouble totalVaporKg) {
        public AssumedParcel {
            require(phase!=null&&temperatureC!=null&&totalPressurePa!=null&&dryAirKg!=null&&
                    taggedVaporKg!=null&&totalVaporKg!=null,"missing optional or phase");
            finite(temperatureC,"nonfinite temperature");
            positive(totalPressurePa,"total pressure must be positive finite absolute Pa");
            positive(dryAirKg,"dry air must be positive finite kg");
            nonnegative(taggedVaporKg,"tagged vapor must be nonnegative finite kg");
            nonnegative(totalVaporKg,"total vapor must be nonnegative finite kg");
            require(!taggedVaporKg.isPresent()||!totalVaporKg.isPresent()
                    ||totalVaporKg.getAsDouble()>=taggedVaporKg.getAsDouble(),"explicit total must include the known tag");
        }
    }
    public record Capacity(double saturationWaterVaporPressurePa,double saturationMixingRatioKgPerKgDry,
                           double saturationSpecificHumidityKgPerKgMoist,double saturationVaporKg){}
    /** Model diagnostic only when total vapor including tag was explicitly
     * assumed. Not an observed/generated actual humidity or phase change. */
    public record ExplicitTotal(double mixingRatioKgPerKgDry,double specificHumidityKgPerKgMoist,
                                double vaporPressurePa,double modelRelativeHumidityFraction,
                                double signedOverCapacityKg,RelativeToCapacity relativeToCapacity){}
    public record Assessment(Status status,Optional<Capacity> capacity,Optional<ExplicitTotal> explicitTotal){}
    private static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
    private static void finite(OptionalDouble v,String why){require(v.isEmpty()||Double.isFinite(v.getAsDouble()),why);}
    private static void positive(OptionalDouble v,String why){require(v.isEmpty()||Double.isFinite(v.getAsDouble())&&v.getAsDouble()>0,why);}
    private static void nonnegative(OptionalDouble v,String why){require(v.isEmpty()||Double.isFinite(v.getAsDouble())&&v.getAsDouble()>=0,why);}
    private static Assessment unavailable(Status s){return new Assessment(s,Optional.empty(),Optional.empty());}
    public static Assessment assess(AssumedParcel a){
        require(a!=null,"missing assumed parcel");
        if(a.phase()==Phase.UNKNOWN||a.temperatureC().isEmpty()||a.totalPressurePa().isEmpty()||a.dryAirKg().isEmpty())
            return unavailable(Status.UNKNOWN_INPUT);
        if(a.phase()!=Phase.LIQUID_WATER_REFERENCE)return unavailable(Status.UNSUPPORTED_RANGE_OR_PHASE);
        double t=a.temperatureC().getAsDouble(),p=a.totalPressurePa().getAsDouble(),md=a.dryAirKg().getAsDouble();
        if(t<0||t>35)return unavailable(Status.UNSUPPORTED_RANGE_OR_PHASE);
        // Use the one existing liquid-water scalar kernel. Unlike the
        // legacy zonal proxy, total pressure is explicit, not inferred
        // from H0/sea datum/scale. No independent vapor-pressure formula.
        double es=100.0*ZonalForcing.waterSaturationPressureHpa(t);
        require(p>es,"total pressure must exceed saturation vapor pressure");
        if(p<50000||p>110000)return unavailable(Status.UNSUPPORTED_RANGE_OR_PHASE);
        double rs=EPSILON*es/(p-es),qs=rs/(1+rs),mass=md*rs;
        if(!(rs>0&&qs>0&&qs<1&&mass>0&&Double.isFinite(mass)))return unavailable(Status.UNREPRESENTABLE);
        var c=new Capacity(es,rs,qs,mass);
        if(a.totalVaporKg().isEmpty())return new Assessment(Status.CAPACITY_ONLY_ASSUMED,Optional.of(c),Optional.empty());
        double mt=a.totalVaporKg().getAsDouble(),r=mt/md;
        if(!Double.isFinite(r))return unavailable(Status.UNREPRESENTABLE);
        double q=r/(1+r),e=p*(r/(EPSILON+r)),rh=e/es;
        // Avoid rounding an extreme nonzero vapor or nonzero dry fraction
        // into an asserted zero or pure-vapor state.
        if(!Double.isFinite(q)||!Double.isFinite(e)||!Double.isFinite(rh)||q>=1||e>=p
                ||mt>0&&!(r>0&&q>0&&e>0&&rh>0))return unavailable(Status.UNREPRESENTABLE);
        double delta=mt-mass,boundary=4*Math.max(Math.ulp(mt),Math.ulp(mass));
        var relation=Math.abs(delta)<=boundary?RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY:
                delta<0?RelativeToCapacity.BELOW_MODEL_CAPACITY:RelativeToCapacity.ABOVE_MODEL_CAPACITY;
        return new Assessment(Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED,Optional.of(c),
                Optional.of(new ExplicitTotal(r,q,e,rh,delta,relation)));
    }
}
