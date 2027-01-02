package tw.geo;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import java.util.*;
public class NativeSupportProbe {
 public static void main(String...a) {
 long[][] tests={{6542668978087074185L,-18368,21568,256},{42,-15296,-18368,256},{6542668978087074185L,-18176,21760,1024},{42,-15104,-18176,1024}};
 for(long[] i:tests){var world=new WorldKey("09-public-macro-map",i[0],"overworld","reference");var cs=new ClimateTerrainSupport(world);
  int x=(int)i[1],z=(int)i[2],stride=(int)i[3],grid=stride/2;
  int kx=(x-grid/2)/grid,kz=(z-grid/2)/grid;
  if(kx*grid+grid/2!=x||kz*grid+grid/2!=z)throw new AssertionError("lattice");
  double c=(stride==256?cs.cell256(kx,kz):OptionalDouble.of(cs.cell1024(kx,kz).orElseThrow().h())).orElseThrow();
  var ctx=new TectonicContext(world);
  var q=new TectonicContext.Point(x,z);
  var raw=ctx.rawMacro(q);double m=ctx.macroHeight(q).heightY().orElseThrow(),r=raw.values().orElseThrow().macroY();
  if(Double.doubleToRawLongBits(c)!=Double.doubleToRawLongBits(m)||Double.doubleToRawLongBits(c)!=Double.doubleToRawLongBits(r))throw new AssertionError("old source mismatch");
  var p=new VerticalProfile(world,"S1a-test-overworld-v1",-64,320,63);
  var map=new InitialSurfaceH0.Mapping(p,0,160,64,304);var col=new Column(x,z);var prior=samplePriors(p,List.of(col)).getFirst();
  var h=InitialSurfaceH0.generate(map,map.revision(),col,prior);
  if(h.water().state()!=WaterState.UNKNOWN)throw new AssertionError("fake water");
  System.out.printf(java.util.Locale.ROOT,"SEED=%d CELL=%d/%d,%d WORLD=%d,%d actualRaw/grid/climate=%s hill=%s H0=%s water=UNKNOWN%n",i[0],stride,kx,kz,x,z,Double.toHexString(r),Double.toHexString(raw.geometry().geometry().orElseThrow().hillRelief()),h.bed().solidTopY().isPresent()?Double.toHexString(h.bed().solidTopY().getAsDouble()):"UNKNOWN");
 }
 System.out.println("OLD_NATIVE_SUPPORT_PROBE_PASS points=4, no candidate behavior tested");
 }
}
