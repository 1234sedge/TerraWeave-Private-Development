package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.climate.SeasonalWind;
import static tw.geo.ChunkSupportBudget.*;

public final class StageCallbackCloseActualGate{
 static final WorldKey WORLD=new WorldKey("callback",6542668978087074185L,"overworld","A2c+B1+B2");
 static final K TARGET=new K(-71,-55);
 static int checks,violations;
 record State(CacheStats cache,int raw256,int raw1024,int rossby,int corners,int planetary,long rossLand,long rossElev,long windLand,long windRossby,long blocked){}
 static State state(StageCombo115.Owner a){return new State(a.cacheStats(),a.raw256.size(),a.raw1024.size(),a.rossby.size(),a.corners.size(),a.planetary.size(),a.rossLand,a.rossElev,a.windLand,a.windRossby,a.blocked);}
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static void scenario(int closeAt){
  try(var owner=new StageCombo115.Owner(WORLD,Set.of(TARGET))){
   var callbacks=new int[]{0};var afterClose=new State[1];boolean accepted=false;String status="unreturned";
   try{
    var result=owner.wind(TARGET,1,(q,v)->{
     if(++callbacks[0]==closeAt){owner.close();afterClose[0]=state(owner);}
    });
    accepted=result.isPresent();status="returned "+(result.isPresent()?"RESOLVED":"UNKNOWN");
   }catch(IllegalStateException e){status="IllegalStateException";}
   catch(NullPointerException e){status="late NullPointerException";}
   var after=state(owner);ck(afterClose[0]!=null&&callbacks[0]>=closeAt,"actually closed callback");
   boolean unchanged=afterClose[0].equals(after);
   System.out.printf("closeAt=%d callbacks=%d status=%s unchanged=%s windLandDelta=%d windRossbyDelta=%d rossbyDelta=%d blockedDelta=%d%n",
      closeAt,callbacks[0],status,unchanged,after.windLand-afterClose[0].windLand,after.windRossby-afterClose[0].windRossby,after.rossby-afterClose[0].rossby,after.blocked-afterClose[0].blocked);
   if(accepted||!status.equals("IllegalStateException")||!unchanged||callbacks[0]!=closeAt)violations++;else checks+=4;
  }
 }
 public static void main(String[] args){
  try(var owner=new StageCombo115.Owner(WORLD,Set.of(TARGET))){
   var first=owner.wind(TARGET,1,(q,v)->{}).orElseThrow();int[] count={0};
   var next=owner.wind(TARGET,1,(q,v)->{count[0]++;ck(Double.isFinite(v),"native finite role");}).orElseThrow();
   ck(first.equals(next)&&count[0]==9,"actual legit callback directions");
   System.out.println("healthy callbacks="+count[0]+" sameDirections=true");
  }
  scenario(1);scenario(9);
  System.out.printf("STAGE_CALLBACK_GATE checks=%d violations=%d%n",checks,violations);
  if(violations>0)throw new AssertionError("reentrant close violated owner "+violations+" times");
 }
}
