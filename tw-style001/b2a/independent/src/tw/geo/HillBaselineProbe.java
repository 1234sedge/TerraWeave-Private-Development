package tw.geo;
import tw.core.WorldKey;
import java.nio.file.*;
import java.util.*;
public final class HillBaselineProbe {
 static String hex(double d){return Double.toHexString(d);}
 public static void main(String[] args)throws Exception{
  var rows=Files.readAllLines(Path.of(args[0])).subList(1,Files.readAllLines(Path.of(args[0])).size());
  var old=new HashMap<Long,TectonicContext.Session>();
  System.out.println("tag\tseed\tx\tz\thillProvince\thillRelief\tbase\tiso\tmountainDelta\tfolds\tbasinRange\tdome\ttrench\tforearc\tforearcGate\ttransform\tforeland\toceanExtraRel\tlandLipRel\tmicroM1Rel\tcoastCrust\tregionalDetail\tcoastNoise\tcenterTect\tcenterDetail\tcenterGate\tcenterCoastRel\tcenterY\tcenterNonVisibleY\traw\tgrid\thotspot\tarc\tmode");
  try {
   for(String line:rows){
    String[] q=line.split("\t");long seed=Long.parseLong(q[1]);double x=Double.valueOf(q[2]),z=Double.valueOf(q[3]);var p=new TectonicContext.Point(x,z);
    var session=old.computeIfAbsent(seed,k->new TectonicContext(new WorldKey("09-public-macro-map",k,"overworld","reference")).openSession());
    var raw=session.rawMacro(p);var grid=session.macroHeight(p);var g=raw.geometry().geometry().orElseThrow();var c=raw.geometry().centerBase().orElseThrow();var v=raw.values().orElseThrow();
    double noise=PlateGeometry.perlinFbmP(seed^0xC0A58L,x*2,z*2,1024,6,.78);
    var out=new StringJoiner("\t");for(String qv:q)out.add(qv);
    for(double a:new double[]{g.hillProvince(),g.hillRelief(),g.base(),g.isoFull(),g.mountainDelta(),g.folds(),g.basinRange(),g.dome(),g.trench(),g.forearc(),g.forearcGate(),g.transform(),g.foreland(),g.oceanExtraRel(),g.landLipRel(),g.microM1Rel(),g.coastCrust(),g.regionalDetail(),noise,c.tect(),c.detail(),c.coastGate(),c.coastRelief(),c.uncappedY(),c.queryWithoutVisibleVolcanoY(),v.macroY(),grid.heightY().orElseThrow(),v.hotspotRelief(),v.arcRelief()})out.add(hex(a));
    out.add(grid.mode().name());System.out.println(out);
   }
  }finally{for(var s:old.values())s.close();}
 }
}
