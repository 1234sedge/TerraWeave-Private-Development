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
import tw.experiment.WarmReequilibriumExperiment;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.WarmReequilibriumExperiment.*;

/** Actual canonical and internal legal OB1→OB2→OB3 receipts; no fake state/source. */
public final class ReequilibriumIndependentProbe {
 static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
 static final VerticalProfile VER=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
 static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(VER,0,160,64,304);
 static final String OK="CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT",LIMIT="UNKNOWN_MODEL_LIMIT",MISS="UNKNOWN_INPUT";
 static final double TR=273.15,CD=1005,CV=1850,CL=4180,LREF=2500000;
 static OptionalDouble d(double x){return OptionalDouble.of(x);}static OptionalDouble u(){return OptionalDouble.empty();}
 static String hx(double x){return Double.toHexString(x);}
 static boolean bits(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
 static OpenBoundaryExperiment.Request req(double mi,double qi,double ti,double mo){return new OpenBoundaryExperiment.Request(d(mi),d(qi),d(ti),d(mo));}
 int cases=0,checks=0;
 void ck(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static String rec(Object o){try{StringJoiner j=new StringJoiner("\t");for(var c:o.getClass().getRecordComponents()){Object x=c.getAccessor().invoke(o);j.add(c.getName()+"="+(x instanceof Double z?hx(z):x));}return j.toString();}catch(Exception e){throw new AssertionError(e);}}
 static String out(Result r){return r.status()+"\t"+r.state().map(ReequilibriumIndependentProbe::rec).orElse("-")+"\t"+r.ledger().map(ReequilibriumIndependentProbe::rec).orElse("-");}
 static double sat(double dry,double p,double t){double z=t-TR,e=611.2*Math.exp(17.67*z/(z+243.5));return dry*.622*e/(p-e);}
 static double H(double dry,double v,double l,double t){return(dry*CD+v*CV+l*CL)*(t-TR)+v*LREF;}
 static double qMax(WarmCondensationExperiment.Anchor a){double w=a.lowerVapourKgM2(),v=Math.min(w,sat(a.lowerDryKgM2(),a.surfacePressurePa(),TR));return a.lowAirEnthalpyJm2()-H(a.lowerDryKgM2(),v,w-v,TR);}
 static double qDew(WarmCondensationExperiment.Anchor a){double lo=TR,hi=a.lowAirK(),w=a.lowerVapourKgM2();for(int k=0;k<100;k++){double m=(lo+hi)/2;if(sat(a.lowerDryKgM2(),a.surfacePressurePa(),m)<w)lo=m;else hi=m;}return a.lowAirEnthalpyJm2()-H(a.lowerDryKgM2(),w,0,(lo+hi)/2);}
 void bad(String tag,Runnable f){try{f.run();}catch(IllegalArgumentException e){checks++;cases++;System.out.println("REJECT\t"+tag+"\t"+e.getClass().getSimpleName());return;}throw new AssertionError(tag+" invalid accepted");}
 Preparation prep(Scope s,Column c,OpenBoundaryExperiment.Request br,OptionalDouble q,OptionalDouble r){return br==null?s.prepare(c,q,r):s.prepare(c,br,q,r);}
 CondensateDepositionExperiment.Preparation bp(CondensateDepositionExperiment.Scope os,Column c,OpenBoundaryExperiment.Request br,OptionalDouble q){return br==null?os.prepare(c,q):os.prepare(c,br,q);}
 Input one(Scope sc,CondensateDepositionExperiment.Scope os,Column col,OpenBoundaryExperiment.Request br,double q,String anchor,String label,OptionalDouble r,String want){
  String key=col.x()+"\t"+anchor+"\t"+label;
  var op=bp(os,col,br,d(q));var pp=prep(sc,col,br,d(q),r);
  String expect=op.status().name();
  CondensateDepositionExperiment.Result before=null;
  if(op.input().isPresent()){before=os.transfer(op.input().orElseThrow(),r);if(!before.state().isPresent())expect=before.status().name();}
  ck(pp.status().name().equals(expect),key+" OB4/OB3 upstream mismatch "+pp.status()+"/"+expect);
  boolean ready=before!=null&&before.state().isPresent();
  ck(pp.input().isPresent()==ready,key+" ready token authority");
  if(!ready){ck(want.equals("UPSTREAM")||want.equals("EITHER"),key+" unexpected upstream "+pp.status());System.out.println("PREP_REJECT\t"+key+"\t"+pp.status()+"\t"+hx(q)+"\t"+(r.isPresent()?hx(r.getAsDouble()):"NA"));cases++;return null;}
  Input i=pp.input().orElseThrow();var b=i.deposition();var prior=b.state().orElseThrow();var ob2=b.input().condensation();var par=ob2.input().canonical();
  String old=rec(prior),ledger=rec(b.ledger().orElseThrow()),oldParent=rec(par.state().orElseThrow());
  ck(before.status()==b.status()&&rec(before.state().orElseThrow()).equals(old)&&rec(before.ledger().orElseThrow()).equals(ledger),key+" authentic OB3 equivalent exact");
  ck(par.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&par.profile()==LocalThermalPilot.profile()&&par.subdivisions()==16&&par.revision().equals(MAP.revision())&&par.source().water().state()==WaterState.UNKNOWN&&par.state().orElseThrow().elapsedSeconds()==86400,key+" canonical identity/H0 unknown");
  ck(ob2.input().boundary().isPresent()==(br!=null),key+" authentic OB1 presence");
  Result result=sc.equilibrate(i);String status=result.status().name();
  ck(want.equals("EITHER")?(status.equals(OK)||status.equals(LIMIT)):status.equals(want),key+" "+status+" want="+want);
  ck(result.input()==i&&result.state().isPresent()==status.equals(OK)&&result.ledger().isPresent()==status.equals(OK),key+" input/absence contract");
  System.out.println("CASE\t"+key+"\t"+status+"\tQ="+hx(q)+"\tr="+hx(r.orElseThrow()));
  System.out.println("OB3\t"+key+"\t"+old);
  System.out.println("UPPER\t"+key+"\tud="+hx(par.state().orElseThrow().upperDryKgM2())+"\tuv="+hx(par.state().orElseThrow().upperVapourKgM2()));
  if(result.state().isPresent()){
   var y=result.state().orElseThrow();
   ck(bits(y.lowerDryKgM2(),prior.lowerDryKgM2())&&bits(y.surfacePressurePa(),prior.surfacePressurePa())&&bits(y.representativeLowPressurePa(),prior.representativeLowPressurePa()),key+" fixed dry and pressure");
   ck(bits(y.receivingLiquidKgM2(),prior.receivingLiquidKgM2())&&bits(y.receivingSkinK(),prior.receivingSkinK())&&bits(y.receivingEnthalpyJm2(),prior.receivingEnthalpyJm2()),key+" frozen skin receiver");
   ck(y.lowerVapourKgM2()>=0&&y.suspendedLiquidKgM2()>=0&&y.lowAirK()>TR,key+" legal phase domain");
   if(prior.airPhase().name().equals("NEEDS_REEQUILIBRATION")){
    ck(y.lowerVapourKgM2()>prior.lowerVapourKgM2()&&y.suspendedLiquidKgM2()<prior.suspendedLiquidKgM2()&&y.lowAirK()<prior.lowAirK(),key+" positive evaporation and cooling");
    ck(y.airPhase().name().equals(y.suspendedLiquidKgM2()>0?"SATURATED_LIQUID":"UNSATURATED"),key+" phase/stock");
   }else{
    ck(rec(y).equals(old),key+" no-op projection bitwise all fields");
   }
   System.out.println("STATE\t"+key+"\t"+rec(y));System.out.println("LEDGER\t"+key+"\t"+rec(result.ledger().orElseThrow()));
  }
  ck(rec(b.state().orElseThrow()).equals(old)&&rec(b.ledger().orElseThrow()).equals(ledger)&&rec(par.state().orElseThrow()).equals(oldParent)&&par.source().water().state()==WaterState.UNKNOWN,key+" no mutation or H0 water authority");
  cases++;return i;
 }
 void site(Scope sc,CondensateDepositionExperiment.Scope os,Column col,boolean sweep)throws Exception{
  var a=bp(os,col,null,d(0)).input().orElseThrow().condensation().input().initial();
  double dew=qDew(a),cold=qMax(a);
  if(!sweep){
   one(sc,os,col,null,0,"Q0","ZERO",d(0),OK);
   one(sc,os,col,null,4e6,"Q4","ZERO",d(0),OK);
   one(sc,os,col,null,4e6,"Q4","IMPOSSIBLE",d(.01),"UPSTREAM");
   one(sc,os,col,null,1e7,"Q10","MISSING_R",u(),"UPSTREAM");
   one(sc,os,col,null,15e6,"Q15","TOO_COLD",d(0),"UPSTREAM");
   one(sc,os,col,null,dew,"DEW","AMBIGUOUS",d(0),"UPSTREAM");
   one(sc,os,col,null,cold,"FREEZE","AMBIGUOUS",d(0),"UPSTREAM");
  }
  String[] tags={"Q10","HUMID_Q15","BALANCED_Q10","NEAR_DEW","NEAR_ICE","NEAR_ICE_1000"};
  double[] qs={1e7,15e6,1e7,dew+1,cold-1,cold-1000};
  OpenBoundaryExperiment.Request[] bs={null,req(200,.018,300,0),req(50,.01,300,30),null,null,null};
  for(int j=0;j<tags.length;j++){
   String tag=tags[j];double q=qs[j];var br=bs[j];
   var original=bp(os,col,br,d(q)).input().orElseThrow().condensation().state().orElseThrow();
   double l=original.suspendedLiquidKgM2();ck(l>0,tag+" real OB2 cloud source");
   if(sweep){
    if(j==1||j==2)continue;
    TreeSet<Double> amounts=new TreeSet<>();
    for(int k=-150;k<0;k+=3){double x=Math.pow(10,k/10.0);if(x<l)amounts.add(x);}
    for(double f:new double[]{.001,.01,.02,.05,.1,.25,.5,.75,.9,.95,.99,.999,.9999,.99995,.99999,.999999,.9999999,.99999999,.999999999,1})amounts.add(l*f);
    amounts.add(Math.nextDown(l));
    int k=0;for(double r:amounts)one(sc,os,col,br,q,tag,"SWEEP_"+(k++),d(r),"EITHER");
    continue;
   }
   one(sc,os,col,br,q,tag,"ZERO",d(0),OK);
   one(sc,os,col,br,q,tag,"FULL",d(l),OK);
   one(sc,os,col,br,q,tag,"OVERDRAW",d(Math.nextUp(l)),"UPSTREAM");
   one(sc,os,col,br,q,tag,"TINY_UNRESOLVED",d(Double.MIN_VALUE),"UPSTREAM");
   one(sc,os,col,br,q,tag,"JUST_UNDER_FULL",d(Math.nextDown(l)),LIMIT);
   for(double f:new double[]{.25,.5,.99999,.999999}){
    String expected=j<=2?OK:j==4&&f<=.5?LIMIT:"EITHER";
    one(sc,os,col,br,q,tag,"PART_"+f,d(l*f),expected);
   }
   if(j==0){one(sc,os,col,br,q,tag,"FIXED_QUARTER",d(.25),OK);one(sc,os,col,br,q,tag,"TINY_1E7",d(1e-7),"EITHER");}
  }
  if(!sweep){Input a1=one(sc,os,col,null,1e7,"Q10","REPLAY_ANCHOR",d(.25),OK);
   String expected=out(sc.equilibrate(a1));
   try(var ex=Executors.newFixedThreadPool(4)){var tasks=new ArrayList<Callable<String>>();for(int k=0;k<16;k++)tasks.add(()->out(sc.equilibrate(a1)));for(var t:ex.invokeAll(tasks))ck(t.get().equals(expected),"parallel replay same immutable counterfactual");}
   ck(out(sc.equilibrate(a1)).equals(expected),"repeated equality");
   for(double x:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
    bad(col.x()+"/invalid_q_"+x,()->prep(sc,col,null,d(x),d(0)));
    bad(col.x()+"/invalid_r_"+x,()->prep(sc,col,null,d(1e7),d(x)));
   }
   bad(col.x()+"/null_q",()->prep(sc,col,null,null,d(0)));bad(col.x()+"/null_r",()->prep(sc,col,null,d(1e7),null));
   bad(col.x()+"/null_request",()->sc.prepare(col,(OpenBoundaryExperiment.Request)null,d(1e7),d(0)));
   var missingQ=prep(sc,col,null,u(),d(0));ck(missingQ.status().name().equals(MISS)&&missingQ.input().isEmpty(),"missing Q");cases++;
   var badbr=prep(sc,col,req(100,.09,280,0),d(1e7),d(0));ck(badbr.status().name().equals(LIMIT)&&badbr.input().isEmpty(),"invalid OB1");cases++;
   var missingbr=prep(sc,col,new OpenBoundaryExperiment.Request(u(),u(),u(),d(0)),d(1e7),d(0));ck(missingbr.status().name().equals(MISS)&&missingbr.input().isEmpty(),"missing OB1");cases++;
  }
 }
 void run(boolean reverse,boolean sweep)throws Exception{
  var sites=reverse?List.of(LocalThermalPilot.LOW,LocalThermalPilot.HIGH):List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
  var h=AirReferenceScope.sample(MAP,sites);var sc=bind(h,MAP.revision());var os=CondensateDepositionExperiment.bind(h,MAP.revision());
  site(sc,os,LocalThermalPilot.HIGH,sweep);site(sc,os,LocalThermalPilot.LOW,sweep);
  if(!sweep){
   var a=sc.prepare(LocalThermalPilot.HIGH,d(1e7),d(.25)).input().orElseThrow();
   bad("same_h0_foreign_owner",()->bind(h,MAP.revision()).equilibrate(a));
   bad("copied_h0_foreign_owner",()->bind(AirReferenceScope.sample(MAP,sites),MAP.revision()).equilibrate(a));
   bad("null_input",()->sc.equilibrate(null));
   var changed=new InitialSurfaceH0.Mapping(VER,1,160,64,304);bad("changed_revision",()->bind(AirReferenceScope.sample(changed,List.of(LocalThermalPilot.HIGH)),changed.revision()));
   var foreign=new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey(WORLD.identity(),42,WORLD.dimension(),WORLD.rules()),VER.version(),-64,320,63),0,160,64,304);var fs=AirReferenceScope.sample(foreign,List.of(LocalThermalPilot.HIGH));bad("foreign_world_claim_actual",()->bind(fs,MAP.revision()));bad("foreign_world_true",()->bind(fs,foreign.revision()));
   bad("null_scope",()->bind(null,MAP.revision()));bad("null_revision",()->bind(h,null));bad("unapproved_coord",()->sc.prepare(new Column(20865,-9600),d(1e7),d(0)));
   var small=bind(AirReferenceScope.sample(MAP,List.of(LocalThermalPilot.HIGH)),MAP.revision());var m=small.prepare(LocalThermalPilot.LOW,d(1e7),d(0));ck(m.status().name().equals("UNKNOWN_SOURCE")&&m.input().isEmpty(),"missing source not synthesized");
   ck(out(small.equilibrate(small.prepare(LocalThermalPilot.HIGH,d(1e7),d(.25)).input().orElseThrow())).equals(out(sc.equilibrate(a))),"subset exact same physical state");
   for(Class<?> c:new Class<?>[]{Input.class,Result.class,Preparation.class})ck(Arrays.stream(c.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),c.getSimpleName()+" nonforgeable authority");
  }
  System.out.println("INDEPENDENT_OB4_PASS\tcases="+cases+"\tchecks="+checks+"\tsweep="+sweep);
 }
 public static void main(String[] args)throws Exception{var a=Arrays.asList(args);new ReequilibriumIndependentProbe().run(a.contains("reverse"),a.contains("sweep"));}
}
