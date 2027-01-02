import java.util.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.climate.LocalThermalPilot;
import tw.experiment.OpenBoundaryExperiment;
import tw.experiment.WarmCondensationExperiment;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.WarmCondensationExperiment.*;

/** Independent public API probe; exact root and phase classifications independently cross-checked by Decimal80. */
public final class CondensationIndependentProbe {
  static final WorldKey WORLD = new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
  static final VerticalProfile VER = new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
  static final InitialSurfaceH0.Mapping MAP = new InitialSurfaceH0.Mapping(VER,0,160,64,304);
  static final String OK="CONDITIONAL_WARM_PHASE_EXPERIMENT", LIMIT="UNKNOWN_MODEL_LIMIT", MISS="UNKNOWN_INPUT";
  static final double TR=273.15, CD=1005, CV=1850, CL=4180, L=2500000;
  int checks=0, cases=0;
  static OptionalDouble d(double x){return OptionalDouble.of(x);}
  static OptionalDouble u(){return OptionalDouble.empty();}
  static String hex(double x){return Double.toHexString(x);}
  static OpenBoundaryExperiment.Request req(double mi,double q,double t,double mo){return new OpenBoundaryExperiment.Request(d(mi),d(q),d(t),d(mo));}
  void ck(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
  static boolean bits(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
  static String rec(Object o){try{StringJoiner j=new StringJoiner("\t");for(var c:o.getClass().getRecordComponents()){Object x=c.getAccessor().invoke(o);j.add(c.getName()+"="+(x instanceof Double z?hex(z):x));}return j.toString();}catch(Exception e){throw new AssertionError(e);}}
  static String snapshot(Result r){return r.status()+"\t"+r.state().map(CondensationIndependentProbe::rec).orElse("-")+"\t"+r.ledger().map(CondensationIndependentProbe::rec).orElse("-");}
  static double capacity(double md,double p,double t){double u=t-TR,es=611.2*Math.exp(17.67*u/(u+243.5));return md*.622*es/(p-es);}
  static double enthalpy(double md,double v,double l,double t){return (md*CD+v*CV+l*CL)*(t-TR)+v*L;}
  static double numericalDew(Anchor a){double lo=TR,hi=a.lowAirK(),w=a.lowerVapourKgM2();if(capacity(a.lowerDryKgM2(),a.surfacePressurePa(),lo)>=w)return Double.NaN;for(int j=0;j<100;j++){double mid=(lo+hi)/2;if(capacity(a.lowerDryKgM2(),a.surfacePressurePa(),mid)<w)lo=mid;else hi=mid;}return (lo+hi)/2;}
  static double qMax(Anchor a){double w=a.lowerVapourKgM2(),v=Math.min(w,capacity(a.lowerDryKgM2(),a.surfacePressurePa(),TR));return a.lowAirEnthalpyJm2()-enthalpy(a.lowerDryKgM2(),v,w-v,TR);}
  void one(Scope sc,Input in,String tag,String label,OptionalDouble q,String want,String phase){
    String before=rec(in.initial()), pa=rec(in.canonical().state().orElseThrow());
    Result r=sc.cool(in,q);String got=r.status().name();
    ck((want.equals("AMBIGUOUS")?(got.equals(OK)||got.equals(LIMIT)):got.equals(want)),tag+"/"+label+" got "+got+", expected "+want);
    ck(r.input()==in,"result bound exact input "+tag+"/"+label);
    ck(r.state().isPresent()==got.equals(OK)&&r.ledger().isPresent()==got.equals(OK),"no leaked partial data: "+tag+"/"+label);
    String x=Long.toString(in.canonical().column().x());
    System.out.println("CASE\t"+x+"\t"+tag+"\t"+label+"\t"+got+"\t"+(q.isPresent()?hex(q.getAsDouble()):"NA"));
    if(r.state().isPresent()){
      var y=r.state().orElseThrow();var l=r.ledger().orElseThrow();
      ck(bits(y.surfacePressurePa(),in.initial().surfacePressurePa())&&bits(y.representativeLowPressurePa(),in.initial().representativeLowPressurePa()),"supported condensed mass still loads pressure");
      ck(bits(y.lowerDryKgM2(),in.initial().lowerDryKgM2()),"dry unchanged");
      ck(y.lowAirK()>TR&&y.lowAirK()<=TR+35&&y.lowerVapourKgM2()>=0&&y.suspendedLiquidKgM2()>=0,"strict warm and nonnegative");
      ck(Math.abs(y.lowerVapourKgM2()+y.suspendedLiquidKgM2()-in.initial().lowerVapourKgM2())<=1e-9,"conserve total water");
      ck(y.lowerVapourKgM2()>0||in.initial().lowerVapourKgM2()==0,"warm equilibrium cannot all condense");
      ck(l.iterations()>=0&&l.iterations()<=64,"bounded root iterations");
      if(!phase.equals("ANY"))ck(y.phase().name().equals(phase),tag+"/"+label+" phase "+y.phase()+" != "+phase);
      if(q.orElseThrow()==0){var a=in.initial();ck(bits(y.lowerDryKgM2(),a.lowerDryKgM2())&&bits(y.lowerVapourKgM2(),a.lowerVapourKgM2())&&bits(y.lowAirK(),a.lowAirK())&&bits(y.lowAirEnthalpyJm2(),a.lowAirEnthalpyJm2())&&bits(y.suspendedLiquidKgM2(),0),"zero exact projection");}
      System.out.println("STATE\t"+x+"\t"+tag+"\t"+label+"\t"+rec(y));
      System.out.println("LEDGER\t"+x+"\t"+tag+"\t"+label+"\t"+rec(l));
    }
    ck(before.equals(rec(in.initial()))&&pa.equals(rec(in.canonical().state().orElseThrow())),"parent/anchor immutable");
    ck(in.canonical().source().water().state()==WaterState.UNKNOWN,"not promote H0 water");cases++;
  }
  void bad(String lbl,Runnable f){try{f.run();}catch(IllegalArgumentException e){cases++;checks++;System.out.println("REJECT\t"+lbl+"\t"+e.getClass().getSimpleName());return;}throw new AssertionError("accepted malformed request "+lbl);}
  void preparation(Scope sc,Column col,String label,OpenBoundaryExperiment.Request req,String expected){
    Preparation p=sc.prepare(col,req);ck(p.status().name().equals(expected)&&p.input().isEmpty(),label+" preparation "+p.status());cases++;System.out.println("PREP_REJECT\t"+col.x()+"\t"+label+"\t"+p.status());
  }
  void anchor(Scope sc,Input in,String tag,OpenBoundaryExperiment.Request boundary,boolean canonical)throws Exception{
    Anchor a=in.initial();var p=in.canonical();var old=p.state().orElseThrow();Column col=p.column();
    ck(p.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&p.profile()==LocalThermalPilot.profile()&&p.subdivisions()==16&&p.revision().equals(MAP.revision())&&old.elapsedSeconds()==86400&&p.source().water().state()==WaterState.UNKNOWN,"canonical source scope");
    ck(in.boundary().isEmpty()==canonical,"input stage mode");
    if(in.boundary().isPresent()){
      var b=in.boundary().orElseThrow();var s=b.state().orElseThrow();
      ck(b.status()==OpenBoundaryExperiment.Status.CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT&&rec(b.parent().state().orElseThrow()).equals(rec(old)),"actual accepted OB1 receipt");
      ck(bits(a.lowerDryKgM2(),s.lowerDryKgM2())&&bits(a.lowerVapourKgM2(),s.lowerVapourKgM2())&&bits(a.lowAirK(),s.lowAirK())&&bits(a.lowAirEnthalpyJm2(),s.lowAirEnthalpyJm2())&&bits(a.surfacePressurePa(),s.surfacePressurePa())&&bits(a.representativeLowPressurePa(),s.representativeLowPressurePa()),"anchor derives from actual OB1, not canonical or fabricated");
      System.out.println("OB1REQ\t"+col.x()+"\t"+tag+"\tmi="+hex(boundary.inflowKgM2().getAsDouble())+"\tqi="+hex(boundary.inflowVapourFraction().getAsDouble())+"\tti="+hex(boundary.inflowK().getAsDouble())+"\tmo="+hex(boundary.outflowKgM2().getAsDouble()));
    }else{
      ck(bits(a.lowerDryKgM2(),old.lowerDryKgM2())&&bits(a.lowerVapourKgM2(),old.lowerVapourKgM2())&&bits(a.lowAirK(),old.lowAirK())&&bits(a.lowAirEnthalpyJm2(),old.lowAirEnthalpyJm2())&&bits(a.surfacePressurePa(),old.surfacePressurePa())&&bits(a.representativeLowPressurePa(),old.representativeLowPressurePa()),"canonical exact anchor");
    }
    System.out.println("PARENT\t"+col.x()+"\t"+tag+"\t"+rec(old));
    System.out.println("ANCHOR\t"+col.x()+"\t"+tag+"\t"+rec(a));
    double dew=numericalDew(a), qd=Double.isNaN(dew)?Double.POSITIVE_INFINITY:a.lowAirEnthalpyJm2()-enthalpy(a.lowerDryKgM2(),a.lowerVapourKgM2(),0,dew),qm=qMax(a);
    for(double q:new double[]{0,1e5,4e6,6.5e6,8e6,10e6,15e6}){
      if(q>=qm)one(sc,in,tag,"Q_"+q,d(q),LIMIT,"ANY");else one(sc,in,tag,"Q_"+q,d(q),OK,q<qd?"UNSATURATED":"SATURATED_LIQUID");
    }
    // Counterexamples near both mathematically determined thresholds.
    if(Double.isFinite(qd)){
      one(sc,in,tag,"dew_minus_1",d(qd-1),OK,"UNSATURATED");one(sc,in,tag,"dew_plus_1",d(qd+1),OK,"SATURATED_LIQUID");
      one(sc,in,tag,"dew_near",d(qd),"AMBIGUOUS","ANY");
    }
    one(sc,in,tag,"warm_limit_minus_1",d(qm-1),OK,qm-1<qd?"UNSATURATED":"SATURATED_LIQUID");
    one(sc,in,tag,"warm_limit_plus_1",d(qm+1),LIMIT,"ANY");
    one(sc,in,tag,"warm_limit_near",d(qm),"AMBIGUOUS","ANY");
    one(sc,in,tag,"huge_Q",d(Double.MAX_VALUE),LIMIT,"ANY");one(sc,in,tag,"tiny_Q",d(Double.MIN_VALUE),LIMIT,"ANY");one(sc,in,tag,"sub_ulp_Q",d(Math.ulp(a.lowAirEnthalpyJm2())/4),LIMIT,"ANY");one(sc,in,tag,"missing_Q",u(),MISS,"ANY");
    if(canonical){
      for(double q:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})bad(col.x()+"/bad_Q_"+q,()->sc.cool(in,d(q)));
      bad(col.x()+"/null_Q",()->sc.cool(in,null));bad(col.x()+"/null_token",()->sc.cool(null,d(0)));
      double testQ=9e6;String expected=snapshot(sc.cool(in,d(testQ)));
      try(var pool=Executors.newFixedThreadPool(4)){var call=new ArrayList<Callable<String>>();for(int j=0;j<16;j++)call.add(()->snapshot(sc.cool(in,d(testQ))));for(var ret:pool.invokeAll(call))ck(ret.get().equals(expected),"parallel deterministic result");}
    }
  }
  void site(Scope sc,Column col)throws Exception{
    var can=sc.prepare(col);ck(can.status().name().equals("CANONICAL_READY")&&can.input().isPresent(),"prepare canonical");anchor(sc,can.input().orElseThrow(),"CANONICAL",null,true);
    // Distinct accepted OB1 boundary conditions, including a domain in which all liquid would be impossible.
    Map<String,OpenBoundaryExperiment.Request> reqs=new LinkedHashMap<>(); reqs.put("OB1_HUMID",req(200,.018,300,0)); reqs.put("OB1_DRY_DILUTE",req(1000,0,290,0)); reqs.put("OB1_BALANCED",req(50,.01,300,30));
    for(var e:reqs.entrySet()){
      var b=sc.prepare(col,e.getValue());ck(b.status().name().equals("BOUNDARY_READY")&&b.input().isPresent(),"prepare "+e.getKey()+": "+b.status());
      anchor(sc,b.input().orElseThrow(),e.getKey(),e.getValue(),false);
    }
    preparation(sc,col,"boundary_limit",req(100,.09,280,0),LIMIT);
    preparation(sc,col,"boundary_missing",new OpenBoundaryExperiment.Request(u(),u(),u(),d(0)),MISS);
    bad(col.x()+"/boundary_bad",()->sc.prepare(col,req(-1,0,290,0)));
    bad(col.x()+"/null_boundary_request",()->sc.prepare(col,(OpenBoundaryExperiment.Request)null));
  }
  void run(boolean reverse)throws Exception{
    var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
    var src=AirReferenceScope.sample(MAP,sites);var sc=bind(src,MAP.revision());site(sc,LocalThermalPilot.HIGH);site(sc,LocalThermalPilot.LOW);
    Input token=sc.prepare(LocalThermalPilot.HIGH).input().orElseThrow();var same=bind(src,MAP.revision());bad("same_source_different_scope",()->same.cool(token,d(0)));
    var copy=bind(AirReferenceScope.sample(MAP,sites),MAP.revision());bad("copied_source_different_scope",()->copy.cool(token,d(0)));
    Input boundaryToken=sc.prepare(LocalThermalPilot.HIGH,req(20,.002,295,5)).input().orElseThrow();
    bad("own_OB1_foreign_same_source_scope",()->same.cool(boundaryToken,d(0)));bad("own_OB1_foreign_copied_source_scope",()->copy.cool(boundaryToken,d(0)));
    var foreignWorld=new WorldKey(WORLD.identity(),42,WORLD.dimension(),WORLD.rules());var foreign=new InitialSurfaceH0.Mapping(new VerticalProfile(foreignWorld,VER.version(),-64,320,63),0,160,64,304);var fs=AirReferenceScope.sample(foreign,List.of(LocalThermalPilot.HIGH));bad("wrong_seed_claim_actual",()->bind(fs,MAP.revision()));bad("wrong_seed_true_rev",()->bind(fs,foreign.revision()));
    var changed=new InitialSurfaceH0.Mapping(VER,1,160,64,304);bad("changed_parent_rev",()->bind(AirReferenceScope.sample(changed,List.of(LocalThermalPilot.HIGH)),changed.revision()));
    bad("null_rev",()->bind(src,null));bad("null_source",()->bind(null,MAP.revision()));bad("unapproved_site",()->sc.prepare(new Column(20865,-9600)));
    var missing=bind(AirReferenceScope.sample(MAP,List.of(LocalThermalPilot.HIGH)),MAP.revision());var miss=missing.prepare(LocalThermalPilot.LOW);ck(miss.status().name().equals("UNKNOWN_SOURCE")&&miss.input().isEmpty(),"missing parent not synthesized");ck(rec(missing.prepare(LocalThermalPilot.HIGH).input().orElseThrow().initial()).equals(rec(token.initial())),"independent query subset invariant");
    for(Class<?> type:new Class<?>[]{Input.class,Result.class,Preparation.class})ck(Arrays.stream(type.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"authority token non-forgeable: "+type);
    System.out.println("INDEPENDENT_OB2_PASS\tcases="+cases+"\tchecks="+checks);
  }
  public static void main(String[] args)throws Exception{new CondensationIndependentProbe().run(args.length>0&&args[0].equals("reverse"));}
}
