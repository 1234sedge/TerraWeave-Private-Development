package tw.experiment;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.Grid;

/** Research arithmetic of an explicitly controlled monthly mean of daily
 * accumulated surface runoff, NOT actually mapped runoff or a water source
 * for the engine. No rainfall/ET subtraction, no H3 transaction, no
 * persisted inventory, no across-month carry, no physical water head. */
public final class H4aMonthlyRunoffArithmetic {
    private H4aMonthlyRunoffArithmetic(){}
    public static final String VERSION="h4a-moda-surface-runoff-unit-arithmetic-v1";
    public enum InputMode { CONTROLLED_ARITHMETIC, SOURCE_NOT_MAPPED, EXTERNAL_REVIEWED }
    public enum Dataset { ERA5_LAND, OTHER }
    public enum Variable { SURFACE_RUNOFF, TOTAL_RUNOFF, SUBSURFACE_RUNOFF, PRECIPITATION, EVAPORATION }
    public enum Accumulation { MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS, MONTH_TOTAL, HOURLY_ACCUMULATION, MONTHLY_MEAN_BY_HOUR }
    public enum Unit { METRE_WATER_EQUIVALENT_PER_DAY, METRE_WATER_EQUIVALENT_MONTH_TOTAL, MILLIMETRE_PER_DAY, M3_PER_SECOND }
    public enum Scale {
        CONDITIONAL_ONE_METRE("1"), CONDITIONAL_TWENTY_TWO_METRES("22");
        private final BigDecimal metre;
        Scale(String v){metre=new BigDecimal(v);}
        public BigDecimal metrePerWorldBlock(){return metre;}
        public BigDecimal cellSquareMetres(){return metre.pow(2);}
        public BigDecimal oneWorldBlockCubeMetres(){return metre.pow(3);}
        public BigDecimal quantumCubeMetres(){return oneWorldBlockCubeMetres().divide(BigDecimal.valueOf(H3AssumedRunoff.QUANTA_PER_WORLD_BLOCK3));}
    }
    public enum Status { CONTROLLED_ARITHMETIC_ONLY, SOURCE_NOT_MAPPED, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    private static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
    private static void validMonth(YearMonth month){require(month!=null&&month.getYear()>=1&&month.getYear()<=9999,"requires Gregorian YearMonth in years 1..9999");}
    /** Explicit precision/work budget (not a physical runoff bound). No
     * conversion of double/NaN/Inf, no binary rounding. */
    private static void validDecimal(BigDecimal x,String field){
        require(x!=null&&x.signum()>=0&&x.precision()<=64&&x.scale()>=-64&&x.scale()<=64,"invalid or over-budget "+field);
    }
    public record Scenario(String id,CandidateRevision revision,Grid grid,YearMonth period,Scale scale,InputMode mode){
        public Scenario{
            require(id!=null&&id.matches("[A-Za-z0-9._/-]{1,128}")&&revision!=null&&grid!=null&&grid.pitch()==1&&scale!=null&&mode!=null,"invalid H4a bounded unit-pitch scenario");
            validMonth(period);
            // No actual external dataset/coordinate remap has been reviewed.
            // The reserved mode cannot be enabled by a caller label.
            require(mode!=InputMode.EXTERNAL_REVIEWED,"external actual runoff mapping unavailable");
        }
    }
    /** An optional exact numeric rate, never absent-as-zero. Unit/stream
     * are explicit and checked at evaluation, including unknown rows. Area
     * may be explicitly supplied only as consistency proof of s². */
    public record Row(CandidateRevision revision,Column column,YearMonth period,InputMode mode,Dataset dataset,Variable variable,
                      Accumulation accumulation,Unit unit,Optional<BigDecimal> meanDailyDepth,Optional<BigDecimal> declaredAreaM2){
        public Row{
            require(revision!=null&&column!=null&&mode!=null&&dataset!=null&&variable!=null&&accumulation!=null&&unit!=null
                    &&meanDailyDepth!=null&&declaredAreaM2!=null,"missing H4a row identity/optional");
            validMonth(period);
            meanDailyDepth.ifPresent(x->validDecimal(x,"daily depth"));
            declaredAreaM2.ifPresent(x->{validDecimal(x,"declared area");require(x.signum()>0,"area must be positive");});
        }
    }
    /** Possible quantization if this controlled arithmetic were admitted
     * in a later independently authorized transaction. World-block³
     * remains a rational physicalM3 / oneWorldBlockCubeM3, and residual's
     * exact world-block³ is unassignedM3 / oneWorldBlockCubeM3. Neither is
     * a spendable ledger output, actual runoff, or a persisted stock. */
    public record ColumnArithmetic(Column column,BigDecimal dailyDepthM,int days,BigDecimal areaM2,BigDecimal monthDepthM,
                                   BigDecimal physicalM3,BigDecimal oneWorldBlockCubeM3,long potentialWholeQuanta,
                                   BigDecimal quantizedM3,BigDecimal unassignedSubquantumM3){}
    public record Totals(int columns,long potentialWholeQuanta,BigDecimal physicalM3,BigDecimal quantizedM3,BigDecimal unassignedSubquantumM3){}
    public record Arithmetic(Scenario scenario,int days,BigDecimal areaM2,BigDecimal oneWorldBlockCubeM3,BigDecimal quantumM3,
                             List<ColumnArithmetic> columns,Totals totals){
        public Arithmetic{columns=List.copyOf(columns);}
    }
    /** A private issuance from one pure scenario, not an H3 supply receipt. */
    public static final class Result{
        private final Scenario scenario;private final Status status;private final Optional<Arithmetic> arithmetic;
        private Result(Scenario scenario,Status status,Optional<Arithmetic> arithmetic){this.scenario=scenario;this.status=status;this.arithmetic=arithmetic;}
        public Scenario scenario(){return scenario;}public Status status(){return status;}public Optional<Arithmetic> arithmetic(){return arithmetic;}
    }
    private static int index(Grid g,Column c){
        long x=(long)c.x()-g.x0(),z=(long)c.z()-g.z0();
        require(x>=0&&z>=0&&x<g.width()&&z<g.height(),"H4a off-grid column");
        return (int)z*g.width()+(int)x;
    }
    public static final class Scope {
        private final CandidateRevision revision;private final Grid grid;private final List<InitialSurfaceH0.Sample> source;
        private Scope(CandidateRevision r,Grid g,List<InitialSurfaceH0.Sample> s){revision=r;grid=g;source=List.copyOf(s);}
        public CandidateRevision revision(){return revision;}public Grid grid(){return grid;}public List<InitialSurfaceH0.Sample> source(){return source;}
        /** No mutable commitment, historical deposit or carry. The same
         * request is a pure repeat of its diagnostic, never revenue/water.
         * Distinct months are separate trials; stale/foreign row identity
         * is rejected before any quantity can be issued. */
        public Result evaluate(Scenario scenario,List<Row> input){
            require(scenario!=null&&scenario.revision().equals(revision)&&scenario.grid().equals(grid),"foreign H4a scope");
            require(input!=null&&input.size()==grid.size(),"complete H4a monthly rows required");
            List<Row> fixed;
            try{fixed=List.copyOf(input);}catch(NullPointerException missing){throw new IllegalArgumentException("missing H4a row",missing);}
            require(fixed.size()==grid.size(),"complete H4a rows");
            Row[] byIndex=new Row[grid.size()];boolean missing=false;
            BigDecimal area=scenario.scale().cellSquareMetres();
            for(var row:fixed){
                require(row.revision().equals(revision)&&row.period().equals(scenario.period())&&row.mode()==scenario.mode(),"foreign H4a row revision/period/source");
                require(row.dataset()==Dataset.ERA5_LAND&&row.variable()==Variable.SURFACE_RUNOFF
                        &&row.accumulation()==Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS
                        &&row.unit()==Unit.METRE_WATER_EQUIVALENT_PER_DAY,"incorrect H4a product/variable/time aggregation/unit");
                require(row.declaredAreaM2().isEmpty()||row.declaredAreaM2().orElseThrow().compareTo(area)==0,"area not equal to explicit scale and unit cell");
                require(row.mode()!=InputMode.SOURCE_NOT_MAPPED||row.meanDailyDepth().isEmpty(),"unmapped source may not assert numeric runoff");
                int i=index(grid,row.column());require(byIndex[i]==null,"duplicate H4a column");byIndex[i]=row;
                missing|=row.meanDailyDepth().isEmpty();
            }
            for(var row:byIndex)require(row!=null,"omitted H4a column");
            if(scenario.mode()==InputMode.SOURCE_NOT_MAPPED)return new Result(scenario,Status.SOURCE_NOT_MAPPED,Optional.empty());
            if(missing)return new Result(scenario,Status.UNKNOWN_INPUT,Optional.empty());
            try{
                int days=scenario.period().lengthOfMonth();
                BigDecimal cube=scenario.scale().oneWorldBlockCubeMetres(),quantum=scenario.scale().quantumCubeMetres();
                BigDecimal total=BigDecimal.ZERO,represented=BigDecimal.ZERO,residual=BigDecimal.ZERO;
                long qsum=0;var out=new ArrayList<ColumnArithmetic>(grid.size());
                for(var row:byIndex){
                    var r=row.meanDailyDepth().orElseThrow();
                    var depth=r.multiply(BigDecimal.valueOf(days));
                    var volume=depth.multiply(area);
                    // physical quantum s³/256 is exact terminating Decimal.
                    // Floor nonnegative amount per cell, never pool fractional
                    // cells into a fictitious extra routed quantum.
                    long q=volume.divideToIntegralValue(quantum).longValueExact();
                    var quantized=quantum.multiply(BigDecimal.valueOf(q));
                    var rest=volume.subtract(quantized);
                    if(q<0||rest.signum()<0||rest.compareTo(quantum)>=0||quantized.add(rest).compareTo(volume)!=0)
                        throw new IllegalStateException("H4a arithmetic invariant");
                    qsum=Math.addExact(qsum,q);total=total.add(volume);represented=represented.add(quantized);residual=residual.add(rest);
                    out.add(new ColumnArithmetic(row.column(),r,days,area,depth,volume,cube,q,quantized,rest));
                }
                if(total.compareTo(represented.add(residual))!=0||represented.compareTo(quantum.multiply(BigDecimal.valueOf(qsum)))!=0)
                    throw new IllegalStateException("H4a exact domain arithmetic invariant");
                return new Result(scenario,Status.CONTROLLED_ARITHMETIC_ONLY,Optional.of(new Arithmetic(scenario,days,area,cube,quantum,out,new Totals(out.size(),qsum,total,represented,residual))));
            }catch(ArithmeticException over){return new Result(scenario,Status.UNKNOWN_MODEL_LIMIT,Optional.empty());}
        }
    }
    /** Real H0 object identity establishes the finite intended footprint,
     * never an external climate grid remap or actual m²/world-block scale. */
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected,Grid grid){
        require(h0!=null&&expected!=null&&grid!=null&&grid.pitch()==1&&expected.equals(h0.revision()),"invalid H4a H0 scope");
        var source=new ArrayList<InitialSurfaceH0.Sample>(grid.size());
        for(int i=0;i<grid.size();i++){
            var c=grid.column(i);var h=h0.sampleAt(c);
            require(h.bed().revision().equals(expected)&&h.water().revision().equals(expected)&&h.bed().column().equals(c)&&h.water().column().equals(c)
                    &&h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"unavailable or foreign H4a actual geometry");
            source.add(h);
        }
        return new Scope(expected,grid,source);
    }
}
