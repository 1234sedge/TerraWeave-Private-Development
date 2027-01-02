package tw.geo;
import static tw.geo.PlateGeometry.Scratch;
import tw.core.*;
public class ExteriorPositiveSearch {
 static int changed,cleanCap,missing,recovered;
 static double c(int o,int c,int dx){return ((int)Math.floor(o*.5-.25)+c+dx)*1024.0+512;}
 public static void main(String[] arg){
  // Fixed preregistered 16 per seed: valid ±X exterior, varied Z. No adaptive search.
  System.out.println("seed\tox\toz\txModel\tzModel\toldGuard\tnewGuard\toldFull\tnewFull\toldCappedGuard\tnewCappedGuard");
  for(long seed:new long[]{6542668978087074185L,42})for(int sign:new int[]{-1,1})for(int oz:new int[]{-2048,-1024,-512,-256,256,512,1024,2048}){
   int ox=sign==1?117187:-117188,corner=sign==1?1:0,dx=2*sign,dz=0;
   double x=c(ox,corner&1,dx),z=c(oz,corner>>1,dz);if(Math.abs(x)<=60_000_000)throw new AssertionError("not exterior");
   var a=new WorldKey("09-public-macro-map",seed,"overworld","reference");var b=HillResearchRule.candidateWorld(a);
   double ag=NonVolcanicMacro.guardedCenterModel(a,x,z,new Scratch(seed)).orElseThrow(),bg=NonVolcanicMacro.guardedCenterModel(b,x,z,new Scratch(seed)).orElseThrow();
   double ar=MacroGrid4.planetaryNode(a,ox,oz,corner,dx,dz,new Scratch(seed)).orElseThrow(),br=MacroGrid4.planetaryNode(b,ox,oz,corner,dx,dz,new Scratch(seed)).orElseThrow();
   if(ag!=bg){
    changed++;
    if(ar==NonVolcanicMacro.cap(ag)){if(br!=NonVolcanicMacro.cap(bg))throw new AssertionError("full exterior no-volcanic inconsistent new guard");cleanCap++;}
    var memo=new Scratch(seed);double m1=MacroGrid4.planetaryNode(b,ox,oz,corner,dx,dz,memo).orElseThrow(),m2=MacroGrid4.planetaryNode(b,ox,oz,corner,dx,dz,memo).orElseThrow();if(m1!=br||m2!=br)throw new AssertionError("cache replay");
    if(missing==0){
     var poisoned=new Scratch(seed);var f=PlateGeometry.influenceFrame(poisoned,x,z);
     for(var g:f.background().candidates())poisoned.motions.put(g.plate(),new PlateMotion.Record(g.plate(),false,false,Double.NaN,Double.NaN,Double.NaN));
     var unknown=MacroGrid4.planetaryNode(b,ox,oz,corner,dx,dz,poisoned);
     if(unknown.isEmpty()){
      for(boolean valid:poisoned.macroGrid.valid)if(valid)throw new AssertionError("unknown retained");
      missing++;poisoned.motions.clear();if(MacroGrid4.planetaryNode(b,ox,oz,corner,dx,dz,poisoned).orElseThrow()!=br)throw new AssertionError("missing recovery");recovered++;
     }
    }
   }
   try{new TectonicContext.Point(x*.5,z*.5);throw new AssertionError("public exterior accepted");}catch(IllegalArgumentException expected){}
   System.out.printf("%d\t%d\t%d\t%a\t%a\t%a\t%a\t%a\t%a\t%a\t%a%n",seed,ox,oz,x,z,ag,bg,ar,br,NonVolcanicMacro.cap(ag),NonVolcanicMacro.cap(bg));
  }
  if(changed==0||cleanCap==0||missing!=1||recovered!=1)throw new AssertionError("insufficient active exterior/missing coverage");
  System.out.printf("PASS changed=%d cleanCap=%d missing=%d recovered=%d%n",changed,cleanCap,missing,recovered);
 }
}
