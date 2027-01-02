package tw.experiment;

import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.core.WarmSaturationCapacity;
import tw.climate.LocalThermalPilot;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.CondensateDepositionExperiment.*;

/** Actual-anchor author gate; the independent reviewer has separate checks. */
public final class CondensateDepositionActualGate {
    private static final double TR=273.15;
    private static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile VERTICAL=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304);
    // Prespecified Q10e6 and r=.25: independent Decimal80 bookkeeping of
    // the frozen previous actual receipt, not today's Java candidate.
    private static final double[][] EXPECT={
        {0.29353099067017,938.53265756842006,83319.46639800614105,80946.02969187357468,.25,296.88210011023848,6345152.04888064406555,47489000.26509219881405},
        {0.99459620559057,2242.87466177126788,85028.94776162127857,82602.79609035372215,999.38600000000042,290.65333178032520,7540012.04257957109786,108125667.75132904729270},
        {0.42190559814095,3449.72687525689935,83515.59939800614268,81044.09619187357549,.25,296.88335505164044,8969496.53068764492537,47491511.45930988729333},
        {1.08546323586956,4558.61110792900519,85225.08076162128020,82700.86259035372296,999.38600000000042,290.65370665064208,10130886.56336329658433,108127983.48777520503000}};
    private int checks,accepted,unknown,rejected;
    private static OptionalDouble o(double x){return OptionalDouble.of(x);}
    private static OptionalDouble missing(){return OptionalDouble.empty();}
    private static OpenBoundaryExperiment.Request ob1(double in,double q,double t,double out){
        return new OpenBoundaryExperiment.Request(o(in),o(q),o(t),o(out));
    }
    private void ck(boolean valid,String why){if(!valid)throw new AssertionError(why);checks++;}
    private void close(double x,double y,double tol,String why){ck(Double.isFinite(x)&&Double.isFinite(y)&&Math.abs(x-y)<=tol,why+": "+x+" != "+y);}
    private void bits(double x,double y,String why){ck(Double.doubleToRawLongBits(x)==Double.doubleToRawLongBits(y),why);}
    private void bad(Runnable r,String why){
        try{r.run();}catch(IllegalArgumentException e){ck(e.getMessage().contains(why),"wrong rejection "+e);rejected++;return;}
        throw new AssertionError("accepted invalid "+why);
    }
    private static String vals(double... xs){var b=new StringBuilder();for(double x:xs)b.append('\t').append(Double.toHexString(x));return b.toString();}
    private static String branch(Input i){
        return i.condensation().input().boundary().isPresent()?"OB1":"CANONICAL";
    }
    private static WarmSaturationCapacity.Assessment sat(double t,double ps,double dry,double vapor){
        return WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,o(t-TR),o(ps),o(dry),missing(),o(vapor)));
    }
    private void no(Scope scope,Input i,OptionalDouble r,Status expected,String label){
        var a=scope.transfer(i,r);
        ck(a.input()==i&&a.status()==expected&&a.state().isEmpty()&&a.ledger().isEmpty(),label+": "+a.status());
        unknown++;
        System.out.println("UNKNOWN\t"+i.condensation().input().canonical().column()+"\t"+branch(i)+"\t"+
                Double.toHexString(i.condensation().ledger().orElseThrow().heatRemovedJm2())+"\t"+label+"\t"+expected+"\t"+
                (r.isPresent()?Double.toHexString(r.getAsDouble()):"ABSENT"));
    }
    private Result yes(Scope scope,Input i,double amount,String label){
        var source=i.condensation();var a=source.state().orElseThrow();var canonical=source.input().canonical();
        var p=canonical.profile();var tank=canonical.state().orElseThrow();
        var r=scope.transfer(i,o(amount));
        ck(r.input()==i&&r.status()==Status.CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT,label+": "+r.status());
        var s=r.state().orElseThrow();var l=r.ledger().orElseThrow();
        bits(s.lowerDryKgM2(),a.lowerDryKgM2(),label+" frozen dry");
        bits(s.lowerVapourKgM2(),a.lowerVapourKgM2(),label+" frozen vapor");
        bits(s.lowAirK(),a.lowAirK(),label+" frozen air T");
        double transfer=amount*p.liquidCp()*(a.lowAirK()-TR);
        close(s.suspendedLiquidKgM2(),a.suspendedLiquidKgM2()-amount,1e-12,label+" donor liquid");
        close(s.receivingLiquidKgM2(),tank.waterKgM2()+amount,1e-9,label+" receiver liquid");
        close(s.surfacePressurePa(),a.surfacePressurePa()-p.gravity()*amount,1e-8,label+" pressure drop");
        close(s.representativeLowPressurePa(),a.representativeLowPressurePa()-.5*p.gravity()*amount,1e-8,label+" midpoint pressure drop");
        close(s.lowAirEnthalpyJm2(),a.lowAirEnthalpyJm2()-transfer,1e-6,label+" air reference H");
        close(s.receivingEnthalpyJm2(),tank.skinEnthalpyJm2()+transfer,1e-6,label+" receiver reference H");
        close(s.receivingSkinK(),TR+(tank.skinEnthalpyJm2()+transfer)/
                (p.substrateCapacityJm2K()+s.receivingLiquidKgM2()*p.liquidCp()),1e-11,label+" inverse receiver T");
        double ha=(s.lowerDryKgM2()*p.dryCp()+s.lowerVapourKgM2()*p.vapourCp()+s.suspendedLiquidKgM2()*p.liquidCp())*
                (s.lowAirK()-TR)+s.lowerVapourKgM2()*p.latentReferenceJPerKg();
        double hg=(p.substrateCapacityJm2K()+s.receivingLiquidKgM2()*p.liquidCp())*(s.receivingSkinK()-TR);
        close(s.lowAirEnthalpyJm2(),ha,1e-6,label+" donor reconstructed H");
        close(s.receivingEnthalpyJm2(),hg,1e-6,label+" receiver reconstructed H");
        close((s.suspendedLiquidKgM2()-a.suspendedLiquidKgM2())+(s.receivingLiquidKgM2()-tank.waterKgM2()),0,1e-9,label+" whole water");
        close((s.lowAirEnthalpyJm2()-a.lowAirEnthalpyJm2())+(s.receivingEnthalpyJm2()-tank.skinEnthalpyJm2()),0,1e-6,label+" whole H");
        bits(l.transferredLiquidKgM2(),amount,label+" explicit transfer");
        close(l.transferredEnthalpyJm2(),transfer,1e-8,label+" sensible liquid H only");
        bits(l.dryResidualKgM2(),0,label+" dry ledger");
        bits(l.vapourResidualKgM2(),0,label+" vapor ledger");
        close(l.airWaterResidualKgM2(),0,1e-9,label+" donor mass ledger");
        close(l.receivingWaterResidualKgM2(),0,1e-9,label+" receiver mass ledger");
        close(l.totalWaterResidualKgM2(),0,1e-9,label+" total mass ledger");
        close(l.airEnthalpyResidualJm2(),0,1e-6,label+" donor H ledger");
        close(l.receivingEnthalpyResidualJm2(),0,1e-6,label+" receiver H ledger");
        close(l.totalEnthalpyResidualJm2(),0,1e-6,label+" total H ledger");
        close(l.surfacePressureResidualPa(),0,1e-8,label+" pressure ledger");
        close(l.representativePressureResidualPa(),0,1e-8,label+" midpressure ledger");
        var c=sat(s.lowAirK(),s.surfacePressurePa(),s.lowerDryKgM2(),s.lowerVapourKgM2());
        bits(c.capacity().orElseThrow().saturationVaporKg(),l.postTransferCapacityKgM2(),label+" unchanged original capacity kernel");
        if(amount==0){
            bits(s.suspendedLiquidKgM2(),a.suspendedLiquidKgM2(),label+" zero frozen liquid");
            bits(s.receivingLiquidKgM2(),tank.waterKgM2(),label+" zero receiving liquid");
            bits(s.receivingSkinK(),tank.skinK(),label+" zero skin T");
            bits(s.receivingEnthalpyJm2(),tank.skinEnthalpyJm2(),label+" zero skin H");
            bits(s.surfacePressurePa(),a.surfacePressurePa(),label+" zero pressure");
            bits(s.representativeLowPressurePa(),a.representativeLowPressurePa(),label+" zero midpoint");
            bits(s.lowAirEnthalpyJm2(),a.lowAirEnthalpyJm2(),label+" zero air H");
            ck(s.airPhase()==(a.phase()==WarmCondensationExperiment.Phase.SATURATED_LIQUID?
                    AirPhase.SATURATED_LIQUID:AirPhase.UNSATURATED),label+" original phase");
        }else{
            ck(s.suspendedLiquidKgM2()<a.suspendedLiquidKgM2()&&s.receivingLiquidKgM2()>tank.waterKgM2()&&
                    s.lowAirEnthalpyJm2()<a.lowAirEnthalpyJm2()&&s.receivingEnthalpyJm2()>tank.skinEnthalpyJm2()&&
                    s.surfacePressurePa()<a.surfacePressurePa()&&s.representativeLowPressurePa()<a.representativeLowPressurePa(),
                    label+" represent both actual debit/credit");
            ck(c.explicitTotal().orElseThrow().relativeToCapacity()==WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY,
                    label+" clear new undersaturation");
            // Separately check each realized leg; do not let a tiny debit/credit
            // round to a plausible nonzero while its relative signal is wrong.
            double[] realized={a.suspendedLiquidKgM2()-s.suspendedLiquidKgM2(),
                    s.receivingLiquidKgM2()-tank.waterKgM2(), a.lowAirEnthalpyJm2()-s.lowAirEnthalpyJm2(),
                    s.receivingEnthalpyJm2()-tank.skinEnthalpyJm2(),hg-tank.skinEnthalpyJm2(),
                    a.surfacePressurePa()-s.surfacePressurePa(),a.representativeLowPressurePa()-s.representativeLowPressurePa()};
            double[] requested={amount,amount,transfer,transfer,transfer,p.gravity()*amount,.5*p.gravity()*amount};
            for(int k=0;k<requested.length;k++)ck(Math.abs(realized[k]-requested[k])/requested[k]<=MAX_RELATIVE_TRANSFER_ERROR,
                    label+" resolved individual leg "+k);
            if(amount==a.suspendedLiquidKgM2()){
                bits(s.suspendedLiquidKgM2(),0,label+" exact full depletion");
                ck(s.airPhase()==AirPhase.UNSATURATED,label+" no suspended liquid");
            }else{
                ck(s.suspendedLiquidKgM2()>0&&s.airPhase()==AirPhase.NEEDS_REEQUILIBRATION,label+" transient not equilibrium");
            }
        }
        ck(source.state().orElseThrow()==a&&canonical.state().orElseThrow()==tank&&tank.elapsedSeconds()==86400&&
                canonical.source().water().state()==WaterState.UNKNOWN,label+" frozen canonical/OB2/source");
        accepted++;
        System.out.println("CASE\t"+canonical.column()+"\t"+branch(i)+"\t"+
                Double.toHexString(source.ledger().orElseThrow().heatRemovedJm2())+"\t"+label+"\t"+s.airPhase()+
                vals(amount,s.lowerDryKgM2(),s.lowerVapourKgM2(),s.suspendedLiquidKgM2(),s.lowAirK(),
                        s.surfacePressurePa(),s.representativeLowPressurePa(),s.lowAirEnthalpyJm2(),s.receivingLiquidKgM2(),
                        s.receivingSkinK(),s.receivingEnthalpyJm2(),l.transferredEnthalpyJm2(),l.postTransferCapacityKgM2(),
                        l.dryResidualKgM2(),l.vapourResidualKgM2(),l.airWaterResidualKgM2(),l.receivingWaterResidualKgM2(),
                        l.totalWaterResidualKgM2(),l.airEnthalpyResidualJm2(),l.receivingEnthalpyResidualJm2(),
                        l.totalEnthalpyResidualJm2(),l.surfacePressureResidualPa(),l.representativePressureResidualPa()));
        return r;
    }
    private Input prepare(Scope scope,Column c,boolean boundary,double q){
        var p=boundary?scope.prepare(c,ob1(40,.02,305,20),o(q)):scope.prepare(c,o(q));
        ck(p.status()==(boundary?PreparationStatus.BOUNDARY_READY:PreparationStatus.CANONICAL_READY)&&p.input().isPresent(),"actual OB2 preparation");
        var i=p.input().orElseThrow();var ob2=i.condensation();var canonical=ob2.input().canonical();
        ck(ob2.status()==WarmCondensationExperiment.Status.CONDITIONAL_WARM_PHASE_EXPERIMENT&&
                canonical.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&canonical.subdivisions()==16&&
                ob2.input().boundary().isPresent()==boundary,"accepted real source bound");
        var a=ob2.state().orElseThrow();var t=canonical.state().orElseThrow();
        System.out.println("ANCHOR\t"+canonical.column()+"\t"+branch(i)+vals(q,canonical.bedWorldY(),t.elapsedSeconds(),
                t.upperDryKgM2(),t.upperVapourKgM2(),a.lowerDryKgM2(),a.lowerVapourKgM2(),a.suspendedLiquidKgM2(),
                a.lowAirK(),a.surfacePressurePa(),a.representativeLowPressurePa(),a.lowAirEnthalpyJm2(),
                t.waterKgM2(),t.skinK(),t.skinEnthalpyJm2()));
        return i;
    }
    private void saturated(Scope scope,Input i,int idx) throws Exception {
        var old=i.condensation().state().orElseThrow();var tank=i.condensation().input().canonical().state().orElseThrow();
        double L=old.suspendedLiquidKgM2();
        ck(L>.25&&old.phase()==WarmCondensationExperiment.Phase.SATURATED_LIQUID,"actual sufficient suspended liquid");
        yes(scope,i,0,"zero");
        var quarter=yes(scope,i,.25,"explicit-quarter");var s=quarter.state().orElseThrow();var l=quarter.ledger().orElseThrow();
        double[] got={s.suspendedLiquidKgM2(),l.transferredEnthalpyJm2(),s.surfacePressurePa(),s.representativeLowPressurePa(),
                s.receivingLiquidKgM2(),s.receivingSkinK(),s.lowAirEnthalpyJm2(),s.receivingEnthalpyJm2()};
        double[] tol={1e-10,1e-7,1e-8,1e-8,1e-9,1e-10,1e-6,1e-6};
        for(int j=0;j<got.length;j++)close(got[j],EXPECT[idx][j],tol[j],"prefrozen Decimal80 field "+j);
        yes(scope,i,.5*L,"half");
        var all=yes(scope,i,L,"full");
        yes(scope,i,Math.nextDown(L),"near-full-retains-positive-liquid");
        yes(scope,i,1e-6,"small-representable");
        if(idx==0||idx==1){
            double oldRejectedWitness=idx==0?0x1.375b9bf909cf5p-34:0x1.5d5968969795cp-34;
            no(scope,i,o(oldRejectedWitness),Status.UNKNOWN_MODEL_LIMIT,"independent-Q10-tiny-relative-error");
        }
        no(scope,i,o(Math.nextUp(L)),Status.UNKNOWN_MODEL_LIMIT,"one-ulp-overdraw");
        no(scope,i,o(L+1),Status.UNKNOWN_MODEL_LIMIT,"overdraw");
        no(scope,i,missing(),Status.UNKNOWN_INPUT,"missing-transfer");
        no(scope,i,o(Double.MIN_VALUE),Status.UNKNOWN_MODEL_LIMIT,"subnormal-transfer");
        no(scope,i,o(Math.ulp(L)*.125),Status.UNKNOWN_MODEL_LIMIT,"rounded-away-liquid");
        if(tank.waterKgM2()>0){
            double tiny=Math.ulp(L)*4;
            ck(L-tiny<L&&tank.waterKgM2()+tiny==tank.waterKgM2(),"receiver lost positive amount witness");
            no(scope,i,o(tiny),Status.UNKNOWN_MODEL_LIMIT,"receiver-credit-unrepresentable");
        }
        try(var pool=Executors.newFixedThreadPool(4)){
            var tasks=new java.util.ArrayList<Callable<Result>>();
            for(int j=0;j<16;j++)tasks.add(()->scope.transfer(i,o(L)));
            for(var f:pool.invokeAll(tasks)){
                var r=f.get();
                ck(r.input()==i&&r.status()==all.status()&&r.state().equals(all.state())&&r.ledger().equals(all.ledger()),
                        "exact replay not cumulative");
            }
        }
    }
    private void run(boolean reverse) throws Exception {
        var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
        var h0=AirReferenceScope.sample(MAP,sites);var scope=bind(h0,MAP.revision());
        var hi=prepare(scope,LocalThermalPilot.HIGH,false,10e6);var lo=prepare(scope,LocalThermalPilot.LOW,false,10e6);
        var bhi=prepare(scope,LocalThermalPilot.HIGH,true,10e6);var blo=prepare(scope,LocalThermalPilot.LOW,true,10e6);
        saturated(scope,hi,0);saturated(scope,lo,1);saturated(scope,bhi,2);saturated(scope,blo,3);
        // Different physical forcing, actual canonical anchors on same two points.
        for(Column c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){
            var i=prepare(scope,c,false,8e6);
            double L=i.condensation().state().orElseThrow().suspendedLiquidKgM2();
            ck(L>0,"independent Q8e6 warm suspended state");
            yes(scope,i,.5*L,"Q8-half");yes(scope,i,L,"Q8-full");
            var u=prepare(scope,c,false,4e6);
            bits(u.condensation().state().orElseThrow().suspendedLiquidKgM2(),0,"Q4e6 no suspended inventory");
            yes(scope,u,0,"unsat-zero");
            no(scope,u,o(.01),Status.UNKNOWN_MODEL_LIMIT,"unsat-positive-no-inventory");
        }
        // Regression of independent rejected-version precision witnesses.
        // Exact Q/r hexadecimal inputs come from reviewer tiny.run.stdout.
        // For near-ice, the positive witness must resolve the receiver H
        // credit well enough to pass even with conservative endpoint ULP bounds.
        for(Column c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){
            boolean high=c.equals(LocalThermalPilot.HIGH);
            var ice=prepare(scope,c,false,high?0x1.4a08521c49275p23:0x1.6e9414531b8bcp23);
            no(scope,ice,o(high?0x1.de7c98a1bed94p-21:0x1.0bccb0ed19a1fp-19),
                    Status.UNKNOWN_MODEL_LIMIT,"independent-near-ice-relative-error");
            var old=ice.condensation().state().orElseThrow();
            var tank=ice.condensation().input().canonical().state().orElseThrow();
            double resolvable=2048*Math.ulp(tank.skinEnthalpyJm2())/
                    (ice.condensation().input().canonical().profile().liquidCp()*(old.lowAirK()-TR));
            ck(resolvable>0&&resolvable<old.suspendedLiquidKgM2(),"near-ice representable test amount precondition");
            yes(scope,ice,resolvable,"near-ice-resolved-reference-enthalpy");
            var dew=prepare(scope,c,false,high?0x1.b964a07e512fp22:0x1.f48705a5d89ep21);
            no(scope,dew,o(high?0x1.87f9ef507b918p-34:0x1.157f7b46057b8p-34),
                    Status.UNKNOWN_MODEL_LIMIT,"independent-near-dew-relative-error");
            yes(scope,dew,.5*dew.condensation().state().orElseThrow().suspendedLiquidKgM2(),"near-dew-half");
        }
        var missing=scope.prepare(LocalThermalPilot.HIGH,missing());
        ck(missing.status()==PreparationStatus.UNKNOWN_INPUT&&missing.input().isEmpty(),"missing OB2 cooling not zero");
        var noWarm=scope.prepare(LocalThermalPilot.HIGH,o(15e6));
        ck(noWarm.status()==PreparationStatus.UNKNOWN_MODEL_LIMIT&&noWarm.input().isEmpty(),"OB2 no warm root not admitted");
        var ob1missing=scope.prepare(LocalThermalPilot.HIGH,new OpenBoundaryExperiment.Request(missing(),missing(),missing(),o(0)),o(10e6));
        ck(ob1missing.status()==PreparationStatus.UNKNOWN_INPUT&&ob1missing.input().isEmpty(),"OB1 unknown not promoted");
        var ob1bad=scope.prepare(LocalThermalPilot.HIGH,ob1(0,0,290,2000),o(10e6));
        ck(ob1bad.status()==PreparationStatus.UNKNOWN_MODEL_LIMIT&&ob1bad.input().isEmpty(),"OB1 rejected not promoted");
        bad(()->bind(h0,MAP.revision()).transfer(hi,o(0)),"foreign OB3 input owner");
        bad(()->scope.transfer(null,o(1)),"foreign OB3 input owner");
        bad(()->scope.transfer(hi,null),"missing transfer optional");
        bad(()->scope.transfer(hi,o(-1)),"invalid transfer amount");
        bad(()->scope.transfer(hi,o(Double.NaN)),"invalid transfer amount");
        bad(()->scope.transfer(hi,o(Double.POSITIVE_INFINITY)),"invalid transfer amount");
        bad(()->scope.prepare(LocalThermalPilot.HIGH,null,o(10e6)),"missing OB1 request");
        bad(()->scope.prepare(LocalThermalPilot.HIGH,(OptionalDouble)null),"missing cooling optional");
        bad(()->scope.prepare(LocalThermalPilot.HIGH,o(-1)),"invalid cooling amount");
        bad(()->scope.prepare(new Column(20865,-9600),o(10e6)),"unapproved pilot site");
        bad(()->bind(h0,null),"foreign/missing pilot H0 revision");
        System.out.println("PASS_OB3_CONDITIONAL_DEPOSITION\tchecks="+checks+"\taccepted="+accepted+"\tunknown="+unknown+
                "\trejected="+rejected+"\t12_REAL_ANCHORS_2_H0_SITES\tTRANSIENT_NOT_RAIN");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1||(!args[0].equals("forward")&&!args[0].equals("reverse")))throw new IllegalArgumentException("forward|reverse");
        new CondensateDepositionActualGate().run(args[0].equals("reverse"));
    }
}
