package tw.climate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.geo.AirReferenceScope;
import tw.geo.TectonicContext;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.climate.LocalThermalPilot.*;

/** Finite actual-H0 pilot: frozen model assumptions, not real weather. */
public final class LocalThermalPilotActualGate {
    private static final WorldKey WORLD=
            new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile VERTICAL=
            new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP=
            new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304);
    private int checks,rejects;
    private void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    private void close(double actual,double expected,double abs,String msg){
        ck(Double.isFinite(actual)&&Double.isFinite(expected)&&Math.abs(actual-expected)<=abs,msg+": "+actual+" "+expected);
    }
    private void bit(double actual,double expected,String msg){
        ck(Double.doubleToRawLongBits(actual)==Double.doubleToRawLongBits(expected),msg);
    }
    private void bad(Runnable r,String reason){
        try{r.run();}catch(IllegalArgumentException e){
            ck(e.getMessage().contains(reason),"wrong rejection: "+e);rejects++;return;
        }
        throw new AssertionError("accepted invalid: "+reason);
    }
    private static String hex(double x){return Double.toHexString(x);}
    private static void floats(String prefix,double...xs){
        StringBuilder b=new StringBuilder(prefix);for(double x:xs)b.append('\t').append(hex(x));System.out.println(b);
    }
    private static BigDecimal bd(double x){return new BigDecimal(x);}
    private void pressure(Profile p, State s){
        var mc=new MathContext(50);
        var lower=bd(s.lowerDryKgM2()).add(bd(s.lowerVapourKgM2()),mc);
        var upper=bd(s.upperDryKgM2()).add(bd(s.upperVapourKgM2()),mc);
        double ps=bd(p.topPressurePa()).add(bd(p.gravity()).multiply(lower.add(upper,mc),mc),mc).doubleValue();
        double pm=bd(p.topPressurePa()).add(bd(p.gravity()).multiply(upper.add(lower.divide(BigDecimal.TWO,mc),mc),mc),mc).doubleValue();
        close(s.surfacePressurePa(),ps,8*Math.ulp(ps),"surface pressure supported mass");
        close(s.representativeLowPressurePa(),pm,8*Math.ulp(pm),"low mass midpoint pressure");
    }
    private void state(String prefix,State s){
        floats(prefix,s.elapsedSeconds(),s.skinK(),s.lowAirK(),s.waterKgM2(),s.lowerDryKgM2(),
                s.lowerVapourKgM2(),s.upperDryKgM2(),s.upperVapourKgM2(),s.surfacePressurePa(),
                s.representativeLowPressurePa(),s.skinEnthalpyJm2(),s.lowAirEnthalpyJm2(),s.waterDepthM());
    }
    private void test(Scope scope,Column c) throws Exception {
        var init=scope.initialize(c);
        Initial i=init.initial().orElseThrow();
        var p=i.profile();var a=i.state();var f=i.forcing();
        boolean wet=c.equals(LOW),sensitivity=p.id().equals(SENSITIVITY_ID);
        ck(i.profile()==scope.profile(),"profile identity");
        ck(init.status()==(sensitivity?InitialStatus.CONDITIONAL_SCALE_INITIALIZED:InitialStatus.INITIALIZED_PILOT),"initialization status scope");
        ck(i.source().status()==InitialSurfaceH0.Status.RESOLVED_H0,"actual resolved H0");
        bit(i.bedWorldY(),wet?-32.146356591494673:141.02742738490113,"frozen actual H0");
        ck(i.source().water().state()==WaterState.UNKNOWN,"unchanged H0 unknown water");
        bit(a.waterKgM2(),wet?p.wetDepthM()*p.waterDensity():0,"declared initial water");
        ck(a.pilotWaterState()==(wet?WaterState.WET:WaterState.DRY),"pilot only water type");
        ck(a.lowerVapourKgM2()>0&&a.upperVapourKgM2()>0,"dry surface not dry air");
        bit(p.areaM2(),p.metresPerBlock()*p.metresPerBlock(),"horizontal projected area");
        bit(f.toaWm2(),ZonalForcing.dailyMeanToaWm2AtModelZ(WORLD.seed(),TectonicContext.modelCoordinate(c.z()),p.localSlot()),"unique actual TOA");
        close(f.toaWm2(),f.surfaceAbsorbedWm2()+f.reflectedSurfaceWm2()+f.lowAbsorbedWm2()
                +f.upperAbsorbedWm2()+f.atmosphereReflectionWm2(),1e-10,"SW balance");
        close(f.netSurfaceLongwaveWm2()+f.netLowLongwaveWm2()+f.netUpperLongwaveWm2(),
                -p.outgoingLongwaveWm2(),1e-10,"LW interface balance");
        close(f.netSurfaceWm2()+f.netLowWm2(),f.toaWm2()-f.reflectedSurfaceWm2()
                -f.atmosphereReflectionWm2()-p.outgoingLongwaveWm2()-p.groundOutWm2()
                -f.upperBathOutWm2(),1e-10,"whole external balance with declared bath");
        pressure(p,a);
        double rm=p.dryGasConstant()*(1-p.initialVapourFraction())+p.vapourGasConstant()*p.initialVapourFraction();
        double hydro=p.topPressurePa()*StrictMath.exp(p.gravity()*(p.topHeightM()-i.initialSurfaceHeightM())/(rm*p.initialAirK()));
        close(a.surfacePressurePa(),hydro,hydro*1e-12,"initial hydrostatic column");
        String prefix=p.id()+"\t"+c.x()+"\t"+c.z();
        floats("SITE\t"+prefix,i.bedWorldY(),i.initialSurfaceHeightM(),p.metresPerBlock(),p.areaM2(),
                p.topHeightM(),p.topPressurePa(),p.lowLayerDepthM(),p.durationSeconds(),p.localSlot());
        floats("FORCING\t"+prefix,f.toaWm2(),f.surfaceIncidentWm2(),f.reflectedSurfaceWm2(),
                f.surfaceAbsorbedWm2(),f.lowAbsorbedWm2(),f.upperAbsorbedWm2(),
                f.atmosphereReflectionWm2(),f.netSurfaceLongwaveWm2(),f.netLowLongwaveWm2(),
                f.netUpperLongwaveWm2(),f.upperBathOutWm2(),f.netSurfaceWm2(),f.netLowWm2());
        System.out.println("STATUS\t"+prefix+"\t"+init.status()+"\tRAW_H0_WATER="+i.source().water().state()+"\tINITIAL_PILOT_WATER="+a.pilotWaterState());
        state("INITIAL\t"+prefix+"\t"+a.pilotWaterState(),a);
        State prior=null;
        for(int n:new int[]{16,32,64}){
            Result result=scope.step(i,p.localSlot(),p.durationSeconds(),n);
            ck(result.status()==(sensitivity?Status.CONDITIONAL_SCALE_SENSITIVITY:n==16?Status.MODEL_SOLVED_PILOT:Status.CONDITIONAL_NUMERICAL_REFINEMENT),
                    "actual bounded model result "+prefix+" "+n+" "+result.status());
            State s=result.state().orElseThrow();Ledger l=result.ledger().orElseThrow();
            ck(result.source()==i.source()&&result.profile()==p&&result.revision().equals(i.revision())
                    &&result.column().equals(i.column())&&result.subdivisions()==n,"issued source/profile/revision/step identity");
            if(wet){
                close(result.pilotWaterHeadWorldY().orElseThrow(),i.bedWorldY()+s.waterDepthM()/p.metresPerBlock(),1e-12,"finite pilot water head");
            }else ck(result.pilotWaterHeadWorldY().isEmpty(),"no dry head");
            floats("ABSOLUTE\t"+prefix+"\t"+n,
                    s.waterKgM2()*p.areaM2(),s.waterDepthM()*p.areaM2(),
                    (s.lowerDryKgM2()+s.upperDryKgM2())*p.areaM2(),
                    (s.lowerVapourKgM2()+s.upperVapourKgM2())*p.areaM2(),
                    s.skinEnthalpyJm2()*p.areaM2(),s.lowAirEnthalpyJm2()*p.areaM2());
            pressure(p,s);
            ck(s.elapsedSeconds()==p.durationSeconds(),"exact duration");
            ck(s.pilotWaterState()==a.pilotWaterState(),"retained declared phase");
            bit(s.lowerDryKgM2(),a.lowerDryKgM2(),"lower dry inventory invariant");
            bit(s.upperDryKgM2(),a.upperDryKgM2(),"upper dry inventory invariant");
            bit(s.upperVapourKgM2(),a.upperVapourKgM2(),"upper vapour inventory invariant");
            close(s.waterKgM2()+s.lowerVapourKgM2(),a.waterKgM2()+a.lowerVapourKgM2(),1e-9,"water/mass balance");
            close((s.waterKgM2()+s.lowerVapourKgM2())*p.areaM2(),
                    (a.waterKgM2()+a.lowerVapourKgM2())*p.areaM2(),1e-9*p.areaM2(),"absolute kg balance");
            close(s.waterDepthM()*p.areaM2(),s.waterKgM2()*p.areaM2()/p.waterDensity(),1e-9,"absolute water volume");
            double delta=wet?p.wetEvaporationKgM2PerSecond()*p.durationSeconds():0;
            close(l.evaporatedKgM2(),delta,1e-12,"declared integrated transfer");
            close(s.waterKgM2(),a.waterKgM2()-delta,1e-9,"finite liquid inventory");
            close(s.lowerVapourKgM2(),a.lowerVapourKgM2()+delta,1e-9,"air vapour transfer");
            close(s.surfacePressurePa(),a.surfacePressurePa()+p.gravity()*delta,1e-9,"wet mass pressure response");
            double es=(s.skinEnthalpyJm2()-a.skinEnthalpyJm2());
            double ea=(s.lowAirEnthalpyJm2()-a.lowAirEnthalpyJm2());
            close(es,l.externalSkinJm2()-l.sensibleSkinToAirJm2()-l.vapourEnthalpySkinToAirJm2(),.01,"skin enthalpy ledger");
            close(ea,l.externalLowJm2()+l.sensibleSkinToAirJm2()+l.vapourEnthalpySkinToAirJm2(),.001,"air enthalpy ledger");
            close(es+ea,l.externalSkinJm2()+l.externalLowJm2(),.01,"coupled energy ledger");
            close((es+ea)*p.areaM2(),(l.externalSkinJm2()+l.externalLowJm2())*p.areaM2(),.01*p.areaM2(),"absolute J balance");
            close(l.externalSkinJm2(),f.netSurfaceWm2()*p.durationSeconds(),1e-6,"prescribed skin energy");
            close(l.externalLowJm2(),f.netLowWm2()*p.durationSeconds(),1e-6,"prescribed low energy");
            if(!wet)bit(l.vapourEnthalpySkinToAirJm2(),0,"sealed no water boundary");
            else ck(l.vapourEnthalpySkinToAirJm2()>delta*p.latentReferenceJPerKg(),"vapor sensible plus latent");
            if(prior!=null){
                close(s.skinK(),prior.skinK(),.1,"skin halfstep convergence");
                close(s.lowAirK(),prior.lowAirK(),.1,"air halfstep convergence");
            }
            prior=s;
            state("FINAL\t"+prefix+"\t"+n+"\t"+result.status(),s);
            floats("LEDGER\t"+prefix+"\t"+n,l.externalSkinJm2(),l.externalLowJm2(),
                    l.sensibleSkinToAirJm2(),l.vapourEnthalpySkinToAirJm2(),l.evaporatedKgM2(),
                    l.skinResidualJm2(),l.lowResidualJm2(),l.totalResidualJm2(),l.waterResidualKgM2(),l.dryResidualKgM2(),
                    l.maxStepEnergyResidualJm2());
        }
        Result one=scope.step(i,p.localSlot(),p.durationSeconds(),16);
        try(var pool=Executors.newFixedThreadPool(4)){
            List<Callable<Result>> calls=new ArrayList<>();
            for(int j=0;j<12;j++)calls.add(()->scope.step(i,p.localSlot(),p.durationSeconds(),16));
            for(var test:pool.invokeAll(calls))ck(test.get().equals(one),"concurrent exact immutable token replay");
        }
        ck(i.state()==a&&i.source().water().state()==WaterState.UNKNOWN,"no input mutation or H0 water promotion");
    }
    private void numericalControls(){
        // No authority/output token is constructed here: the actual solver's
        // 2x2 kernel is compared with a different closed analytical relation.
        int analytic=0;
        for(double cs:new double[]{1e5,2e6,8e7})
            for(double ca:new double[]{1e4,5e5,3e6})
                for(double k:new double[]{0,1,5,50})
                    for(double dt:new double[]{1,900,5400,86400})
                        for(int direction:new int[]{-1,0,1}){
                            double t0s=20+5*direction,t0a=20-5*direction;
                            double m=(cs*t0s+ca*t0a)/(cs+ca);
                            double d=(t0s-t0a)/(1+k*dt*(1/cs+1/ca));
                            var got=solveNodes(cs,ca,k*dt,0,cs*t0s,ca*t0a).orElseThrow();
                            close(got.skinRelativeK(),m+ca/(cs+ca)*d,1e-12,"closed analytic skin");
                            close(got.airRelativeK(),m-cs/(cs+ca)*d,1e-12,"closed analytic air");
                            close(cs*got.skinRelativeK()+ca*got.airRelativeK(),cs*t0s+ca*t0a,1e-5,"closed energy");
                            analytic++;
                        }
        for(double invalid:new double[]{-1,0,Double.MIN_VALUE,Double.NaN,Double.POSITIVE_INFINITY}){
            ck(solveNodes(invalid,1,0,0,1,1).isEmpty(),"invalid skin capacity refused");
            ck(solveNodes(1,invalid,0,0,1,1).isEmpty(),"invalid air capacity refused");
        }
        for(double invalid:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY}){
            ck(solveNodes(1,1,invalid,0,1,1).isEmpty(),"invalid exchange refused");
            ck(solveNodes(1,1,0,invalid,1,1).isEmpty(),"invalid transfer refused");
        }
        ck(solveNodes(1e300,1e300,0,0,1,1).isEmpty(),"overflow determinant refused");
        ck(solveNodes(1,1,0,0,Double.NaN,1).isEmpty(),"nonfinite energy refused");
        System.out.println("NODE_CONTROLS\tanalytic="+analytic+"\tinvalid=18\tASSUMED_TEST_NO_MODEL_RECEIPT");
    }
    private void run(boolean reverse) throws Exception {
        numericalControls();
        for(Class<?> cls:List.of(Result.class,Initialization.class,Initial.class))
            ck(Arrays.stream(cls.getDeclaredConstructors()).allMatch(x->java.lang.reflect.Modifier.isPrivate(x.getModifiers())),"no public output constructor");
        List<Column> sites=reverse?List.of(LOW,HIGH):List.of(HIGH,LOW);
        var h0=AirReferenceScope.sample(MAP,sites);
        Scope main=bind(h0,MAP.revision(),PROFILE_ID),sens=bind(h0,MAP.revision(),SENSITIVITY_ID);
        // Always canonical output; source query order differs by CLI mode.
        for(Scope scope:List.of(main,sens))for(Column c:List.of(HIGH,LOW))test(scope,c);
        var i=main.initialize(HIGH).initial().orElseThrow();
        bad(()->bind(h0,MAP.revision(),"forged-profile"),"unapproved pilot profile");
        bad(()->bind(h0,null,PROFILE_ID),"foreign/missing pilot H0 revision");
        bad(()->main.initialize(new Column(20865,-9600)),"unapproved pilot site");
        bad(()->main.step(i,1,86400,16),"unapproved pilot local time");
        bad(()->main.step(i,0,0,16),"unapproved pilot local time");
        bad(()->main.step(i,0,86400,Integer.MAX_VALUE),"unapproved pilot integration budget");
        bad(()->main.step(i,0,86400,0),"unapproved pilot integration budget");
        bad(()->sens.step(i,0,86400,16),"foreign pilot initial owner");
        var same=bind(h0,MAP.revision(),PROFILE_ID);
        bad(()->same.step(i,0,86400,16),"foreign pilot initial owner");
        var h0copy=AirReferenceScope.sample(MAP,List.of(HIGH,LOW));
        bad(()->bind(h0copy,MAP.revision(),PROFILE_ID).step(i,0,86400,16),"foreign pilot initial owner");
        var foreignWorld=new WorldKey(WORLD.identity(),42,WORLD.dimension(),WORLD.rules());
        var foreignMap=new InitialSurfaceH0.Mapping(new VerticalProfile(foreignWorld,VERTICAL.version(),-64,320,63),0,160,64,304);
        var foreign=AirReferenceScope.sample(foreignMap,List.of(HIGH));
        bad(()->bind(foreign,MAP.revision(),PROFILE_ID),"foreign/missing pilot H0 revision");
        bad(()->bind(foreign,foreignMap.revision(),PROFILE_ID),"foreign/missing pilot H0 revision");
        var changedMap=new InitialSurfaceH0.Mapping(VERTICAL,1,160,64,304);
        var changed=AirReferenceScope.sample(changedMap,List.of(HIGH));
        bad(()->bind(changed,changedMap.revision(),PROFILE_ID),"foreign/missing pilot H0 revision");
        var missing=bind(AirReferenceScope.sample(MAP,List.of(HIGH)),MAP.revision(),PROFILE_ID);
        var unknown=missing.initialize(LOW);
        ck(unknown.status()==InitialStatus.UNKNOWN_SOURCE&&unknown.initial().isEmpty(),"missing source remains UNKNOWN");
        ck(missing.initialize(HIGH).initial().orElseThrow().state().equals(i.state()),"query subset never changes admitted column");
        System.out.println("PASS_LOCAL_THERMAL_PILOT\tchecks="+checks+"\trejected="+rejects
                +"\t2_REAL_H0_SITES\t2_SOLVED_1M_PILOT\t2_CONDITIONAL_22M\tNO_GLOBAL_OR_2M_WEATHER");
    }
    public static void main(String[] args) throws Exception {
        if(args.length!=1||!(args[0].equals("forward")||args[0].equals("reverse")))
            throw new IllegalArgumentException("forward|reverse");
        new LocalThermalPilotActualGate().run(args[0].equals("reverse"));
    }
}
