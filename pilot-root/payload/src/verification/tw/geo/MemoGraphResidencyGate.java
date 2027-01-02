package tw.geo;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.Scratch;
import static tw.geo.TectonicContext.Point;
/** Actual bounded owner graph residency; entry/reference counts, not exact heap byte attribution. */
public final class MemoGraphResidencyGate {
 record Size(int scratch,int fine,int lobes,int motion,int plans,int refs,int early,int arc,int guarded,int hotspot,int grid){
   Size plus(Size b){return new Size(scratch+b.scratch,fine+b.fine,lobes+b.lobes,motion+b.motion,plans+b.plans,refs+b.refs,early+b.early,arc+b.arc,guarded+b.guarded,hotspot+b.hotspot,grid+b.grid);}
   Size max(Size b){return new Size(Math.max(scratch,b.scratch),Math.max(fine,b.fine),Math.max(lobes,b.lobes),Math.max(motion,b.motion),Math.max(plans,b.plans),Math.max(refs,b.refs),Math.max(early,b.early),Math.max(arc,b.arc),Math.max(guarded,b.guarded),Math.max(hotspot,b.hotspot),Math.max(grid,b.grid));}
 }
 static final Size ZERO=new Size(0,0,0,0,0,0,0,0,0,0,0);
 static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static Size walk(Scratch w,IdentityHashMap<Scratch,Boolean> seen,int depth)throws Exception{
  if(w==null)return ZERO;
  check(seen.put(w,true)==null,"scratch alias or cycle");check(depth<=2,"unexpected nesting depth");
  check(w.fine.size()<=1024&&w.continent.size()<=1024&&w.motions.size()<=1024,"old per-owner bounded map");
  check(w.driftPlanCount<=32&&w.driftPlanRefs<=192,"old bounded plan bank");
  var m=w.volcanicMemo;int e=m==null?0:m.earlyEntries(),a=m==null?0:m.arcEntries(),g=m==null?0:m.guardedEntries();
  check(e<=8&&a<=8&&g<=4,"source entry budget");
  var here=new Size(1,w.fine.size(),w.continent.size(),w.motions.size(),w.driftPlanCount,w.driftPlanRefs,e,a,g,w.hotspotWindow==null?0:1,w.macroGrid==null?0:1);
  if(m==null)return here;
  check(m.world.seed()==w.seed,"same owner seed");
  return here.plus(walk((Scratch)get(m,"earlyWork"),seen,depth+1)).plus(walk((Scratch)get(m,"guardedWork"),seen,depth+1));
 }
 record Result(Size peak,Size finalSize,int known,long outputBits){}
 static Result work(int index,int count,CyclicBarrier done) throws Exception{
  long seed=new long[]{6542668978087074185L,42,-6139345139156314073L}[index%3];
  var ctx=new TectonicContext(new WorldKey("residency-"+index,seed,"overworld","09.5"));
  var rng=new Random(90051+index);Size peak=ZERO,finalSize=ZERO;int known=0;long bits=0;
  try(var s=ctx.openSession()){
   for(int i=0;i<count;i++){
    Point p=i%3==0?new Point(seed==42?-9216+i*2:seed<0?7680+i*2:-5120+i*2,seed==42?-6144:seed<0?-9216:-19456):new Point(rng.nextInt(60000001)-30000000,rng.nextInt(60000001)-30000000);
    var sample=s.macroHeight(p);if(sample.heightY().isPresent()){known++;bits^=Double.doubleToRawLongBits(sample.heightY().getAsDouble());}
    var size=walk((Scratch)get(s,"scratch"),new IdentityHashMap<>(),0);
    check(size.scratch<=4,"max four scratch graph");peak=peak.max(size);finalSize=size;
   }
   done.await(120,TimeUnit.SECONDS);
   s.close();check(get(s,"scratch")==null,"owner graph release from session");
  }
  return new Result(peak,finalSize,known,bits);
 }
 public static void main(String[] a)throws Exception{
  int workers=Integer.parseInt(a[0]),count=Integer.parseInt(a[1]);
  check(Set.of(1,2,4,8).contains(workers)&&count>=32&&count<=1024,"explicit bounded workload");
  var pool=Executors.newFixedThreadPool(workers);var barrier=new CyclicBarrier(workers);var fs=new ArrayList<Future<Result>>();
  try{
   for(int i=0;i<workers;i++){int j=i;fs.add(pool.submit(()->work(j,count,barrier)));}
   Size sumPeak=ZERO,finalSize=ZERO;int known=0;
   for(int i=0;i<workers;i++){var r=fs.get(i).get(180,TimeUnit.SECONDS);System.out.println("owner="+i+" "+r);sumPeak=sumPeak.plus(r.peak);finalSize=finalSize.plus(r.finalSize);known+=r.known;}
   check(known==workers*count,"all actual queries known");System.out.println("PASS workers="+workers+" points="+known+" sumOfIndividualPeaks="+sumPeak+" concurrentFinalSize="+finalSize+" released="+workers);
  }finally{pool.shutdownNow();check(pool.awaitTermination(15,TimeUnit.SECONDS),"pool shutdown");}
 }
}
