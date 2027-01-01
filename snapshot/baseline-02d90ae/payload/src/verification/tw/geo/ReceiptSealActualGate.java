package tw.geo;
import java.util.*;
import java.util.function.Supplier;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

public final class ReceiptSealActualGate {
 private static final long SEED=6542668978087074185L;
 private static final WorldKey WORLD=new WorldKey("seal",SEED,"overworld","A2c+B1+B2");
 private static final Chunk CH=new Chunk(-18000,-13824);
 private static final String STAGE="A2c-geographic-support";
 private static int checked,violations;
 private static void ck(boolean b,String s){if(!b)throw new AssertionError(s);checked++;}
 static int nonfinite(List<BudgetExperiment114.Row> rows){
  int n=0;for(var r:rows)if(r.height().isEmpty()||r.smooth().isEmpty()||!Double.isFinite(r.height().getAsDouble())||!Double.isFinite(r.smooth().getAsDouble()))n++;
  return n;
 }
 static int badParents(List<BudgetExperiment114.Row> rows){
  int n=0;for(var r:rows)for(var p:r.parents())if(!Double.isFinite(p.landFrac())||p.landFrac()<0||p.landFrac()>1||p.planetary()==null)n++;
  return n;
 }
 static <K,V> Map<K,V> with(Map<K,V> old,K k,V value){var m=new HashMap<>(old);m.put(k,value);return m;}
 static <K,V> Map<K,V> without(Map<K,V> old,K k){var m=new HashMap<>(old);m.remove(k);return m;}
 static void rejection(String name,Supplier<NumericReceiptFixture> create){
  NumericReceiptFixture r;
  try{r=create.get();}catch(IllegalArgumentException good){
   checked++;System.out.println(name+" REJECTED at construction");return;
  }
  violations++;System.out.println(name+" ACCEPTED at construction");
  try{
   var rows=r.columns();
   System.out.printf("%s consumption rows=%d nonfiniteRows=%d invalidParentReferences=%d%n",name,rows.size(),nonfinite(rows),badParents(rows));
  }catch(RuntimeException e){System.out.println(name+" late failure "+e.getClass().getSimpleName()+": "+e.getMessage());}
 }
 public static void main(String[] args){
  Receipt real;
  try(var p=new Producer(WORLD,List.of(CH))){real=p.build(CH).orElseThrow();}
  var f=new Footprint(CH);
  ck(real.cells().keySet().equals(f.cells)&&real.parents().keySet().equals(f.parents),"exact actual footprint");
  var before=BudgetExperiment114.consume(WORLD,CH,real);
  ck(before.size()==256&&nonfinite(before)==0&&badParents(before)==0,"healthy actual immutable receipt");
  K sample=bilinear(CH.wx()*2.0,CH.wz()*2.0,256).getFirst(),extra=new K(0,0),parent=f.parents.iterator().next();
  ck(real.cells().containsKey(sample)&&!f.cells.contains(extra)&&!f.parents.contains(extra),"actual changed cell and outside witness");
  var good=real.parents().get(parent);
  rejection("raw256 NaN",()->new NumericReceiptFixture(WORLD,STAGE,CH,with(real.cells(),sample,Double.NaN),real.parents()));
  rejection("raw256 +Infinity",()->new NumericReceiptFixture(WORLD,STAGE,CH,with(real.cells(),sample,Double.POSITIVE_INFINITY),real.parents()));
  rejection("raw256 -Infinity",()->new NumericReceiptFixture(WORLD,STAGE,CH,with(real.cells(),sample,Double.NEGATIVE_INFINITY),real.parents()));
  rejection("missing cell",()->new NumericReceiptFixture(WORLD,STAGE,CH,without(real.cells(),sample),real.parents()));
  rejection("extra cell",()->new NumericReceiptFixture(WORLD,STAGE,CH,with(real.cells(),extra,80.0),real.parents()));
  rejection("missing parent",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),without(real.parents(),parent)));
  rejection("extra parent",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),with(real.parents(),extra,good)));
  rejection("landFrac NaN",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),with(real.parents(),parent,new ParentSupport(Double.NaN,good.planetary()))));
  rejection("landFrac +Infinity",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),with(real.parents(),parent,new ParentSupport(Double.POSITIVE_INFINITY,good.planetary()))));
  rejection("landFrac >1",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),with(real.parents(),parent,new ParentSupport(2.0,good.planetary()))));
  rejection("landFrac <0",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),with(real.parents(),parent,new ParentSupport(-0.25,good.planetary()))));
  rejection("missing planetary triple",()->new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),with(real.parents(),parent,new ParentSupport(good.landFrac(),null))));
  rejection("null world",()->new NumericReceiptFixture(null,STAGE,CH,real.cells(),real.parents()));
  rejection("null chunk",()->new NumericReceiptFixture(WORLD,STAGE,null,real.cells(),real.parents()));
  rejection("wrong stage",()->new NumericReceiptFixture(WORLD,"other-stage",CH,real.cells(),real.parents()));
  rejection("null stage",()->new NumericReceiptFixture(WORLD,null,CH,real.cells(),real.parents()));
  for(var foreign:List.of(new WorldKey("other",SEED,"overworld","A2c+B1+B2"),new WorldKey("seal",SEED,"other","A2c+B1+B2"),new WorldKey("seal",SEED,"overworld","other-rules"),new WorldKey("seal",SEED+1,"overworld","A2c+B1+B2"))){
   try{BudgetExperiment114.consume(foreign,CH,real);throw new AssertionError("foreign world receipt consumed");}catch(IllegalArgumentException goodError){checked++;}
  }
  try{BudgetExperiment114.consume(WORLD,new Chunk(CH.wx()+16,CH.wz()),real);throw new AssertionError("foreign chunk consumed");}catch(IllegalArgumentException goodError){checked++;}
  var plausible=with(real.cells(),sample,real.cells().get(sample)+10.0);
  var crafted=new NumericReceiptFixture(WORLD,STAGE,CH,plausible,real.parents());
  var changed=crafted.columns();
  ck(!changed.equals(before)&&nonfinite(changed)==0,"finite same-key changed value deliberately not a provenance cryptosystem");
  System.out.println("finite same-key scalar accepted only by private numeric fixture; publication cannot take it");
  plausible.put(sample,Double.NaN);
  ck(crafted.columns().equals(changed),"copied immutable source map");
  ck(BudgetExperiment114.consume(WORLD,CH,real).equals(before),"legitimate repeat unchanged");
  try(var p=new Producer(WORLD,List.of(CH))){
   p.syntheticMissing=sample;
   ck(p.build(CH).isEmpty()&&!p.cacheStats().active()&&p.cells.isEmpty()&&p.nodes.isEmpty(),"real footprint synthetic UNKNOWN never settles");
  }
  System.out.printf("RECEIPT_SEAL_GATE checks=%d violations=%d%n",checked,violations);
  if(violations>0)throw new AssertionError("receipt accepted invalid source input "+violations+" times");
 }
}
