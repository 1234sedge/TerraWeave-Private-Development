package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

/** Prior synthetic contexts are kept as numeric assertions, never as authority. */
record NumericReceiptFixture(WorldKey world,String stage,Chunk chunk,Map<K,Double> cells,Map<K,ParentSupport> parents) {
 NumericReceiptFixture {
  cells=Map.copyOf(cells);parents=Map.copyOf(parents);
  validateNumericReceipt(world,stage,chunk,cells,parents);
 }
 ParentSupport parent(K p){return parents.get(p);}
 List<BudgetExperiment114.Row> columns(){
  var a=new BudgetA2Consumer((x,z)->{Double h=cells.get(new K(x,z));return h==null?OptionalDouble.empty():OptionalDouble.of(h);});
  var out=new ArrayList<BudgetExperiment114.Row>(256);
  for(int z=chunk.wz();z<chunk.wz()+16;z++)for(int x=chunk.wx();x<chunk.wx()+16;x++){
   var p=bilinear(2.0*x,2.0*z,512).stream().map(parents::get).toList();
   out.add(new BudgetExperiment114.Row(a.heightBilinear(2.0*x,2.0*z),a.smoothedHeight(2.0*x,2.0*z),p));
  }
  return out;
 }
}
