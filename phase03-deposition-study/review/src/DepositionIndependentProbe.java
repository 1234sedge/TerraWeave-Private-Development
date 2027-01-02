import java.util.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.climate.LocalThermalPilot;
import tw.experiment.OpenBoundaryExperiment;
import tw.experiment.WarmCondensationExperiment;
import tw.experiment.CondensateDepositionExperiment;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.CondensateDepositionExperiment.*;

/** Independent API/anti-replay/representation probe. Real prior receipts, no author test helpers. */
public final class DepositionIndependentProbe {
  static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
  static final VerticalProfile VER=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
  static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(VER,0,160,64,304);
  static final double TR=273.15, CD=1005, CV=1850, CL=4180, LREF=2500000;
  static final String OK="CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT",LIMIT="UNKNOWN_MODEL_LIMIT",MISS="UNKNOWN_INPUT";
  int cases=0,checks=0;
  static OptionalDouble d(double x){return OptionalDouble.of(x);}
  static OptionalDouble u(){return OptionalDouble.empty();}
  static String hex(double x){return Double.toHexString(x);}
  static OpenBoundaryExperiment.Request req(double mi,double q,double t,double mo){return new OpenBoundaryExperiment.Request(d(mi),d(q),d(t),d(mo));}
  void ck(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
  static boolean bits(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
  static String rec(Object o){try{StringJoiner j=new StringJoiner("\t");for(var c:o.getClass().getRecordComponents()){Object x=c.getAccessor().invoke(o);j.add(c.getName()+"="+(x instanceof Double z?hex(z):x));}return j.toString();}catch(Exception e){throw new AssertionError(e);}}
  static String snapshot(Result r){return r.status()+"\t"+r.state().map(DepositionIndependentProbe::rec).orElse("-")+"\t"+r.ledger().map(DepositionIndependentProbe::rec).orElse("-");}
  static double capacity(double md,double p,double t){double u=t-TR,es=611.2*Math.exp(17.67*u/(u+243.5));return md*.622*es/(p-es);}
  static double enthalpy(double md,double v,double l,double t){return (md*CD+v*CV+l*CL)*(t-TR)+v*LREF;}
  static double qMax(WarmCondensationExperiment.Anchor a){double w=a.lowerVapourKgM2(),v=Math.min(w,capacity(a.lowerDryKgM2(),a.surfacePressurePa(),TR));return a.lowAirEnthalpyJm2()-enthalpy(a.lowerDryKgM2(),v,w-v,TR);}
  static double qDew(WarmCondensationExperiment.Anchor a){double lo=TR,hi=a.lowAirK(),w=a.lowerVapourKgM2();if(capacity(a.lowerDryKgM2(),a.surfacePressurePa(),lo)>=w)return Double.NaN;for(int j=0;j<100;j++){double mid=(lo+hi)/2;if(capacity(a.lowerDryKgM2(),a.surfacePressurePa(),mid)<w)lo=mid;else hi=mid;}return a.lowAirEnthalpyJm2()-enthalpy(a.lowerDryKgM2(),w,0,(lo+hi)/2);}
  void bad(String lbl,Runnable f){try{f.run();}catch(IllegalArgumentException e){cases++;checks++;System.out.println("REJECT\t"+lbl+"\t"+e.getClass().getSimpleName());return;}throw new AssertionError("accepted invalid "+lbl);}
  void source(Input in,String tag,double Q,OpenBoundaryExperiment.Request br){
    var c=in.condensation();var ci=c.input();var p=ci.canonical();var parent=p.state().orElseThrow();var a=ci.initial();var s=c.state().orElseThrow();long x=p.column().x();
    ck(p.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&p.profile()==LocalThermalPilot.profile()&&p.subdivisions()==16&&p.revision().equals(MAP.revision())&&parent.elapsedSeconds()==86400&&p.source().water().state()==WaterState.UNKNOWN,"canonical anchor and unmutated water source");
    ck(c.status()==WarmCondensationExperiment.Status.CONDITIONAL_WARM_PHASE_EXPERIMENT&&bits(c.ledger().orElseThrow().heatRemovedJm2(),Q),"real accepted OB2 exact cooling receipt");
    ck(ci.boundary().isPresent()==(br!=null),"source mode identity");
    if(br!=null){var b=ci.boundary().orElseThrow();ck(b.status()==OpenBoundaryExperiment.Status.CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT&&b.parent()==p,"own accepted OB1 receipt");System.out.println("OB1REQ\t"+x+"\t"+tag+"\tmi="+hex(br.inflowKgM2().getAsDouble())+"\tqi="+hex(br.inflowVapourFraction().getAsDouble())+"\tti="+hex(br.inflowK().getAsDouble())+"\tmo="+hex(br.outflowKgM2().getAsDouble()));}
    System.out.println("PARENT\t"+x+"\t"+tag+"\t"+rec(parent));
    System.out.println("ANCHOR\t"+x+"\t"+tag+"\t"+rec(a));
    System.out.println("OB2\t"+x+"\t"+tag+"\tQ="+hex(Q)+"\t"+rec(s));
  }
  void one(Scope sc,Input in,String tag,String label,OptionalDouble delta,String want,String phase){
    var ob=in.condensation();var par=ob.input().canonical();var s=ob.state().orElseThrow();var ground=par.state().orElseThrow();String sourceBefore=rec(s),groundBefore=rec(ground);
    Result r=sc.transfer(in,delta);String got=r.status().name();
    ck((want.equals("AMBIGUOUS")?(got.equals(OK)||got.equals(LIMIT)):got.equals(want)),par.column().x()+"/"+tag+"/"+label+": got="+got+" want="+want);
    ck(r.input()==in,"result exact input identity");ck(r.state().isPresent()==got.equals(OK)&&r.ledger().isPresent()==got.equals(OK),"HOLD cannot leak data");
    String prefix=par.column().x()+"\t"+tag+"\t"+label;
    System.out.println("CASE\t"+prefix+"\t"+got+"\t"+(delta.isPresent()?hex(delta.getAsDouble()):"NA"));
    if(r.state().isPresent()){
      var y=r.state().orElseThrow();var led=r.ledger().orElseThrow();double amount=delta.orElseThrow();
      ck(bits(y.lowerDryKgM2(),s.lowerDryKgM2())&&bits(y.lowerVapourKgM2(),s.lowerVapourKgM2())&&bits(y.lowAirK(),s.lowAirK()),"air D/v/T frozen");
      ck(y.airPhase().name().equals(phase),prefix+" phase="+y.airPhase()+" want="+phase);
      ck(y.suspendedLiquidKgM2()>=0&&y.receivingLiquidKgM2()>=0,"nonnegative stocks");
      ck(bits(led.transferredLiquidKgM2(),amount)||amount==0&&led.transferredLiquidKgM2()==0,"exact actual requested amount");
      ck(y.receivingSkinK()>=Math.min(ground.skinK(),s.lowAirK())-1e-12&&y.receivingSkinK()<=Math.max(ground.skinK(),s.lowAirK())+1e-12,"weighted mixing no overshoot");
      if(amount==0){ck(bits(y.suspendedLiquidKgM2(),s.suspendedLiquidKgM2())&&bits(y.lowAirEnthalpyJm2(),s.lowAirEnthalpyJm2())&&bits(y.surfacePressurePa(),s.surfacePressurePa())&&bits(y.representativeLowPressurePa(),s.representativeLowPressurePa())&&bits(y.receivingLiquidKgM2(),ground.waterKgM2())&&bits(y.receivingSkinK(),ground.skinK())&&bits(y.receivingEnthalpyJm2(),ground.skinEnthalpyJm2()),"zero exact projection of prior states");}
      else {
        ck(y.suspendedLiquidKgM2()<s.suspendedLiquidKgM2()&&y.receivingLiquidKgM2()>ground.waterKgM2(),"positive mass debit and credit");
        ck(y.surfacePressurePa()<s.surfacePressurePa()&&y.representativeLowPressurePa()<s.representativeLowPressurePa(),"positive supported pressure decrease on both");
        ck(led.transferredEnthalpyJm2()>0&&y.lowAirEnthalpyJm2()<s.lowAirEnthalpyJm2()&&y.receivingEnthalpyJm2()>ground.skinEnthalpyJm2(),"positive heat debit and credit not lost");
        if(amount==s.suspendedLiquidKgM2())ck(bits(y.suspendedLiquidKgM2(),0),"full exact zero remainder");else ck(y.suspendedLiquidKgM2()>0,"no tolerance-based clipping of a positive remainder");
      }
      System.out.println("STATE\t"+prefix+"\t"+rec(y));System.out.println("LEDGER\t"+prefix+"\t"+rec(led));
    }
    ck(sourceBefore.equals(rec(in.condensation().state().orElseThrow()))&&groundBefore.equals(rec(in.condensation().input().canonical().state().orElseThrow()))&&par.source().water().state()==WaterState.UNKNOWN,"all prior receipts unchanged and no H0 water promotion");cases++;
  }
  Input prep(Scope sc,Column c,double Q,OpenBoundaryExperiment.Request br,String tag){
    Preparation p=br==null?sc.prepare(c,d(Q)):sc.prepare(c,br,d(Q));
    ck(p.status().name().equals(br==null?"CANONICAL_READY":"BOUNDARY_READY")&&p.input().isPresent(),c+"/"+tag+" preparation "+p.status());
    Input in=p.input().orElseThrow();source(in,tag,Q,br);return in;
  }
  void mixture(Scope sc,Input in,String tag){
    var s=in.condensation().state().orElseThrow();double liq=s.suspendedLiquidKgM2();ck(liq>0&&s.phase().name().equals("SATURATED_LIQUID"),tag+" must have a real suspended cloud inventory");
    one(sc,in,tag,"zero",d(0),OK,"SATURATED_LIQUID");
    one(sc,in,tag,"quarter_fraction",d(liq/4),OK,"NEEDS_REEQUILIBRATION");
    if(liq>.25)one(sc,in,tag,"fixed_quarter_kg",d(.25),OK,"NEEDS_REEQUILIBRATION");
    one(sc,in,tag,"half",d(liq/2),OK,"NEEDS_REEQUILIBRATION");
    one(sc,in,tag,"full",d(liq),OK,"UNSATURATED");
    one(sc,in,tag,"just_under_full",d(Math.nextDown(liq)),OK,"NEEDS_REEQUILIBRATION");
    one(sc,in,tag,"just_over_full",d(Math.nextUp(liq)),LIMIT,"ANY");
    one(sc,in,tag,"gross_overdraw",d(liq+1),LIMIT,"ANY");
    one(sc,in,tag,"tiny_unrepresented",d(Double.MIN_VALUE),LIMIT,"ANY");
    one(sc,in,tag,"subulp_liquid",d(Math.ulp(liq)/4),LIMIT,"ANY");
    one(sc,in,tag,"extreme_huge",d(Double.MAX_VALUE),LIMIT,"ANY");
    one(sc,in,tag,"missing_delta",u(),MISS,"ANY");
  }
  void rejection(Scope sc,Column col,String label,OpenBoundaryExperiment.Request br,OptionalDouble Q,String want){
    var p=br==null?sc.prepare(col,Q):sc.prepare(col,br,Q);ck(p.status().name().equals(want)&&p.input().isEmpty(),label+" prepare="+p.status());cases++;System.out.println("PREP_REJECT\t"+col.x()+"\t"+label+"\t"+p.status());
  }
  void site(Scope sc,Column col)throws Exception{
    Input dry=prep(sc,col,0,null,"CANONICAL_ZERO");one(sc,dry,"CANONICAL_ZERO","zero",d(0),OK,"UNSATURATED");one(sc,dry,"CANONICAL_ZERO","no_cloud_positive",d(.01),LIMIT,"ANY");
    Input vap=prep(sc,col,4e6,null,"CANONICAL_Q4");one(sc,vap,"CANONICAL_Q4","zero",d(0),OK,"UNSATURATED");one(sc,vap,"CANONICAL_Q4","no_cloud_positive",d(.01),LIMIT,"ANY");
    Input mix=prep(sc,col,1e7,null,"CANONICAL_Q10");mixture(sc,mix,"CANONICAL_Q10");
    one(sc,mix,"CANONICAL_Q10","old_precision_false_accept",d(col.equals(LocalThermalPilot.HIGH)?0x1.375b9bf909cf5p-34:0x1.5d5968969795cp-34),LIMIT,"ANY");
    one(sc,mix,"CANONICAL_Q10","small_precise_1e7",d(1e-7),OK,"NEEDS_REEQUILIBRATION");
    Input humid=prep(sc,col,15e6,req(200,.018,300,0),"OB1_HUMID_Q15");mixture(sc,humid,"OB1_HUMID_Q15");
    Input dilute=prep(sc,col,15e6,req(1000,0,290,0),"OB1_DRY_Q15");one(sc,dilute,"OB1_DRY_Q15","zero",d(0),OK,"UNSATURATED");one(sc,dilute,"OB1_DRY_Q15","no_cloud_positive",d(.01),LIMIT,"ANY");
    Input exch=prep(sc,col,1e7,req(50,.01,300,30),"OB1_BALANCED_Q10");mixture(sc,exch,"OB1_BALANCED_Q10");
    var a=mix.condensation().input().initial();
    Input nearCold=prep(sc,col,qMax(a)-1,null,"CANONICAL_NEAR_FREEZE");mixture(sc,nearCold,"CANONICAL_NEAR_FREEZE");
    one(sc,nearCold,"CANONICAL_NEAR_FREEZE","heat_credit_unrepresentable",d(1e-9),LIMIT,"ANY");one(sc,nearCold,"CANONICAL_NEAR_FREEZE","old_precision_false_accept",d(col.equals(LocalThermalPilot.HIGH)?0x1.de7c98a1bed94p-21:0x1.0bccb0ed19a1fp-19),LIMIT,"ANY");
    one(sc,nearCold,"CANONICAL_NEAR_FREEZE","precision_edge_0p001",d(1e-3),col.equals(LocalThermalPilot.LOW)?LIMIT:"AMBIGUOUS","NEEDS_REEQUILIBRATION");
    one(sc,nearCold,"CANONICAL_NEAR_FREEZE","small_precise_0p1",d(.1),OK,"NEEDS_REEQUILIBRATION");
    Input nearDew=prep(sc,col,qDew(a)+1,null,"CANONICAL_NEAR_DEW");mixture(sc,nearDew,"CANONICAL_NEAR_DEW");
    for(double v:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})bad(col.x()+"/delta_"+v,()->sc.transfer(mix,d(v)));
    bad(col.x()+"/null_delta",()->sc.transfer(mix,null));bad(col.x()+"/null_token",()->sc.transfer(null,d(0)));
    bad(col.x()+"/null_Q",()->sc.prepare(col,(OptionalDouble)null));bad(col.x()+"/bad_Q",()->sc.prepare(col,d(-1)));bad(col.x()+"/null_boundary",()->sc.prepare(col,(OpenBoundaryExperiment.Request)null,d(1e7)));
    rejection(sc,col,"invalid_OB2_cooling",null,d(15e6),LIMIT);rejection(sc,col,"missing_OB2_cooling",null,u(),MISS);
    rejection(sc,col,"OB2_near_dew_ambiguous",null,d(qDew(a)),LIMIT);rejection(sc,col,"OB2_warm_boundary_ambiguous",null,d(qMax(a)),LIMIT);
    rejection(sc,col,"invalid_OB1",req(100,.09,280,0),d(1e7),LIMIT);rejection(sc,col,"missing_OB1",new OpenBoundaryExperiment.Request(u(),u(),u(),d(0)),d(1e7),MISS);
    double amount=mix.condensation().state().orElseThrow().suspendedLiquidKgM2()/2;String e=snapshot(sc.transfer(mix,d(amount)));
    try(var ex=Executors.newFixedThreadPool(4)){var tasks=new ArrayList<Callable<String>>();for(int j=0;j<16;j++)tasks.add(()->snapshot(sc.transfer(mix,d(amount))));for(var t:ex.invokeAll(tasks))ck(t.get().equals(e),"repeat/parallel is same alternative, not cumulative");}
    ck(snapshot(sc.transfer(mix,d(amount))).equals(e),"replay not cumulatively applied");
  }
  void run(boolean reverse)throws Exception{
    var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);var h=AirReferenceScope.sample(MAP,sites);var sc=bind(h,MAP.revision());
    site(sc,LocalThermalPilot.HIGH);site(sc,LocalThermalPilot.LOW);
    Input a=sc.prepare(LocalThermalPilot.HIGH,d(1e7)).input().orElseThrow();Input b=sc.prepare(LocalThermalPilot.HIGH,req(200,.018,300,0),d(15e6)).input().orElseThrow();
    var same=bind(h,MAP.revision());var copied=bind(AirReferenceScope.sample(MAP,sites),MAP.revision());
    bad("same_source_foreign_owner",()->same.transfer(a,d(0)));bad("copied_source_foreign_owner",()->copied.transfer(a,d(0)));bad("foreign_owned_OB1_OB2",()->same.transfer(b,d(0)));
    var foreign=new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey(WORLD.identity(),42,WORLD.dimension(),WORLD.rules()),VER.version(),-64,320,63),0,160,64,304);var f=AirReferenceScope.sample(foreign,List.of(LocalThermalPilot.HIGH));bad("foreign_seed_claim_actual",()->bind(f,MAP.revision()));bad("foreign_seed_true_rev",()->bind(f,foreign.revision()));
    var changed=new InitialSurfaceH0.Mapping(VER,1,160,64,304);bad("changed_base",()->bind(AirReferenceScope.sample(changed,List.of(LocalThermalPilot.HIGH)),changed.revision()));bad("null_source",()->bind(null,MAP.revision()));bad("null_revision",()->bind(h,null));bad("unapproved_coordinate",()->sc.prepare(new Column(20865,-9600),d(1e7)));
    var missing=bind(AirReferenceScope.sample(MAP,List.of(LocalThermalPilot.HIGH)),MAP.revision());var m=missing.prepare(LocalThermalPilot.LOW,d(1e7));ck(m.status().name().equals("UNKNOWN_SOURCE")&&m.input().isEmpty(),"missing H0 not synthesized");
    ck(rec(missing.prepare(LocalThermalPilot.HIGH,d(1e7)).input().orElseThrow().condensation().state().orElseThrow()).equals(rec(a.condensation().state().orElseThrow())),"query subset leaves actual state invariant");
    for(Class<?> c:new Class<?>[]{Input.class,Result.class,Preparation.class})ck(Arrays.stream(c.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"no forgeable authority: "+c.getSimpleName());
    System.out.println("INDEPENDENT_OB3_PASS\tcases="+cases+"\tchecks="+checks);
  }
  public static void main(String[] args)throws Exception{new DepositionIndependentProbe().run(args.length>0&&args[0].equals("reverse"));}
}
