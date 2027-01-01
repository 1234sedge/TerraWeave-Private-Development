package tw.core;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * S2b3b research-only scalar equilibrium capacity of an explicitly assumed
 * warm liquid-water reference parcel. Not a source of T, p, humidity, water,
 * condensation, latent heat or rain. No geography lookup, storage or cache.
 * Finite explicit dry/positive total masses and positive computed quantities
 * must be normal binary64 values; a positive but subnormal value is not a
 * usable relative-precision diagnostic. Exact zero total vapor is valid.
 * The optional tag is an input subset constraint only, not a computed humidity.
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
     * assumed. Not an observed/generated actual humidity or phase change.
     * signedOverCapacityKg is the rounded difference from the rounded model
     * capacity, not a phase-change quantity or a certificate of exact sign.
     * relativeToCapacity accounts for the model formula's numerical error;
     * it does not bound the empirical formula's physical error or input uncertainty. */
    public record ExplicitTotal(double mixingRatioKgPerKgDry,double specificHumidityKgPerKgMoist,
                                double vaporPressurePa,double modelRelativeHumidityFraction,
                                double signedOverCapacityKg,RelativeToCapacity relativeToCapacity){}
    public record Assessment(Status status,Optional<Capacity> capacity,Optional<ExplicitTotal> explicitTotal){}
    private static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
    private static void finite(OptionalDouble v,String why){require(v.isEmpty()||Double.isFinite(v.getAsDouble()),why);}
    private static void positive(OptionalDouble v,String why){require(v.isEmpty()||Double.isFinite(v.getAsDouble())&&v.getAsDouble()>0,why);}
    private static void nonnegative(OptionalDouble v,String why){require(v.isEmpty()||Double.isFinite(v.getAsDouble())&&v.getAsDouble()>=0,why);}
    private static Assessment unavailable(Status s){return new Assessment(s,Optional.empty(),Optional.empty());}
    private static boolean normalPositive(double x){return x>=Double.MIN_NORMAL&&Double.isFinite(x);}

    /** Conservative IEEE binary64 numerical interval about the rounded capacity.
     * Inputs are exact encoded doubles, t in [0,35] C and p in [50,110] kPa.
     * For the shared liquid-water expression, exponent argument error <12u,
     * exp + input error <16u, e_s relative error <20u, r_s <30u, capacity
     * <32u of exact value plus gradual-underflow absolute error (u=2^-53).
     * 64u*rounded capacity +2*MIN_VALUE and outward rounding enclose this.
     * See the accompanying derivation and independent Decimal controls.
     * This is not an atmospheric error model; neither signed difference nor
     * relation authorizes condensation. Endpoints remain unresolved. */
    private static RelativeToCapacity compareCapacity(double total,double mass){
        double error=Math.nextUp(Math.scalb(mass,-47)+2*Double.MIN_VALUE);
        double lo=Math.max(0.0,Math.nextDown(mass-error));
        double hi=Math.nextUp(mass+error);
        if(total<lo)return RelativeToCapacity.BELOW_MODEL_CAPACITY;
        if(total>hi)return RelativeToCapacity.ABOVE_MODEL_CAPACITY;
        return RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY;
    }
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
        if(!normalPositive(md))return unavailable(Status.UNREPRESENTABLE);
        double rs=EPSILON*es/(p-es),qs=rs/(1+rs),mass=md*rs;
        if(!(normalPositive(rs)&&normalPositive(qs)&&qs<1&&normalPositive(mass)))
            return unavailable(Status.UNREPRESENTABLE);
        var c=new Capacity(es,rs,qs,mass);
        if(a.totalVaporKg().isEmpty())return new Assessment(Status.CAPACITY_ONLY_ASSUMED,Optional.of(c),Optional.empty());
        double mt=a.totalVaporKg().getAsDouble(),r=mt/md;
        if(!Double.isFinite(r)||mt>0&&(!normalPositive(mt)||!normalPositive(r)))
            return unavailable(Status.UNREPRESENTABLE);
        double q=r/(1+r),e=p*(r/(EPSILON+r)),rh=e/es;
        // Reject poorly represented positive outputs, or rounding a nonzero
        // dry fraction into asserted pure vapor. Do not clamp either to zero.
        if(!Double.isFinite(q)||!Double.isFinite(e)||!Double.isFinite(rh)||q>=1||e>=p
                ||mt>0&&!(normalPositive(q)&&normalPositive(e)&&normalPositive(rh)))
            return unavailable(Status.UNREPRESENTABLE);
        double delta=mt-mass;
        var relation=compareCapacity(mt,mass);
        return new Assessment(Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED,Optional.of(c),
                Optional.of(new ExplicitTotal(r,q,e,rh,delta,relation)));
    }
}
