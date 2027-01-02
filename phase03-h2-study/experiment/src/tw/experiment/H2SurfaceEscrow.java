package tw.experiment;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.OptionalDouble;
import tw.climate.LocalThermalPilot;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import static tw.surface.SurfaceContract.*;

/** One bounded exact-ledger research trial on an authentic OB4 mixed skin
 * tank. Not a natural-water owner, rainfall, flow, external discharge, lake
 * storage or persistent transaction. A credit stays in a source-column
 * escrow; an observed open boundary may be attached only as pending geometry.
 * No H1 public record is accepted as authority or re-credited. */
public final class H2SurfaceEscrow {
    private H2SurfaceEscrow(){}
    public static final String VERSION="h2-finite-mixed-skin-escrow-v1";
    private static final BigDecimal ZERO=BigDecimal.ZERO;
    private static final BigDecimal T_REF=new BigDecimal(273.15);
    public enum PreparationStatus { READY, UNKNOWN_SOURCE, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum Destination { SOURCE_SURFACE_ESCROW, OPEN_BOUNDARY_PENDING }
    public enum Status { CONDITIONAL_ESCROW_COMMITTED, NO_TRANSFER, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT,
        UNKNOWN_DESTINATION, REJECTED_OVERDRAW, REPLAY_REJECTED }
    private static void require(boolean b,String m){if(!b)throw new IllegalArgumentException(m);}
    private static BigDecimal exact(double x){
        require(Double.isFinite(x),"nonfinite source value");return x==0.0?ZERO:new BigDecimal(x);
    }
    private static boolean same(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
    private static boolean finite(double...xs){for(double x:xs)if(!Double.isFinite(x))return false;return true;}

    /** Source evidence (kg/J, not areal quantities). Before is the already
     * mixed artificial tank including original water and substrate heat.
     * Only the conservative realized OB3 increment may be exported. */
    public record SourceStock(BigDecimal canonicalMassKg,BigDecimal nominalDepositKg,BigDecimal representedIncrementKg,
        BigDecimal eligibleMassKg,BigDecimal donorMassKg,BigDecimal donorReferenceEnthalpyJ,
        BigDecimal mixedSkinK,BigDecimal referenceK,BigDecimal liquidCpJkgK,BigDecimal substrateCapacityJK,
        BigDecimal areaM2,BigDecimal waterDensityKgM3,BigDecimal metresPerBlock,BigDecimal sourceThermalResidualJ){}
    /** Immutable conditional ledger snapshot; the pending terminal is only a
     * geometry annotation. Credit always remains associated with source. */
    public record Snapshot(BigDecimal donorMassKg,BigDecimal donorReferenceEnthalpyJ,BigDecimal eligibleRemainingKg,
        BigDecimal escrowMassKg,BigDecimal escrowReferenceEnthalpyJ,BigDecimal escrowVolumeM3,
        BigDecimal escrowVolumeWorld3,BigDecimal donorThermalResidualJ,boolean spent,
        Optional<Destination> destination,Optional<Column> pendingTerminal){}

    public static final class Preparation {
        private final PreparationStatus status;private final Optional<Trial> trial;
        private Preparation(PreparationStatus status,Optional<Trial> trial){this.status=status;this.trial=trial;}
        public PreparationStatus status(){return status;}
        public Optional<Trial> trial(){return trial;}
    }
    /** This identity is local to exactly one research trial. No serialized,
     * persistent or cross-instance authority. */
    public static final class Permit {
        private final Trial owner;
        private Permit(Trial owner){this.owner=owner;}
    }
    public static final class Receipt {
        private final Column source;private final CandidateRevision revision;
        private final H1DepositView.Scenario scenario;private final Destination destination;
        private final Snapshot before,after;private final BigDecimal massResidualKg,enthalpyResidualJ;
        private Receipt(Column source,CandidateRevision revision,H1DepositView.Scenario scenario,Destination destination,
                        Snapshot before,Snapshot after,BigDecimal massResidualKg,BigDecimal enthalpyResidualJ){
            this.source=source;this.revision=revision;this.scenario=scenario;this.destination=destination;
            this.before=before;this.after=after;this.massResidualKg=massResidualKg;this.enthalpyResidualJ=enthalpyResidualJ;
        }
        public Column source(){return source;}public CandidateRevision revision(){return revision;}
        public H1DepositView.Scenario scenario(){return scenario;}public Destination destination(){return destination;}
        public Snapshot before(){return before;}public Snapshot after(){return after;}
        public BigDecimal massResidualKg(){return massResidualKg;}
        public BigDecimal enthalpyResidualJ(){return enthalpyResidualJ;}
    }
    public static final class Outcome {
        private final Status status;private final Optional<Receipt> receipt;
        private Outcome(Status status,Optional<Receipt> receipt){this.status=status;this.receipt=receipt;}
        public Status status(){return status;}public Optional<Receipt> receipt(){return receipt;}
    }
    private static Preparation unavailable(PreparationStatus status){return new Preparation(status,Optional.empty());}
    private static Outcome noSpend(Status status){return new Outcome(status,Optional.empty());}
    private static BigDecimal reconstruct(SourceStock s,BigDecimal mass){
        return s.substrateCapacityJK().add(mass.multiply(s.liquidCpJkgK())).multiply(s.mixedSkinK().subtract(s.referenceK()));
    }

    /** Open one independent counterfactual trial with a frozen explicit
     * scenario and a genuine same-owner H0/OB4 receipt. A new invocation is
     * a separate hypothesis; it cannot be merged into an existing trial.
     * H1 is used only for its actual source-owned geometric path. */
    public static Preparation prepare(AirReferenceScope h0,CandidateRevision expected,SurfaceDrainage.Grid grid,
                                      Column column,H1DepositView.Scenario scenario){
        require(h0!=null&&expected!=null&&grid!=null&&column!=null&&scenario!=null&&expected.equals(h0.revision()),
                "foreign or missing H2 source/revision/scenario");
        require(column.equals(LocalThermalPilot.HIGH)||column.equals(LocalThermalPilot.LOW),"unapproved H2 pilot site");
        var geometry=H1DepositView.bind(h0,expected,grid);
        var path=geometry.describePath(column);
        var source=h0.sampleAt(column);
        if(source.bed().solidTopY().isEmpty())return unavailable(PreparationStatus.UNKNOWN_SOURCE);
        require(source.water().state()==WaterState.UNKNOWN&&source.water().waterHeadY().isEmpty(),
                "H2 must preserve unresolved actual water");
        var thermal=WarmReequilibriumExperiment.bind(h0,expected);
        var p=scenario.boundary().isPresent()
                ?thermal.prepare(column,scenario.boundary().orElseThrow(),scenario.heatRemovedJm2(),scenario.requestedLiquidKgM2())
                :thermal.prepare(column,scenario.heatRemovedJm2(),scenario.requestedLiquidKgM2());
        if(p.input().isEmpty())return unavailable(switch(p.status()){
            case UNKNOWN_SOURCE -> PreparationStatus.UNKNOWN_SOURCE;
            case UNKNOWN_INPUT -> PreparationStatus.UNKNOWN_INPUT;
            case UNKNOWN_MODEL_LIMIT -> PreparationStatus.UNKNOWN_MODEL_LIMIT;
            default -> throw new IllegalStateException("ready OB4 without input");
        });
        var input=p.input().orElseThrow();var result=thermal.equilibrate(input);
        if(result.status()!=WarmReequilibriumExperiment.Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT)
            return unavailable(PreparationStatus.UNKNOWN_MODEL_LIMIT);
        var ob3=input.deposition();var canonical=ob3.input().condensation().input().canonical();var profile=canonical.profile();
        require(result.input()==input&&ob3.status()==CondensateDepositionExperiment.Status.CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT
                &&canonical.profile()==LocalThermalPilot.profile()&&canonical.source()==source&&canonical.column().equals(column)
                &&canonical.revision().equals(expected)&&canonical.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT
                &&canonical.subdivisions()==16&&canonical.state().orElseThrow().elapsedSeconds()==profile.durationSeconds()
                &&profile.areaM2()==1.0&&profile.metresPerBlock()==1.0&&profile.waterDensity()==1000.0,
                "foreign or unsupported canonical parent");
        var prev=ob3.state().orElseThrow();var st=result.state().orElseThrow();var ml=ob3.ledger().orElseThrow();
        require(same(prev.receivingLiquidKgM2(),st.receivingLiquidKgM2())
                &&same(prev.receivingEnthalpyJm2(),st.receivingEnthalpyJm2())
                &&same(prev.receivingSkinK(),st.receivingSkinK()),"OB4 changed skin tank");
        var initial=canonical.state().orElseThrow();
        if(!finite(initial.waterKgM2(),st.receivingLiquidKgM2(),st.receivingEnthalpyJm2(),
                st.receivingSkinK(),ml.transferredLiquidKgM2(),profile.liquidCp(),profile.substrateCapacityJm2K())
                ||initial.waterKgM2()<0||st.receivingLiquidKgM2()<0||ml.transferredLiquidKgM2()<0
                ||st.receivingEnthalpyJm2()<0||st.receivingSkinK()<273.15||st.receivingSkinK()>308.15
                ||profile.liquidCp()<=0||profile.substrateCapacityJm2K()<=0)return unavailable(PreparationStatus.UNKNOWN_MODEL_LIMIT);
        BigDecimal area=exact(profile.areaM2()),base=exact(initial.waterKgM2()).multiply(area),
                donor=exact(st.receivingLiquidKgM2()).multiply(area),
                nominal=exact(ml.transferredLiquidKgM2()).multiply(area),
                realized=donor.subtract(base),donorH=exact(st.receivingEnthalpyJm2()).multiply(area);
        if(realized.signum()<0||nominal.signum()==0&&realized.signum()!=0
                ||nominal.signum()>0&&realized.signum()<=0)return unavailable(PreparationStatus.UNKNOWN_MODEL_LIMIT);
        BigDecimal eligible=nominal.min(realized);
        BigDecimal cp=exact(profile.liquidCp()),substrate=exact(profile.substrateCapacityJm2K()).multiply(area),
                t=exact(st.receivingSkinK()),recovered=substrate.add(donor.multiply(cp)).multiply(t.subtract(T_REF)),
                residual=donorH.subtract(recovered);
        // Existing accepted floating source has a small representation
        // residual. Preserve it exactly in the new decimal ledger rather
        // than replacing old stored enthalpy with a recalculated value.
        BigDecimal bound=new BigDecimal("0.000001").max(new BigDecimal("0.0000000001").multiply(donorH.abs().add(recovered.abs())));
        if(residual.abs().compareTo(bound)>0)return unavailable(PreparationStatus.UNKNOWN_MODEL_LIMIT);
        var stock=new SourceStock(base,nominal,realized,eligible,donor,donorH,t,T_REF,cp,substrate,area,
                exact(profile.waterDensity()),exact(profile.metresPerBlock()),residual);
        var trial=new Trial(column,expected,scenario,path,result,stock);
        return new Preparation(PreparationStatus.READY,Optional.of(trial));
    }

    public static final class Trial {
        private final Column column;private final CandidateRevision revision;
        private final H1DepositView.Scenario scenario;private final H1DepositView.GeometryPath path;
        private final WarmReequilibriumExperiment.Result sourceReceipt;private final SourceStock sourceStock;
        private final Permit permit;private final Snapshot initial;
        private Snapshot current;
        private Trial(Column column,CandidateRevision revision,H1DepositView.Scenario scenario,H1DepositView.GeometryPath path,
                      WarmReequilibriumExperiment.Result sourceReceipt,SourceStock sourceStock){
            this.column=column;this.revision=revision;this.scenario=scenario;this.path=path;
            this.sourceReceipt=sourceReceipt;this.sourceStock=sourceStock;this.permit=new Permit(this);
            initial=new Snapshot(sourceStock.donorMassKg(),sourceStock.donorReferenceEnthalpyJ(),sourceStock.eligibleMassKg(),
                    ZERO,ZERO,ZERO,ZERO,sourceStock.sourceThermalResidualJ(),false,Optional.empty(),Optional.empty());
            current=initial;
        }
        public Column column(){return column;}public CandidateRevision revision(){return revision;}
        public H1DepositView.Scenario scenario(){return scenario;}public H1DepositView.GeometryPath path(){return path;}
        public WarmReequilibriumExperiment.Result sourceReceipt(){return sourceReceipt;}
        public SourceStock sourceStock(){return sourceStock;}public Permit permit(){return permit;}
        public Snapshot initial(){return initial;}public synchronized Snapshot snapshot(){return current;}
        /** Only this synchronized scope owns the mutable current snapshot.
         * A positive success consumes its one permit. Zero or rejected input
         * issues no receipt and does not consume it. Foreign permit always
         * rejects; after spend all local requests, including zero, reject
         * replay before inspecting amount/destination. */
        public synchronized Outcome commit(Permit token,OptionalDouble exportKg,Destination destination){
            require(token!=null&&token.owner==this&&token==permit,"foreign H2 permit owner");
            if(current.spent())return noSpend(Status.REPLAY_REJECTED);
            require(exportKg!=null&&destination!=null,"missing H2 request/destination");
            if(exportKg.isEmpty())return noSpend(Status.UNKNOWN_INPUT);
            double requested=exportKg.getAsDouble();
            require(Double.isFinite(requested)&&requested>=0,"invalid H2 export amount");
            if(requested==0)return noSpend(Status.NO_TRANSFER);
            if(requested<Double.MIN_NORMAL)return noSpend(Status.UNKNOWN_MODEL_LIMIT);
            BigDecimal amount=exact(requested);
            if(amount.compareTo(current.eligibleRemainingKg())>0||amount.compareTo(current.donorMassKg())>0)
                return noSpend(Status.REJECTED_OVERDRAW);
            Optional<Column> pending=Optional.empty();
            if(destination==Destination.OPEN_BOUNDARY_PENDING){
                var last=path.steps().getLast();
                if(path.end()!=H1DepositView.PathEnd.OPEN_GEOMETRY||last.route()!=SurfaceDrainage.Route.OPEN_BOUNDARY||last.receiver().isPresent())
                    return noSpend(Status.UNKNOWN_DESTINATION);
                // Merely an observed terminal for a pending claim; the
                // credit below remains source escrow and no route transport.
                pending=Optional.of(last.column());
            }
            Snapshot before=current;
            BigDecimal heat=amount.multiply(sourceStock.liquidCpJkgK()).multiply(sourceStock.mixedSkinK().subtract(sourceStock.referenceK())),
                    remaining=before.donorMassKg().subtract(amount),remainingH=before.donorReferenceEnthalpyJ().subtract(heat),
                    eligible=before.eligibleRemainingKg().subtract(amount);
            if(remaining.compareTo(sourceStock.canonicalMassKg())<0||remainingH.signum()<0||heat.signum()<0||eligible.signum()<0)
                return noSpend(Status.UNKNOWN_MODEL_LIMIT);
            BigDecimal vol=amount.divide(sourceStock.waterDensityKgM3()),
                    worldVol=vol.divide(sourceStock.metresPerBlock().pow(3)),
                    thermalResidual=remainingH.subtract(reconstruct(sourceStock,remaining));
            BigDecimal massResidual=before.donorMassKg().subtract(remaining).subtract(amount),
                    enthalpyResidual=before.donorReferenceEnthalpyJ().subtract(remainingH).subtract(heat);
            if(massResidual.signum()!=0||enthalpyResidual.signum()!=0||thermalResidual.compareTo(before.donorThermalResidualJ())!=0)
                throw new IllegalStateException("H2 exact double-entry invariant");
            var after=new Snapshot(remaining,remainingH,eligible,amount,heat,vol,worldVol,thermalResidual,true,
                    Optional.of(destination),pending);
            var receipt=new Receipt(column,revision,scenario,destination,before,after,massResidual,enthalpyResidual);
            var outcome=new Outcome(Status.CONDITIONAL_ESCROW_COMMITTED,Optional.of(receipt));
            // Only one publication. All validation and complete immutable
            // paired debit/credit are prepared before this assignment.
            current=after;
            return outcome;
        }
    }
}
