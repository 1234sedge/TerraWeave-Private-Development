package tw.experiment;

import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.core.WarmSaturationCapacity;
import tw.geo.AirReferenceScope;
import tw.climate.LocalThermalPilot;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.OpenBoundaryExperiment.*;

/** Implementation smoke gate, separate independent agent's oracle is required. */
public final class OpenBoundaryActualGate {
    private static final WorldKey WORLD = new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile VERTICAL = new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP = new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304);
    private int checks=0, accepts=0, unknowns=0, rejects=0;
    private static OptionalDouble o(double x){return OptionalDouble.of(x);}
    private static OptionalDouble missing(){return OptionalDouble.empty();}
    private static Request r(double in,double q,double t,double out){return new Request(o(in),o(q),o(t),o(out));}
    private void ck(boolean cond,String label){if(!cond)throw new AssertionError(label);checks++;}
    private void close(double a,double b,double abs,String label){
        ck(Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)<=abs,label+": actual="+a+" expected="+b);
    }
    private void bits(double a,double b,String label){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),label);}
    private void reject(Runnable r,String expected){
        try{r.run();}catch(IllegalArgumentException e){ck(e.getMessage().contains(expected),"wrong reject "+e);rejects++;return;}
        throw new AssertionError("missing rejection "+expected);
    }
    private void unknown(Scope scope,Input input,Request r,Status status,String label){
        var answer=scope.exchange(input,r);
        ck(answer.status()==status&&answer.state().isEmpty()&&answer.ledger().isEmpty(),label);
        unknowns++;
        System.out.println("UNKNOWN\t"+input.parent().column()+"\t"+label+"\t"+answer.status());
    }
    private static String hex(double x){return Double.toHexString(x);}
    private static String row(double... v){var s=new StringBuilder();for(double x:v)s.append('\t').append(hex(x));return s.toString();}
    private Result accepted(Scope scope,Input input,Request req,String label){
        var answer=scope.exchange(input,req);
        ck(answer.status()==Status.CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT,"failed expected accepted "+label+": "+answer.status());
        ck(answer.parent()==input.parent()&&answer.parent().source().water().state()==WaterState.UNKNOWN,"exact parent witness");
        var l=answer.ledger().orElseThrow();var s=answer.state().orElseThrow();
        var old=input.parent().state().orElseThrow();var p=input.parent().profile();
        double mi=req.inflowKgM2().orElseThrow(),mo=req.outflowKgM2().orElseThrow();
        double qi=req.inflowVapourFraction().orElse(0),ti=req.inflowK().orElse(old.lowAirK());
        double od=old.lowerDryKgM2(),ov=old.lowerVapourKgM2(),q=ov/(od+ov);
        double di=mi*(1-qi),vi=mi*qi,dout=mo*(1-q),vo=mo*q;
        double nd=od+di-dout,nv=ov+vi-vo;
        double td=old.lowAirK()-273.15,tin=ti-273.15;
        double ein=di*p.dryCp()*tin+vi*(p.vapourCp()*tin+p.latentReferenceJPerKg());
        double eout=dout*p.dryCp()*td+vo*(p.vapourCp()*td+p.latentReferenceJPerKg());
        double e=old.lowAirEnthalpyJm2()+ein-eout;
        double expectedT=273.15+(e-nv*p.latentReferenceJPerKg())/(nd*p.dryCp()+nv*p.vapourCp());
        close(s.lowerDryKgM2(),nd,1e-9,label+" dry");
        close(s.lowerVapourKgM2(),nv,1e-9,label+" vapour");
        close(s.lowAirK(),expectedT,1e-10,label+" inverse enthalpy");
        close(s.surfacePressurePa(),old.surfacePressurePa()+p.gravity()*(mi-mo),1e-8,label+" column pressure");
        close(s.representativeLowPressurePa(),old.representativeLowPressurePa()+0.5*p.gravity()*(mi-mo),1e-8,label+" mass midpoint");
        close(s.lowAirEnthalpyJm2(),e,0.01,label+" reference enthalpy");
        close(l.incomingDryKgM2(),di,1e-9,label+" incoming dry");
        close(l.incomingVapourKgM2(),vi,1e-9,label+" incoming vapour");
        close(l.outgoingDryKgM2(),dout,1e-9,label+" outgoing dry");
        close(l.outgoingVapourKgM2(),vo,1e-9,label+" outgoing vapour");
        close(l.enthalpyInJm2(),ein,0.01,label+" incoming enthalpy");
        close(l.enthalpyOutJm2(),eout,0.01,label+" outgoing enthalpy");
        close(l.dryResidualKgM2(),0,1e-9,label+" dry residual");
        close(l.vapourResidualKgM2(),0,1e-9,label+" vapour residual");
        close(l.totalMassResidualKgM2(),0,1e-9,label+" total residual");
        close(l.enthalpyResidualJm2(),0,0.01,label+" enthalpy residual");
        close(l.pressureResidualPa(),0,1e-8,label+" pressure residual");
        ck(answer.parent().state().orElseThrow()==old&&old.elapsedSeconds()==86400,"no time advance/other reservoir mutation");
        accepts++;
        System.out.println("CASE\t"+input.parent().column()+"\t"+label+row(mi,mo,qi,ti,s.lowerDryKgM2(),s.lowerVapourKgM2(),
                s.lowAirK(),s.surfacePressurePa(),s.representativeLowPressurePa(),s.lowAirEnthalpyJm2(),
                l.enthalpyInJm2(),l.enthalpyOutJm2(),l.dryResidualKgM2(),l.vapourResidualKgM2(),
                l.totalMassResidualKgM2(),l.enthalpyResidualJm2(),l.pressureResidualPa()));
        return answer;
    }
    private void site(Scope scope,Input i) throws Exception {
        var old=i.parent().state().orElseThrow();var p=i.parent().profile();
        double total=old.lowerDryKgM2()+old.lowerVapourKgM2(),q=old.lowerVapourKgM2()/total;
        System.out.println("ANCHOR\t"+i.parent().column()+row(i.parent().bedWorldY(),old.elapsedSeconds(),old.skinK(),old.waterKgM2(),
                old.upperDryKgM2(),old.upperVapourKgM2(),old.lowerDryKgM2(),old.lowerVapourKgM2(),old.lowAirK(),
                old.surfacePressurePa(),old.representativeLowPressurePa(),old.lowAirEnthalpyJm2()));
        var zero=accepted(scope,i,new Request(o(0),missing(),missing(),o(0)),"zero").state().orElseThrow();
        bits(zero.lowerDryKgM2(),old.lowerDryKgM2(),"zero baseline dry");
        bits(zero.lowerVapourKgM2(),old.lowerVapourKgM2(),"zero baseline vapour");
        bits(zero.lowAirK(),old.lowAirK(),"zero baseline temp");
        bits(zero.surfacePressurePa(),old.surfacePressurePa(),"zero baseline pressure");
        bits(zero.representativeLowPressurePa(),old.representativeLowPressurePa(),"zero baseline midpoint");
        bits(zero.lowAirEnthalpyJm2(),old.lowAirEnthalpyJm2(),"zero baseline energy");
        var out=accepted(scope,i,new Request(o(0),missing(),missing(),o(50)),"pure-out").state().orElseThrow();
        close(out.lowAirK(),old.lowAirK(),1e-12,"pure out keeps T");
        close(out.lowerVapourKgM2()/(out.lowerDryKgM2()+out.lowerVapourKgM2()),q,1e-15,"pure out keeps q");
        var dry=accepted(scope,i,r(50,0,300,0),"dry-in").state().orElseThrow();
        bits(dry.lowerVapourKgM2(),old.lowerVapourKgM2(),"dry inflow vapour unchanged");
        var balance=accepted(scope,i,r(25,q,old.lowAirK(),25),"balanced").state().orElseThrow();
        close(balance.lowAirK(),old.lowAirK(),1e-12,"balanced same temperature");
        close(balance.surfacePressurePa(),old.surfacePressurePa(),1e-9,"balanced same pressure");
        accepted(scope,i,r(20,0,273.15,0),"cold-reference-dry");
        var mixedReq=r(40,0.02,305,20);
        var mixed=accepted(scope,i,mixedReq,"moist-exchange");
        try(var pool=Executors.newFixedThreadPool(4)){
            var tasks=new java.util.ArrayList<Callable<Result>>();
            for(int j=0;j<16;j++)tasks.add(()->scope.exchange(i,mixedReq));
            for(var future:pool.invokeAll(tasks)){
                var other=future.get();
                ck(other.parent()==mixed.parent()&&other.status()==mixed.status()&&other.state().equals(mixed.state())
                        &&other.ledger().equals(mixed.ledger()),"exact concurrent replay");
            }
        }
        unknown(scope,i,new Request(missing(),o(.006),o(290),o(0)),Status.UNKNOWN_INPUT,"missing-in");
        unknown(scope,i,new Request(o(0),missing(),missing(),missing()),Status.UNKNOWN_INPUT,"missing-out");
        unknown(scope,i,new Request(o(20),missing(),o(290),o(0)),Status.UNKNOWN_INPUT,"missing-q");
        unknown(scope,i,new Request(o(20),o(.006),missing(),o(0)),Status.UNKNOWN_INPUT,"missing-temp");
        unknown(scope,i,r(total,.006,290,total),Status.UNKNOWN_MODEL_LIMIT,"cannot-subsidize-full-donor-out");
        unknown(scope,i,r(total+1,.006,290,total+1),Status.UNKNOWN_MODEL_LIMIT,"cannot-subsidize-overdraw");
        unknown(scope,i,r(10,.25,305,0),Status.UNKNOWN_MODEL_LIMIT,"incoming-beyond-warm-capacity");
        unknown(scope,i,r(4000,0,290,0),Status.UNKNOWN_MODEL_LIMIT,"pressure-beyond-domain");
        unknown(scope,i,r(10,0,350,0),Status.UNKNOWN_MODEL_LIMIT,"inflow-T-beyond-warm-domain");
        unknown(scope,i,r(Double.MIN_VALUE,0,290,0),Status.UNKNOWN_MODEL_LIMIT,"subnormal-positive-in");
        unknown(scope,i,r(0,0,290,Math.ulp(total)*.125),Status.UNKNOWN_MODEL_LIMIT,"rounded-away-out");
        unknown(scope,i,r(Math.ulp(old.lowerDryKgM2())*.125,0,290,0),Status.UNKNOWN_MODEL_LIMIT,"rounded-away-in");
        // Inflow is within the OLD receiving-side capacity and pressure is
        // inside model range; combination may become supersaturated. This
        // verifies final guard rather than only incoming parcel gate.
        double mi=1500,qi=.034,tin=305;
        var as=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,o(tin-273.15),o(old.surfacePressurePa()),
                o(mi*(1-qi)),missing(),o(mi*qi)));
        ck(as.explicitTotal().orElseThrow().relativeToCapacity()==WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY,
                "negative fixture inlet below capacity");
        ck(old.surfacePressurePa()+p.gravity()*mi<110000,"negative fixture within pressure domain");
        double nd=old.lowerDryKgM2()+mi*(1-qi),nv=old.lowerVapourKgM2()+mi*qi;
        double h=old.lowAirEnthalpyJm2()+mi*((1-qi)*p.dryCp()+qi*p.vapourCp())*(tin-273.15)
                +mi*qi*p.latentReferenceJPerKg();
        double tf=273.15+(h-nv*p.latentReferenceJPerKg())/(nd*p.dryCp()+nv*p.vapourCp());
        var finalAssessment=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,o(tf-273.15),
                o(old.surfacePressurePa()+p.gravity()*mi),o(nd),missing(),o(nv)));
        ck(finalAssessment.explicitTotal().orElseThrow().relativeToCapacity()==WarmSaturationCapacity.RelativeToCapacity.ABOVE_MODEL_CAPACITY,
                "negative fixture MIXTURE above capacity");
        unknown(scope,i,r(mi,qi,tin,0),Status.UNKNOWN_MODEL_LIMIT,"final-capacity-limit");
    }
    private void run(boolean reverse) throws Exception {
        var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
        var h0=AirReferenceScope.sample(MAP,sites);
        var scope=bind(h0,MAP.revision());var a=scope.prepare(LocalThermalPilot.HIGH).orElseThrow();
        var b=scope.prepare(LocalThermalPilot.LOW).orElseThrow();
        site(scope,a);site(scope,b);
        reject(()->bind(h0,MAP.revision()).exchange(a,r(0,0,290,0)),"foreign experiment input owner");
        reject(()->scope.exchange(a,null),"missing boundary request");
        reject(()->bind(h0,null),"foreign/missing pilot H0 revision");
        reject(()->scope.prepare(new Column(20865,-9600)),"unapproved pilot site");
        reject(()->r(Double.NaN,0,290,0),"invalid boundary amount");
        reject(()->r(-1,0,290,0),"invalid boundary amount");
        reject(()->r(0,0,290,Double.POSITIVE_INFINITY),"invalid boundary amount");
        reject(()->r(0,0,290,-1),"invalid boundary amount");
        reject(()->r(0,Double.NaN,290,0),"invalid incoming moist-air mass fraction");
        reject(()->r(1,1,290,0),"invalid incoming moist-air mass fraction");
        reject(()->r(1,-.001,290,0),"invalid incoming moist-air mass fraction");
        reject(()->r(0,0,Double.NaN,0),"invalid incoming temperature");
        reject(()->r(0,0,0,0),"invalid incoming temperature");
        System.out.println("PASS_OPEN_BOUNDARY_EXPERIMENT\tchecks="+checks+"\taccepted="+accepts+"\tunknown="+unknowns+
                "\trejected="+rejects+"\t2_ACTUAL_H0_CANONICAL_ANCHORS\tCONDITIONAL_NOT_WEATHER");
    }
    public static void main(String[] args) throws Exception {
        if(args.length!=1||(!args[0].equals("forward")&&!args[0].equals("reverse")))
            throw new IllegalArgumentException("forward|reverse");
        new OpenBoundaryActualGate().run(args[0].equals("reverse"));
    }
}
