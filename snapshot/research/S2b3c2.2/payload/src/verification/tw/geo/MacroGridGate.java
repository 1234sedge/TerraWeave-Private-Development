package tw.geo;
import java.nio.file.*;import java.util.*;import java.security.MessageDigest;
import tw.core.WorldKey;import static tw.geo.PlateGeometry.*;import static tw.geo.TectonicContext.Point;
public class MacroGridGate{
 static int checks;static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static double d(String[] t,int i){return Double.parseDouble(t[i]);}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 public static void main(String[] args)throws Exception{
  var f=Path.of(args[0]);ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f))).equals("3daded098440d248f63e0d6066ed67da9e96b8b4eeae49196f7b92c7b4ded021"),"native SHA");
  var rows=Files.readAllLines(f);ck(rows.size()==444,"fixed443");
  var owners=new HashMap<Long,Scratch>();var counts=new EnumMap<MacroGrid4.Mode,Integer>(MacroGrid4.Mode.class);var results=new ArrayList<MacroGrid4.Sample>();int different=0;
  for(var line:rows.subList(1,rows.size())){
   var t=line.split("\t",-1);long seed=Long.parseLong(t[1]);var k=new WorldKey("09-grid",seed,"overworld","reference");var w=owners.computeIfAbsent(seed,Scratch::new);
   var p=new Point(d(t,2),d(t,3));double x=TectonicContext.modelCoordinate(p.worldX()),z=TectonicContext.modelCoordinate(p.worldZ());bit(x,d(t,4),"old scale X");bit(z,d(t,5),"old scale Z");
   var a=MacroGrid4.sample(k,p,x,z,w);ck(a.mode().name().equals(t[6]),"old selection "+seed+" "+p+" "+a.mode()+" != "+t[6]);
   bit(a.heightY().orElseThrow(),d(t,7),"old public grid "+seed+" "+p);counts.merge(a.mode(),1,Integer::sum);
   var raw=MacroHeight.sample(k,p,x,z,w).values().orElseThrow();bit(raw.macroY(),d(t,8),"old exact raw");
   if(raw.macroY()!=a.heightY().orElseThrow())different++;
   results.add(a);
  }
  Collections.reverse(results);for(var a:results){var p=a.position();ck(MacroGrid4.sample(a.world(),p,TectonicContext.modelCoordinate(p.worldX()),TectonicContext.modelCoordinate(p.worldZ()),owners.get(a.world().seed())).equals(a),"reverse exact");}
  var worlds=new LinkedHashMap<WorldKey,List<MacroGrid4.Sample>>();for(var a:results)worlds.computeIfAbsent(a.world(),k->new ArrayList<>()).add(a);
  for(var e:worlds.entrySet()){
   var ctx=new TectonicContext(e.getKey());var pts=e.getValue().stream().map(MacroGrid4.Sample::position).toList();ck(ctx.macroHeightAll(pts).equals(e.getValue()),"real public batch");
   try(var session=ctx.openSession()){for(var a:e.getValue())ck(session.macroHeight(a.position()).equals(a),"public session");}
  }
  ck(counts.size()==6&&different>0,"actual all public paths and raw difference");
  for(var w:owners.values())ck(w.macroGrid.keys.length==1024&&w.macroGrid.tileKeys.length==16,"fixed cache budget");
  System.out.println("PASS public443 paths="+counts+" rawDiff="+different+" checks="+checks);
 }
}
