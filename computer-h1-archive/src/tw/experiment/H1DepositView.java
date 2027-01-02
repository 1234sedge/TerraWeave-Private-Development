package tw.experiment;

import java.math.BigDecimal;
import java.util.*;
import tw.climate.LocalThermalPilot;
import tw.geo.AirReferenceScope;
import tw.hydro.BasinStorage;
import tw.hydro.SurfaceDrainage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/**
 * Isolated H1 diagnostic. A conditional view of a deposit ALREADY accounted
 * for by OB3 in its artificial skin tank. It does not debit that tank, create
 * new inventory, transport water across D8 edges, settle a basin, set a head,
 * issue WaterCandidate, infer rain, or modify the solid epoch.
 */
public final class H1DepositView {
    private H1DepositView() {}
    public static final String VERSION = "h1-conditional-deposit-view-v1";
    private static final double T_REF_K = 273.15; // OB3 reference convention
    private static final int[] DX={0,1,0,-1}, DZ={-1,0,1,0};

    private static void require(boolean ok,String msg) {
        if(!ok) throw new IllegalArgumentException(msg);
    }
    private static BigDecimal exact(double x) {
        require(Double.isFinite(x),"nonfinite conditional quantity");
        return x==0?BigDecimal.ZERO:new BigDecimal(x);
    }
    private static boolean same(double a,double b) {
        return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);
    }

    /** One counterfactual trial, not a time window or hydrologic forcing. */
    public record Scenario(Optional<OpenBoundaryExperiment.Request> boundary,
                           OptionalDouble heatRemovedJm2,OptionalDouble requestedLiquidKgM2) {
        public Scenario {
            require(boundary!=null&&heatRemovedJm2!=null&&requestedLiquidKgM2!=null,
                    "missing explicit scenario optional");
            require(heatRemovedJm2.isEmpty()||Double.isFinite(heatRemovedJm2.getAsDouble())
                    &&heatRemovedJm2.getAsDouble()>=0,"invalid cooling");
            require(requestedLiquidKgM2.isEmpty()||Double.isFinite(requestedLiquidKgM2.getAsDouble())
                    &&requestedLiquidKgM2.getAsDouble()>=0,"invalid transfer request");
        }
    }
    public enum Status {
        CONDITIONAL_ALREADY_ACCOUNTED_VIEW, UNKNOWN_SOURCE, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT
    }
    public enum PathEnd {
        OPEN_GEOMETRY, AMBIGUOUS_GEOMETRY, UNRESOLVED_GEOMETRY, LOCAL_MINIMUM_ONLY
    }

    /** D8 geometry is an observation independent of the deposit. The
     * listed steps do not authorize movement along even a known descent. */
    public record Step(Column column,Route route,Optional<Column> receiver) {}
    public record GeometryPath(List<Step> steps,PathEnd end) {
        public GeometryPath { steps=List.copyOf(steps); }
    }

    /** Exact decimal representations of the accepted binary source amounts.
     * No latent enthalpy added again. Only canonical profile supports the
     * exact area/length conversion used here. */
    public record Quantity(String profileId,double transferredLiquidKgM2,
                           double transferredReferenceEnthalpyJm2, double areaM2,
                           double metresPerBlock,double waterDensityKgM3,
                           BigDecimal conditionalMassKg,BigDecimal conditionalVolumeM3,
                           BigDecimal conditionalVolumeWorld3,BigDecimal referenceEnthalpyJ,
                           CondensateDepositionExperiment.Ledger originalMechanicalLedger) {}
    public record Candidate(Column column,Status status,GeometryPath geometry,
                            Optional<Quantity> alreadyAccounted,WaterState actualWater,
                            OptionalDouble actualWaterHeadY) {}
    public record Totals(BigDecimal conditionalMassKg,BigDecimal conditionalVolumeM3,
                         BigDecimal conditionalVolumeWorld3,BigDecimal referenceEnthalpyJ) {}
    /** No aggregation between separate counterfactual batches. Any unknown
     * requested result makes the aggregate absent, not a partial zero fill. */
    public record Batch(CandidateRevision revision,Grid grid,Scenario scenario,
                        List<Candidate> candidates,Optional<Totals> alreadyAccountedTotals) {
        public Batch { candidates=List.copyOf(candidates); }
    }

    /** Builds geometry solely from the same AirReferenceScope registration;
     * no caller-provided numerical bed, boundary or D8 receipt. */
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected,Grid grid) {
        require(h0!=null&&expected!=null&&grid!=null&&expected.equals(h0.revision()),
                "foreign or missing H0 revision");
        require(grid.pitch()==1,"H1 only registered unit pitch");
        var beds=new ArrayList<BedCandidate>();
        var boundaries=new ArrayList<Boundary>();
        for(int i=0;i<grid.size();i++) {
            var c=grid.column(i);var s=h0.sampleAt(c);
            require(s.bed().revision().equals(expected)&&s.bed().column().equals(c)
                    &&s.water().revision().equals(expected)&&s.water().column().equals(c)
                    &&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),
                    "foreign or incorrectly resolved H0 source");
            beds.add(s.bed());
            int x=i%grid.width(),z=i/grid.width();
            for(int k=0;k<4;k++) {
                int nx=x+DX[k],nz=z+DZ[k];
                if(nx<0||nx>=grid.width()||nz<0||nz>=grid.height()) {
                    boundaries.add(new Boundary(expected,c,1,Face.values()[k],
                            BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
                }
            }
        }
        return new Scope(h0,SurfaceDrainage.analyze(expected,grid,beds,boundaries));
    }
    public static final class Scope {
        private final AirReferenceScope h0;
        private final SurfaceDrainage.Result geometry;
        private Scope(AirReferenceScope h0,SurfaceDrainage.Result geometry) {
            this.h0=h0;this.geometry=geometry;
        }
        public SurfaceDrainage.Result geometry(){return geometry;}

        public GeometryPath describePath(Column anchor) {
            var steps=new ArrayList<Step>();
            Set<Column> seen=new HashSet<>();
            Column c=anchor;
            while(true) {
                var n=geometry.node(c);
                if(!seen.add(c)||seen.size()>geometry.grid().size())
                    throw new IllegalStateException("issued D8 cycle");
                if(n.bed()!=h0.sampleAt(c).bed())
                    throw new IllegalStateException("issued D8 bed owner mismatch");
                steps.add(new Step(c,n.route(),n.receiver()));
                switch(n.route()) {
                    case DOWNHILL,PLATEAU_RANK -> {
                        c=n.receiver().orElseThrow();
                        continue;
                    }
                    case OPEN_BOUNDARY,OPEN_NEIGHBOR -> {return new GeometryPath(steps,PathEnd.OPEN_GEOMETRY);}
                    case AMBIGUOUS_DESCENT -> {return new GeometryPath(steps,PathEnd.AMBIGUOUS_GEOMETRY);}
                    case LOCAL_NO_DESCENT -> {return new GeometryPath(steps,PathEnd.LOCAL_MINIMUM_ONLY);}
                    case UNKNOWN_BED,NO_SOLID_BED,UNRESOLVED_FLAT -> {
                        return new GeometryPath(steps,PathEnd.UNRESOLVED_GEOMETRY);
                    }
                    case DECLARED_OUTLET_AVAILABLE -> throw new IllegalStateException("unexpected outlet in open-only study");
                }
            }
        }
        /** Optional separate geometric trial. The caller supplies an explicit
         * ceiling; this value is never a derived, actual water head. */
        public BasinStorage.Assessment observeCapacity(Column anchor,double testCeilingY) {
            return BasinStorage.observe(geometry,anchor,testCeilingY);
        }

        /** We produce OB4 ourselves; callers cannot inject a bare ledger,
         * re-credit an OB3 alongside OB4, replace the source, or replay a
         * candidate as input. Same-column duplicates rejected before any
         * thermal solve. This stateless view is not a durable transaction. */
        public Batch evaluate(List<Column> requested,Scenario scenario) {
            require(requested!=null&&scenario!=null&&!requested.isEmpty()
                    &&requested.size()<=geometry.grid().size()&&requested.size()<=2,"invalid bounded H1 request");
            var ordered=new TreeSet<Column>(Comparator.comparingInt(Column::z).thenComparingInt(Column::x));
            for(var c:requested) {
                require(c!=null&&ordered.add(c),"missing or duplicate H1 column");
                geometry.node(c);
                require(c.equals(LocalThermalPilot.HIGH)||c.equals(LocalThermalPilot.LOW),"unapproved pilot site");
            }
            // Original pilot binding enforces exact registered world/revision,
            // and original prepare enforces its two allowed columns.
            var thermal=WarmReequilibriumExperiment.bind(h0,geometry.revision());
            var out=new ArrayList<Candidate>(ordered.size());
            BigDecimal m=BigDecimal.ZERO,v=BigDecimal.ZERO,w=BigDecimal.ZERO,h=BigDecimal.ZERO;
            boolean complete=true;
            for(var c:ordered) {
                var path=describePath(c);
                var prep=scenario.boundary().isPresent()
                        ?thermal.prepare(c,scenario.boundary().orElseThrow(),scenario.heatRemovedJm2(),scenario.requestedLiquidKgM2())
                        :thermal.prepare(c,scenario.heatRemovedJm2(),scenario.requestedLiquidKgM2());
                if(prep.input().isEmpty()) {
                    Status status=switch(prep.status()) {
                        case UNKNOWN_SOURCE -> Status.UNKNOWN_SOURCE;
                        case UNKNOWN_INPUT -> Status.UNKNOWN_INPUT;
                        case UNKNOWN_MODEL_LIMIT -> Status.UNKNOWN_MODEL_LIMIT;
                        default -> throw new IllegalStateException("ready OB4 without input");
                    };
                    out.add(candidate(c,status,path,Optional.empty()));complete=false;continue;
                }
                var result=thermal.equilibrate(prep.input().orElseThrow());
                if(result.status()!=WarmReequilibriumExperiment.Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT) {
                    out.add(candidate(c,Status.UNKNOWN_MODEL_LIMIT,path,Optional.empty()));complete=false;continue;
                }
                var q=quantity(c,result);
                out.add(candidate(c,Status.CONDITIONAL_ALREADY_ACCOUNTED_VIEW,path,Optional.of(q)));
                m=m.add(q.conditionalMassKg());v=v.add(q.conditionalVolumeM3());
                w=w.add(q.conditionalVolumeWorld3());h=h.add(q.referenceEnthalpyJ());
            }
            return new Batch(geometry.revision(),geometry.grid(),scenario,out,
                    complete?Optional.of(new Totals(m,v,w,h)):Optional.empty());
        }
        private Candidate candidate(Column c,Status s,GeometryPath path,Optional<Quantity> q) {
            var water=h0.sampleAt(c).water();
            return new Candidate(c,s,path,q,water.state(),water.waterHeadY());
        }
        private Quantity quantity(Column c,WarmReequilibriumExperiment.Result result) {
            var ob3=result.input().deposition();
            var canonical=ob3.input().condensation().input().canonical();
            var profile=canonical.profile();
            require(ob3.status()==CondensateDepositionExperiment.Status.CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT
                    &&canonical.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT
                    &&canonical.source()==h0.sampleAt(c)&&canonical.column().equals(c)
                    &&canonical.revision().equals(geometry.revision())&&canonical.subdivisions()==16
                    &&canonical.state().orElseThrow().elapsedSeconds()==profile.durationSeconds()
                    &&profile==LocalThermalPilot.profile()&&profile.metresPerBlock()==1&&profile.areaM2()==1
                    &&profile.waterDensity()>0&&Double.isFinite(profile.waterDensity()),"foreign or unsupported mechanical source");
            var source=ob3.ledger().orElseThrow();
            var old=ob3.state().orElseThrow();var now=result.state().orElseThrow();
            // OB4 relaxes air only, not the mechanical deposit already in tank.
            require(same(old.receivingLiquidKgM2(),now.receivingLiquidKgM2())
                    &&same(old.receivingEnthalpyJm2(),now.receivingEnthalpyJm2())
                    &&same(old.receivingSkinK(),now.receivingSkinK()),"OB4 receiver changed");
            double r=source.transferredLiquidKgM2(),enthalpy=source.transferredEnthalpyJm2();
            require(Double.isFinite(r)&&r>=0&&Double.isFinite(enthalpy)&&enthalpy>=0
                    &&same(enthalpy,r*profile.liquidCp()*(old.lowAirK()-T_REF_K)),
                    "mechanical source ledger inconsistent");
            // Original canonical density is 1000 kilograms/cubic metre,
            // hence exact division by a finite-decimal factor; fail closed
            // rather than round if a future profile changes the contract.
            BigDecimal mass=exact(r).multiply(exact(profile.areaM2()));
            BigDecimal volume=mass.divide(exact(profile.waterDensity()));
            BigDecimal worldVolume=volume.divide(exact(profile.metresPerBlock()).pow(3));
            BigDecimal heat=exact(enthalpy).multiply(exact(profile.areaM2()));
            return new Quantity(profile.id(),r,enthalpy,profile.areaM2(),profile.metresPerBlock(),
                    profile.waterDensity(),mass,volume,worldVolume,heat,source);
        }
    }
}
