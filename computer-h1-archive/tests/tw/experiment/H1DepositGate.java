package tw.experiment;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import tw.climate.LocalThermalPilot;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.BasinStorage;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.H1DepositView.*;
import static tw.hydro.SurfaceDrainage.*;

/** Executable actual-source research gate, checks independent identities
 * and the original physical ledger rather than fabricated terrain values. */
public final class H1DepositGate {
    private static final long GOLD=6542668978087074185L;
    private int checks,rejected,positive,unknown,zero;
    private static OptionalDouble o(double x){return OptionalDouble.of(x);}
    private static OptionalDouble missing(){return OptionalDouble.empty();}
    private static BigDecimal ex(double x){return x==0?BigDecimal.ZERO:new BigDecimal(x);}
    private void ck(boolean yes,String why){if(!yes)throw new AssertionError(why);checks++;}
    private void bad(Runnable r,String message){
        try{r.run();}catch(IllegalArgumentException e){
            ck(e.getMessage().contains(message),"expected '"+message+"', got "+e);rejected++;return;
        }
        throw new AssertionError("accepted invalid "+message);
    }
    private static InitialSurfaceH0.Mapping mapping(long seed,long epoch) {
        return new InitialSurfaceH0.Mapping(new VerticalProfile(
                new WorldKey("09-public-macro-map",seed,"overworld","reference"),
                "S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    private static Grid around(Column c,int n){return new Grid(c.x()-n/2,c.z()-n/2,n,n,1);}
    private static List<Column> cols(Grid g,boolean reverse){
        var a=new ArrayList<Column>();
        for(int i=0;i<g.size();i++)a.add(g.column(i));
        if(reverse)Collections.reverse(a);
        return a;
    }
    private static Scenario canonical(OptionalDouble heat,OptionalDouble amount){
        return new Scenario(Optional.empty(),heat,amount);
    }
    private static Scenario boundary(double heat,double amount) {
        return new Scenario(Optional.of(new OpenBoundaryExperiment.Request(o(40),o(.02),o(305),o(20))),o(heat),o(amount));
    }
    private void chkGeometry(AirReferenceScope h0,Scope scope) {
        var surface=scope.geometry();
        ck(surface.revision().equals(h0.revision()),"revision unchanged");
        ck(surface.grid().pitch()==1&&surface.boundaries().size()==surface.grid().boundaryFaces(),"finite unit grid");
        for(var b:surface.boundaries())
            ck(b.kind()==BoundaryKind.OPEN_UNKNOWN&&b.outsideBarrierY().isEmpty(),"no invented exterior outlet");
        for(var n:surface.nodes()){
            var c=n.bed().column();var s=h0.sampleAt(c);
            ck(n.bed()==s.bed()&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"actual source ownership");
            ck(discretize(h0.revision(),c,s.bed(),s.water()).orElseThrow().waterBlockCount().isEmpty(),"UNKNOWN not dry or wet");
            var path=scope.describePath(c);
            ck(path.steps().getFirst().column().equals(c)&&!path.steps().isEmpty()&&path.steps().size()<=surface.grid().size(),"bounded path");
            var seen=new HashSet<Column>();
            for(int i=0;i<path.steps().size();i++){
                var step=path.steps().get(i);
                ck(seen.add(step.column()),"no repeated path node");
                ck(surface.node(step.column()).route()==step.route(),"source route reused");
                if(i+1<path.steps().size()){
                    var next=path.steps().get(i+1).column();
                    ck(step.receiver().orElseThrow().equals(next),"actual source receiver");
                    int dx=Math.abs(next.x()-step.column().x()),dz=Math.abs(next.z()-step.column().z());
                    ck(dx<=1&&dz<=1&&dx+dz>0,"actual sampled neighbor");
                }else ck(step.receiver().isEmpty(),"terminal has no resolved receiver");
            }
        }
    }
    private Candidate checkReceipt(Scope scope,AirReferenceScope h0,Column c,Scenario choice) {
        var got=scope.evaluate(List.of(c),choice);
        ck(got.revision().equals(h0.revision())&&got.grid().equals(scope.geometry().grid())&&got.scenario().equals(choice),"batch lineage");
        var row=got.candidates().getFirst();
        ck(row.column().equals(c)&&row.actualWater()==WaterState.UNKNOWN&&row.actualWaterHeadY().isEmpty(),"no actual water");
        ck(row.geometry().equals(scope.describePath(c)),"same geometric path independent of scenario");
        // Independent call chain into frozen OB4 re-computation; only its
        // actual underlying OB3 mechanical receipt is the reference.
        var original=WarmReequilibriumExperiment.bind(h0,h0.revision());
        var prep=choice.boundary().isPresent()
                ?original.prepare(c,choice.boundary().orElseThrow(),choice.heatRemovedJm2(),choice.requestedLiquidKgM2())
                :original.prepare(c,choice.heatRemovedJm2(),choice.requestedLiquidKgM2());
        if(prep.input().isEmpty()){
            ck(row.status().name().equals(prep.status().name()),"preparation unknown preserved");
            ck(row.alreadyAccounted().isEmpty()&&got.alreadyAccountedTotals().isEmpty(),"unknown is not zero");unknown++;
            return row;
        }
        var ob4=original.equilibrate(prep.input().orElseThrow());
        if(ob4.status()!=WarmReequilibriumExperiment.Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT){
            ck(row.status()==Status.UNKNOWN_MODEL_LIMIT&&row.alreadyAccounted().isEmpty()
                    &&got.alreadyAccountedTotals().isEmpty(),"OB4 unresolved not bypassed");unknown++;return row;
        }
        var parent=ob4.input().deposition();
        var ledger=parent.ledger().orElseThrow();
        var frozen=parent.input().condensation().input().canonical();
        var skin=parent.state().orElseThrow();
        var quant=row.alreadyAccounted().orElseThrow();
        var totals=got.alreadyAccountedTotals().orElseThrow();
        ck(row.status()==Status.CONDITIONAL_ALREADY_ACCOUNTED_VIEW,"receipt accepted only as view");
        ck(frozen.source()==h0.sampleAt(c)&&quant.originalMechanicalLedger().equals(ledger),"authentic original mechanical ledger");
        ck(quant.profileId().equals(LocalThermalPilot.PROFILE_ID)
                &&quant.areaM2()==1&&quant.metresPerBlock()==1&&quant.waterDensityKgM3()==1000,"registered model units");
        ck(quant.transferredLiquidKgM2()==ledger.transferredLiquidKgM2()
                &&quant.transferredReferenceEnthalpyJm2()==ledger.transferredEnthalpyJm2(),"not whole artificial tank or air reequilibration");
        ck(quant.conditionalMassKg().compareTo(ex(ledger.transferredLiquidKgM2()))==0,"exact conditional mass");
        ck(quant.conditionalVolumeM3().multiply(BigDecimal.valueOf(1000)).compareTo(quant.conditionalMassKg())==0
                &&quant.conditionalVolumeWorld3().compareTo(quant.conditionalVolumeM3())==0,"exact SI/world volume inversion");
        ck(quant.referenceEnthalpyJ().compareTo(ex(ledger.transferredEnthalpyJm2()))==0,"exact reference enthalpy, no latent double count");
        ck(totals.conditionalMassKg().equals(quant.conditionalMassKg())
                &&totals.conditionalVolumeM3().equals(quant.conditionalVolumeM3())
                &&totals.conditionalVolumeWorld3().equals(quant.conditionalVolumeWorld3())
                &&totals.referenceEnthalpyJ().equals(quant.referenceEnthalpyJ()),"no second inventory in batch");
        if(ledger.transferredLiquidKgM2()==0){
            ck(quant.conditionalMassKg().signum()==0&&quant.referenceEnthalpyJ().signum()==0,"explicit zero view");zero++;
        }else {
            ck(quant.conditionalMassKg().signum()>0&&quant.referenceEnthalpyJ().signum()>0,"positive transaction");
            var initial=frozen.state().orElseThrow();
            double represented=skin.receivingLiquidKgM2()-initial.waterKgM2();
            ck(Math.abs(represented-ledger.transferredLiquidKgM2())/ledger.transferredLiquidKgM2()<.01,"parent residual eligibility");
            if(c.equals(LocalThermalPilot.LOW))ck(skin.receivingLiquidKgM2()>900&&quant.conditionalMassKg().doubleValue()<2,"artificial wet tank excluded");
            positive++;
        }
        ck(frozen.source().water().state()==WaterState.UNKNOWN&&frozen.source().water().waterHeadY().isEmpty(),"frozen source unchanged");
        ck(scope.evaluate(List.of(c),choice).equals(got),"counterfactual replay exact, not cumulative");
        return row;
    }
    private void gold(boolean reverse,boolean performance)throws Exception{
        var map=mapping(GOLD,0);var list=new ArrayList<Column>();
        var hi=LocalThermalPilot.HIGH;var lo=LocalThermalPilot.LOW;
        var hg=around(hi,5);var lg=around(lo,5);
        list.addAll(cols(hg,reverse));list.addAll(cols(lg,reverse));
        if(reverse)Collections.reverse(list);
        var h0=AirReferenceScope.sample(map,list);
        for(var c:List.of(hi,lo)){
            var grid=c.equals(hi)?hg:lg;
            var scope=bind(h0,map.revision(),grid);chkGeometry(h0,scope);
            var quarter=canonical(o(10e6),o(.25));
            var row=checkReceipt(scope,h0,c,quarter);
            ck(row.alreadyAccounted().isPresent()&&row.alreadyAccounted().orElseThrow().conditionalMassKg().compareTo(new BigDecimal(".25"))==0,"frozen known positive quarter receipt");
            var alone=bind(h0,map.revision(),new Grid(c.x(),c.z(),1,1,1));
            var open=alone.evaluate(List.of(c),quarter).candidates().getFirst();
            ck(open.geometry().end()==PathEnd.OPEN_GEOMETRY&&open.geometry().steps().size()==1&&open.alreadyAccounted().equals(row.alreadyAccounted()),"open path does not imply water export, no additional credit");
            var cap=scope.observeCapacity(c,h0.sampleAt(c).bed().solidTopY().orElseThrow()+1);
            ck(cap.scope()==BasinStorage.Scope.OBSERVED_RESEARCH_COMPONENT&&cap.declaredTrialSpill().isEmpty(),"separate geometric capacity, no assumed settlement");
            System.out.println("GOLD "+c+" bed="+Double.toHexString(h0.sampleAt(c).bed().solidTopY().orElseThrow())+" pathEnd="+row.geometry().end()+" steps="+row.geometry().steps().size()+" volume="+row.alreadyAccounted().orElseThrow().conditionalVolumeWorld3().toPlainString()+" enthalpy="+Double.toHexString(row.alreadyAccounted().orElseThrow().transferredReferenceEnthalpyJm2())+" geometryCapacity="+cap.status());
            if(performance)continue;
            checkReceipt(scope,h0,c,boundary(10e6,.25));
            checkReceipt(scope,h0,c,canonical(o(10e6),o(0)));
            checkReceipt(scope,h0,c,canonical(o(10e6),o(100)));
            checkReceipt(scope,h0,c,canonical(o(10e6),missing()));
            checkReceipt(scope,h0,c,canonical(missing(),o(0)));
            checkReceipt(scope,h0,c,canonical(o(15e6),o(.25)));
            checkReceipt(scope,h0,c,canonical(o(10e6),o(Double.MIN_VALUE)));
            bad(()->scope.evaluate(List.of(c,c),quarter),"duplicate H1 column");
            bad(()->scope.evaluate(List.of(grid.column(0)),quarter),"unapproved pilot site");
            bad(()->scope.evaluate(List.of(),quarter),"bounded H1 request");
            bad(()->scope.evaluate(List.of(c),null),"bounded H1 request");
            bad(()->scope.evaluate(Arrays.asList((Column)null),quarter),"missing or duplicate H1 column");
            bad(()->scope.describePath(c.equals(hi)?lo:hi),"outside result grid");
            try(var pool=Executors.newFixedThreadPool(4)){
                var requests=new ArrayList<Callable<Batch>>();
                for(int i=0;i<8;i++)requests.add(()->scope.evaluate(List.of(c),quarter));
                var expected=scope.evaluate(List.of(c),quarter);
                for(var future:pool.invokeAll(requests))ck(future.get().equals(expected),"parallel replay exact and no global stock");
            }
        }
        if(performance)return;
        bad(()->bind(h0,mapping(GOLD,1).revision(),hg),"foreign or missing H0 revision");
        bad(()->bind(h0,mapping(42,0).revision(),hg),"foreign or missing H0 revision");
        bad(()->bind(h0,map.revision(),new Grid(hi.x(),hi.z(),2,2,2)),"unit pitch");
        var missingGrid=new Grid(hi.x()-5,hi.z()-5,2,2,1);
        bad(()->bind(h0,map.revision(),missingGrid),"unregistered absolute column");
        bad(()->new Scenario(null,o(0),o(0)),"missing explicit scenario");
        bad(()->canonical(o(Double.NaN),o(0)),"invalid cooling");
        bad(()->canonical(o(0),o(-1)),"invalid transfer");
    }
    private void second(boolean reverse){
        var map=mapping(42,0);
        var high=LocalThermalPilot.HIGH;var g=around(high,3);
        var h0=AirReferenceScope.sample(map,cols(g,reverse));
        var s=bind(h0,map.revision(),g);chkGeometry(h0,s);
        bad(()->s.evaluate(List.of(high),canonical(o(10e6),o(.25))),"foreign/missing pilot H0 revision");
        System.out.println("SEED42 alternate H0 bed="+Double.toHexString(h0.sampleAt(high).bed().solidTopY().orElseThrow())+" thermal=REJECTED_NO_RECEIPT");
        // A previously witnessed real 25x25 finite H0 component on seed42.
        var basinGrid=new Grid(-9308,-6128,25,25,1);
        var b0=AirReferenceScope.sample(map,cols(basinGrid,reverse));
        var b=bind(b0,map.revision(),basinGrid);chkGeometry(b0,b);
        var cap=b.observeCapacity(new Column(-9296,-6116),133.10839161263326);
        ck(cap.status()==BasinStorage.GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY&&Math.abs(cap.conditionalCapacityWorld3().orElseThrow().doubleValue()-20.433717076475432)<1e-11,"frozen independent geometry witness");
        var unsupported=b.observeCapacity(new Column(-9296,-6116),136.01862699915364);
        ck(unsupported.status()==BasinStorage.GeometryStatus.SECOND_SINK_OR_NESTED&&unsupported.conditionalCapacityWorld3().isEmpty(),"nested geometry not invented water");
        System.out.println("SEED42 geometry capacity="+cap.conditionalCapacityWorld3().orElseThrow()+" nested="+unsupported.status()+" water=UNKNOWN");
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=1||!Set.of("forward","reverse","perf").contains(args[0]))throw new IllegalArgumentException("mode");
        var gate=new H1DepositGate();boolean perf=args[0].equals("perf");
        gate.gold(args[0].equals("reverse"),perf);
        if(!perf)gate.second(args[0].equals("reverse"));
        System.out.println("H1_VIEW_PASS checks="+gate.checks+" rejected="+gate.rejected+" positive="+gate.positive+" zero="+gate.zero+" unknown="+gate.unknown+"; "+(perf?"GOLD_ONLY":"GOLD_THERMAL_SEED42_GEOMETRY_ONLY")+"; NO_ACTUAL_WATER_NO_NEW_INVENTORY");
    }
}
