import java.util.*;
import tw.core.WorldKey;
import tw.core.HillResearchRule;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

class BoundaryReadWitness {
 static void ck(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 static String n(OptionalInt v){return v.isPresent()?Integer.toString(v.getAsInt()):"NA";}
 static String y(OptionalDouble v){return v.isPresent()?Double.toHexString(v.getAsDouble()):"NA";}
 public static void main(String...args){
  long[] seeds={6542668978087074185L,42L};
  Column[] fixed={new Column(8192,-11264),new Column(-23040,-10752),new Column(-9168,-6244)};
  for(int i=0;i<fixed.length;i++){
   long seed=seeds[i==0?0:1];
   var reference=new WorldKey("09-public-macro-map",seed,"overworld","reference");
   var c=fixed[i];
   for(var w:List.of(reference,HillResearchRule.candidateWorld(reference))){
    var p=new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63);
    var m=new InitialSurfaceH0.Mapping(p,0,160,64,304);
    var a=AirReferenceScope.sample(m,List.of(c)).sampleAt(c);
    var b=discretize(m.revision(),c,a.bed(),a.water()).orElseThrow();
    int cx=Math.floorDiv(c.x(),16),cz=Math.floorDiv(c.z(),16),lx=Math.floorMod(c.x(),16),lz=Math.floorMod(c.z(),16);
    ck((long)cx*16+lx==c.x()&&(long)cz*16+lz==c.z(),"absolute reconstruction");
    ck(b.water().state()==WaterState.UNKNOWN&&b.waterBlockCount().isEmpty()&&b.highestWaterBlockY().isEmpty()&&b.quantizedWaterBoundaryY().isEmpty(),"unknown water");
    ck(b.firstAirAboveSolidY()==(int)Math.ceil(a.bed().solidTopY().orElseThrow()),"source quantization");
    System.out.printf("NEG_OR_ANCHOR\t%d\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%s\t%s\t%d\t%s\tUNKNOWN\tNA%n",seed,w.rules(),cx,cz,lx,lz,c.x(),c.z(),y(a.prior().macroY()),y(a.bed().solidTopY()),b.firstAirAboveSolidY(),n(b.highestSolidBlockY()));
    if(i==2){
      ck(a.bed().solidTopY().orElseThrow()<0,"original negative H0 witness");
      var invalidDatum=new VerticalProfile(w,p.version(),0,320,63);
      var wrong=new InitialSurfaceH0.Mapping(invalidDatum,0,160,64,304);
      var v=AirReferenceScope.sample(wrong,List.of(c)).sampleAt(c);
      ck(v.status()==InitialSurfaceH0.Status.UNREPRESENTABLE_DATUM&&discretize(wrong.revision(),c,v.bed(),v.water()).isEmpty(),"no clamp on negative top");
      System.out.printf("INCOMPATIBLE_DATUM\t%d\t%s\t%s\t%s\tNA\tUNKNOWN%n",seed,w.rules(),v.status(),y(v.prior().macroY()));
    }
   }
  }
 }
}
