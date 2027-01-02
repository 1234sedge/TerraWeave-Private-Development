import java.util.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.climate.LocalThermalPilot;
import tw.experiment.OpenBoundaryExperiment;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.OpenBoundaryExperiment.*;

/** Independent adversarial API probe: not linked to author test classes. */
public final class OpenIndependentProbe {
  private static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
  private static final VerticalProfile VERTICAL=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
  private static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304);
  private static final String OK="CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT", LIMIT="UNKNOWN_MODEL_LIMIT", MISS="UNKNOWN_INPUT";
  private static int checks=0,cases=0;
  private static void ck(boolean b,String msg){checks++;if(!b)throw new AssertionError(msg);}
  private static String hex(double x){return Double.toHexString(x);}
  private static OptionalDouble d(double x){return OptionalDouble.of(x);}
  private static OptionalDouble u(){return OptionalDouble.empty();}
  private static Request req(double mi,double q,double t,double mo){return new Request(d(mi),d(q),d(t),d(mo));}
  private static String rec(Object o){
    try{
      StringJoiner j=new StringJoiner("\t");
      for(RecordComponent c:o.getClass().getRecordComponents()){
        Object x=c.getAccessor().invoke(o);j.add(c.getName()+"="+(x instanceof Double v?hex(v):x));
      }
      return j.toString();
    }catch(Exception e){throw new AssertionError(e);}
  }
  private static String snapshot(Result r){return r.status()+"\t"+r.state().map(OpenIndependentProbe::rec).orElse("-")+"\t"+r.ledger().map(OpenIndependentProbe::rec).orElse("-");}
  private static String opt(OptionalDouble x){return x!=null&&x.isPresent()?hex(x.getAsDouble()):"NA";}
  private void one(Scope sc, Input in, String name, Request re, String want){
    Result r=sc.exchange(in,re);String got=r.status().name();
    ck(got.equals(want),"site="+in.parent().column()+" / "+name+": "+got+" != "+want);
    ck(r.state().isPresent()==want.equals(OK)&&r.ledger().isPresent()==want.equals(OK),"receipt optional completeness: "+name);
    System.out.println("CASE\t"+in.parent().column().x()+"\t"+name+"\t"+got+"\tmi="+opt(re.inflowKgM2())+"\tqi="+opt(re.inflowVapourFraction())+"\tti="+opt(re.inflowK())+"\tmo="+opt(re.outflowKgM2()));
    if(r.state().isPresent())System.out.println("STATE\t"+in.parent().column().x()+"\t"+name+"\t"+rec(r.state().orElseThrow()));
    if(r.ledger().isPresent())System.out.println("LEDGER\t"+in.parent().column().x()+"\t"+name+"\t"+rec(r.ledger().orElseThrow()));
    cases++;
  }
  private void bad(String name,Runnable f){
    try{f.run();}catch(IllegalArgumentException e){checks++;cases++;System.out.println("REJECT\t"+name+"\t"+e.getClass().getSimpleName());return;}
    throw new AssertionError("accepted invalid request: "+name);
  }
  private void site(Scope sc,Column col)throws Exception{
    Input in=sc.prepare(col).orElseThrow();var p=in.parent();var s=p.state().orElseThrow();
    ck(p.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&p.subdivisions()==16&&s.elapsedSeconds()==86400,"canonical day-bound source");
    ck(p.profile().id().equals(LocalThermalPilot.PROFILE_ID)&&p.revision().equals(MAP.revision())&&p.column().equals(col)&&p.source().water().state()==WaterState.UNKNOWN,"source binding/unknown preserved");
    String before=rec(s);double m=s.lowerDryKgM2()+s.lowerVapourKgM2(),q=s.lowerVapourKgM2()/m,t=s.lowAirK();
    System.out.println("SOURCE\t"+col.x()+"\t"+before);
    one(sc,in,"zero_absent",new Request(d(0),u(),u(),d(0)),OK);
    one(sc,in,"zero_explicit",req(0,0,290,0),OK);
    one(sc,in,"dry_in",req(20,0,300,0),OK);
    one(sc,in,"moist_in",req(15,.012,300,0),OK);
    one(sc,in,"out_only",new Request(d(0),u(),u(),d(25)),OK);
    one(sc,in,"out_only_90pc",req(0,0,290,m*.9),OK);
    one(sc,in,"balanced",req(30,q,t,30),OK);
    one(sc,in,"replace_50",req(50,.009,302,50),OK);
    one(sc,in,"replace_cool",req(15,.002,280,15),OK);
    one(sc,in,"dry_in_moist_out",req(42,0,280,20),OK);
    one(sc,in,"missing_in",new Request(u(),d(0),d(290),d(0)),MISS);
    one(sc,in,"missing_out",new Request(d(0),u(),u(),u()),MISS);
    one(sc,in,"missing_q",new Request(d(10),u(),d(290),d(0)),MISS);
    one(sc,in,"missing_t",new Request(d(10),d(0),u(),d(0)),MISS);
    one(sc,in,"capacity_exceeded",req(100,.09,280,0),LIMIT);
    // Counterexamples with the two different gates isolated, checked separately by Decimal80.
    one(sc,in,"inlet_supersaturated_final_clear",req(10,.025,290,0),LIMIT);
    one(sc,in,"inlet_clear_final_supersaturated",col.equals(LocalThermalPilot.HIGH)?req(2000,.01372,290,0):req(2000,.006918,280,0),LIMIT);
    one(sc,in,"inlet_cold_but_final_warm",req(1,0,200,0),LIMIT);
    one(sc,in,"pressure_exceeded",req(5000,.001,290,0),LIMIT);
    one(sc,in,"wholesale_out",req(m,q,t,m),LIMIT);
    one(sc,in,"overdraw_masked_by_import",req(m+1,q,t,m+1),LIMIT);
    one(sc,in,"overdraw",req(0,0,290,m+1),LIMIT);
    one(sc,in,"in_huge",req(Double.MAX_VALUE,.01,300,0),LIMIT);
    one(sc,in,"in_tiny",req(Double.MIN_VALUE,.001,290,0),LIMIT);
    one(sc,in,"out_tiny",req(0,0,290,Double.MIN_VALUE),LIMIT);
    one(sc,in,"in_subulp",req(Math.ulp(m)/4,0,290,0),LIMIT);
    for(int j=0;j<24;j++){
      // A modest deterministic lattice independent of author's tests.
      double mi=1+(j%6)*3,mo=2+(j/6)*7,qi=.001+(j%4)*.002,ti=281+(j%7)*3;
      one(sc,in,"lattice_"+j,req(mi,qi,ti,mo),OK);
    }
    for(double v:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
      bad(col.x()+"/bad_in_"+v,()->sc.exchange(in,req(v,0,290,0)));
      bad(col.x()+"/bad_out_"+v,()->sc.exchange(in,req(0,0,290,v)));
    }
    for(double qBad:new double[]{-.01,1,1.1,Double.NaN,Double.POSITIVE_INFINITY})
      bad(col.x()+"/bad_q_"+qBad,()->sc.exchange(in,req(10,qBad,290,0)));
    for(double tBad:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY})
      bad(col.x()+"/bad_t_"+tBad,()->sc.exchange(in,req(10,0,tBad,0)));
    bad(col.x()+"/zero_in_explicit_bad_q",()->sc.exchange(in,req(0,Double.NaN,290,0)));
    bad(col.x()+"/zero_in_explicit_bad_t",()->sc.exchange(in,req(0,0,Double.NaN,0)));
    bad(col.x()+"/null_req",()->sc.exchange(in,null));
    bad(col.x()+"/null_token",()->sc.exchange(null,req(0,0,290,0)));
    // Determ consistency independent of shared calls/other cases.
    Request test=req(17,.008,286,11);String expected=snapshot(sc.exchange(in,test));
    try(var ex=Executors.newFixedThreadPool(4)){
      var jobs=new ArrayList<Callable<String>>();for(int j=0;j<16;j++)jobs.add(()->snapshot(sc.exchange(in,test)));
      for(var ret:ex.invokeAll(jobs))ck(ret.get().equals(expected),"concurrent deterministic conditional result");
    }
    ck(before.equals(rec(in.parent().state().orElseThrow()))&&rec(sc.prepare(col).orElseThrow().parent().state().orElseThrow()).equals(before),"immutable original source");
    Result zero=sc.exchange(in,req(0,0,290,0));var zs=zero.state().orElseThrow();
    ck(Double.doubleToRawLongBits(zs.lowerDryKgM2())==Double.doubleToRawLongBits(s.lowerDryKgM2())&&Double.doubleToRawLongBits(zs.lowerVapourKgM2())==Double.doubleToRawLongBits(s.lowerVapourKgM2())&&Double.doubleToRawLongBits(zs.lowAirK())==Double.doubleToRawLongBits(s.lowAirK())&&Double.doubleToRawLongBits(zs.lowAirEnthalpyJm2())==Double.doubleToRawLongBits(s.lowAirEnthalpyJm2())&&Double.doubleToRawLongBits(zs.surfacePressurePa())==Double.doubleToRawLongBits(s.surfacePressurePa())&&Double.doubleToRawLongBits(zs.representativeLowPressurePa())==Double.doubleToRawLongBits(s.representativeLowPressurePa()),"zero bit exact complete low state");
  }
  private void run(boolean reverse)throws Exception{
    var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
    var h0=AirReferenceScope.sample(MAP,sites);Scope sc=bind(h0,MAP.revision());
    // Canonical output ordering; source creation/order differs.
    site(sc,LocalThermalPilot.HIGH);site(sc,LocalThermalPilot.LOW);
    Input token=sc.prepare(LocalThermalPilot.HIGH).orElseThrow();
    var sc2=bind(h0,MAP.revision());bad("same_source_different_scope",()->sc2.exchange(token,req(0,0,290,0)));
    var h0copy=AirReferenceScope.sample(MAP,sites);var sc3=bind(h0copy,MAP.revision());bad("copied_source_different_scope",()->sc3.exchange(token,req(0,0,290,0)));
    var missing=bind(AirReferenceScope.sample(MAP,List.of(LocalThermalPilot.HIGH)),MAP.revision());ck(missing.prepare(LocalThermalPilot.LOW).isEmpty(),"missing H0 not synthesized");
    bad("unapproved_coordinate",()->sc.prepare(new Column(20865,-9600)));
    bad("null_revision",()->bind(h0,null));bad("null_H0",()->bind(null,MAP.revision()));
    var world2=new WorldKey(WORLD.identity(),42,WORLD.dimension(),WORLD.rules());var v2=new VerticalProfile(world2,VERTICAL.version(),-64,320,63);var m2=new InitialSurfaceH0.Mapping(v2,0,160,64,304);var f=AirReferenceScope.sample(m2,List.of(LocalThermalPilot.HIGH));bad("foreign_seed_claim_actual",()->bind(f,MAP.revision()));bad("foreign_seed_true_rev",()->bind(f,m2.revision()));
    var m3=new InitialSurfaceH0.Mapping(VERTICAL,1,160,64,304);bad("changed_parent_revision",()->bind(AirReferenceScope.sample(m3,List.of(LocalThermalPilot.HIGH)),m3.revision()));
    ck(Arrays.stream(Input.class.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"no forgeable input authority");
    ck(Arrays.stream(Result.class.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"no forgeable output authority");
    System.out.println("INDEPENDENT_PASS\tcases="+cases+"\tchecks="+checks);
  }
  public static void main(String[] args)throws Exception{new OpenIndependentProbe().run(args.length>0&&args[0].equals("reverse"));}
}
