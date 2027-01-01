package tw.geo;

import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.FutureTask;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

public final class ParentProvenanceActualGate {
 static final WorldKey W=ParentSwapOracle.WORLD;
 static final Chunk CH=ParentSwapOracle.CH;
 static final K A=ParentSwapOracle.LEFT,B=ParentSwapOracle.RIGHT;
 static final Footprint F=new Footprint(CH);
 static final K OUT=new K(12,12);
 static int checks,invalid;
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static PlanetaryScope scope(WorldKey w){return new PlanetaryScope(w,List.of(F),F.parents);}
 record State(Map<K,Double> cells,Map<K,Double> nodes,Map<K,PlanetaryBlend.Triple> corners,
              Map<K,SettledPlanet> parents,long source256,long source1024,CacheStats memo){}
 static State state(PlanetaryScope s){
  return new State(Map.copyOf(s.cellsView()),Map.copyOf(s.nodesView()),Map.copyOf(s.cornersView()),Map.copyOf(s.settledView()),
                   s.source256(),s.source1024(),s.cacheStats());
 }
 static void reject(String label,Class<? extends RuntimeException> type,Runnable action){
  try{action.run();throw new AssertionError(label+" unexpectedly accepted");}
  catch(RuntimeException e){ck(type.isInstance(e),label+" incorrect failure "+e);invalid++;}
 }
 static void bad(String label,PlanetaryScope scope,Class<? extends RuntimeException> type,Runnable action){
  var before=state(scope);reject(label,type,action);ck(before.equals(state(scope)),label+" mutated source state");
  System.out.println("REJECT "+label+" with no state change");
 }
 static Map<K,SettledPlanet> parents(PlanetaryScope s){
  var p=new LinkedHashMap<K,SettledPlanet>();
  for(K k:F.parents)p.put(k,s.planet(k).orElseThrow());
  return p;
 }
 static Map<K,SettledPlanet> with(Map<K,SettledPlanet> m,K k,SettledPlanet p){
  var n=new LinkedHashMap<>(m);n.put(k,p);return n;
 }
 static List<WorldKey> foreign(){
  return List.of(new WorldKey("different-world",W.seed(),W.dimension(),W.rules()),
                 new WorldKey(W.identity(),W.seed(),W.dimension()+"-changed",W.rules()),
                 new WorldKey(W.identity(),W.seed(),W.dimension(),W.rules()+"-changed"),
                 new WorldKey(W.identity(),W.seed()+1,W.dimension(),W.rules()));
 }
 public static void main(String[]args)throws Exception{
  var nativeValues=ParentSwapOracle.oracle(Path.of(args[0]));
  Receipt good;List<BudgetExperiment114.Row> columns;SettledPlanet retired;
  try(var s=scope(W)){
   var evidence=parents(s);
   ck(s.cellsView().isEmpty(),"planetary data does not imply a settled local footprint");
   bad("unsettled local 256 sources",s,IllegalStateException.class,()->s.publish(CH,evidence));
   for(K k:F.cells)ck(s.cell(k).isPresent(),"real 256 source");
   for(var ent:nativeValues.entrySet()){
    var actual=s.read(ent.getKey(),evidence.get(ent.getKey()));
    ck(actual.equals(ent.getValue()),"exact original real fixture "+ent.getKey());
   }
   good=s.publish(CH,evidence);
   ck(good.world().equals(W)&&good.stage().equals(STAGE)&&good.chunk().equals(CH),"full receipt identity");
   ck(good.parent(A).landFrac()==1.0&&good.parent(B).landFrac()==1.0&&!good.parent(A).equals(good.parent(B)),"true data swap witness still valid");
   columns=BudgetExperiment114.consume(W,CH,good);
   ck(columns.size()==256&&BudgetExperiment114.digest(columns).equals("add759b57b4e763e257a7a0b848b42ea49f8eb6d78f369d74a233342bb18bfa9"),"independent old good digest");
   var swap=with(with(evidence,A,evidence.get(B)),B,evidence.get(A));
   bad("swap two genuine parents in one job",s,IllegalArgumentException.class,()->s.publish(CH,swap));
   bad("B1/B2 lookup uses exact parent",s,IllegalArgumentException.class,()->s.read(A,evidence.get(B)));
   bad("unrequested planetary role coordinate",s,IllegalArgumentException.class,()->s.planet(OUT));
   bad("unrequested raw256 coordinate",s,IllegalArgumentException.class,()->s.cell(OUT));
   var missing=new LinkedHashMap<>(evidence);missing.remove(A);
   bad("missing parent",s,IllegalArgumentException.class,()->s.publish(CH,missing));
   bad("unrequested extra parent",s,IllegalArgumentException.class,()->s.publish(CH,with(evidence,OUT,evidence.get(A))));
   bad("unrequested chunk",s,IllegalArgumentException.class,()->s.publish(new Chunk(16,0),evidence));
   bad("unrequested macro column",s,IllegalArgumentException.class,()->s.macro(CH,16,0));
   ck(s.macro(CH,0,0).heightY().isPresent(),"normal bounded macro read without sharing Scratch");
   bad("diagnostic cached parent relabel",s,UnsupportedOperationException.class,()->s.settledView().put(A,evidence.get(B)));
   bad("diagnostic raw source overwrite",s,UnsupportedOperationException.class,()->s.cellsView().put(F.cells.iterator().next(),42.0));
   for(WorldKey other:foreign()){
    try(var o=scope(other)){
     var different=o.planet(A).orElseThrow();
     bad("foreign world component "+other,s,IllegalArgumentException.class,()->s.publish(CH,with(evidence,A,different)));
     bad("foreign B1/B2 provenance "+other,s,IllegalArgumentException.class,()->s.read(A,different));
    }
    reject("foreign detached receipt",IllegalArgumentException.class,()->BudgetExperiment114.consume(other,CH,good));
   }
   try(var o=scope(new WorldKey(W.identity(),W.seed(),W.dimension(),W.rules()))){
    var duplicate=o.planet(A).orElseThrow();
    ck(o.read(A,duplicate).equals(s.read(A,evidence.get(A))),"equal-world second job has bit-exact genuine data");
    bad("other simultaneous job with equal WorldKey",s,IllegalArgumentException.class,()->s.publish(CH,with(evidence,A,duplicate)));
   }
   var before=state(s);
   var wrongThread=new FutureTask<Boolean>(()->{
    try{s.planet(A);return false;}catch(IllegalStateException expected){return true;}
   });
   new Thread(wrongThread,"wrong-planetary-owner").start();
   ck(wrongThread.get()&&state(s).equals(before),"wrong thread refused before source reads");
   retired=evidence.get(A);
   ck(BudgetExperiment114.consume(W,CH,s.publish(CH,evidence)).equals(columns),"legitimate replay still exact");
  }
  try(var replacement=scope(W)){
   var evidence=parents(replacement);
   bad("retired job result in restarted job",replacement,IllegalArgumentException.class,()->replacement.publish(CH,with(evidence,A,retired)));
   replacement.close();
   reject("closed cannot publish",IllegalStateException.class,()->replacement.publish(CH,evidence));
   reject("closed cannot read a planetary receipt",IllegalStateException.class,()->replacement.read(A,evidence.get(A)));
  }
  var detached=new FutureTask<Boolean>(()->BudgetExperiment114.consume(W,CH,good).equals(columns));
  new Thread(detached,"detached-reader").start();
  ck(detached.get(),"immutable completed receipt can detach and cross threads");
  reject("cannot silently mutate detached receipt",UnsupportedOperationException.class,()->good.parents().clear());
  ck(Arrays.stream(Receipt.class.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"no caller-supplied Receipt constructor");
  ck(Arrays.stream(SettledPlanet.class.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"no caller-supplied planetary relabel");
  for(var c:List.of(PlanetaryScope.class,Producer.class,StageCombo115.Owner.class)){
   ck(Arrays.stream(c.getDeclaredMethods()).noneMatch(m->m.getReturnType()==PlateGeometry.Scratch.class),"ordinary API does not return Scratch");
   ck(Arrays.stream(c.getDeclaredFields()).filter(f->f.getType()==PlateGeometry.Scratch.class).allMatch(f->Modifier.isPrivate(f.getModifiers())),"no externally writable Scratch field");
  }
  try(var p=new Producer(W,List.of(CH))){
   p.syntheticMissing=F.cells.iterator().next();
   ck(p.build(CH).isEmpty()&&!p.cacheStats().active()&&p.cells.isEmpty(),"UNKNOWN cannot produce a receipt");
  }
  var highLatitude=new K(-71,-55);
  try(var owner=new StageCombo115.Owner(W,Set.of(highLatitude))){
   var n=new int[]{0};
   var actual=owner.wind(highLatitude,1,(r,v)->{
    n[0]++;
    if(n[0]==1){
     var before=StageCallbackCloseActualGate.state(owner);
     reject("verification callback can't nest a stage read",IllegalStateException.class,()->owner.ross(highLatitude));
     reject("verification callback can't nest wind",IllegalStateException.class,()->owner.wind(highLatitude,1,(rq,d)->{}));
     ck(before.equals(StageCallbackCloseActualGate.state(owner)),"reentrancy did not alter stage counters");
    }
   }).orElseThrow();
   ck(n[0]==9&&actual.equals(owner.wind(highLatitude,1,(r,v)->{}).orElseThrow()),"normal B1/B2 role output unaffected");
  }
  System.out.printf("PASS actual parental provenance: %d checks, %d explicit negative rejections; same-job source hashes preserved, no GAME/FULL%n",checks,invalid);
 }
}
