import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
class NativeMappingProbe {
 public static void main(String... ignored) {
  for(long[] w:new long[][]{{6542668978087074185L,20480,-8192,1},{6542668978087074185L,20480,9216,0},{42,12288,-10752,1},{42,-9266,-6168,0}}){
   long seed=w[0];int cx=(int)w[1],cz=(int)w[2];boolean high=w[3]==1;
   var p=new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63);
   var a=new InitialSurfaceH0.Mapping(p,0,160,64,304);
   var b=new InitialSurfaceH0.Mapping(p,0,160,64,280);
   var cols=new ArrayList<Column>();
   for(int z=cz-8;z<=cz+8;z++)for(int x=cx-8;x<=cx+8;x++)cols.add(new Column(x,z));
   var priors=samplePriors(p,cols);
   double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY,dLo=Double.POSITIVE_INFINITY,dHi=Double.NEGATIVE_INFINITY;
   int count=0,changed=0,belowSea=0,atSea=0,aboveSea=0;
   for(var prior:priors){
    var a0=InitialSurfaceH0.generate(a,a.revision(),prior.column(),prior);
    var b0=InitialSurfaceH0.generate(b,b.revision(),prior.column(),prior);
    if(a0.water().state()!=WaterState.UNKNOWN||b0.water().state()!=WaterState.UNKNOWN||a0.water().waterHeadY().isPresent()||b0.water().waterHeadY().isPresent())throw new AssertionError("invented water");
    if(prior.macroY().isEmpty())throw new AssertionError("missing preregistered prior "+prior.column());
    double raw=prior.macroY().getAsDouble(),h1=a0.bed().solidTopY().orElseThrow(),h2=b0.bed().solidTopY().orElseThrow(),d=h2-h1;
    if(Double.compare(h1,63)!=Double.compare(h2,63))throw new AssertionError("sea crossing");
    if(raw<=160&&Double.doubleToRawLongBits(h1)!=Double.doubleToRawLongBits(h2))throw new AssertionError("low changed");
    if(raw<63)belowSea++;else if(raw==63)atSea++;else aboveSea++;
    lo=Math.min(lo,raw);hi=Math.max(hi,raw);dLo=Math.min(dLo,d);dHi=Math.max(dHi,d);count++;
    if(Double.doubleToRawLongBits(h1)!=Double.doubleToRawLongBits(h2))changed++;
    if(prior.column().equals(new Column(cx,cz)))System.out.println("ANCHOR "+seed+" "+cx+" "+cz+" "+raw+" "+h1+" "+h2);
   }
   if(count!=289||changed!=(high?289:0))throw new AssertionError("preregistered window expectation violation");
   System.out.println("WINDOW "+seed+" "+cx+" "+cz+" count="+count+" changed="+changed+" raw="+lo+".."+hi+" delta="+dLo+".."+dHi+" sea="+belowSea+"/"+atSea+"/"+aboveSea+" q="+a.terminalSlope()+"->"+b.terminalSlope());
  }
  System.out.println("DESIGN_NATIVE_MAPPING_PROBE_PASS windows=4 columns=1156; existing frozen kernel only, no candidate interface tested");
 }
}
