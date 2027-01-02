package tw.experiment;

import java.math.*;
import java.time.YearMonth;
import java.util.*;
import java.nio.file.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.Grid;
import static tw.experiment.H4aMonthlyRunoffArithmetic.*;

/** All decimal quantities are preregistered controlled arithmetic values,
 * not ERA5 observations. Real H0 only proves same finite column geometry,
 * not a climate grid remap or physical scale. No H3 route/actual supply. */
public final class H4aMonthlyRunoffActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks,invalid,unknown,overflow,scenarios;
    static final List<YearMonth> MONTHS=List.of(YearMonth.of(2025,1),YearMonth.of(2025,2),YearMonth.of(2024,2),YearMonth.of(2025,4));
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){invalid++;return;}throw new AssertionError("expected reject");}
    static BigDecimal bd(String x){return new BigDecimal(x);}
    static boolean eq(BigDecimal a,BigDecimal b){return a.compareTo(b)==0;}
    static InitialSurfaceH0.Mapping mapping(long seed,long epoch){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    static Scope scope(long seed,boolean reverse){
        var g=seed==GOLD?new Grid(20864,-9600,2,2,1):new Grid(-9297,-6114,2,2,1);
        var m=mapping(seed,0);var c=new ArrayList<Column>();for(int i=0;i<g.size();i++)c.add(g.column(i));
        var h=AirReferenceScope.sample(m,reverse?c.reversed():c);
        var s=bind(h,m.revision(),g);
        for(int i=0;i<g.size();i++){
            var c0=g.column(i);ck(s.source().get(i)==h.sampleAt(c0),"actual H0 identity per real column");
            ck(h.sampleAt(c0).water().state()==WaterState.UNKNOWN&&h.sampleAt(c0).water().waterHeadY().isEmpty(),"actual UNKNOWN water remains");
        }
        bad(()->bind(h,mapping(seed,1).revision(),g));
        bad(()->bind(h,m.revision(),new Grid(g.x0(),g.z0(),1,1,2)));
        return s;
    }
    static Scenario scenario(Scope s,YearMonth m,Scale scale,InputMode mode){return new Scenario("controlled/"+s.revision().profile().world().seed()+"/"+mode+"/"+m+"/"+scale,s.revision(),s.grid(),m,scale,mode);}
    static Row row(Scenario s,int i,Optional<BigDecimal> value){
        return new Row(s.revision(),s.grid().column(i),s.period(),s.mode(),Dataset.ERA5_LAND,Variable.SURFACE_RUNOFF,
                Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS,Unit.METRE_WATER_EQUIVALENT_PER_DAY,value,
                i%2==0?Optional.of(s.scale().cellSquareMetres()):Optional.empty());
    }
    static List<Row> rows(Scenario s,List<BigDecimal> amounts){
        var a=new ArrayList<Row>();for(int i=0;i<s.grid().size();i++)a.add(row(s,i,Optional.of(amounts.get(i))));return a;
    }
    static List<Row> constant(Scenario s,BigDecimal r){return rows(s,Collections.nCopies(s.grid().size(),r));}
    // Independent exact quotient: common scaled integer numerator/denominator,
    // not the candidate's divideToIntegralValue. No decimal approximation.
    static BigInteger floor(BigDecimal a,BigDecimal b){
        int shift=b.scale()-a.scale();BigInteger n=a.unscaledValue(),d=b.unscaledValue();
        if(shift>=0)n=n.multiply(BigInteger.TEN.pow(shift));else d=d.multiply(BigInteger.TEN.pow(-shift));
        return n.divide(d);
    }
    static Arithmetic verify(Scope scope,Scenario sc,List<Row> in,boolean reverse,StringBuilder out){
        var r=scope.evaluate(sc,reverse?in.reversed():in);ck(r.status()==Status.CONTROLLED_ARITHMETIC_ONLY&&r.arithmetic().isPresent(),"controlled diagnostic only");
        var a=r.arithmetic().orElseThrow();ck(scope.evaluate(sc,in.reversed()).arithmetic().orElseThrow().equals(a),"same pure request no deposit");
        ck(a.scenario().equals(sc)&&a.days()==sc.period().lengthOfMonth()&&a.columns().size()==scope.grid().size(),"fixed scope and actual Gregorian month");
        var s=sc.scale().metrePerWorldBlock();var area=s.multiply(s);var cube=area.multiply(s);var qPhysical=cube.divide(bd("256"));
        ck(eq(a.areaM2(),area)&&eq(a.oneWorldBlockCubeM3(),cube)&&eq(a.quantumM3(),qPhysical),"explicit exact physical scale, not assumed world datum");
        var by=new HashMap<Column,BigDecimal>();for(var x:in)by.put(x.column(),x.meanDailyDepth().orElseThrow());
        long sumQ=0;BigDecimal sum=BigDecimal.ZERO,quant=BigDecimal.ZERO,rest=BigDecimal.ZERO;
        for(int i=0;i<a.columns().size();i++){
            var x=a.columns().get(i);var col=scope.grid().column(i);var v=by.get(col);
            var depth=v.multiply(BigDecimal.valueOf(sc.period().lengthOfMonth()));var phys=area.multiply(depth);
            // Another expression verifies exact dimensional simplification:
            // world³ = rate*days / scale; q=256*rate*days/scale.
            var expectedQ=floor(depth.multiply(bd("256")),s).longValueExact();
            var used=qPhysical.multiply(BigDecimal.valueOf(expectedQ));var residual=phys.subtract(used);
            ck(x.column().equals(col)&&x.days()==a.days()&&eq(x.dailyDepthM(),v)&&eq(x.areaM2(),area)&&eq(x.monthDepthM(),depth)&&eq(x.physicalM3(),phys),"original explicit input dimensions");
            ck(eq(x.oneWorldBlockCubeM3(),cube)&&x.potentialWholeQuanta()==expectedQ&&eq(x.quantizedM3(),used)&&eq(x.unassignedSubquantumM3(),residual)&&residual.signum()>=0&&residual.compareTo(qPhysical)<0,"independent exact integer quotient and residual");
            ck(eq(x.quantizedM3().add(x.unassignedSubquantumM3()),x.physicalM3()),"each independent cell closes exactly");
            sumQ=Math.addExact(sumQ,expectedQ);sum=sum.add(phys);quant=quant.add(used);rest=rest.add(residual);
            out.append(String.join("\t",Long.toString(sc.revision().profile().world().seed()),sc.id(),sc.period().toString(),Integer.toString(x.days()),sc.scale().name(),s.toPlainString(),Integer.toString(col.x()),Integer.toString(col.z()),v.toPlainString(),area.toPlainString(),depth.toPlainString(),phys.toPlainString(),cube.toPlainString(),qPhysical.toPlainString(),Long.toString(expectedQ),used.toPlainString(),residual.toPlainString(),"CONTROLLED_ARITHMETIC","UNKNOWN","NO_H3_SUPPLY")).append('\n');
        }
        ck(a.totals().columns()==a.columns().size()&&a.totals().potentialWholeQuanta()==sumQ&&eq(a.totals().physicalM3(),sum)&&eq(a.totals().quantizedM3(),quant)&&eq(a.totals().unassignedSubquantumM3(),rest)&&eq(quant.add(rest),sum),"domain closes; never pool row remainder");
        scenarios++;return a;
    }
    static void unknown(Scope s){
        var p=YearMonth.of(2024,2);
        var sc=scenario(s,p,Scale.CONDITIONAL_ONE_METRE,InputMode.SOURCE_NOT_MAPPED);
        var rows=new ArrayList<Row>();for(int i=0;i<s.grid().size();i++)rows.add(row(sc,i,Optional.empty()));
        var r=s.evaluate(sc,rows);ck(r.status()==Status.SOURCE_NOT_MAPPED&&r.arithmetic().isEmpty(),"no numeric actual supply");
        unknown++;
        var falseNumber=new ArrayList<>(rows);falseNumber.set(0,row(sc,0,Optional.of(BigDecimal.ZERO)));bad(()->s.evaluate(sc,falseNumber));
        var controlled=scenario(s,p,Scale.CONDITIONAL_ONE_METRE,InputMode.CONTROLLED_ARITHMETIC);
        var partial=new ArrayList<>(constant(controlled,bd(".001")));partial.set(0,row(controlled,0,Optional.empty()));
        var q=s.evaluate(controlled,partial);ck(q.status()==Status.UNKNOWN_INPUT&&q.arithmetic().isEmpty(),"unknown not zero or partial issuance");
        unknown++;
        var dup=new ArrayList<>(partial);dup.set(1,dup.get(2));bad(()->s.evaluate(controlled,dup));
        var wrong=partial.get(1);var badMeta=new ArrayList<>(partial);
        badMeta.set(1,new Row(wrong.revision(),wrong.column(),wrong.period(),wrong.mode(),wrong.dataset(),Variable.TOTAL_RUNOFF,wrong.accumulation(),wrong.unit(),wrong.meanDailyDepth(),wrong.declaredAreaM2()));
        bad(()->s.evaluate(controlled,badMeta));bad(()->s.evaluate(controlled,badMeta.reversed()));
        bad(()->scenario(s,p,Scale.CONDITIONAL_ONE_METRE,InputMode.EXTERNAL_REVIEWED));
    }
    static void negatives(Scope s){
        var sc=scenario(s,YearMonth.of(2025,4),Scale.CONDITIONAL_ONE_METRE,InputMode.CONTROLLED_ARITHMETIC);
        var ok=constant(sc,bd(".001"));var a=ok.getFirst();
        bad(()->s.evaluate(sc,ok.subList(1,4)));
        var d=new ArrayList<>(ok);d.set(0,d.get(1));bad(()->s.evaluate(sc,d));
        var foreign=mapping(s.revision().profile().world().seed(),1).revision();
        bad(()->s.evaluate(new Scenario("foreign",foreign,s.grid(),sc.period(),sc.scale(),sc.mode()),ok));
        var badRev=new ArrayList<>(ok);badRev.set(0,new Row(foreign,a.column(),a.period(),a.mode(),a.dataset(),a.variable(),a.accumulation(),a.unit(),a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,badRev));
        for(var m:List.of(sc.period().minusMonths(1),sc.period().plusMonths(1))){
            var t=new ArrayList<>(ok);t.set(0,new Row(a.revision(),a.column(),m,a.mode(),a.dataset(),a.variable(),a.accumulation(),a.unit(),a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,t));
        }
        for(var v:Variable.values())if(v!=Variable.SURFACE_RUNOFF){
            var t=new ArrayList<>(ok);t.set(0,new Row(a.revision(),a.column(),a.period(),a.mode(),a.dataset(),v,a.accumulation(),a.unit(),a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,t));
        }
        for(var acc:Accumulation.values())if(acc!=Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS){
            var t=new ArrayList<>(ok);t.set(0,new Row(a.revision(),a.column(),a.period(),a.mode(),a.dataset(),a.variable(),acc,a.unit(),a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,t));
        }
        for(var u:Unit.values())if(u!=Unit.METRE_WATER_EQUIVALENT_PER_DAY){
            var t=new ArrayList<>(ok);t.set(0,new Row(a.revision(),a.column(),a.period(),a.mode(),a.dataset(),a.variable(),a.accumulation(),u,a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,t));
        }
        var dataset=new ArrayList<>(ok);dataset.set(0,new Row(a.revision(),a.column(),a.period(),a.mode(),Dataset.OTHER,a.variable(),a.accumulation(),a.unit(),a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,dataset));
        var area=new ArrayList<>(ok);area.set(0,new Row(a.revision(),a.column(),a.period(),a.mode(),a.dataset(),a.variable(),a.accumulation(),a.unit(),a.meanDailyDepth(),Optional.of(bd("484"))));bad(()->s.evaluate(sc,area));
        var outside=new ArrayList<>(ok);outside.set(0,new Row(a.revision(),new Column(0,0),a.period(),a.mode(),a.dataset(),a.variable(),a.accumulation(),a.unit(),a.meanDailyDepth(),a.declaredAreaM2()));bad(()->s.evaluate(sc,outside));
        var nullrow=new ArrayList<>(ok);nullrow.set(0,null);bad(()->s.evaluate(sc,nullrow));
        bad(()->row(sc,0,Optional.of(bd("-0.000001"))));
        bad(()->row(sc,0,Optional.of(bd("1e-65"))));
        bad(()->row(sc,0,Optional.of(bd("NaN"))));
        bad(()->row(sc,0,Optional.of(bd("Infinity"))));
        var explicitWrongScale=scenario(s,sc.period(),Scale.CONDITIONAL_TWENTY_TWO_METRES,InputMode.CONTROLLED_ARITHMETIC);
        bad(()->s.evaluate(explicitWrongScale,ok));
        bad(()->scenario(s,YearMonth.of(0,1),sc.scale(),sc.mode()));
        var tooLarge=scenario(s,YearMonth.of(2025,1),sc.scale(),sc.mode());
        for(var rate:List.of(bd("10000000000000000"),bd("1000000000000000"))){
            var over=s.evaluate(tooLarge,constant(tooLarge,rate));ck(over.status()==Status.UNKNOWN_MODEL_LIMIT&&over.arithmetic().isEmpty(),"row or total signed long overflow yields no partial arithmetic");overflow++;
        }
    }
    /** Two-month TEST-ONLY potential residual pooling witness per same
     * column, not a candidate producer, no external mint or H3 route. This
     * private helper accepts genuine author trial outputs for arithmetic
     * explanation only. Persistent across-month admission remains HOLD. */
    static void twoMonthWitness(Result first,Result second,StringBuilder out){
        requirePair(first,second);
        var a=first.arithmetic().orElseThrow();var b=second.arithmetic().orElseThrow();
        for(int i=0;i<a.columns().size();i++){
            var x=a.columns().get(i);var y=b.columns().get(i);
            ck(x.column().equals(y.column())&&x.potentialWholeQuanta()==0&&y.potentialWholeQuanta()==0,"both controlled standalone month subquantum");
            var remainder=x.unassignedSubquantumM3().add(y.unassignedSubquantumM3());
            BigInteger potential=floor(remainder,a.quantumM3());
            var unassigned=remainder.subtract(a.quantumM3().multiply(new BigDecimal(potential)));
            ck(potential.equals(BigInteger.ONE)&&unassigned.signum()>=0&&unassigned.compareTo(a.quantumM3())<0,"potential mathematical carry only, never published");
            ck(eq(x.physicalM3().add(y.physicalM3()),a.quantumM3().multiply(new BigDecimal(potential)).add(unassigned)),"two months exact closure at potential carry resolution");
            out.append(String.join("\t",Long.toString(a.scenario().revision().profile().world().seed()),a.scenario().scale().name(),Integer.toString(x.column().x()),Integer.toString(x.column().z()),a.scenario().period().toString(),b.scenario().period().toString(),a.scenario().id(),b.scenario().id(),Integer.toString(a.days()),Integer.toString(b.days()),x.physicalM3().toPlainString(),y.physicalM3().toPlainString(),x.unassignedSubquantumM3().toPlainString(),y.unassignedSubquantumM3().toPlainString(),a.quantumM3().toPlainString(),a.oneWorldBlockCubeM3().toPlainString(),potential.toString(),unassigned.toPlainString(),"TEST_ONLY_NO_CARRY_ISSUED")).append('\n');
        }
    }
    private static void requirePair(Result first,Result second){
        if(first==null||second==null||first.status()!=Status.CONTROLLED_ARITHMETIC_ONLY||second.status()!=Status.CONTROLLED_ARITHMETIC_ONLY)
            throw new IllegalArgumentException("two-month controlled diagnostic only");
        var a=first.scenario();var b=second.scenario();
        if(!a.revision().equals(b.revision())||!a.grid().equals(b.grid())||a.scale()!=b.scale()||a.mode()!=b.mode()||!a.period().plusMonths(1).equals(b.period()))
            throw new IllegalArgumentException("two-month scope or calendar discontinuity");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("order output directory");
        boolean reverse=args[0].equals("reverse");Path output=Path.of(args[1]);Files.createDirectory(output);
        var out=new StringBuilder("seed\tscenario\tGregorianMonth\tdays\tscale\tmetresPerBlock\tx\tz\tcontrolledRateMPerDay\tconditionalAreaM2\tmonthDepthM\tphysicalM3\tworldCubeDenominatorM3\tquantumM3\tpotentialWholeQuanta\tquantizedM3\tunassignedSubquantumM3\tsourceMode\tactualRunoff\tpublication\n");
        var witness=new StringBuilder("seed\tscale\tx\tz\tfirstMonth\tsecondMonth\tfirstScenarioId\tsecondScenarioId\tfirstDays\tsecondDays\tfirstM3\tsecondM3\tfirstResidualM3\tsecondResidualM3\tquantumM3\tworldCubeDenominatorM3\tpotentialExtraQuantum\tremainderM3\tstatus\n");
        var gold=scope(GOLD,reverse);var two=scope(42,reverse);var firstBySeed=new ArrayList<Result>();
        for(var s:List.of(gold,two)){
            for(var scale:Scale.values()){
                for(var m:MONTHS){
                    var sc=scenario(s,m,scale,InputMode.CONTROLLED_ARITHMETIC);
                    verify(s,sc,rows(sc,List.of(bd("0"),bd("1e-64"),bd(".0012345"),bd(".0001"))),reverse,out);
                }
                var feb=new Scenario("two-month-test/"+s.revision().profile().world().seed()+"/2024-02/"+scale,s.revision(),s.grid(),YearMonth.of(2024,2),scale,InputMode.CONTROLLED_ARITHMETIC);
                var mar=new Scenario("two-month-test/"+s.revision().profile().world().seed()+"/2024-03/"+scale,s.revision(),s.grid(),YearMonth.of(2024,3),scale,InputMode.CONTROLLED_ARITHMETIC);
                // Exact arbitrary test rates only. Each monthly per-row
                // amount <1 q, together >1 q at same explicitly chosen s.
                var rate=scale==Scale.CONDITIONAL_ONE_METRE?bd(".0001"):bd(".002");
                var first=s.evaluate(feb,constant(feb,rate));var second=s.evaluate(mar,constant(mar,rate));
                twoMonthWitness(first,second,witness);
                bad(()->requirePair(first,first));bad(()->requirePair(second,first));
                var may=scenario(s,YearMonth.of(2024,5),scale,InputMode.CONTROLLED_ARITHMETIC);
                var gap=s.evaluate(may,constant(may,rate));bad(()->requirePair(first,gap));
                var otherScale=scale==Scale.CONDITIONAL_ONE_METRE?Scale.CONDITIONAL_TWENTY_TWO_METRES:Scale.CONDITIONAL_ONE_METRE;
                var invalid=scenario(s,YearMonth.of(2024,3),otherScale,InputMode.CONTROLLED_ARITHMETIC);bad(()->requirePair(first,s.evaluate(invalid,constant(invalid,rate))));
                if(scale==Scale.CONDITIONAL_ONE_METRE)firstBySeed.add(first);
            }
            // Actual exact near signed-long max representability, one cell
            // positive; remaining three zero, so total does not overflow.
            var limit=new Scenario("controlled-upper-model-limit/"+s.revision().profile().world().seed()+"/2025-04/CONDITIONAL_ONE_METRE",s.revision(),s.grid(),YearMonth.of(2025,4),Scale.CONDITIONAL_ONE_METRE,InputMode.CONTROLLED_ARITHMETIC);
            var rate=limit.scale().quantumCubeMetres().multiply(BigDecimal.valueOf(Long.MAX_VALUE-1)).divide(bd("30"));
            var l=verify(s,limit,rows(limit,List.of(rate,bd("0"),bd("0"),bd("0"))),reverse,out);
            ck(l.totals().potentialWholeQuanta()==Long.MAX_VALUE-1,"exact accepted upper model arithmetic");
            unknown(s);negatives(s);
        }
        bad(()->requirePair(firstBySeed.get(0),firstBySeed.get(1)));
        Files.writeString(output.resolve("controlled-arithmetic.tsv"),out);Files.writeString(output.resolve("two-month-witness.tsv"),witness);
        System.out.println("PASS H4a actualH0Columns=8 controlledScenarios="+scenarios+" checks="+checks+" invalid="+invalid+" unknown="+unknown+" overflow="+overflow+" actualRunoff=UNKNOWN NO_H3_SUPPLY NO_PERSISTENT_CARRY");
    }
}
