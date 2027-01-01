package tw.land;
import tw.core.WorldKey;
import java.io.*;
import java.math.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

public final class Slice03Gate {
 static final WorldKey W=new WorldKey("epoch-test",42,"overworld","rules-v1");
 static int checks;
 static void check(boolean b,String reason){checks++;if(!b)throw new AssertionError(reason);}
 static Cell cell(CellKey k,long x,long z,double y,double h){return new Cell(W,k,x,z,y,k.area(),Domain.LAND,h==0?Stock.KNOWN_ZERO:Stock.KNOWN,h);}
 static Snapshot two(double a,double b,double h){return new Snapshot(W,"U","source-v1",0,true,List.of(cell(new CellKey(-8,0,0,8),-1,0,a,h),cell(new CellKey(0,0,8,8),0,0,b,h)));}
 static Face contact(Cell a,Cell b,Axis axis,long line,long start,long end,double m){return new Face(W,a.key(),b.key(),axis,line,start,end,m,true);}
 static TopologyInput twoGraph(Snapshot s){return SealedSyntheticFixture.graph(s,List.of(contact(s.cells().getFirst(),s.cells().getLast(),Axis.X,0,0,8,1)));}
 static Manifest manifest(Snapshot s,TopologyInput t,double alpha,boolean single){
  Map<CellKey,Owner> own=new HashMap<>();for(Cell c:s.cells())own.put(c.key(),single?new Owner(0,0):Owner.of(c));
  return new Manifest(s,own,t,alpha,8);
 }
 static List<RegionPacket> packets(Manifest m){
  Snapshot s=m.expected();Map<Owner,List<Cell>> cells=new TreeMap<>();
  for(Cell c:s.cells()){Owner o=m.owners().get(c.key());cells.computeIfAbsent(o,k->new ArrayList<>()).add(c.withOwner(o.x(),o.z()));}
  List<RegionPacket> out=new ArrayList<>();
  for(var e:cells.entrySet()){
   Owner o=e.getKey();var f=m.topology().faces().stream().filter(i->o.equals(m.owners().get(i.a()))||o.equals(m.owners().get(i.b()))).toList();
   var b=m.topology().boundaries().stream().filter(i->o.equals(m.owners().get(i.cell()))).toList();
   out.add(new RegionPacket(o,s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),e.getValue(),f,b));
  }
  return out;
 }
 static RegionPacket changed(RegionPacket p,List<Cell> cells,List<Face> faces,List<Boundary> boundaries){return new RegionPacket(p.owner(),p.world(),p.sourceStage(),p.sourceVersion(),p.iteration(),cells,faces,boundaries);}
 static void noPublish(Settlement s,String label){check(s.status()!=Status.VALIDATED_CLOSED&&s.next()==null&&s.regions().isEmpty()&&s.transfers().isEmpty(),label);}
 static void physicalEqual(Snapshot a,Snapshot b){
  check(a.iteration()==b.iteration()&&a.cells().size()==b.cells().size(),"physical count");
  for(int i=0;i<a.cells().size();i++)check(a.cells().get(i).withOwner(0,0).equals(b.cells().get(i).withOwner(0,0)),"physical state invariant");
 }
 static BigDecimal stock(Snapshot s){return s.cells().stream().map(Cell::exactMobileVolume).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);}
 static void receipts(Settlement st){
  Map<Face,List<Receipt>> paired=new HashMap<>();
  for(RegionOutput o:st.regions()){
    BigDecimal dx=o.cells().stream().map(Output::exactSignedVolume).reduce(BigDecimal.ZERO,BigDecimal::add);
    BigDecimal r=o.receipts().stream().map(Receipt::signedVolume).reduce(BigDecimal.ZERO,BigDecimal::add);
    check(dx.compareTo(r)==0,"owner exact balance");
    for(Receipt x:o.receipts())paired.computeIfAbsent(x.face(),unused->new ArrayList<>()).add(x);
  }
  for(var e:paired.entrySet()){
   check(e.getValue().size()==2,"one pair");
   var x=e.getValue().getFirst();var y=e.getValue().getLast();
   check(x.signedVolume().add(y.signedVolume()).signum()==0&&x.iteration()==y.iteration()&&x.world().equals(y.world()),"paired signs/epoch");
   Transfer t=st.transfers().stream().filter(v->v.face().equals(e.getKey())).findFirst().orElseThrow();
   check(x.signedVolume().abs().compareTo(new BigDecimal(t.acceptedVolume()))==0,"actual transfer equality");
  }
 }
 static void rejectsCodec(byte[] b,String label)throws Exception{try{CheckpointCodec.decode(b);throw new AssertionError(label);}catch(IOException e){checks++;}}
 static byte[] resign(byte[] b)throws Exception{byte[] h=MessageDigest.getInstance("SHA-256").digest(Arrays.copyOf(b,b.length-32));System.arraycopy(h,0,b,b.length-32,32);return b;}
 static void gate(Path directory)throws Exception{
  Snapshot s=two(81,80,2);var t=twoGraph(s);var m=manifest(s,t,.25,false);var ps=packets(m);
  Settlement r=prepare(s,m,ps);check(r.status()==Status.VALIDATED_CLOSED,"cross-owner");
  check(r.transfers().size()==1&&r.regions().size()==2,"one physical transfer two outputs");receipts(r);
  check(stock(s).compareTo(stock(r.next()))==0,"closed volume");check(r.equals(prepare(s,m,ps.reversed())),"region reversal exact");
  var direct=step(s,t,.25,8);check(r.next().equals(direct.next())&&r.transfers().equals(direct.transfers()),"one kernel");
  var mp=manifest(s,t,.25,true);var single=prepare(s,mp,packets(mp));physicalEqual(r.next(),single.next());
  check(single.transfers().equals(r.transfers())&&single.regions().getFirst().receipts().isEmpty(),"reparent physical invariant");
  noPublish(prepare(s,m,List.of(ps.getFirst())),"missing region");
  noPublish(prepare(s,m,List.of(ps.getFirst(),ps.getFirst(),ps.getLast())),"duplicate region");
  var p=ps.getFirst();var q=ps.getLast();
  noPublish(prepare(s,m,List.of(changed(p,List.of(),p.incidentFaces(),p.boundaries()),q)),"missing cell");
  noPublish(prepare(s,m,List.of(changed(p,List.of(p.cells().getFirst(),p.cells().getFirst()),p.incidentFaces(),p.boundaries()),q)),"duplicate cell");
  noPublish(prepare(s,m,List.of(changed(p,p.cells(),List.of(),p.boundaries()),q)),"missing shared-face side");
  noPublish(prepare(s,m,List.of(changed(p,p.cells(),List.of(p.incidentFaces().getFirst(),p.incidentFaces().getFirst()),p.boundaries()),q)),"duplicate shared-face side");
  noPublish(prepare(s,m,List.of(changed(p,p.cells(),p.incidentFaces(),List.of()),q)),"missing exterior claim");
  var f=p.incidentFaces().getFirst();var wrong=new Face(W,f.a(),f.b(),f.axis(),f.coordinate(),f.begin(),f.end(),.5,true);
  noPublish(prepare(s,m,List.of(changed(p,p.cells(),List.of(wrong),p.boundaries()),q)),"different mobility side");
  noPublish(prepare(s,m,List.of(new RegionPacket(p.owner(),new WorldKey("foreign",42,"overworld","rules-v1"),p.sourceStage(),p.sourceVersion(),0,p.cells(),p.incidentFaces(),p.boundaries()),q)),"foreign packet");
  noPublish(prepare(s,m,List.of(new RegionPacket(p.owner(),W,p.sourceStage(),"old",0,p.cells(),p.incidentFaces(),p.boundaries()),q)),"old version");
  noPublish(prepare(s,m,List.of(new RegionPacket(p.owner(),W,p.sourceStage(),p.sourceVersion(),1,p.cells(),p.incidentFaces(),p.boundaries()),q)),"wrong epoch");
  noPublish(prepare(r.next(),m,ps),"stale expected state");
  var m2=manifest(r.next(),t,.25,false);noPublish(prepare(r.next(),m2,ps),"old packets into new epoch");
  var bs=new ArrayList<>(t.boundaries());var e=bs.getFirst();
  bs.set(0,new Boundary(W,e.cell(),e.axis(),e.coordinate(),e.begin(),e.end(),BoundaryPolicy.OPEN));
  var open=new TopologyInput(W,s.sourceStage(),s.sourceVersion(),t.faces(),bs);var mo=manifest(s,open,.25,false);
  noPublish(prepare(s,mo,packets(mo)),"OPEN cannot commit");
  bs.set(0,new Boundary(W,e.cell(),e.axis(),e.coordinate(),e.begin(),e.end(),BoundaryPolicy.UNKNOWN));
  var unk=manifest(s,new TopologyInput(W,s.sourceStage(),s.sourceVersion(),t.faces(),bs),.25,false);
  noPublish(prepare(s,unk,packets(unk)),"UNKNOWN cannot commit");
  noPublish(prepare(s,manifest(s,t,1,false),packets(manifest(s,t,1,false))),"CFL no publication");
  CheckpointStore store=new CheckpointStore(directory);store.initialize(s);
  byte[] before=Files.readAllBytes(directory.resolve("land.chk"));
  check(CheckpointCodec.decode(before).equals(s),"opening exact roundtrip");
  noPublish(store.commit(m,List.of(p)),"failed commit");
  check(Arrays.equals(before,Files.readAllBytes(directory.resolve("land.chk"))),"failed commit bytes unchanged");
  check(store.commit(m,ps).equals(r),"durable commit matches prep");
  CheckpointStore reopened=new CheckpointStore(directory);
  check(reopened.read().equals(r.next()),"reopen store exact");
  byte[] after=Files.readAllBytes(directory.resolve("land.chk"));
  noPublish(reopened.commit(m,ps),"replay after reopen");
  check(Arrays.equals(after,Files.readAllBytes(directory.resolve("land.chk"))),"replay cannot debit");
  check(reopened.commit(m2,packets(m2)).status()==Status.VALIDATED_CLOSED,"next epoch");
  try{store.initialize(s);throw new AssertionError("no overwrite");}catch(IOException ex){checks++;}
  byte[] bad=after.clone();bad[10]^=1;rejectsCodec(bad,"checksum");
  bad=after.clone();bad[7]=2;rejectsCodec(resign(bad),"version");
  rejectsCodec(Arrays.copyOf(after,after.length-1),"trunc");
  bad=Arrays.copyOf(after,after.length+1);rejectsCodec(resign(bad),"trailing");
  var reversed=new Snapshot(s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),s.declaredClosed(),s.cells().reversed());
  check(Arrays.equals(CheckpointCodec.encode(s),CheckpointCodec.encode(reversed)),"canonical checkpoint order");
  // Real shared coarse/fine faces and negative coordinates.
  var a=cell(new CellKey(-8,-8,0,0),-1,-1,81,2);var b=cell(new CellKey(0,-8,4,-4),0,-1,80,2);var c=cell(new CellKey(0,-4,4,0),0,0,79.5,2);
  var mixed=new Snapshot(W,"U","source-v1",0,true,List.of(a,b,c));
  var mg=SealedSyntheticFixture.graph(mixed,List.of(contact(a,b,Axis.X,0,-8,-4,1),contact(a,c,Axis.X,0,-4,0,.7),contact(b,c,Axis.Z,-4,0,4,.5)));
  var mm=manifest(mixed,mg,.03,false);var mixedR=prepare(mixed,mm,packets(mm));check(mixedR.status()==Status.VALIDATED_CLOSED,"mixed scale");receipts(mixedR);
  physicalEqual(mixedR.next(),step(mixed,mg,.03,8).next());
  var missing=manifest(mixed,SealedSyntheticFixture.graph(mixed,mg.faces().subList(0,2)),.03,false);
  noPublish(prepare(mixed,missing,packets(missing)),"missing actual fine internal face");
  for(Stock state:List.of(Stock.UNKNOWN_STOCK,Stock.PROVISIONAL_UNSETTLED,Stock.MODEL_ASSUMED)){
   Cell x=s.cells().getFirst();var changed=new Cell(W,x.key(),x.ownerX(),x.ownerZ(),x.worldZ(),x.area(),Domain.LAND,state,state==Stock.MODEL_ASSUMED?2:Double.NaN);
   var unknown=new Snapshot(W,"U","source-v1",0,true,List.of(changed,s.cells().getLast()));
   check(CheckpointCodec.decode(CheckpointCodec.encode(unknown)).equals(unknown),"unknown/provenance codec");
   var mu=manifest(unknown,t,.25,false);noPublish(prepare(unknown,mu,packets(mu)),"unknown/provisional no publication");
  }
  // Four independently owned receiver neighbors must share a single CFL gate.
  var center=cell(new CellKey(0,0,8,8),0,0,81,2);
  var left=cell(new CellKey(-8,0,0,8),-1,0,80,2);var right=cell(new CellKey(8,0,16,8),1,0,80,2);
  var down=cell(new CellKey(0,-8,8,0),0,-1,80,2);var up=cell(new CellKey(0,8,8,16),0,1,80,2);
  var four=new Snapshot(W,"U","source-v1",0,true,List.of(center,left,right,down,up));
  var fg=SealedSyntheticFixture.graph(four,List.of(contact(left,center,Axis.X,0,0,8,1),contact(center,right,Axis.X,8,0,8,1),contact(down,center,Axis.Z,0,0,8,1),contact(center,up,Axis.Z,8,0,8,1)));
  var badCfl=manifest(four,fg,.2,false);noPublish(prepare(four,badCfl,packets(badCfl)),"combined cross-owner CFL exceeds .5");
  var goodCfl=manifest(four,fg,.125,false);var good=prepare(four,goodCfl,packets(goodCfl));check(good.status()==Status.VALIDATED_CLOSED&&good.evidence().maxCfl()==.5,"joint exactly .5");receipts(good);
  // A donor with insufficient stock must budget ALL its regional faces together.
  var little=cell(center.key(),0,0,81,.01);
  var scarce=new Snapshot(W,"U","source-v1",0,true,List.of(little,left,right,down,up));
  var sm=manifest(scarce,fg,.2,false);var sr=prepare(scarce,sm,packets(sm));
  check(sr.status()==Status.VALIDATED_CLOSED,"stock-limited joint solve");
  check(stock(scarce).compareTo(stock(sr.next()))==0,"scarce exact inventory");receipts(sr);
  var staleCell=changed(p,List.of(new Cell(W,p.cells().getFirst().key(),p.owner().x(),p.owner().z(),82,64,Domain.LAND,Stock.KNOWN,2)),p.incidentFaces(),p.boundaries());
  noPublish(prepare(s,m,List.of(staleCell,q)),"exact cell tampering");
  // Normal and very small exact state survives restart and continuation.
  var micro=two(Math.nextUp(80.0),80,.01);var g=twoGraph(micro);
  var uninterrupted=micro;Snapshot restored=null;
  for(int i=1;i<=10000;i++){
   var old=uninterrupted;var next=step(old,g,1.0/8192,8);check(next.status()==Status.VALIDATED_CLOSED,"micro step");
   uninterrupted=next.next();
   if(i==4096){byte[] data=CheckpointCodec.encode(uninterrupted);restored=CheckpointCodec.decode(data);check(restored.equals(uninterrupted),"micro restore exact at4096");
    System.out.println("micro checkpoint bytes="+data.length+" exactB/V retained");}
   else if(i>4096){restored=step(restored,g,1.0/8192,8).next();check(restored.equals(uninterrupted),"continued exact restart path");}
  }
  check(stock(micro).compareTo(stock(uninterrupted))==0,"long stock");
  check(uninterrupted.cells().getFirst().exactBedrockVolume().equals(micro.cells().getFirst().exactBedrockVolume()),"long fixed B");
  System.out.println("Slice03 actual assertions="+checks+" PASS; 10000 micro steps + 5904 restarted path steps");
 }
 public static void main(String... args)throws Exception{
  Path dir=Path.of(args[0]);
  if(args.length==1){gate(dir);return;}
  if(args[1].startsWith("micro-")){
   Snapshot original=two(Math.nextUp(80.0),80,.01);var graph=twoGraph(original);var store=new CheckpointStore(dir);
   if(args[1].equals("micro-save")){
    Snapshot current=original;for(int i=0;i<4096;i++)current=step(current,graph,1.0/8192,8).next();
    store.initialize(current);System.out.println("saved real process epoch="+current.iteration()+" bytes="+Files.size(dir.resolve("land.chk")));return;
   }
   Snapshot fromDisk=store.read();check(fromDisk.iteration()==4096,"actual process restart epoch");
   Snapshot reference=original;
   for(int i=0;i<10000;i++){reference=step(reference,graph,1.0/8192,8).next();if(i>=4096)fromDisk=step(fromDisk,graph,1.0/8192,8).next();}
   check(reference.equals(fromDisk)&&Arrays.equals(CheckpointCodec.encode(reference),CheckpointCodec.encode(fromDisk)),"separate JVM restart exact");
   System.out.println("real process restarted 4096 to "+fromDisk.iteration()+" exact authority and canonical checkpoint BYTES identical");return;
  }
  Snapshot initial=two(81,80,2);Manifest m=manifest(initial,twoGraph(initial),.25,false);
  var store=new CheckpointStore(dir);
  if(args[1].equals("threads")){
    store.initialize(initial);
    var go=new java.util.concurrent.CountDownLatch(1);
    try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
      var a=pool.submit(()->{go.await();return new CheckpointStore(dir).commit(m,packets(m));});
      var b=pool.submit(()->{go.await();return new CheckpointStore(dir).commit(m,packets(m));});go.countDown();
      var aa=a.get();var bb=b.get();
      long successes=java.util.stream.Stream.of(aa,bb).filter(r->r.status()==Status.VALIDATED_CLOSED).count();
      check(successes==1&&store.read().iteration()==1,"two thread CAS");
      System.out.println("threads="+aa.status()+"/"+bb.status()+" epoch="+store.read().iteration());
    }return;
  }
  if(args[1].equals("init")){store.initialize(initial);System.out.println("epoch="+store.read().iteration());return;}
  if(args[1].equals("submit")){
    Settlement s=store.commit(m,packets(m));System.out.println("status="+s.status()+" epoch="+store.read().iteration());return;
  }
  throw new IllegalArgumentException();
 }
}
