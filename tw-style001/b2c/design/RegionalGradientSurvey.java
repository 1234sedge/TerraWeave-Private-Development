import java.util.*;
import tw.core.WorldKey;
import tw.geo.TectonicContext;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
class RegionalGradientSurvey {
 public static void main(String...ignored) {
  System.out.println("seed\tgroup\tx\tz\tstatus\tmacroY\tH0\tregionalDetail\tcoastCrust\tcoastGate\tbase\ttect\thotspot\tarc\tcore\tuncapped\tgridY");
  for(long[] row:new long[][]{{6542668978087074185L,-18368,21568,-18432,21504},{42,-15296,-18368,-15360,-18432}}){
   long seed=row[0];var world=new WorldKey("09-public-macro-map",seed,"overworld","reference");var p=new VerticalProfile(world,"S1a-test-overworld-v1",-64,320,63);var map=new InitialSurfaceH0.Mapping(p,0,160,64,304);
   var tc=new TectonicContext(world);
   for(int type=0;type<2;type++){
    var points=new LinkedHashSet<Column>();
    if(type==0){for(int dz=-512;dz<=512;dz+=128)for(int dx=-512;dx<=512;dx+=128)points.add(new Column((int)row[1]+dx,(int)row[2]+dz));}
    else{for(int d=-32;d<=32;d+=2){points.add(new Column((int)row[3]+d,(int)row[4]));points.add(new Column((int)row[3],(int)row[4]+d));}}
    try(var s=tc.openSession()){
     for(var c:points){
      var raw=s.rawMacro(c.point());String prefix=seed+"\t"+(type==0?"regional":"profile")+"\t"+c.x()+"\t"+c.z()+"\t"+raw.status();
      if(raw.values().isEmpty()||raw.geometry().geometry().isEmpty()){System.out.println(prefix);continue;}
      var g=raw.geometry().geometry().orElseThrow();var v=raw.values().orElseThrow();var cb=raw.geometry().centerBase().orElseThrow();
      var grid=s.macroHeight(c.point());var prior=new MacroPrior(p,c,grid);var h=InitialSurfaceH0.generate(map,map.revision(),c,prior);
      if(grid.heightY().isEmpty()||h.bed().solidTopY().isEmpty()||Double.doubleToRawLongBits(v.macroY())!=Double.doubleToRawLongBits(grid.heightY().getAsDouble())||h.water().state()!=WaterState.UNKNOWN)throw new AssertionError("guard alignment");
      var line=new StringBuilder(prefix);for(double val:new double[]{v.macroY(),h.bed().solidTopY().getAsDouble(),g.regionalDetail(),g.coastCrust(),cb.coastGate(),v.base(),v.tect(),v.hotspotRelief(),v.arcRelief(),v.coreBaseDelta(),v.uncappedY(),grid.heightY().getAsDouble()})line.append('\t').append(Double.toHexString(val));
      System.out.println(line);
     }
    }
   }
  }
 }
}
