package tw.climate;

import java.math.BigDecimal;
import java.util.OptionalDouble;
import tw.geo.AirReferenceScope;
import static tw.surface.SurfaceContract.CandidateRevision;
import static tw.surface.SurfaceContract.Column;

/**
 * A single conditional dry, constant-gravity, linear lapse reference column.
 * US Standard Atmosphere 1976 lower-layer constants, used as an explicit
 * mathematical research scenario, not observed TW climate or an actual
 * air pressure/temperature boundary. No H0 query, humidity or water coupling.
 */
public final class ConditionalDryReferenceAtmosphere {
    private ConditionalDryReferenceAtmosphere() {}
    public static final String VERSION="s2b3c2-dry-static-linear-1976-reference-v1";
    public static final double REFERENCE_T_K=288.15, REFERENCE_P_PA=101325.0;
    public static final double G_M_PER_S2=9.80665, RD_J_PER_KG_K=8314.32/28.9644;
    public static final double LAPSE_K_PER_M=0.0065, MAX_EFFECTIVE_HEIGHT_M=11000.0;
    private static final double EXPONENT=G_M_PER_S2/(RD_J_PER_KG_K*LAPSE_K_PER_M);
    // Two floating operations (normal subtraction and multiplication) can
    // round an exact height on either side of 11000 onto the boundary.
    // Four adjacent ULPs cover 2u+u^2 relative error at that threshold.
    private static final double GUARD_LOW=MAX_EFFECTIVE_HEIGHT_M-4*Math.ulp(MAX_EFFECTIVE_HEIGHT_M);
    private static final double GUARD_HIGH=MAX_EFFECTIVE_HEIGHT_M+4*Math.ulp(MAX_EFFECTIVE_HEIGHT_M);
    public enum Status {
        CONDITIONAL_DRY_REFERENCE, UNRESOLVED_SURFACE, OUTSIDE_SUPPORTED_HEIGHT, NUMERIC_UNREPRESENTABLE
    }
    public static final class Result {
        private final AirReferenceScope.Reference reference;
        private final Status status;
        private final OptionalDouble representedHeightM, temperatureK, pressurePa;
        private Result(AirReferenceScope.Reference reference,Status status,OptionalDouble height,
                       OptionalDouble temperature,OptionalDouble pressure){
            this.reference=reference;this.status=status;representedHeightM=height;
            temperatureK=temperature;pressurePa=pressure;
        }
        public AirReferenceScope.Reference reference(){return reference;}
        public String modelVersion(){return VERSION;}
        public Status status(){return status;}
        /** Binary64 representation of (sample world Y minus root world Y) times
         * effective m/block; near the supported upper bound, the exact product
         * decides admission and is rounded once for the admitted evaluation. */
        public OptionalDouble representedHeightM(){return representedHeightM;}
        public OptionalDouble referenceTemperatureK(){return temperatureK;}
        public OptionalDouble referencePressurePa(){return pressurePa;}
    }
    private static Result unavailable(AirReferenceScope.Reference ref,Status status,OptionalDouble z){
        return new Result(ref,status,z,OptionalDouble.empty(),OptionalDouble.empty());
    }
    /** owner is used solely to establish exact immutable Sample identity,
     * not to requery geography or issue/recompute a marine proof. */
    public static Result evaluate(AirReferenceScope owner,CandidateRevision expected,Column column,
                                  AirReferenceScope.Scenario expectedScene,AirReferenceScope.Reference reference){
        if(owner==null||expected==null||column==null||expectedScene==null||reference==null
                ||!expected.equals(owner.revision())||!expected.equals(reference.revision())
                ||!column.equals(reference.column())||!expectedScene.equals(reference.scenario())
                ||owner.sampleAt(column)!=reference.source())
            throw new IllegalArgumentException("conditional air reference owner/revision/column/scene mismatch");
        if(reference.status()!=AirReferenceScope.Status.CONDITIONAL_MARINE_HEAD)
            return unavailable(reference,Status.UNRESOLVED_SURFACE,OptionalDouble.empty());
        double y=reference.conditionalAirSampleY().orElseThrow(),head=reference.conditionalSurfaceY().orElseThrow();
        double scale=reference.scenario().metersPerWorldBlock(),z=(y-head)*scale;
        if(!Double.isFinite(z)||z<Double.MIN_NORMAL)
            return unavailable(reference,Status.NUMERIC_UNREPRESENTABLE,OptionalDouble.empty());
        if(z>GUARD_HIGH)return unavailable(reference,Status.OUTSIDE_SUPPORTED_HEIGHT,OptionalDouble.of(z));
        if(z>=GUARD_LOW){
            // Exact binary64 source operands, not decimal text or a clamped height.
            var exact=new BigDecimal(y).subtract(new BigDecimal(head)).multiply(new BigDecimal(scale));
            if(exact.compareTo(BigDecimal.valueOf(11000))>0)
                return unavailable(reference,Status.OUTSIDE_SUPPORTED_HEIGHT,OptionalDouble.of(z));
            z=exact.doubleValue();
        }
        var height=OptionalDouble.of(z);
        double t=Math.fma(-LAPSE_K_PER_M,z,REFERENCE_T_K);
        double p=REFERENCE_P_PA*StrictMath.exp(EXPONENT*StrictMath.log1p(-LAPSE_K_PER_M*z/REFERENCE_T_K));
        // Both quantities must carry a representable positive-height change.
        // Never silently present a rounded-away gradient as resolved.
        if(!(t>0&&t<REFERENCE_T_K&&p>0&&p<REFERENCE_P_PA))
            return unavailable(reference,Status.NUMERIC_UNREPRESENTABLE,height);
        return new Result(reference,Status.CONDITIONAL_DRY_REFERENCE,height,OptionalDouble.of(t),OptionalDouble.of(p));
    }
}
