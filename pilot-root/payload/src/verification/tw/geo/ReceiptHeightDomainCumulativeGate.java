package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

public final class ReceiptHeightDomainCumulativeGate {
 static final WorldKey WORLD=new WorldKey("height-domain",6542668978087074185L,"overworld","A2c+B1+B2");
 static final Chunk CH=new Chunk(-18000,-13824);
 static final String STAGE="A2c-geographic-support";
 static int checks,violations;
 static void ck(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static NumericReceiptFixture uniform(Receipt base,double h){
  var values=new HashMap<K,Double>();for(K k:base.cells().keySet())values.put(k,h);
  // Keep the same height-domain test values after the independent local
  // land-fraction gate: recompute consistent synthetic parent fields with
  // the actual 4-cell reader. For nonfinite values keep healthy parents so
  // that raw256's domain validation, not a malformed ParentSupport, fails.
  var parents=base.parents();
  if(Double.isFinite(h)){
   var matching=new HashMap<K,ParentSupport>();
   var reader=new BudgetA2Consumer((x,z)->OptionalDouble.of(values.get(new K(x,z))));
   for(var e:parents.entrySet()){
    K p=e.getKey();
    matching.put(p,new ParentSupport(reader.landFrac512(p.x(),p.z()).orElseThrow(),e.getValue().planetary()));
   }
   parents=matching;
  }
  return new NumericReceiptFixture(WORLD,STAGE,CH,values,parents);
 }
 static int bad(List<BudgetExperiment114.Row> rows){
  int count=0;for(var r:rows)if(r.height().isEmpty()||r.smooth().isEmpty()||!Double.isFinite(r.height().getAsDouble())||!Double.isFinite(r.smooth().getAsDouble()))count++;
  return count;
 }
 static void reject(Receipt real,double h){
  try{
   var r=uniform(real,h);violations++;
   var rows=r.columns();
   System.out.printf("invalid H=%s ACCEPTED rows=%d nonfiniteRows=%d%n",Double.toHexString(h),rows.size(),bad(rows));
  }catch(IllegalArgumentException e){
   checks++;System.out.printf("invalid H=%s REJECTED %s%n",Double.toHexString(h),e.getMessage());
  }
 }
 static void accept(Receipt real,double h){
  var rows=uniform(real,h).columns();
  ck(rows.size()==256&&bad(rows)==0,"valid cap domain finite");
  // Full-width interpolation of uniform input is exactly uniform except
  // harmless final floating rounding, not a new height authority.
  for(var r:rows)ck(r.height().getAsDouble()==h&&Math.abs(r.smooth().getAsDouble()-h)<=Math.ulp(h)*2.0,"uniform legal height");
  System.out.printf("valid H=%s ACCEPTED rows=%d%n",Double.toHexString(h),rows.size());
 }
 public static void main(String[] args){
  Receipt real;
  try(var p=new Producer(WORLD,List.of(CH))){real=p.build(CH).orElseThrow();}
  var rows=BudgetExperiment114.consume(WORLD,CH,real);ck(rows.size()==256&&bad(rows)==0,"actual source finite");
  double observedMin=Collections.min(real.cells().values()),observedMax=Collections.max(real.cells().values());
  System.out.printf(Locale.ROOT,"actual raw256 range [%f,%f], count=%d%n",observedMin,observedMax,real.cells().size());
  ck(observedMin>=-56&&observedMax<=444,"actual capped range");
  // Current cap contains finite upper/lower asymptotes, including rounded endpoints.
  double low=NonVolcanicMacro.cap(-1e9),high=NonVolcanicMacro.cap(1e9);
  System.out.println("direct existing cap(-1e9)="+Double.toHexString(low)+" cap(1e9)="+Double.toHexString(high));
  ck(low>=-56&&high<=444,"existing cap's rounded limits");
  for(double h:new double[]{-56,Math.nextUp(-56.0),low,0,observedMin,observedMax,high,Math.nextDown(444.0),444})accept(real,h);
  for(double h:new double[]{Double.MAX_VALUE,-Double.MAX_VALUE,Math.nextDown(-56.0),Math.nextUp(444.0),Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})reject(real,h);
  try(var p=new Producer(WORLD,List.of(CH))){p.syntheticMissing=real.cells().keySet().iterator().next();ck(p.build(CH).isEmpty()&&!p.cacheStats().active()&&p.cells.isEmpty(),"UNKNOWN remains unsealed");}
  System.out.printf("HEIGHT_DOMAIN_GATE checks=%d violations=%d%n",checks,violations);
  if(violations>0)throw new AssertionError("reproduced out-of-domain height acceptance "+violations);
 }
}
