package tw.geo;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import java.util.*;
import static tw.geo.ChunkSupportBudget.K;
public class H4WindWitness{
 public static void main(String[] args){
  System.out.println("seed\txWorld\tzWorld\tparentX\tparentZ\tplanetLand\tplanetElev\tplanetDepth\tseason\tupwindX\tupwindZ\tdownwindX\tdownwindZ\tupperX\tupperZ\treceipts\tmacroSourceCount");
  for(long seed:new long[]{6542668978087074185L,42}){
   int x=seed==42?-9296:20864,z=seed==42?-6116:-9600;
   int px=Math.floorDiv(2*x,512),pz=Math.floorDiv(2*z,512);
   var w=new WorldKey("09-public-macro-map",seed,"overworld","reference");var key=new K(px,pz);
   // Actual existing research-only scope including its real upstream terrain role footprints.
   // Not a new production wind source, physical wind speed, humidity or rain model.
   try(var s=new StageCombo115.Owner(w,Set.of(key))){
    var p=s.planet(key).orElseThrow();
    for(int season:new int[]{1,-1}){
     int[] count={0};var d=s.wind(key,season,(q,v)->{if(!q.world().equals(w))throw new AssertionError("foreign wind");count[0]++;}).orElseThrow();
     if(count[0]!=9)throw new AssertionError("source count");
     if(Math.abs(Math.hypot(d.surfaceUpwindX(),d.surfaceUpwindZ())-1)>1e-12)throw new AssertionError("not direction");
     if(d.surfaceUpwindX()!=-d.surfaceDownwindX()||d.surfaceUpwindZ()!=-d.surfaceDownwindZ())throw new AssertionError("wind signs");
     System.out.printf("%d\t%d\t%d\t%d\t%d\t%a\t%a\t%a\t%d\t%a\t%a\t%a\t%a\t%a\t%a\t%d\t%d%n",seed,x,z,px,pz,p.land(),p.elevation(),p.depth(),season,d.surfaceUpwindX(),d.surfaceUpwindZ(),d.surfaceDownwindX(),d.surfaceDownwindZ(),d.upperUpwindX(),d.upperUpwindZ(),count[0],s.raw1024.size());
    }
    s.cap();
   }
  }
 }
}
