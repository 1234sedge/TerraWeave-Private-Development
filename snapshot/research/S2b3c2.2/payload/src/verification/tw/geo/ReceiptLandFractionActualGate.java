package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

public final class ReceiptLandFractionActualGate {
 static final WorldKey WORLD=new WorldKey("landfrac",6542668978087074185L,"overworld","A2c+B1+B2");
 static final String STAGE="A2c-geographic-support";
 static final Chunk CH=new Chunk(-18000,-13824);
 static int checks,violations;
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static <K,V> Map<K,V> with(Map<K,V> old,K k,V v){var out=new HashMap<>(old);out.put(k,v);return out;}
 static Map<K,Double> uniform(Receipt r,double h){var out=new HashMap<K,Double>();for(K k:r.cells().keySet())out.put(k,h);return out;}
 static double local(Map<K,Double> cells,K p){
  return new BudgetA2Consumer((x,z)->{var h=cells.get(new K(x,z));return h==null?OptionalDouble.empty():OptionalDouble.of(h);}).landFrac512(p.x(),p.z()).orElseThrow();
 }
 static Map<K,ParentSupport> derived(Receipt r,Map<K,Double> cells){
  var out=new HashMap<K,ParentSupport>();for(var ent:r.parents().entrySet())out.put(ent.getKey(),new ParentSupport(local(cells,ent.getKey()),ent.getValue().planetary()));return out;
 }
 static void valid(Receipt r,Map<K,Double> cells,String name){
  var parents=derived(r,cells);var input=new NumericReceiptFixture(WORLD,STAGE,CH,cells,parents);
  var rows=input.columns();ck(rows.size()==256,"complete "+name);
  for(var p:parents.keySet()){
   double v=local(cells,p);ck(Double.doubleToRawLongBits(input.parent(p).landFrac())==Double.doubleToRawLongBits(v),"exact derived local fraction");
  }
  System.out.printf("valid %s ACCEPTED rows=%d parents=%s%n",name,rows.size(),parents.values().stream().map(ParentSupport::landFrac).sorted().toList());
 }
 static void bad(String name,Map<K,Double> cells,Map<K,ParentSupport> parents){
  try{
   var input=new NumericReceiptFixture(WORLD,STAGE,CH,cells,parents);violations++;
   var rows=input.columns();int mismatches=0;
   for(var ent:parents.entrySet())if(Double.doubleToRawLongBits(local(cells,ent.getKey()))!=Double.doubleToRawLongBits(ent.getValue().landFrac()))mismatches++;
   System.out.printf("invalid %s ACCEPTED rows=%d inconsistentParents=%d%n",name,rows.size(),mismatches);
  }catch(IllegalArgumentException e){checks++;System.out.println("invalid "+name+" REJECTED "+e.getMessage());}
 }
 public static void main(String[] args){
  Receipt real;
  try(var p=new Producer(WORLD,List.of(CH))){real=p.build(CH).orElseThrow();}
  valid(real,real.cells(),"actual");
  for(double h:new double[]{-56.0,40.0,60.0,63.0,66.0,80.0,444.0})valid(real,uniform(real,h),"uniform H="+h);
  var mixed=new HashMap<K,Double>();int i=0;
  for(var k:real.cells().keySet().stream().sorted(Comparator.comparingInt(K::x).thenComparingInt(K::z)).toList())mixed.put(k,new double[]{59.0,60.0,61.0,62.0,63.0,64.0,65.0,66.0}[i++%8]);
  valid(real,mixed,"transition");
  var all40=uniform(real,40.0);var all80=uniform(real,80.0);
  var allLand=new HashMap<K,ParentSupport>();var allSea=new HashMap<K,ParentSupport>();
  for(var ent:real.parents().entrySet()){allLand.put(ent.getKey(),new ParentSupport(1.0,ent.getValue().planetary()));allSea.put(ent.getKey(),new ParentSupport(0.0,ent.getValue().planetary()));}
  bad("all40 but land=1",all40,allLand);bad("all80 but land=0",all80,allSea);
  var parents=derived(real,mixed);var key=parents.keySet().iterator().next();var p=parents.get(key);
  double off=p.landFrac()<1.0?Math.nextUp(p.landFrac()):Math.nextDown(p.landFrac());
  bad("transition parent one ULP stale",mixed,with(parents,key,new ParentSupport(off,p.planetary())));
  // A plausible replaced value and its correctly recomputed local fraction
  // are acceptable as trusted input, not proof of original terrain provenance.
  K sample=bilinear(CH.wx()*2.0,CH.wz()*2.0,256).getFirst();
  var plausible=with(real.cells(),sample,real.cells().get(sample)+10.0);
  valid(real,plausible,"same-key changed but internally consistent");
  ck(!new NumericReceiptFixture(WORLD,STAGE,CH,plausible,derived(real,plausible)).columns().equals(BudgetExperiment114.consume(WORLD,CH,real)),"mathematically consistent different value not provenance");
  try(var q=new Producer(WORLD,List.of(CH))){q.syntheticMissing=sample;ck(q.build(CH).isEmpty()&&!q.cacheStats().active()&&q.cells.isEmpty(),"UNKNOWN remains unsealed");}
  System.out.printf("LAND_FRACTION_GATE checks=%d violations=%d%n",checks,violations);
  if(violations>0)throw new AssertionError("accepted inconsistent local geography "+violations);
 }
}
