package tw.experiment;

import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.*;
import tw.climate.LocalThermalPilot;
import tw.core.WarmSaturationCapacity;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.WarmCondensationExperiment.*;

/** Author actual-H0 smoke/analytic checks, not the independent review. */
public final class WarmCondensationActualGate {
    private static final double TR=273.15;
    private static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile VERTICAL=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304);
    private static final double[] QS={4e6,6.5e6,8e6,10e6};
    // Prefrozen conditional fixture expectations: design Decimal90 for
    // canonical; separate Decimal90 calculation of the actual OB1 receipt.
    private static final double[][] TEMPS={
        {283.53823155313801,278.42756771679064,276.15667850785826,274.04811737566353},
        {281.07699432910800,278.72645363837203,277.30129177582249,275.29629154236484},
        {284.93488970217812,280.03146599072581,278.33698115626622,276.45117404330801},
        {282.64253096562763,280.60179910411680,279.31579573329163,277.51230728031482}};
    private static final double[][] LIQUIDS={
        {0,0,.15609411568548,.54353099067018},
        {0,.53194376494494,.84699161343165,1.24459620559057},
        {0,0,.25566417395655,.67190559814095},
        {0,.57839925915850,.91140907984240,1.33546323586956}};
    private int checks,accepted,unknown,rejected;
    private static OptionalDouble o(double x){return OptionalDouble.of(x);}
    private static OptionalDouble missing(){return OptionalDouble.empty();}
    private static OpenBoundaryExperiment.Request ob1(double in,double q,double t,double out){
        return new OpenBoundaryExperiment.Request(o(in),o(q),o(t),o(out));
    }
    private void ck(boolean b,String what){if(!b)throw new AssertionError(what);checks++;}
    private void near(double x,double y,double tol,String what){ck(Double.isFinite(x)&&Double.isFinite(y)&&Math.abs(x-y)<=tol,what+": "+x+" != "+y);}
    private void bits(double x,double y,String what){ck(Double.doubleToRawLongBits(x)==Double.doubleToRawLongBits(y),what);}
    private void reject(Runnable r,String contains){
        try{r.run();}catch(IllegalArgumentException e){ck(e.getMessage().contains(contains),"wrong rejection: "+e);rejected++;return;}
        throw new AssertionError("not rejected: "+contains);
    }
    private static String vals(double...xs){var b=new StringBuilder();for(double x:xs)b.append('\t').append(Double.toHexString(x));return b.toString();}
    private static WarmSaturationCapacity.Assessment sat(Anchor a,double t,OptionalDouble vapor){
        return WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,o(t-TR),o(a.surfacePressurePa()),o(a.lowerDryKgM2()),missing(),vapor));
    }
    private static WarmSaturationCapacity.RelativeToCapacity rel(Anchor a,double t,double v){
        return sat(a,t,o(v)).explicitTotal().orElseThrow().relativeToCapacity();
    }
    private void no(Scope scope,Input i,OptionalDouble q,Status status,String label){
        var r=scope.cool(i,q);
        ck(r.input()==i&&r.status()==status&&r.state().isEmpty()&&r.ledger().isEmpty(),label+": "+r.status());
        unknown++;
        System.out.println("UNKNOWN\t"+i.canonical().column()+"\t"+i.boundary().isPresent()+"\t"+label+"\t"+status+
                "\t"+(q.isPresent()?Double.toHexString(q.getAsDouble()):"ABSENT"));
    }
    private Result yes(Scope scope,Input i,double q,String label){
        var a=i.initial();var p=i.canonical().profile();var old=i.canonical().state().orElseThrow();
        var r=scope.cool(i,o(q));
        ck(r.input()==i&&r.status()==Status.CONDITIONAL_WARM_PHASE_EXPERIMENT,label+": "+r.status());
        var s=r.state().orElseThrow();var l=r.ledger().orElseThrow();
        ck(s.lowAirK()>TR&&s.lowAirK()<=a.lowAirK(),"warm cooling only");
        ck(s.lowerVapourKgM2()>0&&s.suspendedLiquidKgM2()>=0,"physical inventory");
        bits(s.lowerDryKgM2(),a.lowerDryKgM2(),label+" dry invariant");
        bits(s.surfacePressurePa(),a.surfacePressurePa(),label+" ps invariant");
        bits(s.representativeLowPressurePa(),a.representativeLowPressurePa(),label+" midpoint pressure invariant");
        near(s.lowerVapourKgM2()+s.suspendedLiquidKgM2(),a.lowerVapourKgM2(),1e-9,label+" total water");
        double c=s.lowerDryKgM2()*p.dryCp()+s.lowerVapourKgM2()*p.vapourCp()+s.suspendedLiquidKgM2()*p.liquidCp();
        double H=c*(s.lowAirK()-TR)+p.latentReferenceJPerKg()*s.lowerVapourKgM2();
        near(H,s.lowAirEnthalpyJm2(),1e-6,label+" stored enthalpy");
        near(H-a.lowAirEnthalpyJm2()+q,0,1e-6,label+" reference heat closure");
        near(l.enthalpyResidualJm2(),0,1e-6,label+" ledger H");
        near(l.waterResidualKgM2(),0,1e-9,label+" ledger W");
        bits(l.dryResidualKgM2(),0,label+" ledger dry");
        near(l.surfacePressureResidualPa(),0,1e-8,label+" mass-derived pressure ledger");
        near(l.representativePressureResidualPa(),0,1e-8,label+" mass-derived midpressure ledger");
        bits(l.heatRemovedJm2(),q,label+" explicit cooling");
        double m=sat(a,s.lowAirK(),missing()).capacity().orElseThrow().saturationVaporKg();
        bits(l.equilibriumCapacityKgM2(),m,label+" same existing capacity");
        if(s.phase()==Phase.UNSATURATED){
            bits(s.suspendedLiquidKgM2(),0,label+" no false liquid");
            bits(s.lowerVapourKgM2(),a.lowerVapourKgM2(),label+" original vapor");
            ck(rel(a,s.lowAirK(),s.lowerVapourKgM2())==WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY,
                    label+" clearly below capacity");
            ck(l.iterations()==0,label+" direct unsaturated");
        }else{
            ck(s.phase()==Phase.SATURATED_LIQUID&&s.suspendedLiquidKgM2()>0,label+" explicit suspension");
            bits(s.lowerVapourKgM2(),m,label+" capacity equality");
            ck(rel(a,s.lowAirK(),s.lowerVapourKgM2())==WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY,
                    label+" numeric saturation");
            ck(rel(a,s.lowAirK(),a.lowerVapourKgM2())==WarmSaturationCapacity.RelativeToCapacity.ABOVE_MODEL_CAPACITY,
                    label+" total W unambiguously above");
            ck(l.iterations()>0&&l.iterations()<=64,label+" bounded bisection");
        }
        ck(i.canonical().state().orElseThrow()==old&&old.elapsedSeconds()==86400&&
                i.canonical().source().water().state()==WaterState.UNKNOWN,"parent reservoirs/time unchanged");
        accepted++;
        System.out.println("CASE\t"+i.canonical().column()+"\t"+i.boundary().isPresent()+"\t"+label+"\t"+s.phase()+
                vals(q,s.lowerDryKgM2(),s.lowerVapourKgM2(),s.suspendedLiquidKgM2(),s.lowAirK(),s.surfacePressurePa(),
                        s.representativeLowPressurePa(),s.lowAirEnthalpyJm2(),l.equilibriumCapacityKgM2(),l.iterations(),
                        l.dryResidualKgM2(),l.waterResidualKgM2(),l.enthalpyResidualJm2(),l.surfacePressureResidualPa(),l.representativePressureResidualPa()));
        return r;
    }

    // Select phase-ambiguity test by scalar oracle BEFORE calling the
    // experiment. No outcome-driven substitution of a candidate q.
    private double ambiguousQ(Input i){
        var a=i.initial();var p=i.canonical().profile();
        double w=a.lowerVapourKgM2(),c=a.lowerDryKgM2()*p.dryCp()+w*p.vapourCp();
        double lo=TR,hi=a.lowAirK();
        for(int k=0;k<64&&Math.nextUp(lo)<hi;k++){
            double t=lo+(hi-lo)/2;
            var relation=rel(a,t,w);
            if(relation==WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY){
                double q=a.lowAirEnthalpyJm2()-((t-TR)*c+w*p.latentReferenceJPerKg());
                double qlo=q,qhi=q;
                for(int search=0;search<16;search++){
                    for(double x:new double[]{qlo,qhi}){
                        double allT=TR+(a.lowAirEnthalpyJm2()-x-w*p.latentReferenceJPerKg())/c;
                        if(rel(a,allT,w)==WarmSaturationCapacity.RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY)return x;
                    }
                    qlo=Math.nextDown(qlo);qhi=Math.nextUp(qhi);
                }
                break;
            }
            if(relation==WarmSaturationCapacity.RelativeToCapacity.ABOVE_MODEL_CAPACITY)lo=t;else hi=t;
        }
        throw new AssertionError("could not find unambiguous numeric-boundary witness");
    }
    private void checkAnchor(Scope scope,Input i,int idx) throws Exception {
        var a=i.initial();var p=i.canonical().profile();var old=i.canonical().state().orElseThrow();
        ck(i.canonical().status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&i.canonical().subdivisions()==16,"real canonical receipt");
        if(i.boundary().isPresent()){
            var b=i.boundary().orElseThrow();var bs=b.state().orElseThrow();
            ck(b.parent()==i.canonical()&&b.status()==OpenBoundaryExperiment.Status.CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT,"own accepted OB1 receipt");
            bits(a.lowerDryKgM2(),bs.lowerDryKgM2(),"OB1 dry");
            bits(a.lowerVapourKgM2(),bs.lowerVapourKgM2(),"OB1 vapor");
            bits(a.lowAirK(),bs.lowAirK(),"OB1 T");
            bits(a.lowAirEnthalpyJm2(),bs.lowAirEnthalpyJm2(),"OB1 H");
        }else{
            bits(a.lowerDryKgM2(),old.lowerDryKgM2(),"canonical dry");
            bits(a.lowerVapourKgM2(),old.lowerVapourKgM2(),"canonical vapor");
            bits(a.lowAirK(),old.lowAirK(),"canonical T");
            bits(a.lowAirEnthalpyJm2(),old.lowAirEnthalpyJm2(),"canonical H");
        }
        System.out.println("ANCHOR\t"+i.canonical().column()+"\t"+i.boundary().isPresent()+
                vals(i.canonical().bedWorldY(),old.elapsedSeconds(),old.skinK(),old.waterKgM2(),
                        old.upperDryKgM2(),old.upperVapourKgM2(),a.lowerDryKgM2(),a.lowerVapourKgM2(),a.lowAirK(),
                        a.surfacePressurePa(),a.representativeLowPressurePa(),a.lowAirEnthalpyJm2()));
        var z=yes(scope,i,0,"zero").state().orElseThrow();
        bits(z.lowAirK(),a.lowAirK(),"zero exact T");
        bits(z.lowAirEnthalpyJm2(),a.lowAirEnthalpyJm2(),"zero exact H");
        for(int j=0;j<QS.length;j++){
            var r=yes(scope,i,QS[j],"fixed-"+(long)QS[j]);var s=r.state().orElseThrow();
            near(s.lowAirK(),TEMPS[idx][j],1e-10,"prefrozen Decimal90 temp");
            near(s.suspendedLiquidKgM2(),LIQUIDS[idx][j],1e-9,"prefrozen Decimal90 liquid");
            if(QS[j]==8e6&&idx==1){
                double allT=TR+(a.lowAirEnthalpyJm2()-QS[j]-a.lowerVapourKgM2()*p.latentReferenceJPerKg())/
                        (a.lowerDryKgM2()*p.dryCp()+a.lowerVapourKgM2()*p.vapourCp());
                ck(allT<TR&&s.lowAirK()>TR&&s.phase()==Phase.SATURATED_LIQUID,"warm coupled root survives cold hypothetical");
            }
        }
        var nearFloor=sat(a,TR,missing()).capacity().orElseThrow().saturationVaporKg();
        double floorQ=a.lowAirEnthalpyJm2()-Math.min(a.lowerVapourKgM2(),nearFloor)*p.latentReferenceJPerKg();
        yes(scope,i,floorQ-1000,"near-floor-warm");
        no(scope,i,o(floorQ),Status.UNKNOWN_MODEL_LIMIT,"exact-cold-boundary");
        no(scope,i,o(floorQ+1000),Status.UNKNOWN_MODEL_LIMIT,"beyond-cold-boundary");
        no(scope,i,o(15e6),Status.UNKNOWN_MODEL_LIMIT,"no-warm-root");
        no(scope,i,missing(),Status.UNKNOWN_INPUT,"missing-cooling");
        no(scope,i,o(Double.MIN_VALUE),Status.UNKNOWN_MODEL_LIMIT,"rounded-away-cooling");
        no(scope,i,o(ambiguousQ(i)),Status.UNKNOWN_MODEL_LIMIT,"ambiguous-phase-boundary");
        // Actual immutable owner/result, many parallel repeats out-of-order.
        var one=scope.cool(i,o(8e6));
        try(var pool=Executors.newFixedThreadPool(4)){
            var tasks=new java.util.ArrayList<Callable<Result>>();
            for(int j=0;j<16;j++)tasks.add(()->scope.cool(i,o(8e6)));
            for(var f:pool.invokeAll(tasks)){
                var r=f.get();ck(r.input()==i&&r.status()==one.status()&&r.state().equals(one.state())&&
                        r.ledger().equals(one.ledger()),"exact concurrent replay");
            }
        }
    }
    private void run(boolean reverse) throws Exception {
        var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
        var h0=AirReferenceScope.sample(MAP,sites);
        var scope=bind(h0,MAP.revision());
        var hi=scope.prepare(LocalThermalPilot.HIGH);var lo=scope.prepare(LocalThermalPilot.LOW);
        ck(hi.status()==PreparationStatus.CANONICAL_READY&&lo.status()==PreparationStatus.CANONICAL_READY,"canonical preparations");
        var ob1hi=scope.prepare(LocalThermalPilot.HIGH,ob1(40,.02,305,20));
        var ob1lo=scope.prepare(LocalThermalPilot.LOW,ob1(40,.02,305,20));
        ck(ob1hi.status()==PreparationStatus.BOUNDARY_READY&&ob1lo.status()==PreparationStatus.BOUNDARY_READY,"OB1 actual legal preparations");
        checkAnchor(scope,hi.input().orElseThrow(),0);
        checkAnchor(scope,lo.input().orElseThrow(),1);
        checkAnchor(scope,ob1hi.input().orElseThrow(),2);
        checkAnchor(scope,ob1lo.input().orElseThrow(),3);
        var bad1=scope.prepare(LocalThermalPilot.HIGH,new OpenBoundaryExperiment.Request(missing(),missing(),missing(),o(0)));
        ck(bad1.status()==PreparationStatus.UNKNOWN_INPUT&&bad1.input().isEmpty(),"OB1 upstream unknown not zero");
        var bad2=scope.prepare(LocalThermalPilot.HIGH,ob1(0,0,290,2000));
        ck(bad2.status()==PreparationStatus.UNKNOWN_MODEL_LIMIT&&bad2.input().isEmpty(),"OB1 upstream rejected not admitted");
        var a=hi.input().orElseThrow();
        reject(()->bind(h0,MAP.revision()).cool(a,o(0)),"foreign OB2 input owner");
        reject(()->scope.cool(null,o(1)),"foreign OB2 input owner");
        reject(()->scope.cool(a,null),"missing cooling optional");
        reject(()->scope.cool(a,o(-1)),"invalid cooling amount");
        reject(()->scope.cool(a,o(Double.NaN)),"invalid cooling amount");
        reject(()->scope.cool(a,o(Double.POSITIVE_INFINITY)),"invalid cooling amount");
        reject(()->scope.prepare(LocalThermalPilot.HIGH,(OpenBoundaryExperiment.Request)null),"missing OB1 request");
        reject(()->scope.prepare(new Column(20865,-9600)),"unapproved pilot site");
        reject(()->bind(h0,null),"foreign/missing pilot H0 revision");
        System.out.println("PASS_OB2_WARM_PHASE\tchecks="+checks+"\taccepted="+accepted+"\tunknown="+unknown+
                "\trejected="+rejected+"\t4_REAL_ANCHORS_2_H0_SITES\tCONDITIONAL_NOT_WEATHER");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1||(!args[0].equals("forward")&&!args[0].equals("reverse")))throw new IllegalArgumentException("forward|reverse");
        new WarmCondensationActualGate().run(args[0].equals("reverse"));
    }
}
