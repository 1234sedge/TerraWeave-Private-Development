package tw.geo;
import tw.core.WorldKey;
import java.util.*;
public class RegionalOracle {
 static long GOLD=6542668978087074185L;
 static String h(double d){return Double.toHexString(d);}
 static double bell(double t){if(Math.abs(t)>=1)return 0;double u=1-t*t;return u*u;}
 static void row(String tag,long seed,int x,int z,TectonicContext.Session s){
  var p=new TectonicContext.Point(x,z);var src=s.rawMacro(p);var grid=s.macroHeight(p);var g=src.geometry().geometry().orElseThrow();var c=src.geometry().centerBase().orElseThrow();var v=src.values().orElseThrow();
  double factor=.75, candidate=v.uncappedY()-(1-factor)*g.regionalDetail();
  double newGate=bell((c.base()+c.tect()+g.regionalDetail()*factor-63)/30)*bell((g.coastCrust()-.55)/.42);
  boolean allowed=v.hotspotRelief()==0&&v.arcRelief()==0&&v.coreBaseDelta()==0&&c.coastGate()==0&&newGate==0&&v.macroY()==v.uncappedY()&&candidate>=-36&&candidate<=372&&grid.mode()==MacroGrid4.Mode.ALIGNED_EXACT;
  if(grid.heightY().orElseThrow()!=v.macroY())throw new AssertionError("not actual aligned");
  System.out.printf("%s\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s%n",tag,seed,x,z,h(g.regionalDetail()),h(c.coastGate()),h(newGate),h(v.macroY()),h(candidate),Boolean.toString(allowed),h(g.hillRelief()));
 }
 public static void main(String[] args){
  System.out.println("window\tseed\tx\tz\tregional\toldCoast\tnewCoast\toldFull\tconditional\teligible\thill");
  for(long seed:new long[]{GOLD,42}){
   int cx=seed==GOLD?-18368:-15296,cz=seed==GOLD?21568:-18368,px=seed==GOLD?-18432:-15360,pz=seed==GOLD?21504:-18432;
   var world=new WorldKey("09-public-macro-map",seed,"overworld","reference");
   try(var s=new TectonicContext(world).openSession()){
    for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)row("regional",seed,cx+128*dx,cz+128*dz,s);
    for(int d=-32;d<=32;d+=2){row("x_axis",seed,px+d,pz,s);if(d!=0)row("z_axis",seed,px,pz+d,s);}
    // Shared centre is emitted once across axis records; consumer explicitly reuses center.
   }
  }
 }
}
