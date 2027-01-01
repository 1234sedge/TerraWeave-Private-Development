package tw.geo;
import java.util.*;
import java.lang.reflect.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;
/** Tests actual immutable source memo authority, not final point caching. */
public final class VolcanicMemoGate {
 static int checks;
 static void check(boolean c,String m){if(!c)throw new AssertionError(m);checks++;}
 static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void rejects(Runnable a){try{a.run();throw new AssertionError("expected reject");}catch(IllegalArgumentException expected){checks++;}}
 public static void main(String[] args)throws Exception{
  boolean bank=args.length>=1&&args[0].equals("B");
  for(long seed:new long[]{6542668978087074185L,42,-6139345139156314073L}){
   WorldKey k=new WorldKey("source-memo",seed,"overworld","test"),k2=new WorldKey("different",seed,"other","test2");
   Scratch w=new Scratch(seed); TectonicContext ctx=new TectonicContext(k);
   Point p=new Point(-18027,-13824);
   PairCrust.sample(k,p,-36054,-27648,w);check(w.volcanicMemo==null,"old pair does not allocate memo");
   double x=-36054,z=-27648;
   var a=VolcanicMemo.early(k,w,x,z);var m=w.volcanicMemo;
   check(a.isPresent()&&a.equals(PairCrust.earlyAtModel(k,x,z,new Scratch(seed))),"real early same");
   check(VolcanicMemo.early(k,w,x,z).equals(a),"warm");
   check(m.earlyHits==(bank?1:0)&&m.earlyEntries()==(bank?1:0),"actual early memo");
   Scratch ew=(Scratch)get(m,"earlyWork");
   check(ew!=w&&get(m,"guardedWork")==null,"lazy distinct owner");
   for(int i=1;i<=12;i++){
    double xx=x+i*4171.25;
    check(VolcanicMemo.early(k,w,xx,z).equals(PairCrust.earlyAtModel(k,xx,z,new Scratch(seed))),"real eviction source");
    check(m.earlyEntries()<=VolcanicMemo.EARLY_CAP,"bounded early");
   }
   long before=m.earlyMisses;
   check(VolcanicMemo.early(k,w,x,z).equals(a)&&m.earlyMisses==before+1,"oldest actual evicted");
   for(int i=0;i<12;i++){
    var arc=VolcanicMemo.arc(k,w,-8+i,-40);
    check(arc.equals(VolcanicSources.arcStation(k,-8+i,-40,new Scratch(seed))),"exact source station");
    check(m.arcEntries()<=VolcanicMemo.ARC_CAP,"bounded arcs");
   }
   var g=VolcanicMemo.guarded(k,w,x,z);check(g.isPresent()&&g.equals(NonVolcanicMacro.guardedCenterModel(k,x,z,new Scratch(seed))),"uncapped raw center");
   check(VolcanicMemo.guarded(k,w,x,z).equals(g)&&m.guardedHits==(bank?1:0),"guarded replay");
   check(get(m,"guardedWork")!=ew&&get(m,"guardedWork")!=w,"guarded distinct source ownership");
   // Test-only synthetic missing actual candidate motion in an uncached point.
   double xx=x+999.125,zz=z-713.125;
   var f=influenceFrame(ew,xx,zz);
   int entries=m.earlyEntries();
   for(var pd:f.background().candidates())ew.motions.put(pd.plate(),new PlateMotion.Record(pd.plate(),false,false,Double.NaN,Double.NaN,Double.NaN));
   check(VolcanicMemo.early(k,w,xx,zz).isEmpty(),"required missing candidate not zero");
   check(m.earlyEntries()==entries,"unknown not retained");
   ew.motions.clear();
   check(VolcanicMemo.early(k,w,xx,zz).equals(PairCrust.earlyAtModel(k,xx,zz,new Scratch(seed))),"recover known");
   check(VolcanicMemo.early(k2,w,x,z).equals(a)&&w.volcanicMemo!=m&&w.volcanicMemo.world.equals(k2),"full identity reset");
   if(args.length>1&&args[1].equals("strict")){
    var old=w.volcanicMemo;long misses=old.arcMisses;
    rejects(()->VolcanicMemo.arc(k,w,Long.MAX_VALUE,0));
    check(w.volcanicMemo==old&&old.arcMisses==misses,"invalid arc cannot change owner or counters");
   }
   rejects(()->VolcanicMemo.early(k,w,Double.NaN,z));
   rejects(()->VolcanicMemo.early(k,w,Math.nextUp(PairCrust.INTERNAL_MODEL_BOUND),z));
   rejects(()->VolcanicMemo.early(new WorldKey("foreign",seed+1,"overworld","test"),w,x,z));
   try(var session=ctx.openSession()){
    check(session.macroHeight(p).equals(ctx.macroHeight(p)),"same fresh macro");
    check(get(session,"scratch")!=null,"session owns state");
    session.close();check(get(session,"scratch")==null,"close releases source memo tree");
   }
  }
  System.out.println("PASS source memo actual eviction/lazy/full identity/unknown/recovery/close checks="+checks+" bank="+bank);
 }
}
