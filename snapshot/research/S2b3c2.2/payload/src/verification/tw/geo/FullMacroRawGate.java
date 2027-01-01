package tw.geo;
import java.nio.file.*;import java.util.*;import java.security.MessageDigest;
import tw.core.WorldKey;import static tw.geo.PlateGeometry.*;import static tw.geo.TectonicContext.Point;
public class FullMacroRawGate{
 static int checks;static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static double d(String[] t,int i){return Double.parseDouble(t[i]);}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 static void file(Path f,String hash,int n)throws Exception{ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f))).equals(hash),"native SHA");ck(Files.readAllLines(f).size()==n+1,"count");}
 public static void main(String[] args)throws Exception{
  var f=Path.of(args[0]);file(f,"f44728ccd784f73bd72975a3058824bce3dd8dce64424fd1c2d7089cf8516ba4",78);
  var owners=new HashMap<Long,Scratch>();int positive=0,negative=0,known=0,guards=0;var prior=new ArrayList<MacroHeight.Sample>();
  for(var line:Files.readAllLines(f).subList(1,79)){
   var t=line.split("\t",-1);long seed=Long.parseLong(t[1]);var k=new WorldKey("09-full",seed,"overworld","reference");var w=owners.computeIfAbsent(seed,Scratch::new);
   var p=new Point(d(t,2),d(t,3));double x=TectonicContext.modelCoordinate(p.worldX()),z=TectonicContext.modelCoordinate(p.worldZ());
   var a=MacroHeight.sample(k,p,x,z,w);var v=a.values().orElseThrow();known++;
   bit(v.hotspotRelief(),d(t,4),"real hotspot "+p);bit(v.arcRelief(),d(t,6),"real arc "+p);
   bit(v.queryWithoutVisibleVolcanoY(),d(t,7),"real query prior to core");
   bit(v.coreBaseDelta(),d(t,9),"actual core delta "+seed+" "+p);
   bit(v.tect(),d(t,10),"actual final tect");bit(v.macroY(),d(t,11),"actual full macro");
   bit(NonVolcanicMacro.guardedCenterModel(k,x,z,new Scratch(seed)).orElseThrow(),d(t,8),"actual guarded internal base raw");
   if(v.coreBaseDelta()>0)positive++;if(v.coreBaseDelta()<0)negative++;
   prior.add(a);
  }
  var novel=Path.of(args[1]);file(novel,"b96979b09d4f2d4c1e13e78e3250d0c4719eab9c69a98fe7e502da5fd4c8c0e2",128);
  for(var line:Files.readAllLines(novel).subList(1,129)){
   var t=line.split("\t",-1);long seed=Long.parseLong(t[0]);var k=new WorldKey("09-full",seed,"overworld","reference");var w=owners.computeIfAbsent(seed,Scratch::new);
   double x=d(t,2),z=d(t,3);var p=new Point(x*.5,z*.5);
   var a=MacroHeight.sample(k,p,x,z,w);var v=a.values().orElseThrow();
   bit(a.geometry().centerBase().orElseThrow().uncappedY(),d(t,4),"actual novel guarded");
   bit(v.macroY(),d(t,6),"actual novel full "+seed+" "+p);
   if(d(t,4)!=d(t,5))guards++;
  }
  Collections.reverse(prior);for(var a:prior){var p=a.position();ck(MacroHeight.sample(a.world(),p,TectonicContext.modelCoordinate(p.worldX()),TectonicContext.modelCoordinate(p.worldZ()),owners.get(a.world().seed())).equals(a),"reverse exact");}
  ck(known==78&&positive==3&&negative==1&&guards==11,"observed core +/- and cap coverage");
  System.out.printf("PASS actual raw full=206 corePositive=%d coreNegative=%d novelGuardCapDiff=%d checks=%d%n",positive,negative,guards,checks);
 }
}
