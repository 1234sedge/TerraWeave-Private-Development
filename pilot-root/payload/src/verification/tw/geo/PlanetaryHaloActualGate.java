package tw.geo;
import java.nio.file.*;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;
/** Actual nodes derived only from valid planetary parent/corner/stencil.
 * No direct arbitrary expanded climate query. */
public final class PlanetaryHaloActualGate{
 static int checks;
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static double d(String[] a,int i){return Double.parseDouble(a[i]);}
 static int i(String[] a,int j){return Integer.parseInt(a[j]);}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 static void bad(Runnable f){try{f.run();throw new AssertionError("invalid accepted");}catch(IllegalArgumentException good){checks++;}}
 record Parent(long seed,int x,int z){}
 record CornerKey(Parent p,int corner){}
 record NodeKey(long seed,int x,int z){}
 static class Sum{double l,e,d,w;int count;}
 static double land(double h){double t=(h-60.0)/6.0;t=t<0.0?0.0:t>1.0?1.0:t;return t*t*(3.0-2.0*t);}
 static ClimateTerrainSupport newOwner(long seed,String id){return new ClimateTerrainSupport(new WorldKey(id,seed,"overworld","actual old source"));}
 static OptionalDouble node(String[] a,ClimateTerrainSupport s){
  int ox=i(a,2),oz=i(a,3),corner=i(a,4),ix=i(a,5),iz=i(a,6),cx=i(a,7),cz=i(a,8);
  var f=PlanetaryBlend.footprint(ox,oz);
  ck(ix==f.ix()+(corner&1)&&iz==f.iz()+(corner>>1),"old corner identity");
  bit(cx*1024.0+512,d(a,9),"old node x");bit(cz*1024.0+512,d(a,10),"old node z");
  return MacroGrid4.planetaryNode(s.world,ox,oz,corner,cx-ix,cz-iz,s.scratch);
 }
 static double checkNode(String[] a,ClimateTerrainSupport s){
  double h=node(a,s).orElseThrow();bit(h,d(a,11),"actual full macro source");
  bit(land(h),d(a,13),"land derived");bit(Math.max(0,h-63),d(a,14),"elevation");bit(Math.max(0,63-h),d(a,15),"depth");
  int dx=i(a,7)-i(a,5),dz=i(a,8)-i(a,6);bit(Math.exp((double)(-dx*dx-dz*dz)/1.875),d(a,12),"legacy gaussian weight");
  return h;
 }
 public static void main(String[] args)throws Exception{
  var lines=Files.readAllLines(Path.of(args[0]));var owners=new HashMap<Long,ClimateTerrainSupport>();
  var sums=new HashMap<CornerKey,Sum>();var corners=new HashMap<Parent,List<PlanetaryBlend.Corner>>();
  var exterior=new ArrayList<String[]>();var unique=new LinkedHashMap<NodeKey,String[]>();double maxOutside=0;int nodes=0,cornerCount=0,parents=0;
  for(String ln:lines){
   var a=ln.split("\t");long seed=Long.parseLong(a[1]);var p=new Parent(seed,i(a,2),i(a,3));var s=owners.computeIfAbsent(seed,k->newOwner(k,"planetary-main"));
   switch(a[0]){
    case "NODE" -> {
      double h=checkNode(a,s),w=d(a,12);
      var sum=sums.computeIfAbsent(new CornerKey(p,i(a,4)),k->new Sum());
      sum.l+=w*land(h);sum.e+=w*Math.max(0,h-63);sum.d+=w*Math.max(0,63-h);sum.w+=w;sum.count++;
      double overshoot=Math.max(Math.abs(d(a,9)),Math.abs(d(a,10)))-60_000_000;
      if(overshoot>0){exterior.add(a);unique.putIfAbsent(new NodeKey(seed,i(a,7),i(a,8)),a);maxOutside=Math.max(maxOutside,overshoot);}
      nodes++;
    }
    case "CORNER" -> {
      var sum=sums.get(new CornerKey(p,i(a,4)));ck(sum.count==21,"exact support count");
      var v=new PlanetaryBlend.Triple(sum.l/sum.w,sum.e/sum.w,sum.d/sum.w);
      bit(v.land(),d(a,7),"corner gaussian land");bit(v.elevation(),d(a,8),"corner gaussian elev");bit(v.depth(),d(a,9),"corner gaussian depth");
      var c=corners.computeIfAbsent(p,k->new ArrayList<>());ck(c.size()==i(a,4),"corner order");
      c.add(new PlanetaryBlend.Corner(s.world,i(a,5),i(a,6),Optional.of(v)));cornerCount++;
    }
    case "PARENT" -> {
      var c=corners.get(p);var v=PlanetaryBlend.blend(s.world,p.x,p.z,c).orElseThrow();
      bit(v.land(),d(a,9),"parent land");bit(v.elevation(),d(a,10),"parent elev");bit(v.depth(),d(a,11),"parent depth");
      var missing=new ArrayList<>(c);var first=missing.get(0);missing.set(0,new PlanetaryBlend.Corner(s.world,first.ix(),first.iz(),Optional.empty()));ck(PlanetaryBlend.blend(s.world,p.x,p.z,missing).isEmpty(),"unknown parent not renormalized");
      parents++;
    }
    default -> throw new AssertionError("bad row");
   }
  }
  ck(parents==36&&cornerCount==144&&nodes==3024&&exterior.size()==504&&unique.size()==192&&maxOutside==2816,"frozen actual coverage");
  Collections.reverse(exterior);for(var a:exterior)checkNode(a,owners.get(Long.parseLong(a[1])));
  // New cold owner per distinct exterior source; unchanged scalar shared
  // authority. Distinguish full macro from guarded uncapped scalar where
  // actual values differ, without claiming individual volcano/cap attribution.
  int guardedDifferent=0,extended=0;
  for(var ent:unique.entrySet()){
   var a=ent.getValue();var k=ent.getKey();var cold=newOwner(k.seed,"cold-distinct");double h=checkNode(a,cold);
   var guard=NonVolcanicMacro.guardedCenterModel(cold.world,d(a,9),d(a,10),new Scratch(k.seed));
   if(guard.isPresent()&&Double.doubleToRawLongBits(h)!=Double.doubleToRawLongBits(guard.getAsDouble()))guardedDifferent++;
   if(Math.max(Math.abs(d(a,9)),Math.abs(d(a,10)))-60_000_000>1792){
    extended++;bad(()->MacroGrid4.climateNode(cold.world,k.x,k.z,1024,cold.scratch));
   }
  }
  ck(extended>0&&guardedDifferent>0,"requires wider typed planetary and complete macro, not guarded center");
  for(var s:owners.values()){
   bad(()->new Point(Math.nextUp(30_000_000.0),0));
   bad(()->MacroGrid4.planetaryNode(s.world,117188,0,0,0,0,s.scratch));
   bad(()->MacroGrid4.planetaryNode(s.world,-117189,0,0,0,0,s.scratch));
   bad(()->MacroGrid4.planetaryNode(s.world,0,0,4,0,0,s.scratch));
   bad(()->MacroGrid4.planetaryNode(s.world,0,0,-1,0,0,s.scratch));
   bad(()->MacroGrid4.planetaryNode(s.world,0,0,0,2,2,s.scratch));
   bad(()->MacroGrid4.planetaryNode(s.world,0,0,0,Integer.MAX_VALUE,0,s.scratch));
   bad(()->MacroGrid4.planetaryNode(new WorldKey("wrong",s.world.seed()+1,"overworld","actual old source"),0,0,0,0,0,s.scratch));
   bad(()->MacroHeight.climateNodeY(s.world,null,s.scratch));
  }
  // Deliberate source fault injection, at a real wider-than-A2 point only.
  // This is synthetic missing motion, not an observation of naturally missing.
  int unknown=0;
  for(var a:exterior){
   if(Math.max(Math.abs(d(a,9)),Math.abs(d(a,10)))-60_000_000<=1792)continue;
   long seed=Long.parseLong(a[1]);var s=newOwner(seed,"missing-motion");
   var f=influenceFrame(s.scratch,d(a,9),d(a,10));
   for(var p:f.background().candidates())s.scratch.motions.put(p.plate(),new PlateMotion.Record(p.plate(),false,false,Double.NaN,Double.NaN,Double.NaN));
   var v=node(a,s);if(v.isPresent())continue;
   ck(s.scratch.macroGrid!=null,"real attempted planetary node");
   for(boolean valid:s.scratch.macroGrid.valid)ck(!valid,"missing planetary not cached");
   s.scratch.motions.clear();checkNode(a,s);unknown++;break;
  }
  ck(unknown==1,"synthetic wider than A2 unknown/recovery");
  System.out.println("PASS planetary full macro support 36/144/3024 exterior="+exterior.size()+" unique="+unique.size()+" max="+maxOutside+" widerA2Unique="+extended+" guardedDifferent="+guardedDifferent+" syntheticUnknown="+unknown+" checks="+checks);
 }
}
