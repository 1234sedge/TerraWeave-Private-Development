package tw.experiment;

import java.util.Optional;
import java.util.OptionalDouble;
import tw.climate.LocalThermalPilot;
import tw.core.WarmSaturationCapacity;
import tw.geo.AirReferenceScope;
import static tw.surface.SurfaceContract.*;

/**
 * ISOLATED OB3 CONDITIONAL EXPERIMENT. One explicitly prescribed mechanical
 * removal of already suspended warm liquid from this scope's actual accepted
 * OB2 receipt, credited to the canonical pilot's artificial finite skin tank.
 * Lower dry air, vapour and temperature are frozen during the transfer. Any
 * remaining liquid in an undersaturated air column explicitly requires later
 * phase relaxation. No rain-generation law, motion, time step, H0 water owner,
 * terrain update, gravitational/kinetic energy or pressure work is represented.
 */
public final class CondensateDepositionExperiment {
    private CondensateDepositionExperiment(){}
    private static final double T_REF_K=273.15; // same frozen pilot reference
    /** Conditional numerical eligibility of each realized positive transaction,
     * NOT a claim of physical accuracy. An unresolved increment issues UNKNOWN. */
    public static final double MAX_RELATIVE_TRANSFER_ERROR=0.01;
    public enum PreparationStatus { CANONICAL_READY, BOUNDARY_READY, UNKNOWN_SOURCE, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum Status { CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum AirPhase { UNSATURATED, SATURATED_LIQUID, NEEDS_REEQUILIBRATION }
    public record State(double lowerDryKgM2,double lowerVapourKgM2,double suspendedLiquidKgM2,double lowAirK,
                        double surfacePressurePa,double representativeLowPressurePa,double lowAirEnthalpyJm2,
                        double receivingLiquidKgM2,double receivingSkinK,double receivingEnthalpyJm2,AirPhase airPhase){}
    public record Ledger(double transferredLiquidKgM2,double transferredEnthalpyJm2,
                         double dryResidualKgM2,double vapourResidualKgM2,
                         double airWaterResidualKgM2,double receivingWaterResidualKgM2,double totalWaterResidualKgM2,
                         double airEnthalpyResidualJm2,double receivingEnthalpyResidualJm2,double totalEnthalpyResidualJm2,
                         double surfacePressureResidualPa,double representativePressureResidualPa,double postTransferCapacityKgM2){}
    public static final class Input {
        private final Scope owner;
        private final WarmCondensationExperiment.Result condensation;
        private Input(Scope owner,WarmCondensationExperiment.Result condensation){this.owner=owner;this.condensation=condensation;}
        public WarmCondensationExperiment.Result condensation(){return condensation;}
    }
    public static final class Preparation {
        private final PreparationStatus status;
        private final Optional<Input> input;
        private Preparation(PreparationStatus status,Optional<Input> input){this.status=status;this.input=input;}
        public PreparationStatus status(){return status;}
        public Optional<Input> input(){return input;}
    }
    public static final class Result {
        private final Input input;
        private final Status status;
        private final Optional<State> state;
        private final Optional<Ledger> ledger;
        private Result(Input input,Status status,Optional<State> state,Optional<Ledger> ledger){
            this.input=input;this.status=status;this.state=state;this.ledger=ledger;
        }
        public Input input(){return input;}
        public Status status(){return status;}
        public Optional<State> state(){return state;}
        public Optional<Ledger> ledger(){return ledger;}
    }
    private static void require(boolean ok,String reason){if(!ok)throw new IllegalArgumentException(reason);}
    private static boolean finite(double...x){for(double a:x)if(!Double.isFinite(a))return false;return true;}
    private static boolean normalPositive(double x){return Double.isFinite(x)&&x>=Double.MIN_NORMAL;}
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected){
        return new Scope(h0,WarmCondensationExperiment.bind(h0,expected));
    }
    public static final class Scope {
        private final AirReferenceScope h0;
        private final WarmCondensationExperiment.Scope condensation;
        private Scope(AirReferenceScope h0,WarmCondensationExperiment.Scope condensation){this.h0=h0;this.condensation=condensation;}
        public Preparation prepare(Column c,OptionalDouble heatRemovedJm2){
            return prepare(c,Optional.empty(),heatRemovedJm2);
        }
        public Preparation prepare(Column c,OpenBoundaryExperiment.Request request,OptionalDouble heatRemovedJm2){
            require(request!=null,"missing OB1 request");
            return prepare(c,Optional.of(request),heatRemovedJm2);
        }
        private Preparation prepare(Column c,Optional<OpenBoundaryExperiment.Request> request,OptionalDouble q){
            require(q!=null,"missing cooling optional");
            require(q.isEmpty()||Double.isFinite(q.getAsDouble())&&q.getAsDouble()>=0,"invalid cooling amount");
            var prep=request.isEmpty()?condensation.prepare(c):condensation.prepare(c,request.orElseThrow());
            if(prep.input().isEmpty())return noPreparation(switch(prep.status()){
                case UNKNOWN_SOURCE -> PreparationStatus.UNKNOWN_SOURCE;
                case UNKNOWN_INPUT -> PreparationStatus.UNKNOWN_INPUT;
                case UNKNOWN_MODEL_LIMIT -> PreparationStatus.UNKNOWN_MODEL_LIMIT;
                default -> throw new IllegalStateException("ready OB2 preparation without input");
            });
            var ci=prep.input().orElseThrow();
            var result=condensation.cool(ci,q);
            if(result.status()!=WarmCondensationExperiment.Status.CONDITIONAL_WARM_PHASE_EXPERIMENT)
                return noPreparation(result.status()==WarmCondensationExperiment.Status.UNKNOWN_INPUT?
                        PreparationStatus.UNKNOWN_INPUT:PreparationStatus.UNKNOWN_MODEL_LIMIT);
            var canonical=ci.canonical();
            require(result.input()==ci&&result.state().isPresent()&&result.ledger().isPresent()&&
                    canonical.profile()==LocalThermalPilot.profile()&&canonical.subdivisions()==16&&
                    canonical.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&
                    canonical.source()==h0.sampleAt(c)&&canonical.revision().equals(h0.revision())&&
                    canonical.source().water().state()==WaterState.UNKNOWN&&
                    canonical.state().orElseThrow().elapsedSeconds()==canonical.profile().durationSeconds()&&
                    ci.boundary().isPresent()==request.isPresent(),"foreign OB2 receipt");
            return new Preparation(request.isPresent()?PreparationStatus.BOUNDARY_READY:PreparationStatus.CANONICAL_READY,
                    Optional.of(new Input(this,result)));
        }
        /** Pure counterfactual. Repeated calls on the same immutable token do
         * not accumulate credits. No Result can be supplied as a new Input. */
        public Result transfer(Input input,OptionalDouble liquidKgM2){
            require(input!=null&&input.owner==this&&
                    input.condensation.input().canonical().source()==
                            h0.sampleAt(input.condensation.input().canonical().column()),"foreign OB3 input owner");
            require(liquidKgM2!=null,"missing transfer optional");
            if(liquidKgM2.isEmpty())return unavailable(input,Status.UNKNOWN_INPUT);
            double r=liquidKgM2.getAsDouble();
            require(Double.isFinite(r)&&r>=0,"invalid transfer amount");
            return solve(input,r);
        }
    }
    private static Preparation noPreparation(PreparationStatus s){return new Preparation(s,Optional.empty());}
    private static Result unavailable(Input i,Status s){return new Result(i,s,Optional.empty(),Optional.empty());}
    private static Result accepted(Input i,State s,Ledger l){
        return new Result(i,Status.CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT,Optional.of(s),Optional.of(l));
    }
    private static double airH(LocalThermalPilot.Profile p,double d,double v,double l,double t){
        return (d*p.dryCp()+v*p.vapourCp()+l*p.liquidCp())*(t-T_REF_K)+v*p.latentReferenceJPerKg();
    }
    private static double skinCapacity(LocalThermalPilot.Profile p,double liquid){
        return p.substrateCapacityJm2K()+liquid*p.liquidCp();
    }
    /** The exact existing scalar law, at the declared receiving-side column
     * pressure; only a model validity/phase diagnostic, no new RH law. */
    private static WarmSaturationCapacity.Assessment capacity(double t,double ps,double d,double v){
        return WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,OptionalDouble.of(t-T_REF_K),
                OptionalDouble.of(ps),OptionalDouble.of(d),OptionalDouble.empty(),OptionalDouble.of(v)));
    }
    private static WarmSaturationCapacity.RelativeToCapacity relation(WarmSaturationCapacity.Assessment c){
        return c.status()==WarmSaturationCapacity.Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED?
                c.explicitTotal().orElseThrow().relativeToCapacity():null;
    }
    private static double massTolerance(double old,double now){
        return Math.max(1e-9,64*Math.ulp(Math.max(Math.abs(old),Math.abs(now))));
    }
    private static double energyTolerance(double old,double now,double q){
        return Math.max(1e-6,1e-10*(Math.abs(old)+Math.abs(now)+Math.abs(q)));
    }
    private static double pressureTolerance(double p){return Math.max(1e-8,8*Math.ulp(p));}
    /** A tiny but nonzero rounded debit/credit is not enough. Check the
     * individual represented change at its own signal scale, in addition to
     * the whole-storage absolute residual. A small ULP margin covers rounded
     * subtraction and requested transfer multiplication. For reconstructed
     * receiver H, a conservative endpoint error bound is supplied separately. */
    private static boolean resolvedLeg(double actual,double expected,double endpointUncertainty){
        if(!normalPositive(actual)||!normalPositive(expected)||!finite(endpointUncertainty)||endpointUncertainty<0)return false;
        double error=Math.abs(actual-expected);
        double uncertainty=8*(Math.ulp(actual)+Math.ulp(expected))+endpointUncertainty;
        return finite(error,uncertainty)&&Math.nextUp(error+uncertainty)<=
                Math.nextDown(MAX_RELATIVE_TRANSFER_ERROR*expected);
    }
    private static Result solve(Input i,double r){
        var ob2=i.condensation;
        var a=ob2.state().orElseThrow();var canonical=ob2.input().canonical();
        var p=canonical.profile();var tank=canonical.state().orElseThrow();
        double d=a.lowerDryKgM2(),v=a.lowerVapourKgM2(),l=a.suspendedLiquidKgM2(),ta=a.lowAirK(),
                ps=a.surfacePressurePa(),pm=a.representativeLowPressurePa(),ha=a.lowAirEnthalpyJm2();
        double s=tank.waterKgM2(),ts=tank.skinK(),hg=tank.skinEnthalpyJm2();
        if(!normalPositive(d)||!normalPositive(v)||!finite(l,ta,ps,pm,ha,s,ts,hg)||
                l<0||l>0&&!normalPositive(l)||s<0||
                ta<=T_REF_K||ta>T_REF_K+35||ts<T_REF_K||ts>T_REF_K+35||ps<50000||ps>110000)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        var initialAssessment=capacity(ta,ps,d,v);
        var initialPhase=relation(initialAssessment);
        double topLow=p.topPressurePa()+p.gravity()*(tank.upperDryKgM2()+tank.upperVapourKgM2());
        double initPs=topLow+p.gravity()*(d+(v+l)),initPm=topLow+0.5*p.gravity()*(d+(v+l));
        if(!(ps>pm&&pm>topLow)||!finite(topLow,initPs,initPm)||
                Math.abs(initPs-ps)>pressureTolerance(ps)||Math.abs(initPm-pm)>pressureTolerance(pm)||
                airH(p,d,v,l,ta)!=ha||skinCapacity(p,s)*(ts-T_REF_K)!=hg||
                initialPhase==null||l==0&&(a.phase()!=WarmCondensationExperiment.Phase.UNSATURATED||
                        initialPhase!=WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY)||
                l>0&&(a.phase()!=WarmCondensationExperiment.Phase.SATURATED_LIQUID||
                        initialPhase!=WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double initialCap=initialAssessment.capacity().orElseThrow().saturationVaporKg();
        if(r==0){
            AirPhase phase=l>0?AirPhase.SATURATED_LIQUID:AirPhase.UNSATURATED;
            return accepted(i,new State(d,v,l,ta,ps,pm,ha,s,ts,hg,phase),
                    new Ledger(0,0,0,0,0,0,0,0,0,0,0,0,initialCap));
        }
        if(!normalPositive(r)||l<=0||a.phase()!=WarmCondensationExperiment.Phase.SATURATED_LIQUID||r>l)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        double remaining=l-r,received=s+r;
        // No amount may be taken from a new supply or disappear by rounding.
        // Exact full transfer is legal and leaves exact zero suspended liquid.
        if(remaining<0||remaining>=l||remaining>0&&!normalPositive(remaining)||
                !normalPositive(received)||received<=s)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        // Existing liquid reference sensible enthalpy only: phase conversion
        // happened in OB2. Lv must NOT be debited or credited again.
        double transferH=r*p.liquidCp()*(ta-T_REF_K);
        double newHa=airH(p,d,v,remaining,ta),targetHa=ha-transferH,newHg=hg+transferH;
        double skinC=skinCapacity(p,received),newTs=T_REF_K+newHg/skinC;
        double recoveredHg=skinC*(newTs-T_REF_K);
        double newPs=topLow+p.gravity()*(d+(v+remaining)),newPm=topLow+0.5*p.gravity()*(d+(v+remaining));
        if(!normalPositive(transferH)||!normalPositive(skinC)||
                !finite(newHa,targetHa,newHg,newTs,recoveredHg,newPs,newPm)||
                newHa>=ha||targetHa>=ha||newHg<=hg||recoveredHg<=hg||
                newTs<T_REF_K||newTs>T_REF_K+35||
                newTs<Math.min(ta,ts)-8*Math.ulp(newTs)||newTs>Math.max(ta,ts)+8*Math.ulp(newTs)||
                newPs>=ps||newPm>=pm||newPs<50000||newPs>110000||!(newPs>newPm&&newPm>topLow))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        // Reconstructed receiver H involves cp*S + C0 and multiplication
        // by theta (nearby T and Tref subtract exactly by Sterbenz). Their
        // positive arithmetic rounds at most a few ULPs of the reconstructed
        // H. Charge a conservative four ULPs for EACH endpoint, including
        // the frozen stored Hg baseline reconstruction against actual Hg.
        // All seven debit/credit/pressure legs must independently resolve to
        // <1% even with these margins; net cancellation cannot mask a leg.
        double receiverHUncertainty=4*(Math.ulp(recoveredHg)+Math.ulp(hg));
        double pressureDrop=p.gravity()*r;
        if(!resolvedLeg(l-remaining,r,0)||!resolvedLeg(received-s,r,0)||
                !resolvedLeg(ha-newHa,transferH,0)||!resolvedLeg(newHg-hg,transferH,0)||
                !resolvedLeg(recoveredHg-hg,transferH,receiverHUncertainty)||
                !resolvedLeg(ps-newPs,pressureDrop,0)||!resolvedLeg(pm-newPm,0.5*pressureDrop,0))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        var after=capacity(ta,newPs,d,v);
        if(relation(after)!=WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY)
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        // Positive transfers lower pressure; the frozen air state may no
        // longer be in phase equilibrium. Do not relax, assert saturation,
        // generate rain, or hide this deliberately transient phase.
        AirPhase phase=remaining>0?AirPhase.NEEDS_REEQUILIBRATION:AirPhase.UNSATURATED;
        double cap=after.capacity().orElseThrow().saturationVaporKg();
        double wa=(remaining-l)+r,wg=(received-s)-r,wt=wa+wg;
        double ea=(newHa-ha)+transferH,eg=(newHg-hg)-transferH,et=ea+eg;
        double rp=(newPs-ps)+p.gravity()*r,rm=(newPm-pm)+0.5*p.gravity()*r;
        double ma=massTolerance(l,remaining),mg=massTolerance(s,received);
        double teA=energyTolerance(ha,newHa,transferH),teG=energyTolerance(hg,newHg,transferH);
        if(!finite(cap,wa,wg,wt,ea,eg,et,rp,rm,ma,mg,teA,teG)||Math.abs(wa)>ma||Math.abs(wg)>mg||
                Math.abs(wt)>ma+mg||Math.abs(ea)>teA||Math.abs(eg)>teG||Math.abs(et)>teA+teG||
                Math.abs(newHa-targetHa)>teA||Math.abs(recoveredHg-newHg)>teG||
                Math.abs(rp)>pressureTolerance(ps)||Math.abs(rm)>pressureTolerance(pm))
            return unavailable(i,Status.UNKNOWN_MODEL_LIMIT);
        return accepted(i,new State(d,v,remaining,ta,newPs,newPm,newHa,received,newTs,newHg,phase),
                new Ledger(r,transferH,0,0,wa,wg,wt,ea,eg,et,rp,rm,cap));
    }
}
