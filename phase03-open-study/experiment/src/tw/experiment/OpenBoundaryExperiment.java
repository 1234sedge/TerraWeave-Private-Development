package tw.experiment;

import java.util.Optional;
import java.util.OptionalDouble;
import tw.climate.LocalThermalPilot;
import tw.core.WarmSaturationCapacity;
import tw.geo.AirReferenceScope;
import static tw.surface.SurfaceContract.*;

/**
 * ISOLATED CONDITIONAL EXPERIMENT, not a TerraWeave production generator.
 * A boundary impulse on the lower moist-air inventory of ONE actual,
 * canonical one-day pilot. Amounts kg per horizontal m^2, not rates.
 * It neither advances model time nor adds another radiative/thermal step.
 * No connection between sites, phase change, pressure work, kinetic or
 * gravitational energy, mechanics or natural meteorology is represented.
 */
public final class OpenBoundaryExperiment {
    private OpenBoundaryExperiment() {}
    private static final double T_REF_K = 273.15;
    public enum Status { CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }

    // Absent boundary amounts are unknown, never silently zero. For an
    // explicitly zero inflow, source composition/temperature are immaterial.
    public record Request(OptionalDouble inflowKgM2, OptionalDouble inflowVapourFraction,
                          OptionalDouble inflowK, OptionalDouble outflowKgM2) {
        public Request {
            require(inflowKgM2 != null && inflowVapourFraction != null && inflowK != null
                    && outflowKgM2 != null, "missing OptionalDouble");
            require(nonnegative(inflowKgM2) && nonnegative(outflowKgM2), "invalid boundary amount");
            require(inflowVapourFraction.isEmpty() ||
                    Double.isFinite(inflowVapourFraction.getAsDouble()) &&
                    inflowVapourFraction.getAsDouble() >= 0 &&
                    inflowVapourFraction.getAsDouble() < 1, "invalid incoming moist-air mass fraction");
            require(inflowK.isEmpty() || Double.isFinite(inflowK.getAsDouble()) &&
                    inflowK.getAsDouble() > 0, "invalid incoming temperature");
        }
    }
    private static boolean nonnegative(OptionalDouble x) {
        return x.isEmpty() || Double.isFinite(x.getAsDouble()) && x.getAsDouble() >= 0;
    }
    private static boolean finite(double... xs) {
        for(double x : xs) if(!Double.isFinite(x)) return false;
        return true;
    }
    private static void require(boolean ok,String msg) {
        if(!ok) throw new IllegalArgumentException(msg);
    }
    private static boolean warm(double k) { return k >= T_REF_K && k <= T_REF_K+35; }
    private static boolean normalPositive(double x) { return Double.isFinite(x) && x >= Double.MIN_NORMAL; }

    public record BoundaryState(double lowerDryKgM2, double lowerVapourKgM2, double lowAirK,
                                double surfacePressurePa, double representativeLowPressurePa,
                                double lowAirEnthalpyJm2) {}
    public record Ledger(double inflowKgM2, double outflowKgM2, double donorVapourFraction,
                         double incomingDryKgM2, double incomingVapourKgM2,
                         double outgoingDryKgM2, double outgoingVapourKgM2,
                         double enthalpyInJm2, double enthalpyOutJm2,
                         double dryResidualKgM2, double vapourResidualKgM2,
                         double totalMassResidualKgM2, double enthalpyResidualJm2,
                         double pressureResidualPa) {}
    // Parent receipt can be inspected but cannot be manufactured or supplied
    // by the caller as the experiment source. Only prepare() issues Input.
    public static final class Input {
        private final Scope owner;
        private final LocalThermalPilot.Result parent;
        private Input(Scope owner, LocalThermalPilot.Result parent) { this.owner=owner; this.parent=parent; }
        public LocalThermalPilot.Result parent() { return parent; }
    }
    public static final class Result {
        private final Input input;
        private final Status status;
        private final Optional<BoundaryState> state;
        private final Optional<Ledger> ledger;
        private Result(Input input,Status status,Optional<BoundaryState> state,Optional<Ledger> ledger) {
            this.input=input; this.status=status; this.state=state; this.ledger=ledger;
        }
        public LocalThermalPilot.Result parent() { return input.parent; }
        public Status status() { return status; }
        public Optional<BoundaryState> state() { return state; }
        public Optional<Ledger> ledger() { return ledger; }
    }
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected) {
        return new Scope(h0, LocalThermalPilot.bind(h0,expected,LocalThermalPilot.PROFILE_ID));
    }
    public static final class Scope {
        private final AirReferenceScope h0;
        private final LocalThermalPilot.Scope pilot;
        private Scope(AirReferenceScope h0,LocalThermalPilot.Scope pilot) { this.h0=h0;this.pilot=pilot; }
        public Optional<Input> prepare(Column c) {
            var initial = pilot.initialize(c);
            if(initial.status()!=LocalThermalPilot.InitialStatus.INITIALIZED_PILOT || initial.initial().isEmpty())
                return Optional.empty();
            var p=pilot.profile();
            var parent=pilot.step(initial.initial().orElseThrow(),p.localSlot(),p.durationSeconds(),16);
            if(parent.status()!=LocalThermalPilot.Status.MODEL_SOLVED_PILOT || parent.state().isEmpty() ||
                    parent.ledger().isEmpty()) return Optional.empty();
            require(parent.profile()==LocalThermalPilot.profile() && parent.subdivisions()==16 &&
                    parent.revision().equals(h0.revision()) && parent.source()==h0.sampleAt(c) &&
                    parent.source().water().state()==WaterState.UNKNOWN &&
                    parent.state().orElseThrow().elapsedSeconds()==p.durationSeconds(),"foreign canonical witness");
            return Optional.of(new Input(this,parent));
        }
        public Result exchange(Input input,Request r) {
            require(input!=null && input.owner==this && input.parent.source()==h0.sampleAt(input.parent.column()),
                    "foreign experiment input owner");
            require(r!=null,"missing boundary request");
            return solve(input,r);
        }
    }
    private static Result unavailable(Input i,Status status) {
        return new Result(i,status,Optional.empty(),Optional.empty());
    }
    private static Result accepted(Input i,BoundaryState s,Ledger l) {
        return new Result(i,Status.CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT,Optional.of(s),Optional.of(l));
    }
    private static BoundaryState project(LocalThermalPilot.State old) {
        return new BoundaryState(old.lowerDryKgM2(),old.lowerVapourKgM2(),old.lowAirK(),
                old.surfacePressurePa(),old.representativeLowPressurePa(),old.lowAirEnthalpyJm2());
    }
    private static double capacity(LocalThermalPilot.Profile p,double d,double v) {
        return d*p.dryCp()+v*p.vapourCp();
    }
    private static double enthalpy(LocalThermalPilot.Profile p,double d,double v,double k) {
        return capacity(p,d,v)*(k-T_REF_K)+v*p.latentReferenceJPerKg();
    }
    /** Use the same existing scalar warm-capacity gate for the conditional
     * incoming parcel (at the OLD receiving-side surface pressure by explicit
     * experiment policy) and the updated lower inventory. Neither is a
     * measurement or a full upstream thermodynamic state. */
    private static boolean belowCapacity(double t,double pressure,double dry,double vapor) {
        var sat=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,OptionalDouble.of(t-T_REF_K),
                OptionalDouble.of(pressure),OptionalDouble.of(dry),OptionalDouble.empty(),OptionalDouble.of(vapor)));
        return sat.status()==WarmSaturationCapacity.Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED &&
                sat.explicitTotal().orElseThrow().relativeToCapacity()==WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY;
    }
    /** Compare independent balances against the actual inventory ULP and declared tolerance.
     * Separate representability gates below refuse silently rounded-away transfers. */
    private static double massTolerance(double a,double b) {
        return Math.max(1e-9,64*Math.ulp(Math.max(Math.abs(a),Math.abs(b))));
    }
    private static double energyTolerance(double old,double now,double in,double out) {
        return Math.max(1e-6,1e-10*(Math.abs(old)+Math.abs(now)+Math.abs(in)+Math.abs(out)));
    }
    private static Result solve(Input i,Request r) {
        if(r.inflowKgM2().isEmpty() || r.outflowKgM2().isEmpty())
            return unavailable(i,Status.UNKNOWN_INPUT);
        double mi=r.inflowKgM2().getAsDouble(), mo=r.outflowKgM2().getAsDouble();
        if(mi>0 && (r.inflowVapourFraction().isEmpty() || r.inflowK().isEmpty()))
            return unavailable(i,Status.UNKNOWN_INPUT);
        var p=i.parent.profile(); var old=i.parent.state().orElseThrow();
        double od=old.lowerDryKgM2(), ov=old.lowerVapourKgM2(), mt=od+ov, q=ov/mt, ta=old.lowAirK();
        if(mi==0 && mo==0)
            return accepted(i,project(old),new Ledger(0,0,q,0,0,0,0,0,0,0,0,0,0,0));
        if(!normalPositive(mt) || mo>=mt)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double tin=mi==0?ta:r.inflowK().getAsDouble();
        if(!warm(tin))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double qin=mi==0?0:r.inflowVapourFraction().getAsDouble();
        double vi=mi*qin,di=mi-vi,vo=mo*q,dout=mo-vo;
        if(!finite(vi,di,vo,dout) || mi>0&&!normalPositive(di)
                || mi>0&&qin>0&&!normalPositive(vi)
                || mo>0&&!normalPositive(dout) || mo>0&&q>0&&!normalPositive(vo))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        if(mi>0 && !belowCapacity(tin,old.surfacePressurePa(),di,vi))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        // Deduct only from the frozen donor. Incoming mass may not subsidize
        // an overdraw or a rounded-away/out-of-range remainder.
        double ld=od-dout,lv=ov-vo;
        if(!normalPositive(ld) || (ov>0&&!normalPositive(lv)) || lv<0
                || dout>0&&ld>=od || vo>0&&lv>=ov)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double d=ld+di,v=lv+vi;
        if(!normalPositive(d)||!finite(v)||v<0||(v>0&&!normalPositive(v))
                || di>0&&d<=ld || vi>0&&v<=lv)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        // Reservoir exchange uses donor temperature for the effluent;
        // inferred temperature = inverse of the updated reference enthalpy.
        // Sensible sum is used to avoid subtracting two large latent terms.
        // Latent contributions cancel analytically in that inverse because
        // the vapor balance is accounted for separately and there is NO
        // phase change. The full enthalpy balance is checked independently.
        double ein=enthalpy(p,di,vi,tin),eout=enthalpy(p,dout,vo,ta);
        double eRem=enthalpy(p,ld,lv,ta), expectedE=eRem+ein;
        // Positive reference-enthalpy transports cannot be rounded wholly
        // away during the individual debit/credit. Balanced transport may
        // still have zero *net* storage change; zero-reference enthalpy is valid.
        if((ein>0&&expectedE<=eRem) || (eout>0&&eRem>=old.lowAirEnthalpyJm2()))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double cap=capacity(p,d,v);
        double sensible=capacity(p,ld,lv)*(ta-T_REF_K)+capacity(p,di,vi)*(tin-T_REF_K);
        double t=T_REF_K+sensible/cap;
        double e=enthalpy(p,d,v,t);
        double topLowP=p.topPressurePa()+p.gravity()*(old.upperDryKgM2()+old.upperVapourKgM2());
        double ps=topLowP+p.gravity()*(d+v),pm=topLowP+0.5*p.gravity()*(d+v);
        if(!normalPositive(cap)||!finite(ein,eout,expectedE,t,e,ps,pm)
                || !warm(t) || ps<50000||ps>110000||!(ps>pm&&pm>topLowP))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        // Reuse the unchanged authoritative scalar as a MODEL LIMIT only.
        if(!belowCapacity(t,ps,d,v))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double rd=(d-od)-(di-dout),rv=(v-ov)-(vi-vo);
        double rm=((d+v)-mt)-(mi-mo);
        double re=(e-old.lowAirEnthalpyJm2())-(ein-eout);
        double rp=(ps-old.surfacePressurePa())-p.gravity()*(mi-mo);
        double rt=massTolerance(mt,d+v),et=energyTolerance(old.lowAirEnthalpyJm2(),e,ein,eout);
        if(!finite(rd,rv,rm,re,rp,rt,et)
                || Math.abs(rd)>massTolerance(od,d)||Math.abs(rv)>massTolerance(ov,v)
                || Math.abs(rm)>rt||Math.abs(re)>et||Math.abs(e-expectedE)>et
                || Math.abs(rp)>Math.max(1e-8,8*Math.ulp(ps)))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        return accepted(i,new BoundaryState(d,v,t,ps,pm,e),
                new Ledger(mi,mo,q,di,vi,dout,vo,ein,eout,rd,rv,rm,re,rp));
    }
}
