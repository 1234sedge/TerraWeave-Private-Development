package tw.geo;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.Scratch;
import static tw.geo.TectonicContext.Point;
public final class MacroInputGate{
 static int rejected=0,accepted=0,other=0;
 static void test(String name,Runnable r){try{r.run();accepted++;System.out.println("RETURNED "+name);}catch(IllegalArgumentException e){rejected++;System.out.println("REJECTED "+name);}catch(RuntimeException e){other++;System.out.println("OTHER "+name+" "+e.getClass().getSimpleName());}}
 public static void main(String[] args){
  var k=new WorldKey("input",42,"overworld","test");var w=new Scratch(42);var p=new Point(0,0);
  test("point model mismatch",()->MacroGrid4.sample(k,p,2,0,w));
  test("point NaN",()->MacroGrid4.sample(k,p,Double.NaN,0,w));
  test("AABB extreme",()->VolcanoBounds.overlaps(k,w,Double.MAX_VALUE,Double.MAX_VALUE,0,0));
  test("AABB nextUp",()->VolcanoBounds.overlaps(k,w,Math.nextUp(60_000_000),Math.nextUp(60_000_000),0,0));
  test("AABB reverse",()->VolcanoBounds.overlaps(k,w,1,0,0,0));
  if(args[0].equals("red")?(accepted!=3||rejected!=1||other!=1):(accepted!=0||rejected!=5||other!=0))throw new AssertionError("actual domain coverage "+accepted+"/"+rejected);
  System.out.printf("PASS %s accepted=%d rejected=%d%n",args[0],accepted,rejected);
 }
}
