package tw.geo;
import java.util.*;
import tw.core.*;
import static tw.geo.ChunkSupportBudget.*;

public final class StageOwnerScopeActualGate {
 static final long SEED=6542668978087074185L;
 static final WorldKey WORLD=new WorldKey("scope",SEED,"overworld","A2c+B1+B2");
 static final Chunk CH=new Chunk(-18000,-13824);
 static final Footprint F=new Footprint(CH);
 static final K OUTSIDE=new K(0,0),EDGE=new K(117187,117187),EDGE_REMOTE=new K(117188,117187);
 static int checks,violations;
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 // Same test uses older constructor only when exact Footprint entry is not yet implemented.
 // Remaining gate calls execute identical code on old and new candidate.
 static StageCombo115.Owner chunkOwner()throws Exception{
  try{return StageCombo115.Owner.class.getDeclaredConstructor(WorldKey.class,Footprint.class).newInstance(WORLD,F);}
  catch(NoSuchMethodException old){return new StageCombo115.Owner(WORLD,F.parents);}
 }
 record State(CacheStats cache,
  Map<K,Double> raw256,Map<K,Double> raw1024,Map<K,Double> rossby,
  Map<K,PlanetaryBlend.Triple> corners,Map<K,SettledPlanet> planetary,
  long rossLand,long rossElev,long windLand,long windRossby,long blocked){}
 static State state(StageCombo115.Owner o){
  return new State(o.cacheStats(),
    Map.copyOf(o.raw256),Map.copyOf(o.raw1024),Map.copyOf(o.rossby),Map.copyOf(o.corners),Map.copyOf(o.planetary),
    o.rossLand,o.rossElev,o.windLand,o.windRossby,o.blocked);
 }
 interface Action{void run()throws Exception;}
 static void rejected(String label,StageCombo115.Owner o,Action run,boolean closed,boolean assertionScopeAllowed)throws Exception{
  var before=state(o);String status="ACCEPTED";boolean rejected=false;
  try{run.run();}catch(IllegalStateException e){status="IllegalStateException";rejected=closed;}
  catch(IllegalArgumentException e){status="IllegalArgumentException";rejected=!closed;}
  catch(AssertionError e){status="AssertionError";rejected=!closed&&assertionScopeAllowed;}
  catch(NullPointerException e){status="late NullPointerException";}
  var after=state(o);boolean unchanged=before.equals(after);
  System.out.printf("%s %s unchanged=%s raw256Delta=%d raw1024Delta=%d rossbyDelta=%d blockedDelta=%d%n",label,status,unchanged,after.raw256.size()-before.raw256.size(),after.raw1024.size()-before.raw1024.size(),after.rossby.size()-before.rossby.size(),after.blocked-before.blocked);
  if(!rejected||!unchanged)violations++;else checks+=2;
 }
 static K lowLatitude(){
  for(int z=-117188;z<=117187;z+=128)
   if(ZonalForcing.backgroundAtModelZ(SEED,z*512.0+256.0).geographicLatitudeFraction()<=.12)return new K(0,z);
  throw new AssertionError("no legal low latitude");
 }
 public static void main(String[] args)throws Exception{
  var target=F.parents.iterator().next();var cell=F.cells.iterator().next();
  try(var o=chunkOwner()){
   ck(!F.cells.contains(OUTSIDE)&&!o.rossAllowed.contains(OUTSIDE)&&!o.planetAllowed.contains(OUTSIDE),"true outsider");
   ck(o.node256(cell).isPresent()&&o.node256(cell).isPresent(),"actual legal raw256");
   ck(o.planet(target).isPresent()&&o.ross(target).isPresent()&&o.wind(target,1,(q,v)->{}).isPresent(),"actual legal upstream stages");
   // Illegal input must not perturb even warm caches.
   rejected("active unplanned raw256",o,()->o.node256(OUTSIDE),false,false);
   rejected("active unplanned planet",o,()->o.planet(OUTSIDE),false,true);
   rejected("active unplanned rossby",o,()->o.ross(OUTSIDE),false,true);
   rejected("active unplanned wind",o,()->o.wind(OUTSIDE,1,(q,v)->{}),false,true);
   rejected("active wrong macro chunk",o,()->StageCombo115.macro(o,new Chunk(CH.wx()+16,CH.wz())),false,false);
   ck(o.node256(cell).isPresent(),"valid access after invalid");
   ck(StageCombo115.macro(o,CH).length()==64,"actual legal macro chunk");
   o.cap();
  }
  K eq=lowLatitude();
  try(var o=new StageCombo115.Owner(WORLD,Set.of(eq))){
   ck(o.ross(eq).orElseThrow()==0.0&&o.rossby.size()==1,"actual early low-latitude path");
   o.close();ck(!o.cacheStats().active()&&o.rossby.isEmpty(),"closed owner clears original storage");
   rejected("closed low-latitude Rossby",o,()->o.ross(eq),true,false);
  }
  try(var o=new StageCombo115.Owner(WORLD,Set.of(eq))){
   o.close();
   rejected("closed wind",o,()->o.wind(eq,1,(q,v)->{}),true,false);
  }
  try(var o=new StageCombo115.Owner(WORLD,Set.of(eq))){
   o.close();
   rejected("closed planet",o,()->o.planet(eq),true,false);
  }
  try(var o=chunkOwner()){
   o.close();
   rejected("closed raw256",o,()->o.node256(cell),true,false);
   rejected("closed cap",o,()->o.cap(),true,false);
   rejected("closed wrong macro chunk",o,()->StageCombo115.macro(o,new Chunk(CH.wx()+16,CH.wz())),true,false);
  }
  try(var o=new StageCombo115.Owner(WORLD,Set.of(EDGE))){
   ck(o.wind(EDGE,1,(q,v)->{}).isEmpty()&&o.blocked>0,"actual current remote edge remains unknown");
   ck(!o.planetary.containsKey(EDGE_REMOTE)&&!o.rossby.containsKey(EDGE_REMOTE),"unknown remote not published");
   o.close();
   rejected("closed remote planet",o,()->o.planet(EDGE_REMOTE),true,false);
   rejected("closed remote rossby",o,()->o.ross(EDGE_REMOTE),true,false);
  }
  System.out.printf("STAGE_OWNER_GATE checks=%d violations=%d%n",checks,violations);
  if(violations>0)throw new AssertionError("invalid lifecycle/scope "+violations+" times");
 }
}
