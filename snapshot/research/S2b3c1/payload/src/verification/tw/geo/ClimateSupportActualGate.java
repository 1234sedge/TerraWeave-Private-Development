package tw.geo;
import java.nio.file.*;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Existing original actual72 and 756 stencil source comparisons.
 * No candidate weather/hydrology generation. */
public final class ClimateSupportActualGate{
 static int checks;
 static double d(String[] a,int i){return Double.parseDouble(a[i]);}
 static int i(String[] a,int col){return Integer.parseInt(a[col]);}
 static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 static void bad(Runnable f){try{f.run();throw new AssertionError("invalid accepted");}catch(IllegalArgumentException expected){checks++;}}
 static void row(String[] a,ClimateTerrainSupport s){
  switch(a[0]){
  case "SUPPORT","CONTROL512","EDGE512" -> {
    int x=i(a,2),z=i(a,3);int cx=x*2,cz=z*2;
    bit(s.cell256(cx,cz).orElseThrow(),d(a,4),"h00");bit(s.cell256(cx+1,cz).orElseThrow(),d(a,5),"h10");
    bit(s.cell256(cx,cz+1).orElseThrow(),d(a,6),"h01");bit(s.cell256(cx+1,cz+1).orElseThrow(),d(a,7),"h11");
    bit(s.landFrac512(x,z).orElseThrow(),d(a,8),"old landFrac512");
    if(a[0].equals("SUPPORT")){
     var p=s.cell1024(x,z).orElseThrow();bit(p.h(),d(a,9),"macro h");bit(p.land(),d(a,10),"land centre");bit(p.elevation(),d(a,11),"elev centre");bit(p.depth(),d(a,12),"depth centre");
     var g=s.smooth1024(x,z).orElseThrow();bit(g.land(),d(a,13),"gaussian land");bit(g.elevation(),d(a,14),"gaussian elev");bit(g.depth(),d(a,15),"gaussian depth");
    }
  }
  case "STENCIL" -> {
   int x=i(a,5),z=i(a,6);var n=s.cell1024(x,z).orElseThrow();
   bit(x*1024.0+512,d(a,7),"model x exact");bit(z*1024.0+512,d(a,8),"model z exact");
   bit(n.h(),d(a,9),"actual original full macro stencil");bit(n.land(),d(a,11),"actual land");bit(n.elevation(),d(a,12),"actual elev");bit(n.depth(),d(a,13),"actual depth");
   int dx=x-i(a,3),dz=z-i(a,4);bit(Math.exp((double)(-dx*dx-dz*dz)/1.875),d(a,10),"Gaussian weight");
  }
  case "CONTROL1024","EDGE1024" -> {
   var g=s.smooth1024(i(a,2),i(a,3)).orElseThrow();bit(g.land(),d(a,4),"old gaussian land");bit(g.elevation(),d(a,5),"old gaussian elev");bit(g.depth(),d(a,6),"old gaussian depth");
  }
  case "EDGE_QUERY" -> {
   double x=d(a,2),z=d(a,3);bit(s.heightBilinear(x,z).orElseThrow(),d(a,4),"public climate bilinear");bit(s.smoothedHeight(x,z).orElseThrow(),d(a,5),"public old smoothed");
   int cx=i(a,6),cz=i(a,7);bit(s.cell256(cx,cz).orElseThrow(),d(a,8),"public query h00");bit(s.cell256(cx+1,cz).orElseThrow(),d(a,9),"public query h10");bit(s.cell256(cx,cz+1).orElseThrow(),d(a,10),"public query h01");bit(s.cell256(cx+1,cz+1).orElseThrow(),d(a,11),"public query h11");
  }
  default -> throw new AssertionError("unknown row "+a[0]);
  }
 }
 public static void main(String[] args)throws Exception{
  var rows=Files.readAllLines(Path.of(args[0]));var owners=new HashMap<Long,ClimateTerrainSupport>();var counts=new HashMap<String,Integer>();int outside=0;var exterior=new ArrayList<String>();
  for(String line:rows){var a=line.split("\t");if(a[0].equals("LAT"))continue;long seed=Long.parseLong(a[1]);var s=owners.computeIfAbsent(seed,k->new ClimateTerrainSupport(new WorldKey("climateA2",k,"overworld","old-reference")));row(a,s);counts.merge(a[0],1,Integer::sum);
   if(a[0].equals("STENCIL")&&(Math.abs(d(a,7))>60_000_000||Math.abs(d(a,8))>60_000_000)){outside++;exterior.add(line);}
  }
  ck(outside==96&&counts.equals(Map.of("SUPPORT",24,"CONTROL512",24,"CONTROL1024",24,"STENCIL",756,"EDGE512",12,"EDGE1024",12,"EDGE_QUERY",24)),"fixed72+756 coverage");
  // Revisit exterior sources in reverse with warm owner and cold separate
  // complete owner identity. Public coordinate contract remains unchanged.
  Collections.reverse(exterior);for(String line:exterior){
   var a=line.split("\t");long seed=Long.parseLong(a[1]);row(a,owners.get(seed));
   var cold=new ClimateTerrainSupport(new WorldKey("climateA2-cold",seed,"other","reference"));row(a,cold);
  }
  for(var s:owners.values()){
    bad(()->new Point(Math.nextUp(30_000_000.0),0));bad(()->s.heightBilinear(Math.nextUp(60_000_000.0),0));
    bad(()->s.smoothedHeight(Double.NaN,0));bad(()->s.cell1024(58596,0));bad(()->s.smooth1024(58594,0));bad(()->s.landFrac512(117188,0));
    bad(()->MacroGrid4.climateNode(s.world,0,0,4,s.scratch));
    bad(()->MacroGrid4.climateNode(new WorldKey("wrong",s.world.seed()+1,"overworld","reference"),0,0,256,s.scratch));
    bad(()->VolcanicRelief.hotspots(s.world,s.scratch,60_000_128,128));bad(()->VolcanicCore.correction(s.world,s.scratch,60_000_128,128,0));
  }
  // Deliberate synthetic invalidation of a genuine exterior source's motion
  // record proves unresolved isn't cached. Do not assert natural unknowns.
  int unknown=0;
  for(String line:exterior){
    var a=line.split("\t");long seed=Long.parseLong(a[1]);var s=new ClimateTerrainSupport(new WorldKey("unknown-negative",seed,"overworld","reference"));
    var f=influenceFrame(s.scratch,d(a,7),d(a,8));
    for(var p:f.background().candidates())s.scratch.motions.put(p.plate(),new PlateMotion.Record(p.plate(),false,false,Double.NaN,Double.NaN,Double.NaN));
    var v=s.cell1024(i(a,5),i(a,6));
    if(v.isPresent())continue;
    ck(s.scratch.macroGrid!=null,"attempted real node");
    for(boolean valid:s.scratch.macroGrid.valid)ck(!valid,"unknown was not cached");
    s.scratch.motions.clear();row(a,s);unknown++;break;
  }
  ck(unknown==1,"synthetic unresolved exterior witness");
  System.out.println("PASS climate support exact old 72+756, exterior="+outside+" public="+(756-outside)+" syntheticUnknownRecovery="+unknown+" checks="+checks);
 }
}
