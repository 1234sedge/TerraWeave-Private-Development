package tw.geo;
import tw.core.WorldKey;
import java.nio.file.*;
import java.util.*;
import static tw.geo.PlateGeometry.Scratch;
public class ExteriorBaseline{
 static String hx(double h){return Double.toHexString(h);}
 public static void main(String[] args)throws Exception{
  var rows=Files.readAllLines(Path.of(args[0]));var seen=new HashSet<String>();var o=new HashMap<Long,Scratch>();
  System.out.println("seed\tox\toz\tcorner\tdx\tdz\txModel\tzModel\toldFull\toldGuard\toldCappedGuard");
  for(String r:rows){
   var a=r.split("\t");if(!a[0].equals("NODE"))continue;
   long seed=Long.parseLong(a[1]);if(seed!=42&&seed!=6542668978087074185L)continue;
   double x=Double.parseDouble(a[9]),z=Double.parseDouble(a[10]);if(Math.max(Math.abs(x),Math.abs(z))<=60_000_000)continue;
   if(!seen.add(seed+":"+x+":"+z))continue;
   int ox=Integer.parseInt(a[2]),oz=Integer.parseInt(a[3]),c=Integer.parseInt(a[4]),dx=Integer.parseInt(a[7])-Integer.parseInt(a[5]),dz=Integer.parseInt(a[8])-Integer.parseInt(a[6]);
   var world=new WorldKey("09-public-macro-map",seed,"overworld","reference");var scratch=o.computeIfAbsent(seed,Scratch::new);
   double old=MacroGrid4.planetaryNode(world,ox,oz,c,dx,dz,scratch).orElseThrow();double guard=NonVolcanicMacro.guardedCenterModel(world,x,z,new Scratch(seed)).orElseThrow();
   if(Double.doubleToRawLongBits(old)!=Double.doubleToRawLongBits(Double.parseDouble(a[11])))throw new AssertionError("old full frozen");
   System.out.println(seed+"\t"+ox+"\t"+oz+"\t"+c+"\t"+dx+"\t"+dz+"\t"+hx(x)+"\t"+hx(z)+"\t"+hx(old)+"\t"+hx(guard)+"\t"+hx(NonVolcanicMacro.cap(guard)));
  }
 }
}
