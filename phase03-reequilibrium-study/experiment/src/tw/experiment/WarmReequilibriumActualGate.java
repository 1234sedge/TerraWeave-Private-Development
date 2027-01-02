package tw.experiment;

import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.core.WarmSaturationCapacity;
import tw.geo.AirReferenceScope;
import tw.climate.LocalThermalPilot;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.WarmReequilibriumExperiment.*;

/** Actual parent chain, independent precomputed Decimal90 fixture values.
 * This author test does not substitute for reviewer oracle. */
public final class WarmReequilibriumActualGate {
    private static final double TR=273.15;
    private static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile VERTICAL=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304);
    private static final double[][] EXPECTED={
        {274.04792670834414,2.362284632884062,.293493634780312},
        {275.29609750520228,2.584542316032751,.994557117169278},
        {276.45096475605162,2.913915526813250,.421862740851123},
        {277.51209631702304,3.138984225608053,1.085418882371941}
    };
    private int checks,accepted,unknown,invalid;
    private static OptionalDouble o(double x){return OptionalDouble.of(x);}
    private static OptionalDouble absent(){return OptionalDouble.empty();}
    private static OpenBoundaryExperiment.Request moist(){return new OpenBoundaryExperiment.Request(o(40),o(.02),o(305),o(20));}
    private void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    private void bits(double x,double y,String why){ck(Double.doubleToRawLongBits(x)==Double.doubleToRawLongBits(y),why+" "+x+" != "+y);}
    private void near(double x,double y,double tol,String why){ck(Double.isFinite(x)&&Math.abs(x-y)<=tol,why+" "+x+" != "+y);}
    private void bad(Runnable fn,String why){try{fn.run();}catch(IllegalArgumentException e){ck(e.getMessage().contains(why),"wrong failure "+e);invalid++;return;}throw new AssertionError("accepted "+why);}
    private static String vals(double...a){StringBuilder b=new StringBuilder();for(double x:a)b.append('\t').append(Double.toHexString(x));return b.toString();}
    private Input prep(Scope scope,Column c,boolean branch,double q,double r){
        var p=branch?scope.prepare(c,moist(),o(q),o(r)):scope.prepare(c,o(q),o(r));
        ck(p.status()==(branch?PreparationStatus.BOUNDARY_READY:PreparationStatus.CANONICAL_READY)&&p.input().isPresent(),"preparation "+c+" "+q+" "+r+" "+p.status());
        return p.input().orElseThrow();
    }
    private void noPrep(Preparation p,PreparationStatus status,String label){
        ck(p.status()==status&&p.input().isEmpty(),label);unknown++;System.out.println("PREP_UNKNOWN\t"+label+"\t"+status);
    }
    private String tag(Input i){
        var dep=i.deposition();var c=dep.input().condensation();
        return c.input().canonical().column()+"\t"+(c.input().boundary().isPresent()?"OB1":"CANONICAL")+"\t"+
                Double.toHexString(c.ledger().orElseThrow().heatRemovedJm2())+"\t"+
                Double.toHexString(dep.ledger().orElseThrow().transferredLiquidKgM2());
    }
    private Result result(Scope scope,Input i,String label,AirPhase expected){
        var r=scope.equilibrate(i);
        if(expected==null){
            ck(r.input()==i&&r.status()==Status.UNKNOWN_MODEL_LIMIT&&r.state().isEmpty()&&r.ledger().isEmpty(),label+" "+r.status());
            unknown++;System.out.println("UNKNOWN\t"+tag(i)+"\t"+label);return r;
        }
        ck(r.input()==i&&r.status()==Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT,label+" "+r.status());
        var a=i.deposition().state().orElseThrow();var b=r.state().orElseThrow();var l=r.ledger().orElseThrow();
        var can=i.deposition().input().condensation().input().canonical();var p=can.profile();var up=can.state().orElseThrow();
        ck(b.airPhase()==expected,label+" phase");
        bits(a.lowerDryKgM2(),b.lowerDryKgM2(),label+" dry");
        bits(a.surfacePressurePa(),b.surfacePressurePa(),label+" pressure");
        bits(a.representativeLowPressurePa(),b.representativeLowPressurePa(),label+" midpoint");
        bits(a.receivingLiquidKgM2(),b.receivingLiquidKgM2(),label+" tank water");
        bits(a.receivingSkinK(),b.receivingSkinK(),label+" tank T");
        bits(a.receivingEnthalpyJm2(),b.receivingEnthalpyJm2(),label+" tank H");
        ck(can.source().water().state()==WaterState.UNKNOWN&&can.profile()==LocalThermalPilot.profile()&&up.elapsedSeconds()==86400,
                label+" original H0 unknown and no time advance");
        double beforeW=a.lowerVapourKgM2()+a.suspendedLiquidKgM2();
        near(b.lowerVapourKgM2()+b.suspendedLiquidKgM2(),beforeW,1e-9,label+" water");
        near(b.lowAirEnthalpyJm2(),a.lowAirEnthalpyJm2(),1e-6,label+" reference H");
        double c0=a.lowerDryKgM2()*p.dryCp()+a.lowerVapourKgM2()*p.vapourCp()+a.suspendedLiquidKgM2()*p.liquidCp();
        double c1=b.lowerDryKgM2()*p.dryCp()+b.lowerVapourKgM2()*p.vapourCp()+b.suspendedLiquidKgM2()*p.liquidCp();
        near(c1*(b.lowAirK()-TR)+b.lowerVapourKgM2()*p.latentReferenceJPerKg(),b.lowAirEnthalpyJm2(),1e-6,label+" reconstructed H");
        double top=p.topPressurePa()+p.gravity()*(up.upperDryKgM2()+up.upperVapourKgM2());
        near(top+p.gravity()*(b.lowerDryKgM2()+b.lowerVapourKgM2()+b.suspendedLiquidKgM2()),b.surfacePressurePa(),1e-8,label+" derived pressure");
        near(top+.5*p.gravity()*(b.lowerDryKgM2()+b.lowerVapourKgM2()+b.suspendedLiquidKgM2()),b.representativeLowPressurePa(),1e-8,label+" derived midpressure");
        var cap=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,o(b.lowAirK()-TR),o(b.surfacePressurePa()),
                o(b.lowerDryKgM2()),absent(),o(b.lowerVapourKgM2())));
        bits(l.equilibriumCapacityKgM2(),cap.capacity().orElseThrow().saturationVaporKg(),label+" shared capacity");
        ck(cap.explicitTotal().orElseThrow().relativeToCapacity()==(expected==AirPhase.UNSATURATED?
                WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY:
                WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY),label+" established phase");
        ck(l.iterations()>=0&&l.iterations()<=64,label+" bounded solver");
        if(a.airPhase()!=CondensateDepositionExperiment.AirPhase.NEEDS_REEQUILIBRATION){
            bits(a.lowerVapourKgM2(),b.lowerVapourKgM2(),label+" no-op v");
            bits(a.suspendedLiquidKgM2(),b.suspendedLiquidKgM2(),label+" no-op l");
            bits(a.lowAirK(),b.lowAirK(),label+" no-op T");
            bits(a.lowAirEnthalpyJm2(),b.lowAirEnthalpyJm2(),label+" no-op H");
            bits(l.evaporatedLiquidKgM2(),0,label+" no-op increment");
            ck(l.iterations()==0,label+" no-op iteration");
            bits(l.waterResidualKgM2(),0,label+" no-op residual");
            bits(l.enthalpyResidualJm2(),0,label+" no-op H residual");
        }else{
            double dv=b.lowerVapourKgM2()-a.lowerVapourKgM2(),dl=a.suspendedLiquidKgM2()-b.suspendedLiquidKgM2();
            ck(dv>0&&dl>0&&b.lowAirK()<a.lowAirK()&&b.lowAirK()>TR,label+" actual evaporative cooling");
            bits(l.evaporatedLiquidKgM2(),dv,label+" actual debit/credit ledger");
            ck(Math.abs(dv-dl)<=.01*dv,label+" individual water legs");
            double latent=dv*p.latentReferenceJPerKg(),sens=c0*(a.lowAirK()-TR)-c1*(b.lowAirK()-TR);
            ck(Math.abs(sens-latent)<=.01*latent&&Math.abs(b.lowAirEnthalpyJm2()-a.lowAirEnthalpyJm2())<=.01*latent,label+" independent realized heat legs");
        }
        near(l.waterResidualKgM2(),0,1e-9,label+" residual W");
        near(l.enthalpyResidualJm2(),0,1e-6,label+" residual H");
        near(l.surfacePressureResidualPa(),0,1e-8,label+" residual ps");
        near(l.representativePressureResidualPa(),0,1e-8,label+" residual pm");
        accepted++;
        System.out.println("CASE\t"+tag(i)+"\t"+label+"\t"+a.airPhase()+"\t"+b.airPhase()+
                vals(a.lowerDryKgM2(),a.lowerVapourKgM2(),a.suspendedLiquidKgM2(),a.lowAirK(),a.surfacePressurePa(),a.representativeLowPressurePa(),a.lowAirEnthalpyJm2(),
                a.receivingLiquidKgM2(),a.receivingSkinK(),a.receivingEnthalpyJm2(),b.lowerVapourKgM2(),b.suspendedLiquidKgM2(),b.lowAirK(),b.lowAirEnthalpyJm2(),
                l.evaporatedLiquidKgM2(),l.equilibriumCapacityKgM2(),l.waterResidualKgM2(),l.enthalpyResidualJm2(),l.surfacePressureResidualPa(),l.representativePressureResidualPa(),l.iterations()));
        return r;
    }
    private void run(boolean reverse)throws Exception{
        var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
        var h0=AirReferenceScope.sample(MAP,sites);var scope=bind(h0,MAP.revision());
        int index=0;
        for(boolean branch:List.of(false,true))for(Column c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){
            // Zero and full derive exact amount from this actual, private receipt.
            var z=prep(scope,c,branch,10e6,0);
            double L=z.deposition().state().orElseThrow().suspendedLiquidKgM2();
            ck(L>.25,"saturated fixture cloud");
            result(scope,z,"zero-sat",AirPhase.SATURATED_LIQUID);
            result(scope,prep(scope,c,branch,10e6,L),"full-tank-transfer",AirPhase.UNSATURATED);
            var i=prep(scope,c,branch,10e6,.25);var q=result(scope,i,"quarter",AirPhase.SATURATED_LIQUID);
            var s=q.state().orElseThrow();
            double[] expected=EXPECTED[index++];
            near(s.lowAirK(),expected[0],1e-10,"prefrozen Decimal90 T");
            near(s.lowerVapourKgM2(),expected[1],1e-10,"prefrozen Decimal90 V");
            near(s.suspendedLiquidKgM2(),expected[2],1e-10,"prefrozen Decimal90 L");
            result(scope,prep(scope,c,branch,10e6,.5*L),"half",AirPhase.SATURATED_LIQUID);
            result(scope,prep(scope,c,branch,10e6,L-1e-6),"remaining-one-microkg",AirPhase.UNSATURATED);
            result(scope,prep(scope,c,branch,10e6,Math.nextDown(L)),"tiny-remnant-unresolved",null);
            result(scope,prep(scope,c,branch,10e6,1e-6),"small-transfer",AirPhase.SATURATED_LIQUID);
            var u=prep(scope,c,branch,4e6,0);
            result(scope,u,"unsat-zero",AirPhase.UNSATURATED);
            noPrep(branch?scope.prepare(c,moist(),o(10e6),o(Math.nextUp(L))):scope.prepare(c,o(10e6),o(Math.nextUp(L))),
                    PreparationStatus.UNKNOWN_MODEL_LIMIT,"overdraw");
            try(var pool=Executors.newFixedThreadPool(4)){
                var tasks=new ArrayList<Callable<Result>>();
                for(int k=0;k<16;k++)tasks.add(()->scope.equilibrate(i));
                for(var f:pool.invokeAll(tasks)){
                    var rr=f.get();
                    ck(rr.input()==i&&rr.status()==q.status()&&rr.state().equals(q.state())&&rr.ledger().equals(q.ledger()),"concurrent immutable repeated counterfactual");
                }
            }
        }
        for(Column c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){
            boolean high=c.equals(LocalThermalPilot.HIGH);
            var nearIce=prep(scope,c,false,high?0x1.4a08521c49275p23:0x1.6e9414531b8bcp23,.1);
            result(scope,nearIce,"near-ice-no-warm-root",null);
            var nearDew=prep(scope,c,false,high?0x1.b964a07e512fp22:0x1.f48705a5d89ep21,0);
            double L=nearDew.deposition().state().orElseThrow().suspendedLiquidKgM2();
            var dew=result(scope,prep(scope,c,false,high?0x1.b964a07e512fp22:0x1.f48705a5d89ep21,.5*L),
                    "near-dew-relative-signal",AirPhase.SATURATED_LIQUID);
            double expectedEvap=high?1.7315744056092607e-11:2.2113271893512505e-11;
            near(dew.ledger().orElseThrow().evaporatedLiquidKgM2(),expectedEvap,.01*expectedEvap,
                    "precomputed actual-parent near-dew Decimal90 phase increment");
        }
        noPrep(scope.prepare(LocalThermalPilot.HIGH,absent(),o(0)),PreparationStatus.UNKNOWN_INPUT,"missing Q");
        noPrep(scope.prepare(LocalThermalPilot.HIGH,o(10e6),absent()),PreparationStatus.UNKNOWN_INPUT,"missing r");
        noPrep(scope.prepare(LocalThermalPilot.HIGH,o(15e6),o(0)),PreparationStatus.UNKNOWN_MODEL_LIMIT,"OB2 no warm root");
        noPrep(scope.prepare(LocalThermalPilot.HIGH,new OpenBoundaryExperiment.Request(absent(),absent(),absent(),o(0)),o(10e6),o(0)),
                PreparationStatus.UNKNOWN_INPUT,"OB1 missing boundary");
        noPrep(scope.prepare(LocalThermalPilot.HIGH,o(10e6),o(Double.MIN_VALUE)),PreparationStatus.UNKNOWN_MODEL_LIMIT,"OB3 tiny rejected");
        var good=prep(scope,LocalThermalPilot.HIGH,false,10e6,.25);
        bad(()->bind(h0,MAP.revision()).equilibrate(good),"foreign OB4 input owner");
        bad(()->scope.equilibrate(null),"foreign OB4 input owner");
        for(double x:List.of(-1.,Double.NaN,Double.POSITIVE_INFINITY))bad(()->scope.prepare(LocalThermalPilot.HIGH,o(10e6),o(x)),"invalid transfer amount");
        bad(()->scope.prepare(LocalThermalPilot.HIGH,o(10e6),null),"missing transfer optional");
        bad(()->scope.prepare(LocalThermalPilot.HIGH,(OpenBoundaryExperiment.Request)null,o(10e6),o(0)),"missing OB1 request");
        bad(()->scope.prepare(new Column(20865,-9600),o(10e6),o(0)),"unapproved pilot site");
        bad(()->bind(h0,null),"foreign/missing pilot H0 revision");
        System.out.println("PASS_OB4_CONDITIONAL_WARM_REEQUILIBRIUM\tchecks="+checks+"\taccepted="+accepted+"\tunknown="+unknown+"\tinvalid="+invalid+"\tTWO_REAL_H0_SITES\tNO_WEATHER");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("forward|reverse");
        new WarmReequilibriumActualGate().run(args[0].equals("reverse"));
    }
}
