import java.util.*;
import tw.core.WorldKey;
import tw.core.HillResearchRule;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

class NativeMaterialProvenanceWitness {
 static void ck(boolean b,String s){if(!b)throw new AssertionError(s);}
 static String h(double d){return Double.toHexString(d);}
 static String h(OptionalDouble d){return d.isPresent()?h(d.getAsDouble()):"NA";}
 public static void main(String...args){
  int count=0,rawDiff=0,volcano=0;
  for(long seed:new long[]{6542668978087074185L,42L}){
   var old=new WorldKey("09-public-macro-map",seed,"overworld","reference");
   var cols=seed==42?List.of(new Column(-23040,-10752),new Column(-23039,-10752),new Column(-9168,-6244),new Column(7680,-7424)):
      List.of(new Column(8192,-11264),new Column(8193,-11264));
   for(var w:List.of(old,HillResearchRule.candidateWorld(old))){
    var m=new InitialSurfaceH0.Mapping(new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
    var scope=AirReferenceScope.sample(m,cols);
    try(var s=new TectonicContext(w).openSession()){
     for(var c:cols){
      var a=scope.sampleAt(c);var raw=s.rawMacro(c.point());
      var publicGrid=a.prior().source();
      ck(raw.world().equals(w)&&raw.position().equals(c.point())&&raw.sourceStage().equals(MacroHeight.STAGE),"raw lineage");
      ck(publicGrid.world().equals(w)&&publicGrid.position().equals(c.point())&&publicGrid.equals(s.macroHeight(c.point())),"public lineage");
      ck(a.water().state()==WaterState.UNKNOWN&&a.water().waterHeadY().isEmpty(),"no actual water");
      var v=raw.values().orElseThrow();var g=raw.geometry().geometry().orElseThrow();
      var ss=raw.geometry().sediment();var p=ss.base().pair();var l=ss.base().lateCrust().orElseThrow().values().orElseThrow();
      var iso=ss.base().values().orElseThrow();var sed=ss.values().orElseThrow();
      ck(ss.world().equals(w)&&ss.position().equals(c.point())&&p.world().equals(w)&&p.position().equals(c.point()),"source tree lineage");
      double grid=publicGrid.heightY().orElseThrow();double rawH=v.macroY();
      boolean diff=Double.doubleToRawLongBits(grid)!=Double.doubleToRawLongBits(rawH);if(diff)rawDiff++;
      if(publicGrid.mode()==MacroGrid4.Mode.ALIGNED_EXACT||publicGrid.mode()==MacroGrid4.Mode.VOLCANO_EXACT)ck(!diff,"exact public mode equality");
      if(v.hotspotRelief()!=0||v.arcRelief()!=0||v.coreBaseDelta()!=0)volcano++;
      System.out.printf(Locale.ROOT,"SOURCE\t%d\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN%n",seed,w.rules(),c.x(),c.z(),publicGrid.mode(),h(rawH),h(grid),h(a.bed().solidTopY()),h(p.correctedCrustProxy()),h(l.crustProxy()),h(iso.nominalBaseThicknessKmProxy()),h(iso.nominalDensityProxy()),h(sed.land()),h(g.sedimentSag()),h(g.hillRelief()),h(v.hotspotRelief()),h(v.arcRelief()),h(v.coreBaseDelta()));
      count++;
     }
    }
   }
  }
  ck(count==12&&rawDiff>0&&volcano>0,"actual fixed coverage");
  System.out.printf("PASS raw source witness columns=%d rawGridDifference=%d volcanicReliefOrCore=%d no categorical geology authority/no material placement%n",count,rawDiff,volcano);
 }
}
