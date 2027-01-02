package tw.experiment;

import java.util.Optional;
import java.util.OptionalDouble;
import tw.climate.LocalThermalPilot;
import tw.core.WarmSaturationCapacity.RelativeToCapacity;
import tw.geo.AirReferenceScope;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.WarmCondensationExperiment.*;

/** Research-only conditional equilibrium of one authentic OB3-R1 receipt.
 * Fixed dry mass, supported total water, reference enthalpy and pressure;
 * receiving artificial tank is frozen. No kinetics, additional forcing,
 * actual precipitation, energy of motion, H0 water owner or game writes. */
public final class WarmReequilibriumExperiment {
    private WarmReequilibriumExperiment(){}
    public static final double MAX_RELATIVE_PHASE_TRANSFER_ERROR=.01;
    public enum PreparationStatus { CANONICAL_READY, BOUNDARY_READY, UNKNOWN_SOURCE, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum Status { CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT, UNKNOWN_MODEL_LIMIT }
    public enum AirPhase { UNSATURATED, SATURATED_LIQUID }
    public record State(double lowerDryKgM2,double lowerVapourKgM2,double suspendedLiquidKgM2,double lowAirK,
                        double surfacePressurePa,double representativeLowPressurePa,double lowAirEnthalpyJm2,
                        double receivingLiquidKgM2,double receivingSkinK,double receivingEnthalpyJm2,AirPhase airPhase){}
    public record Ledger(double evaporatedLiquidKgM2,double waterResidualKgM2,double enthalpyResidualJm2,
                         double surfacePressureResidualPa,double representativePressureResidualPa,
                         double equilibriumCapacityKgM2,int iterations){}
    public static final class Input {
        private final Scope owner;
        private final CondensateDepositionExperiment.Result deposition;
        private Input(Scope owner,CondensateDepositionExperiment.Result deposition){this.owner=owner;this.deposition=deposition;}
        public CondensateDepositionExperiment.Result deposition(){return deposition;}
    }
    public static final class Preparation {
        private final PreparationStatus status;private final Optional<Input> input;
        private Preparation(PreparationStatus status,Optional<Input> input){this.status=status;this.input=input;}
        public PreparationStatus status(){return status;}
        public Optional<Input> input(){return input;}
    }
    public static final class Result {
        private final Input input;private final Status status;
        private final Optional<State> state;private final Optional<Ledger> ledger;
        private Result(Input input,Status status,Optional<State> state,Optional<Ledger> ledger){
            this.input=input;this.status=status;this.state=state;this.ledger=ledger;}
        public Input input(){return input;}
        public Status status(){return status;}
        public Optional<State> state(){return state;}
        public Optional<Ledger> ledger(){return ledger;}
    }
    private static void require(boolean cond,String reason){if(!cond)throw new IllegalArgumentException(reason);}
    private static boolean finite(double...xs){for(double x:xs)if(!Double.isFinite(x))return false;return true;}
    private static boolean normalPositive(double x){return Double.isFinite(x)&&x>=Double.MIN_NORMAL;}
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected){
        return new Scope(h0,CondensateDepositionExperiment.bind(h0,expected));
    }
    public static final class Scope {
        private final AirReferenceScope h0;
        private final CondensateDepositionExperiment.Scope deposition;
        private Scope(AirReferenceScope h0,CondensateDepositionExperiment.Scope deposition){this.h0=h0;this.deposition=deposition;}
        public Preparation prepare(Column c,OptionalDouble q,OptionalDouble r){return prepare(c,Optional.empty(),q,r);}
        public Preparation prepare(Column c,OpenBoundaryExperiment.Request request,OptionalDouble q,OptionalDouble r){
            require(request!=null,"missing OB1 request");return prepare(c,Optional.of(request),q,r);
        }
        private Preparation prepare(Column c,Optional<OpenBoundaryExperiment.Request> request,OptionalDouble q,OptionalDouble r){
            require(r!=null,"missing transfer optional");
            require(r.isEmpty()||Double.isFinite(r.getAsDouble())&&r.getAsDouble()>=0,"invalid transfer amount");
            var prep=request.isEmpty()?deposition.prepare(c,q):deposition.prepare(c,request.orElseThrow(),q);
            if(prep.input().isEmpty())return noPreparation(switch(prep.status()){
                case UNKNOWN_SOURCE -> PreparationStatus.UNKNOWN_SOURCE;
                case UNKNOWN_INPUT -> PreparationStatus.UNKNOWN_INPUT;
                case UNKNOWN_MODEL_LIMIT -> PreparationStatus.UNKNOWN_MODEL_LIMIT;
                default -> throw new IllegalStateException("ready OB3 preparation without input");
            });
            var pi=prep.input().orElseThrow();var receipt=deposition.transfer(pi,r);
            if(receipt.status()!=CondensateDepositionExperiment.Status.CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT)
                return noPreparation(receipt.status()==CondensateDepositionExperiment.Status.UNKNOWN_INPUT?
                        PreparationStatus.UNKNOWN_INPUT:PreparationStatus.UNKNOWN_MODEL_LIMIT);
            var canonical=pi.condensation().input().canonical();
            require(receipt.input()==pi&&receipt.state().isPresent()&&receipt.ledger().isPresent()&&
                    canonical.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&
                    canonical.profile()==LocalThermalPilot.profile()&&canonical.subdivisions()==16&&
                    canonical.source()==h0.sampleAt(c)&&canonical.revision().equals(h0.revision())&&
                    canonical.source().water().state()==WaterState.UNKNOWN&&
                    canonical.state().orElseThrow().elapsedSeconds()==canonical.profile().durationSeconds()&&
                    pi.condensation().input().boundary().isPresent()==request.isPresent(),"foreign OB3 receipt");
            return new Preparation(request.isPresent()?PreparationStatus.BOUNDARY_READY:PreparationStatus.CANONICAL_READY,
                    Optional.of(new Input(this,receipt)));
        }
        /** Pure counterfactual: no Result can be fed back as authority. */
        public Result equilibrate(Input i){
            require(i!=null&&i.owner==this&&i.deposition.input().condensation().input().canonical().source()==
                    h0.sampleAt(i.deposition.input().condensation().input().canonical().column()),"foreign OB4 input owner");
            return solve(i);
        }
    }
    private static Preparation noPreparation(PreparationStatus s){return new Preparation(s,Optional.empty());}
    private static Result unavailable(Input i){return new Result(i,Status.UNKNOWN_MODEL_LIMIT,Optional.empty(),Optional.empty());}
    private static Result accepted(Input i,State s,Ledger l){
        return new Result(i,Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT,Optional.of(s),Optional.of(l));
    }
    /** Compare both legs at the physically relevant signal scale, not solely
     * whole-column storage. Charge a conservative floating endpoint budget.
     * The 1% criterion is numerical eligibility, not physical accuracy. */
    private static boolean resolved(double actual,double expected,double endpointUncertainty){
        if(!normalPositive(actual)||!normalPositive(expected)||!finite(endpointUncertainty)||endpointUncertainty<0)return false;
        double error=Math.abs(actual-expected),uncertainty=8*(Math.ulp(actual)+Math.ulp(expected))+endpointUncertainty;
        return finite(error,uncertainty)&&Math.nextUp(error+uncertainty)<=Math.nextDown(MAX_RELATIVE_PHASE_TRANSFER_ERROR*expected);
    }
    private static State state(CondensateDepositionExperiment.State a,double v,double l,double t,double h,AirPhase phase){
        return new State(a.lowerDryKgM2(),v,l,t,a.surfacePressurePa(),a.representativeLowPressurePa(),h,
                a.receivingLiquidKgM2(),a.receivingSkinK(),a.receivingEnthalpyJm2(),phase);
    }
    private static double pressureTolerance(double ps){return Math.max(1e-8,8*Math.ulp(ps));}
    private static Result solve(Input i){
        var parent=i.deposition;var a=parent.state().orElseThrow();var canonical=parent.input().condensation().input().canonical();
        var p=canonical.profile();var frozen=canonical.state().orElseThrow();
        double d=a.lowerDryKgM2(),v0=a.lowerVapourKgM2(),l0=a.suspendedLiquidKgM2(),t0=a.lowAirK(),
                h0=a.lowAirEnthalpyJm2(),ps=a.surfacePressurePa(),pm=a.representativeLowPressurePa(),w=v0+l0;
        if(!normalPositive(d)||!normalPositive(v0)||!normalPositive(w)||!finite(l0,t0,h0,ps,pm)||
                l0<0||l0>0&&!normalPositive(l0)||t0<=T_REF_K||t0>T_REF_K+35||ps<50000||ps>110000)
            return unavailable(i);
        double topLow=p.topPressurePa()+p.gravity()*(frozen.upperDryKgM2()+frozen.upperVapourKgM2());
        double initialPs=topLow+p.gravity()*(d+w),initialPm=topLow+0.5*p.gravity()*(d+w);
        if(!finite(topLow,initialPs,initialPm)||!(ps>pm&&pm>topLow)||
                Math.abs(initialPs-ps)>pressureTolerance(ps)||Math.abs(initialPm-pm)>pressureTolerance(pm)||
                enthalpy(p,d,v0,l0,t0)!=h0)return unavailable(i);
        var before=capacity(d,ps,t0,OptionalDouble.of(v0));var beforeRelation=relation(before);
        if(beforeRelation==null||before.capacity().isEmpty())return unavailable(i);
        double oldCapacity=before.capacity().orElseThrow().saturationVaporKg();
        if(a.airPhase()!=CondensateDepositionExperiment.AirPhase.NEEDS_REEQUILIBRATION){
            AirPhase phase;
            if(a.airPhase()==CondensateDepositionExperiment.AirPhase.UNSATURATED&&l0==0&&
                    beforeRelation==RelativeToCapacity.BELOW_MODEL_CAPACITY)phase=AirPhase.UNSATURATED;
            else if(a.airPhase()==CondensateDepositionExperiment.AirPhase.SATURATED_LIQUID&&l0>0&&
                    beforeRelation==RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY)phase=AirPhase.SATURATED_LIQUID;
            else return unavailable(i);
            return accepted(i,state(a,v0,l0,t0,h0,phase),new Ledger(0,0,0,0,0,oldCapacity,0));
        }
        if(l0<=0||!(w>v0)||beforeRelation!=RelativeToCapacity.BELOW_MODEL_CAPACITY)return unavailable(i);
        Trial upper=equilibrium(p,d,w,ps,t0);
        if(upper==null||upper.enthalpy()<=h0)return unavailable(i);
        PhaseSolution solved=solveEquilibrium(p,d,w,ps,t0,h0,upper);
        if(solved==null)return unavailable(i);
        Trial x=solved.trial();
        double v=x.vapour(),l=x.liquid(),t=x.t(),h=x.enthalpy(),evap=v-v0,liquidDebit=l0-l;
        if(!normalPositive(evap)||!normalPositive(liquidDebit)||!finite(v,l,t,h)||
                t<=T_REF_K||t>=t0||l<0||l>=l0)return unavailable(i);
        var finalRelation=relation(capacity(d,ps,t,OptionalDouble.of(v)));
        AirPhase phase;
        if(solved.phase()==WarmCondensationExperiment.Phase.UNSATURATED&&l==0&&
                finalRelation==RelativeToCapacity.BELOW_MODEL_CAPACITY)phase=AirPhase.UNSATURATED;
        else if(solved.phase()==WarmCondensationExperiment.Phase.SATURATED_LIQUID&&normalPositive(l)&&
                finalRelation==RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY)phase=AirPhase.SATURATED_LIQUID;
        else return unavailable(i);
        // Do not allow the rounded sum W to erase a nonzero debit. Likewise,
        // gross enthalpy tolerances cannot mask a small unresolved phase change.
        double c0=heatCapacity(p,d,v0,l0);
        double sens0=c0*(t0-T_REF_K),sens1=heatCapacity(p,d,v,l)*(t-T_REF_K);
        // Stable difference using represented endpoint changes. The second
        // term accounts for phase-dependent sensible heat capacity. This is
        // an audit identity, not a new energy source or root equation.
        double sensibleDebited=c0*(t0-t)-(evap*p.vapourCp()-liquidDebit*p.liquidCp())*(t-T_REF_K);
        double lat0=v0*p.latentReferenceJPerKg(),lat1=v*p.latentReferenceJPerKg(),latent=evap*p.latentReferenceJPerKg();
        double sensBudget=8*(Math.ulp(sens0)+Math.ulp(sens1));
        double latBudget=8*(Math.ulp(lat0)+Math.ulp(lat1));
        double hBudget=sensBudget+latBudget+8*(Math.ulp(h0)+Math.ulp(h));
        if(!resolved(liquidDebit,evap,8*(Math.ulp(l0)+Math.ulp(l)+Math.ulp(v0)+Math.ulp(v)))||
                !resolved(sensibleDebited,latent,sensBudget)||
                !resolved(lat1-lat0,latent,latBudget)||
                Math.nextUp(Math.abs(h-h0)+hBudget)>Math.nextDown(MAX_RELATIVE_PHASE_TRANSFER_ERROR*latent))
            return unavailable(i);
        double rw=(v+l)-w,re=h-h0;
        double rp=topLow+p.gravity()*(d+(v+l))-ps,rm=topLow+0.5*p.gravity()*(d+(v+l))-pm;
        double wt=Math.max(1e-9,64*Math.ulp(Math.max(Math.abs(w),Math.abs(v+l))));
        double ht=Math.max(1e-6,1e-10*(Math.abs(h0)+Math.abs(h)));
        if(!finite(rw,re,rp,rm,wt,ht)||Math.abs(rw)>wt||Math.abs(re)>ht||
                Math.abs(rp)>pressureTolerance(ps)||Math.abs(rm)>pressureTolerance(pm))
            return unavailable(i);
        return accepted(i,state(a,v,l,t,h,phase),new Ledger(evap,rw,re,rp,rm,x.capacity(),solved.iterations()));
    }
}
