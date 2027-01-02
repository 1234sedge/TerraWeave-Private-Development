package tw.experiment;

import java.util.Optional;
import java.util.OptionalDouble;
import tw.climate.LocalThermalPilot;
import tw.core.WarmSaturationCapacity;
import tw.geo.AirReferenceScope;
import static tw.surface.SurfaceContract.*;

/**
 * ISOLATED CONDITIONAL OB2 EXPERIMENT. One explicit reference-enthalpy cooling
 * impulse on a real canonical pilot or this scope's own legal OB1 receipt.
 * Lower dry air and total water stay fixed. Suspended liquid has negligible
 * volume and all its weight is supported by the column, never precipitation.
 * No model time advance, extra atmospheric owner, actual clouds/weather,
 * kinetic/gravitational energy or pressure work is represented.
 */
public final class WarmCondensationExperiment {
    private WarmCondensationExperiment(){}
    static final double T_REF_K=273.15; // same frozen pilot reference
    private static final int MAX_ITERATIONS=64;
    public enum PreparationStatus { CANONICAL_READY, BOUNDARY_READY, UNKNOWN_SOURCE, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum Status { CONDITIONAL_WARM_PHASE_EXPERIMENT, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum Phase { UNSATURATED, SATURATED_LIQUID }
    public record Anchor(double lowerDryKgM2,double lowerVapourKgM2,double lowAirK,
                         double surfacePressurePa,double representativeLowPressurePa,double lowAirEnthalpyJm2) {}
    public record State(double lowerDryKgM2,double lowerVapourKgM2,double suspendedLiquidKgM2,double lowAirK,
                        double surfacePressurePa,double representativeLowPressurePa,double lowAirEnthalpyJm2,Phase phase) {}
    public record Ledger(double heatRemovedJm2,double dryResidualKgM2,double waterResidualKgM2,
                         double enthalpyResidualJm2,double surfacePressureResidualPa,double representativePressureResidualPa,
                         double equilibriumCapacityKgM2,int iterations) {}

    public static final class Input {
        private final Scope owner;
        private final LocalThermalPilot.Result canonical;
        private final Optional<OpenBoundaryExperiment.Result> boundary;
        private final Anchor initial;
        private Input(Scope owner,LocalThermalPilot.Result canonical,Optional<OpenBoundaryExperiment.Result> boundary,Anchor initial){
            this.owner=owner;this.canonical=canonical;this.boundary=boundary;this.initial=initial;
        }
        public LocalThermalPilot.Result canonical(){return canonical;}
        public Optional<OpenBoundaryExperiment.Result> boundary(){return boundary;}
        public Anchor initial(){return initial;}
    }
    public static final class Preparation {
        private final PreparationStatus status; private final Optional<Input> input;
        private Preparation(PreparationStatus status,Optional<Input> input){this.status=status;this.input=input;}
        public PreparationStatus status(){return status;}
        public Optional<Input> input(){return input;}
    }
    public static final class Result {
        private final Input input; private final Status status;
        private final Optional<State> state; private final Optional<Ledger> ledger;
        private Result(Input input,Status status,Optional<State> state,Optional<Ledger> ledger){
            this.input=input;this.status=status;this.state=state;this.ledger=ledger;
        }
        public Input input(){return input;}
        public Status status(){return status;}
        public Optional<State> state(){return state;}
        public Optional<Ledger> ledger(){return ledger;}
    }
    private static boolean finite(double... xs){for(double x:xs)if(!Double.isFinite(x))return false;return true;}
    private static void require(boolean cond,String what){if(!cond)throw new IllegalArgumentException(what);}
    private static boolean normalPositive(double x){return Double.isFinite(x)&&x>=Double.MIN_NORMAL;}

    public static Scope bind(AirReferenceScope h0,CandidateRevision expected){
        return new Scope(h0,OpenBoundaryExperiment.bind(h0,expected));
    }
    public static final class Scope {
        private final AirReferenceScope h0;
        private final OpenBoundaryExperiment.Scope boundary;
        private Scope(AirReferenceScope h0,OpenBoundaryExperiment.Scope boundary){this.h0=h0;this.boundary=boundary;}
        /** Canonical anchor, without inventing or executing an OB1 request. */
        public Preparation prepare(Column c){return prepare(c,Optional.empty());}
        /** Only this scope's own accepted OB1 receipt can become an anchor. */
        public Preparation prepare(Column c,OpenBoundaryExperiment.Request request){
            require(request!=null,"missing OB1 request");
            return prepare(c,Optional.of(request));
        }
        private Preparation prepare(Column c,Optional<OpenBoundaryExperiment.Request> request){
            var base=boundary.prepare(c);
            if(base.isEmpty())return noPreparation(PreparationStatus.UNKNOWN_SOURCE);
            var parent=base.orElseThrow().parent();
            require(parent.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT &&
                    parent.profile()==LocalThermalPilot.profile()&&parent.subdivisions()==16&&
                    parent.source()==h0.sampleAt(c)&&parent.revision().equals(h0.revision())&&
                    parent.source().water().state()==WaterState.UNKNOWN&&
                    parent.state().orElseThrow().elapsedSeconds()==parent.profile().durationSeconds(),
                    "foreign canonical anchor");
            Anchor a;
            Optional<OpenBoundaryExperiment.Result> ob1=Optional.empty();
            if(request.isEmpty()) {
                var s=parent.state().orElseThrow();
                a=new Anchor(s.lowerDryKgM2(),s.lowerVapourKgM2(),s.lowAirK(),s.surfacePressurePa(),
                        s.representativeLowPressurePa(),s.lowAirEnthalpyJm2());
            } else {
                var b=boundary.exchange(base.orElseThrow(),request.orElseThrow());
                if(b.status()!=OpenBoundaryExperiment.Status.CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT)
                    return noPreparation(b.status()==OpenBoundaryExperiment.Status.UNKNOWN_INPUT?
                            PreparationStatus.UNKNOWN_INPUT:PreparationStatus.UNKNOWN_MODEL_LIMIT);
                require(b.parent()==parent&&b.state().isPresent()&&b.ledger().isPresent(),"foreign OB1 receipt");
                var s=b.state().orElseThrow();
                a=new Anchor(s.lowerDryKgM2(),s.lowerVapourKgM2(),s.lowAirK(),s.surfacePressurePa(),
                        s.representativeLowPressurePa(),s.lowAirEnthalpyJm2());
                ob1=Optional.of(b);
            }
            return new Preparation(ob1.isPresent()?PreparationStatus.BOUNDARY_READY:PreparationStatus.CANONICAL_READY,
                    Optional.of(new Input(this,parent,ob1,a)));
        }
        public Result cool(Input i,OptionalDouble heatRemovedJm2){
            require(i!=null&&i.owner==this&&i.canonical.source()==h0.sampleAt(i.canonical.column()),"foreign OB2 input owner");
            require(heatRemovedJm2!=null,"missing cooling optional");
            if(heatRemovedJm2.isEmpty())return unavailable(i,Status.UNKNOWN_INPUT);
            double q=heatRemovedJm2.getAsDouble();
            require(Double.isFinite(q)&&q>=0,"invalid cooling amount");
            return solve(i,q);
        }
    }
    private static Preparation noPreparation(PreparationStatus s){return new Preparation(s,Optional.empty());}
    private static Result unavailable(Input i,Status s){return new Result(i,s,Optional.empty(),Optional.empty());}
    private static Result accepted(Input i,State s,Ledger l){
        return new Result(i,Status.CONDITIONAL_WARM_PHASE_EXPERIMENT,Optional.of(s),Optional.of(l));
    }
    static double heatCapacity(LocalThermalPilot.Profile p,double d,double v,double l){
        return d*p.dryCp()+v*p.vapourCp()+l*p.liquidCp();
    }
    static double enthalpy(LocalThermalPilot.Profile p,double d,double v,double l,double t){
        return heatCapacity(p,d,v,l)*(t-T_REF_K)+v*p.latentReferenceJPerKg();
    }
    static WarmSaturationCapacity.Assessment capacity(double d,double ps,double t,OptionalDouble assumedVapour){
        return WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,OptionalDouble.of(t-T_REF_K),
                OptionalDouble.of(ps),OptionalDouble.of(d),
                OptionalDouble.empty(),assumedVapour));
    }
    static WarmSaturationCapacity.RelativeToCapacity relation(WarmSaturationCapacity.Assessment a){
        return a.status()==WarmSaturationCapacity.Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED?
                a.explicitTotal().orElseThrow().relativeToCapacity():null;
    }
    record Trial(double t,double vapour,double liquid,double enthalpy,double capacity) {}
    /** Only the existing capacity law. Clamp by finite total water, not an RH/latent-heat correction. */
    static Trial equilibrium(LocalThermalPilot.Profile p,double d,double w,double ps,double t){
        var c=capacity(d,ps,t,OptionalDouble.empty());
        if(c.status()!=WarmSaturationCapacity.Status.CAPACITY_ONLY_ASSUMED||c.capacity().isEmpty())return null;
        double sat=c.capacity().orElseThrow().saturationVaporKg(),v=Math.min(w,sat),l=w-v;
        double h=enthalpy(p,d,v,l,t);
        return finite(t,v,l,h,sat)&&normalPositive(v)&&l>=0&&normalPositive(sat)?new Trial(t,v,l,h,sat):null;
    }
    private static double energyTolerance(double old,double now,double q){
        return Math.max(1e-6,1e-10*(Math.abs(old)+Math.abs(now)+Math.abs(q)));
    }
    private static double massTolerance(double old,double now){
        return Math.max(1e-9,64*Math.ulp(Math.max(Math.abs(old),Math.abs(now))));
    }
    private static Result zero(Input i,double sat){
        var a=i.initial;
        return accepted(i,new State(a.lowerDryKgM2(),a.lowerVapourKgM2(),0,a.lowAirK(),a.surfacePressurePa(),
                a.representativeLowPressurePa(),a.lowAirEnthalpyJm2(),Phase.UNSATURATED),
                new Ledger(0,0,0,0,0,0,sat,0));
    }
    private static Result solve(Input i,double q){
        var a=i.initial;var p=i.canonical.profile();var parent=i.canonical.state().orElseThrow();
        double d=a.lowerDryKgM2(),w=a.lowerVapourKgM2(),oldT=a.lowAirK(),oldH=a.lowAirEnthalpyJm2(),ps=a.surfacePressurePa(),pm=a.representativeLowPressurePa();
        if(!normalPositive(d)||!normalPositive(w)|| !finite(oldT,oldH,ps,pm)
                ||oldT<=T_REF_K||oldT>T_REF_K+35||ps<50000||ps>110000)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        var startAssessment=capacity(d,ps,oldT,OptionalDouble.of(w));
        if(relation(startAssessment)!=WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        var start=equilibrium(p,d,w,ps,oldT);
        if(start==null||start.liquid!=0||start.enthalpy!=oldH)return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double topLow=p.topPressurePa()+p.gravity()*(parent.upperDryKgM2()+parent.upperVapourKgM2());
        // The lower layer's *whole* water inventory remains supported, including
        // suspended liquid. Neither H0 geometry nor a pressure-reference reset
        // is used. Old exact p is retained only if the mass-derived identity holds.
        double anchorPs=topLow+p.gravity()*(d+w),anchorPm=topLow+0.5*p.gravity()*(d+w);
        if(anchorPs!=ps||anchorPm!=pm||!(ps>pm&&pm>topLow))return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        if(q==0)return zero(i,start.capacity);
        double target=oldH-q;
        if(!finite(target)||target>=oldH)return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);

        PhaseSolution solved=solveEquilibrium(p,d,w,ps,oldT,target,start);
        if(solved==null)return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        Trial solution=solved.trial;Phase phase=solved.phase;int iterations=solved.iterations;
        // Strict warm limit: exactly at 273.15K is deliberately not interpreted
        // as liquid-vs-ice equilibrium. Cooling also must be representable.
        if(solution.t<=T_REF_K||solution.t>=oldT||solution.enthalpy>=oldH)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double v=solution.vapour,l=solution.liquid,h=solution.enthalpy,t=solution.t;
        double rw=(v+l)-w,re=(h-oldH)+q;
        double rp=(topLow+p.gravity()*(d+(v+l)))-ps,rm=(topLow+0.5*p.gravity()*(d+(v+l)))-pm;
        double et=energyTolerance(oldH,h,q);
        if(!finite(rw,re,rp,rm,et)||Math.abs(rw)>massTolerance(w,v+l)||Math.abs(re)>et||
                Math.abs(h-target)>et||Math.abs(rp)>Math.max(1e-8,8*Math.ulp(ps))||
                Math.abs(rm)>Math.max(1e-8,8*Math.ulp(pm)))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        return accepted(i,new State(d,v,l,t,ps,pm,h,phase),
                new Ledger(q,0,rw,re,rp,rm,solution.capacity,iterations));
    }
    /** Shared conditional warm-equilibrium kernel. The caller validates
     * its authentic inventory and owns the event direction/receipt. Neither
     * heat input nor mass transfer is manufactured by the root solver.
     * Overlay extraction preserves original OB2 operation order. */
    record PhaseSolution(Trial trial,Phase phase,int iterations) {}
    static PhaseSolution solveEquilibrium(LocalThermalPilot.Profile p,double d,double w,double ps,
                                          double oldT,double target,Trial start){
        Trial solution=null;int iterations=0;
        double allVapourT=T_REF_K+(target-w*p.latentReferenceJPerKg())/heatCapacity(p,d,w,0);
        if(!finite(allVapourT)||allVapourT>oldT)return null;
        if(allVapourT>T_REF_K){
            var r=relation(capacity(d,ps,allVapourT,OptionalDouble.of(w)));
            if(r==WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY||r==null)
                return null;
            if(r==WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY)
                solution=equilibrium(p,d,w,ps,allVapourT);
        }
        Phase phase=Phase.UNSATURATED;
        if(solution==null) {
            // The all-vapour hypothetical may be colder than freezing even
            // when a warm liquid solution exists. Bracket the actual coupled
            // equilibrium, never reject solely from that hypothetical.
            var lo=equilibrium(p,d,w,ps,T_REF_K);var hi=start;
            if(lo==null||target<=lo.enthalpy+8*Math.max(Math.ulp(target),Math.ulp(lo.enthalpy))||target>=hi.enthalpy)
                return null;
            boolean exact=false;
            while(iterations<MAX_ITERATIONS&&Math.nextUp(lo.t)<hi.t){
                double mid=lo.t+(hi.t-lo.t)/2;
                if(!(mid>lo.t&&mid<hi.t))break;
                var m=equilibrium(p,d,w,ps,mid);iterations++;
                if(m==null||m.enthalpy<lo.enthalpy||m.enthalpy>hi.enthalpy)
                    return null;
                if(m.enthalpy==target){lo=m;hi=m;exact=true;break;}
                if(m.enthalpy<target)lo=m;else hi=m;
            }
            if(!exact&&Math.nextUp(lo.t)<hi.t)return null;
            solution=Math.abs(lo.enthalpy-target)<=Math.abs(hi.enthalpy-target)?lo:hi;
            // Require an unambiguous liquid solution, NOT an RH clamp. The
            // total-water-as-vapour diagnostic must be unmistakably above
            // capacity, and the actual vapour must be at the numeric boundary.
            if(!normalPositive(solution.liquid)||
                    relation(capacity(d,ps,solution.t,OptionalDouble.of(w)))!=WarmSaturationCapacity.RelativeToCapacity.ABOVE_MODEL_CAPACITY||
                    relation(capacity(d,ps,solution.t,OptionalDouble.of(solution.vapour)))!=WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY)
                return null;
            phase=Phase.SATURATED_LIQUID;
        } else if(solution.liquid!=0)return null;
        return new PhaseSolution(solution,phase,iterations);
    }
}
