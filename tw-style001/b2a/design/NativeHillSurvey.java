import java.util.*;
import java.nio.file.*;
import tw.core.WorldKey;
import tw.geo.TectonicContext;
class NativeHillSurvey{
 public static void main(String...a)throws Exception {
  long[] seeds={6542668978087074185L,42};
  var rows=Files.readAllLines(Path.of(a[0])).stream().skip(1).map(x->x.split("\\t")).toList();
  for(long seed:seeds){
   var pts=new TreeSet<TectonicContext.Point>(Comparator.comparingDouble(TectonicContext.Point::worldZ).thenComparingDouble(TectonicContext.Point::worldX));
   for(var row:rows)if(Long.parseLong(row[1])==seed&&row[0].equals("OLD_REFERENCE")){
    double x=Double.parseDouble(row[2]),z=Double.parseDouble(row[3]);
    if(x==Math.rint(x)&&z==Math.rint(z))pts.add(new TectonicContext.Point(x,z));
   }
   var ctx=new TectonicContext(new WorldKey("09-public-macro-map",seed,"overworld","reference"));
   try(var s=ctx.openSession()){
    for(var p:pts){
     var m=s.rawMacro(p);var n=m.geometry();if(n.geometry().isEmpty()){System.out.println(seed+" "+p.worldX()+" "+p.worldZ()+" UNRESOLVED");continue;}var g=n.geometry().orElseThrow();var q=n.centerBase().orElseThrow();var land=n.sediment().values().orElseThrow().land();
     System.out.printf(Locale.ROOT,"%d %.0f %.0f status=%s hillProv=%.17g hill=%.17g land=%.17g mountain=%.17g coastGate=%.17g nonvolc=%.17g macro=%s%n",seed,p.worldX(),p.worldZ(),m.status(),g.hillProvince(),g.hillRelief(),land,g.mountainEnvelope(),q.coastGate(),q.uncappedY(),m.values().isPresent()?Double.toString(m.values().orElseThrow().macroY()):"NA");
    }
   }
  }
 }
}
