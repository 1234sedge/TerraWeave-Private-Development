package tw.geo;
import java.nio.file.*;import java.util.*;import java.security.MessageDigest;
import tw.core.WorldKey;import static tw.geo.PlateGeometry.*;import static tw.geo.TectonicContext.Point;
public class VisibleVolcanicGate{
 static int checks;static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static double d(String[] t,int i){return Double.parseDouble(t[i]);}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 static void checkFile(Path f,String hash,int n)throws Exception{ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f))).equals(hash),"native SHA");ck(Files.readAllLines(f).size()==n+1,"count");}
 public static void main(String[] args)throws Exception{
  var f=Path.of(args[0]);checkFile(f,"f44728ccd784f73bd72975a3058824bce3dd8dce64424fd1c2d7089cf8516ba4",78);
  var owners=new HashMap<Long,Scratch>();int hotspots=0,arcs=0,ringArcs=0,attenuated=0;
  for(var line:Files.readAllLines(f).subList(1,79)){
   var t=line.split("\t",-1);long seed=Long.parseLong(t[1]);var k=new WorldKey("09-visible",seed,"overworld","reference");var w=owners.computeIfAbsent(seed,Scratch::new);
   var p=new Point(d(t,2),d(t,3));double x=TectonicContext.modelCoordinate(p.worldX()),z=TectonicContext.modelCoordinate(p.worldZ());
   var g=NonVolcanicMacro.sample(k,p,x,z,w);var source=g.source().pair().structure();var base=source.sag().base();
   double hs=VolcanicRelief.hotspots(k,w,x,z).orElseThrow(),arc=VolcanicRelief.arcVolcanoes(k,w,x,z).orElseThrow();
   bit(hs,d(t,4),"native visible hotspot "+p);bit(arc,d(t,5),"native raw arc "+p);
   double av=(base.softE1Model().orElse(Double.MAX_VALUE)>4200?0:arc)*(1-smoothstep(.05,.23,source.structure().orElseThrow().accrW()))*(1-smoothstep(.24,.68,base.supportedPair().oceanSupport().orElseThrow().backArcW()));
   bit(av,d(t,6),"old attenuated arc");if(hs!=0)hotspots++;if(arc!=0)arcs++;
   var q=NonVolcanicMacro.compose(seed,x,z,g.geometry().orElseThrow(),hs,av);
   bit(q.queryWithoutVisibleVolcanoY(),d(t,7),"query nonVolc new visible");
   double tect=q.tect()+d(t,9); // original core deformation still test only
   bit(tect,d(t,10),"old tect with native core delta");bit(NonVolcanicMacro.cap(q.base()+tect+q.detail()),d(t,11),"original macro with native test-only core delta");
  }
  var ring=Path.of(args[1]);checkFile(ring,"e03a2cc371650a7043a2fe37c2bd17ce1967d980a2190b29f346325115906f93",119);
  for(var line:Files.readAllLines(ring).subList(1,120)){
   var t=line.split("\t",-1);long seed=Long.parseLong(t[0]);var k=new WorldKey("09-visible",seed,"overworld","reference");var w=owners.computeIfAbsent(seed,Scratch::new);double x=d(t,4),z=d(t,5);
   double arc=VolcanicRelief.arcVolcanoes(k,w,x,z).orElseThrow();bit(arc,d(t,11),"actual ring profile "+x+","+z);
   if(arc>0)ringArcs++;if(d(t,12)!=d(t,11))attenuated++;
  }
  ck(hotspots>0&&arcs>0&&ringArcs==65,"actual visible coverage");
  System.out.printf("PASS points=78 hotspots=%d rawArcs=%d arcRing=119 positive=%d observedAttenuationDiff=%d checks=%d%n",hotspots,arcs,ringArcs,attenuated,checks);
 }
}
