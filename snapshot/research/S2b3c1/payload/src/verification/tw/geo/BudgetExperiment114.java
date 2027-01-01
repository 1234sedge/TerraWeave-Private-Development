package tw.geo;
import java.util.*;import java.security.*;import java.lang.management.*;import com.sun.management.ThreadMXBean;import tw.core.WorldKey;import static tw.geo.ChunkSupportBudget.*;
public final class BudgetExperiment114{
 static final ThreadMXBean MX=(ThreadMXBean)ManagementFactory.getThreadMXBean();
 record Mark(long wall,long cpu,long alloc){}
 static Mark now(){return new Mark(System.nanoTime(),MX.getCurrentThreadCpuTime(),MX.getCurrentThreadAllocatedBytes());}
 static Mark delta(Mark a){var b=now();return new Mark(b.wall-a.wall,b.cpu-a.cpu,b.alloc-a.alloc);}
 record Counts(int hits,int misses,int tileHits,int tileMisses){Counts minus(Counts b){return new Counts(hits-b.hits,misses-b.misses,tileHits-b.tileHits,tileMisses-b.tileMisses);}}
 static Counts count(PlateGeometry.Scratch w){var m=w.macroGrid;return m==null?new Counts(0,0,0,0):new Counts(m.nodeHits,m.nodeMisses,m.tileHits,m.tileMisses);}
 static Counts count(CacheStats s){return new Counts(s.hits(),s.misses(),s.tileHits(),s.tileMisses());}
 record Row(OptionalDouble height,OptionalDouble smooth,List<ParentSupport> parents){}
 static final long[] SEEDS={6542668978087074185L,42,-6139345139156314073L};
 static final List<List<Chunk>> GROUPS=List.of(List.of(new Chunk(-18000,-13824)),
   List.of(new Chunk(-17808,-13712),new Chunk(-17792,-13712),new Chunk(-17808,-13696),new Chunk(-17792,-13696)),
   List.of(new Chunk(29999984,29999984)),List.of(new Chunk(-30000000,-30000000)));
 static void feed(MessageDigest m,Object s){m.update(String.valueOf(s).getBytes(java.nio.charset.StandardCharsets.UTF_8));m.update((byte)0);}
 static String digest(List<Row> r)throws Exception{
  if(r.size()!=256)throw new AssertionError("all columns");var md=MessageDigest.getInstance("SHA-256");
  for(Row v:r){if(v.height.isEmpty()||v.smooth.isEmpty())throw new AssertionError("actual unknown not settled");
   feed(md,Long.toHexString(Double.doubleToRawLongBits(v.height.getAsDouble())));feed(md,Long.toHexString(Double.doubleToRawLongBits(v.smooth.getAsDouble())));
   for(var c:v.parents){feed(md,Long.toHexString(Double.doubleToRawLongBits(c.landFrac())));for(double y:new double[]{c.planetary().land(),c.planetary().elevation(),c.planetary().depth()})feed(md,Long.toHexString(Double.doubleToRawLongBits(y)));}
  }return HexFormat.of().formatHex(md.digest());
 }
 static List<Row> direct(ClimateTerrainSupport a,Footprint f){
  var ps=new LinkedHashMap<K,ParentSupport>();
  for(K p:f.parents){
   var v=parent(a.world,p,a.landFrac512(p.x(),p.z()),c->gaussian(p,c,q->MacroGrid4.planetaryNode(a.world,q.parent().x(),q.parent().z(),q.corner(),q.dx(),q.dz(),a.scratch)));
   if(v.isEmpty())throw new IllegalStateException("actual unknown direct parent "+p);ps.put(p,v.orElseThrow());
  }
  var out=new ArrayList<Row>(256);Chunk ch=f.chunk;
  for(int z=ch.wz();z<ch.wz()+16;z++)for(int x=ch.wx();x<ch.wx()+16;x++){
   var p=bilinear(2.0*x,2.0*z,512).stream().map(ps::get).toList();
   out.add(new Row(a.heightBilinear(2.0*x,2.0*z),a.smoothedHeight(2.0*x,2.0*z),p));
  }return out;
 }
 static List<Row> consume(WorldKey w,Chunk ch,Receipt r){
  r.check(w,ch);var a=new BudgetA2Consumer(r::cell);var out=new ArrayList<Row>(256);
  for(int z=ch.wz();z<ch.wz()+16;z++)for(int x=ch.wx();x<ch.wx()+16;x++){
   var p=bilinear(2.0*x,2.0*z,512).stream().map(r::parent).toList();
   out.add(new Row(a.heightBilinear(2.0*x,2.0*z),a.smoothedHeight(2.0*x,2.0*z),p));
  }return out;
 }
 static void emit(long seed,int group,int ix,String stage,Mark mark,Counts n,long n256,long n1024,String d){
  System.out.printf(Locale.ROOT,"M\t%d\t%d\t%d\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%s%n",seed,group,ix,stage,mark.wall,mark.cpu,mark.alloc,n.hits,n.misses,n.tileHits,n.tileMisses,n256,n1024,d);
 }
 static Counts ZERO=new Counts(0,0,0,0);
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] a)throws Exception{
  MX.setThreadCpuTimeEnabled(true);MX.setThreadAllocatedMemoryEnabled(true);
  System.out.println("# M seed group chunkIndex stage wall_ns cpu_ns alloc_B nodeHit nodeMiss tileHit tileMiss typedNew256 typedNew1024 digest; sequential budget observations not TPS or formal percentiles");
  int total=0,negative=0;
  for(long seed:SEEDS)for(int group=0;group<GROUPS.size();group++){
   var chunks=GROUPS.get(group);var w=new WorldKey("budget114",seed,"overworld","A2c finite receipt");
   Mark t=now();var p=new Producer(w,chunks);var setup=delta(t);emit(seed,group,-1,"receipt-owner-setup",setup,ZERO,0,0,"-");
   t=now();var warm=new ClimateTerrainSupport(w);emit(seed,group,-1,"direct-neighbor-owner-setup",delta(t),ZERO,0,0,"-");
   Receipt retained=null;List<Row> retainedRows=null;
   try(p){
    for(int i=0;i<chunks.size();i++){
     Chunk ch=chunks.get(i);Footprint f=new Footprint(ch);System.out.printf("F\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d%n",seed,group,i,ch.wx(),ch.wz(),f.hReads,f.smoothReads,f.parentReads,f.cells.size(),f.parents.size(),f.corners.size(),f.nodes.size());
     t=now();var cold=new ClimateTerrainSupport(w);var d=direct(cold,f);var dt=delta(t);String hash=digest(d);emit(seed,group,i,"direct-cold",dt,count(cold.scratch),0,0,hash);
     var c0=count(warm.scratch);t=now();var wd=direct(warm,f);var wt=delta(t);ck(wd.equals(d),"direct neighbor exact");emit(seed,group,i,"direct-neighbor",wt,count(warm.scratch).minus(c0),0,0,digest(wd));
     c0=count(p.cacheStats());long x0=p.source256(),z0=p.source1024();t=now();var r=p.build(ch).orElseThrow();var bt=delta(t);
     ck(p.source256()>=x0&&p.source1024()>=z0,"source counters");emit(seed,group,i,"receipt-build",bt,count(p.cacheStats()).minus(c0),p.source256()-x0,p.source1024()-z0,"-");
     t=now();var v=consume(w,ch,r);var ct=delta(t);ck(v.equals(d),"receipt values exact");
     emit(seed,group,i,"receipt-consume",ct,ZERO,0,0,digest(v));
     t=now();var hot=consume(w,ch,r);var ht=delta(t);ck(hot.equals(d),"hot exact");emit(seed,group,i,"receipt-hot",ht,ZERO,0,0,digest(hot));
     ck(r.cells().keySet().equals(f.cells)&&r.parents().keySet().equals(f.parents),"finite exact receipt keys");
     if(i==0){retained=r;retainedRows=d;}
     total++;
    }
    ck(p.cells.keySet().equals(p.allowedCells)&&p.nodes.keySet().equals(p.allowedNodes)&&p.corners.keySet().equals(p.allowedCorners)&&p.parents.keySet().equals(p.allowedParents),"actual complete region footprint");
    System.out.printf("R\t%d\t%d\t%d\t%d\t%d\t%d%n",seed,group,p.cells.size(),p.nodes.size(),p.corners.size(),p.parents.size());
   }
   ck(consume(w,retained.chunk(),retained).equals(retainedRows),"immutable receipt after producer close");
   try{consume(new WorldKey("foreign",seed,"overworld","A2c finite receipt"),retained.chunk(),retained);throw new AssertionError("foreign receipt accepted");}catch(IllegalArgumentException good){negative++;}
   try{p.build(chunks.get(0));throw new AssertionError("closed producer accepted");}catch(IllegalArgumentException good){negative++;}
   try(var missing=new Producer(w,List.of(chunks.get(0)))){missing.syntheticMissing=new Footprint(chunks.get(0)).cells.iterator().next();ck(missing.build(chunks.get(0)).isEmpty()&&!missing.cacheStats().active()&&missing.cells.isEmpty()&&missing.nodes.isEmpty(),"synthetic missing no settlement");negative++;}
  }
  ck(total==21,"complete fixed chunk coverage");System.err.printf("PASS actual finite chunk support %d chunks / %d columns, negatives=%d, all direct/receipt/hot exact; not complete climate%n",total,total*256,negative);
 }
}
