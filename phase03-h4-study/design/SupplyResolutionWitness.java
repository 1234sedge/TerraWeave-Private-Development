package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.ChunkSupportBudget.*;
import static tw.hydro.SurfaceDrainage.*;

/** Read-only diagnostic; no precipitation producer, no replacement H3. */
public class SupplyResolutionWitness {
  public static void main(String...args){
    for(long seed:new long[]{6542668978087074185L,42L}){
      var grid=seed==42?new Grid(-9308,-6128,25,25,1):new Grid(20860,-9604,9,9,1);
      var world=new WorldKey("09-public-macro-map",seed,"overworld","reference");
      var p=new VerticalProfile(world,"S1a-test-overworld-v1",-64,320,63);
      var map=new InitialSurfaceH0.Mapping(p,0,160,64,304);
      var cols=new ArrayList<Column>();var parents=new HashSet<K>();var local=new HashSet<K>();
      for(int i=0;i<grid.size();i++){
        var c=grid.column(i);cols.add(c);
        parents.add(new K(Math.floorDiv(c.x(),256),Math.floorDiv(c.z(),256)));
        local.add(new K(Math.floorDiv(c.x(),128),Math.floorDiv(c.z(),128)));
      }
      var h=AirReferenceScope.sample(map,cols);
      double[] w=new double[cols.size()],y=new double[w.length];
      double sum=0,min=Double.POSITIVE_INFINITY,max=0,ym=Double.POSITIVE_INFINITY,yM=-1e9;
      for(int i=0;i<w.length;i++){
        var c=cols.get(i);var sample=h.sampleAt(c);
        if(sample.water().state()!=WaterState.UNKNOWN||sample.water().waterHeadY().isPresent())throw new AssertionError("actual unknown water");
        w[i]=ZonalForcing.latitudePrecipAt(seed,2.0*c.z());sum+=w[i];min=Math.min(min,w[i]);max=Math.max(max,w[i]);
        y[i]=sample.bed().solidTopY().orElseThrow();ym=Math.min(ym,y[i]);yM=Math.max(yM,y[i]);
      }
      if(!(sum>0))throw new AssertionError("positive source index at fixed witnesses");
      int budget=4*w.length,remaining=budget;var allocation=new int[w.length];double[] fraction=new double[w.length];
      var order=new ArrayList<Integer>();double minQ=Double.POSITIVE_INFINITY,maxQ=0;
      for(int i=0;i<w.length;i++){
        double q=budget*w[i]/sum;minQ=Math.min(minQ,q);maxQ=Math.max(maxQ,q);
        allocation[i]=(int)Math.floor(q);remaining-=allocation[i];fraction[i]=q-allocation[i];order.add(i);
      }
      if(remaining<0||remaining>order.size())throw new AssertionError("diagnostic rounding");
      order.sort(Comparator.comparingDouble((Integer i)->fraction[i]).reversed().thenComparingInt(i->i));
      for(int i=0;i<remaining;i++)allocation[order.get(i)]++;
      long changed=Arrays.stream(allocation).filter(v->v!=4).count();
      if(Arrays.stream(allocation).sum()!=budget)throw new AssertionError("budget");
      System.out.printf(Locale.ROOT,"ZONAL seed=%d grid=%s parent256world=%s local128world=%s indexMin=%.17g indexMax=%.17g relativeRange=%.17g budget=%d quotaMin=%.17g quotaMax=%.17g changedFromUniform=%d H0Min=%.17g H0Max=%.17g actualWater=UNKNOWN%n",seed,grid,parents,local,min,max,(max-min)/(sum/w.length),budget,minQ,maxQ,changed,ym,yM);
      // Legacy real pre-H0 wind producer, not a substitute for post-H0 owner.
      // No direction used to allocate water; we only report actual support cost and identity.
      long start=System.nanoTime();
      try(var a=new StageCombo115.Owner(world,parents)){
        for(K k:parents)for(int s:new int[]{1,-1}){
          var d=a.wind(k,s,(r,v)->{}).orElseThrow();
          System.out.printf(Locale.ROOT,"PRE_H0_WIND seed=%d parent=%s season=%d dir=%s%n",seed,k,s,d);
        }
        System.out.printf(Locale.ROOT,"PRE_H0_WIND_SUPPORT seed=%d raw1024=%d planet=%d ross=%d landWindReads=%d rossWindReads=%d elapsedMs=%.3f%n",seed,a.raw1024.size(),a.planetary.size(),a.rossby.size(),a.windLand,a.windRossby,(System.nanoTime()-start)/1e6);
      }
    }
  }
}
