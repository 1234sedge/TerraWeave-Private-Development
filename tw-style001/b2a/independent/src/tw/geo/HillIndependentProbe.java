package tw.geo;

import tw.core.WorldKey;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

public final class HillIndependentProbe {
 record P(int index,String tag,long seed,double x,double z) {}
 record Row(P p, String out) {}
 static int checks,invalid;
 static String hex(double d){return Double.toHexString(d);}
 static void same(double a,double b){if(Double.doubleToRawLongBits(a)!=Double.doubleToRawLongBits(b))throw new AssertionError(hex(a)+" != "+hex(b));}
 static void check(boolean v){if(!v)throw new AssertionError("check "+checks);checks++;}
 static void reject(Runnable r){try {r.run();throw new AssertionError("unexpected accepted");}catch(IllegalArgumentException expected){invalid++;}}
 static WorldKey world(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
 static double bell(double t){if(Math.abs(t)>=1)return 0;double u=1-t*t;return u*u;}
 static String sha(String v)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.UTF_8)));}
 static String canon(double factor){return "HILL_RELIEF_EXPERIMENT/1\nparent=3e3a3334a8787d96d66f83b152ed526c5adbe6b1\nversion=b2a-hill-relief-center-v1\nsource=fluxdetail-macro-nonvolcanic-v1\nsource.raw=fluxdetail-macro-v1\noperation=NONVOLCANIC_CENTER_RECOMPOSE\nhotspot=0x0.0p0\narc=0x0.0p0\nhill.factor="+hex(factor)+"\n";}
 static List<P> points(String... files)throws Exception{
  var a=new ArrayList<P>();for(String path:files){var lines=Files.readAllLines(Path.of(path));for(String ln:lines.subList(1,lines.size())){String[] v=ln.split("\t");a.add(new P(a.size(),v[0],Long.parseLong(v[1]),Double.valueOf(v[2]),Double.valueOf(v[3])));}}
  return a;
 }
 static String components(NonVolcanicMacro.Components c){
  return String.join("\t",hex(c.base()),hex(c.tect()),hex(c.detail()),hex(c.coastGate()),hex(c.coastRelief()),hex(c.uncappedY()),hex(c.queryWithoutVisibleVolcanoY()));
 }
 static Row row(P item,TectonicContext.Session session,HillReliefExperiment.Scope one,HillReliefExperiment.Scope experiment){
  var p=new TectonicContext.Point(item.x,item.z);
  var source=session.rawMacro(p);var original=session.macroHeight(p);
  var expected=source.geometry().centerBase().orElseThrow();
  var g=source.geometry().geometry().orElseThrow();
  var ctrl=one.compare(source);var result=experiment.compare(source);
  check(ctrl.source()==source&&result.source()==source&&ctrl.status()==HillReliefExperiment.Status.CONDITIONAL_CENTER_DIAGNOSTIC&&result.status()==ctrl.status());
  check(expected.equals(ctrl.baseline().orElseThrow())&&expected.equals(ctrl.candidate().orElseThrow())&&expected.equals(result.baseline().orElseThrow()));
  check(result.digest().equals(experiment.digest())&&ctrl.digest().equals(one.digest())&&result.factor()==.75&&ctrl.factor()==1.0);
  var c=result.candidate().orElseThrow();same(c.base(),expected.base());
  if(g.hillRelief()==0)check(expected.equals(c));else{
   check(g.hillRelief()>0&&g.hillRelief()<=20);check(c.uncappedY()!=expected.uncappedY());
  }
  var again=experiment.compare(source);check(again.candidate().equals(result.candidate())&&again.source()==source);
  check(source.equals(session.rawMacro(p)));check(original.equals(session.macroHeight(p)));
  // A real climate support memo may coexist with raw sampling; checked in historical gates.
  return new Row(item,components(c)+"\t"+hex(source.values().orElseThrow().macroY())+"\t"+hex(original.heightY().orElseThrow())+"\t"+original.mode().name()+"\t"+result.digest());
 }
 static void invalids()throws Exception{
  long g=6542668978087074185L;
  var w=world(g);var a=HillReliefExperiment.bind(w,.75);var b=HillReliefExperiment.bind(w,1);var c=HillReliefExperiment.bind(world(42),.75);
  check(a.canonical().equals(canon(.75))&&b.canonical().equals(canon(1))&&a.digest().equals(sha(canon(.75)))&&b.digest().equals(sha(canon(1)))&&!a.digest().equals(b.digest()));
  check(a.digest().equals(c.digest())&&a.sourceWorld().equals(w)&&!a.sourceWorld().equals(c.sourceWorld()));
  for(double f:new double[]{0,-0.0,-1,.5,Math.nextUp(.75),Math.nextDown(.75),Math.nextUp(1),Math.nextDown(1),Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.MIN_VALUE,Double.MAX_VALUE})reject(()->HillReliefExperiment.bind(w,f));
  reject(()->HillReliefExperiment.bind(null,1));reject(()->a.compare(null));reject(()->HillReliefExperiment.bind(world(1),1));
  var p=new TectonicContext.Point(8192,-11264);
  var original=new TectonicContext(w).rawMacro(p);
  reject(()->c.compare(original));
  for(WorldKey k:List.of(new WorldKey("foreign",g,"overworld","reference"),new WorldKey(w.identity(),g,"nether","reference"),new WorldKey(w.identity(),g,w.dimension(),"style-b1-test-v1@deadbeef"),world(42))){
   reject(()->a.compare(new TectonicContext(k).rawMacro(p)));
   if(k.seed()!=42)reject(()->HillReliefExperiment.bind(k,.75));
  }
  // Public receipt classes have no public constructors; experiment result is not macro sample.
  check(MacroHeight.Sample.class.getConstructors().length==0&&NonVolcanicMacro.Sample.class.getConstructors().length==0&&HillReliefExperiment.Result.class.getConstructors().length==0);
  check(!MacroHeight.Sample.class.isAssignableFrom(HillReliefExperiment.Result.class));
 }
 public static void main(String[] args)throws Exception{
  var points=points(args[1],args[2]);var result=new Row[points.size()];
  invalids();
  var scopes=new HashMap<Long,HillReliefExperiment.Scope>();var controls=new HashMap<Long,HillReliefExperiment.Scope>();
  var sessions=new HashMap<Long,TectonicContext.Session>();
  try{
   var order=new ArrayList<>(points);if(args[0].equals("reverse")) Collections.reverse(order);
   for(var p:order){
    var s=sessions.computeIfAbsent(p.seed,k->new TectonicContext(world(k)).openSession());
    var a=scopes.computeIfAbsent(p.seed,k->HillReliefExperiment.bind(world(k),.75));
    var b=controls.computeIfAbsent(p.seed,k->HillReliefExperiment.bind(world(k),1));
    result[p.index]=row(p,s,b,a);
   }
  }finally{for(var s:sessions.values())s.close();}
  // Four independent thread-confined sessions, immutable experiment scopes shared across threads.
  try(var pool=Executors.newFixedThreadPool(4)){
   var jobs=new ArrayList<Callable<Row>>();
   for(int i=0;i<points.size();i+=11){final P p=points.get(i);jobs.add(()->{try(var s=new TectonicContext(world(p.seed)).openSession()){
    var raw=s.rawMacro(new TectonicContext.Point(p.x,p.z));var r=scopes.get(p.seed).compare(raw);
    var grid=s.macroHeight(raw.position());
    return new Row(p,components(r.candidate().orElseThrow())+"\t"+hex(raw.values().orElseThrow().macroY())+"\t"+hex(grid.heightY().orElseThrow())+"\t"+grid.mode().name()+"\t"+r.digest());
   }});}
   for(var future:pool.invokeAll(jobs)){var r=future.get();check(r.out.equals(result[r.p.index].out));}
  }
  System.out.println("tag\tseed\tx\tz\tbase\ttect\tdetail\tcoastGate\tcoastRel\tcenterY\tcenterNonVisibleY\toldRaw\toldGrid\tmode\tdigest");
  for(var r:result)System.out.println(r.p.tag+"\t"+r.p.seed+"\t"+hex(r.p.x)+"\t"+hex(r.p.z)+"\t"+r.out);
  System.out.printf("PASS points=%d checks=%d invalid=%d%n",points.size(),checks,invalid);
 }
}
