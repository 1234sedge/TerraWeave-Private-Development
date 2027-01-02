package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage.Grid;
import tw.land.LandResidual;
import tw.land.EpochSettlement;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;
import static tw.experiment.E1AssumedSlopeTransport.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class E1Independent {
 static final BigDecimal ZERO=BigDecimal.ZERO,ONE=BigDecimal.ONE;
 static int ckCount,illegal,passed,provisional,hold,unknown,failed,oldBarrierReject,concurrent;
 static OptionalDouble o(double n){return OptionalDouble.of(n);}
 static void ck(boolean b){if(!b)throw new AssertionError("check "+ckCount);ckCount++;}
 static void eq(BigDecimal a,BigDecimal b){if(a.compareTo(b)!=0)throw new AssertionError(a+" != "+b);ckCount++;}
 static void bits(double a,double b){if(Double.doubleToRawLongBits(a)!=Double.doubleToRawLongBits(b))throw new AssertionError(Double.toHexString(a)+" != "+Double.toHexString(b));ckCount++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("accepted illegal");}catch(IllegalArgumentException expected){illegal++;}}
 static BigDecimal ex(double x){return x==0?ZERO:new BigDecimal(x);}
 static EpochSettlement.Owner owner(CellKey k){return new EpochSettlement.Owner(Math.floorDiv(k.x0(),16),Math.floorDiv(k.z0(),16));}
 static String edge(CellKey d,CellKey r){return d.x0()+"/"+d.z0()+"/"+r.x0()+"/"+r.z0();}
 static Map<String,Map<String,Double>> load(Path p)throws Exception{
  var ans=new HashMap<String,Map<String,Double>>();var rows=Files.readAllLines(p);
  for(String line:rows.subList(1,rows.size())){
   String[] t=line.split("\t");var a=ans.computeIfAbsent(t[0]+"/"+t[1],x->new HashMap<>());ck(a.put(String.join("/",Arrays.copyOfRange(t,2,6)),Double.valueOf(t[6]))==null);
  }
  return ans;
 }
 static void barrier(EpochSettlement.Settlement p,Status expected){ck(p.status()==expected&&p.next()==null&&p.regions().isEmpty()&&p.transfers().isEmpty()&&p.evidence()==null);oldBarrierReject++;}
 static void exactOpening(Diagnostic d,AirReferenceScope h0,Grid grid,double stock){
  var s=d.opening();ck(s.world().equals(h0.revision().profile().world())&&s.iteration()==0&&s.cells().size()==grid.size());
  for(int i=0;i<grid.size();i++){
   var c=grid.column(i);var o=s.cells().get(i);var source=h0.sampleAt(c);
   ck(o.key().equals(E1RawWitness.key(c))&&o.world().equals(s.world())&&o.domain()==Domain.LAND&&o.stock()==Stock.MODEL_ASSUMED);
   ck(o.ownerX()==Math.floorDiv(c.x(),16)&&o.ownerZ()==Math.floorDiv(c.z(),16));
   bits(o.area(),1);bits(o.worldZ(),source.bed().solidTopY().orElseThrow());bits(o.thickness(),stock);
   eq(o.exactMobileVolume(),ex(stock));eq(o.exactBedrockVolume(),ex(o.worldZ()).subtract(ex(stock)));eq(o.surfaceVolumeNumerator(),ex(o.worldZ()));
   ck(source.water().state()==WaterState.UNKNOWN&&source.water().waterHeadY().isEmpty());
  }
 }
 static void verify(Diagnostic d,AirReferenceScope h0,Grid g,double stock,Map<String,Double> expected){
  exactOpening(d,h0,g,stock);var r=d.residual();var topology=d.topology();ck(r.status()==Status.PROVISIONAL_NO_PUBLISH&&r.next()!=null&&r.next().iteration()==1&&r.next().declaredClosed());
  ck(topology.faces().size()==g.height()*(g.width()-1)+g.width()*(g.height()-1)&&topology.boundaries().size()==g.boundaryFaces());
  ck(r.topology().interiorLength()==topology.faces().size()&&r.topology().sealedLength()==topology.boundaries().size()&&r.topology().openLength()==0&&r.topology().unknownLength()==0&&r.topology().missingLength()==0);
  var before=new HashMap<CellKey,Cell>();for(var c:d.opening().cells())before.put(c.key(),c);
  var after=new HashMap<CellKey,Cell>();for(var c:r.next().cells())after.put(c.key(),c);
  var net=new HashMap<CellKey,BigDecimal>();var out=new HashMap<CellKey,BigDecimal>();var cross=new HashMap<EpochSettlement.Owner,BigDecimal>();
  var moved=new HashSet<String>();int crossCount=0;
  for(var t:r.transfers()){
   var a=before.get(t.donor());var b=before.get(t.receiver());String k=edge(t.donor(),t.receiver());ck(expected.containsKey(k)&&moved.add(k));
   bits(t.acceptedVolume(),expected.get(k));ck(t.acceptedVolume()>0&&a.surfaceVolumeNumerator().compareTo(b.surfaceVolumeNumerator())>0);
   ck(Math.abs(a.key().x0()-b.key().x0())+Math.abs(a.key().z0()-b.key().z0())==1);
   BigDecimal v=ex(t.acceptedVolume());net.merge(a.key(),v.negate(),BigDecimal::add);net.merge(b.key(),v,BigDecimal::add);out.merge(a.key(),v,BigDecimal::add);
   var oa=owner(a.key());var ob=owner(b.key());if(!oa.equals(ob)){cross.merge(oa,v.negate(),BigDecimal::add);cross.merge(ob,v,BigDecimal::add);crossCount++;}
  }
  ck(moved.size()==expected.size()&&crossCount==r.receipts().size());
  BigDecimal total=ZERO,stock0=ZERO,stock1=ZERO,height0=ZERO,height1=ZERO;
  var ownDelta=new HashMap<EpochSettlement.Owner,BigDecimal>();
  for(var o:r.outputs()){
   var a=before.get(o.next().key());var b=after.get(a.key());var x=net.getOrDefault(a.key(),ZERO);
   ck(o.next().equals(b)&&b.stock()==Stock.MODEL_ASSUMED&&b.domain()==Domain.LAND);
   eq(o.exactSignedVolume(),x);eq(b.exactMobileVolume(),a.exactMobileVolume().add(x));eq(b.exactBedrockVolume(),a.exactBedrockVolume());
   ck(b.exactMobileVolume().signum()>=0&&out.getOrDefault(a.key(),ZERO).compareTo(a.exactMobileVolume())<=0);
   ck(b.surfaceVolumeNumerator().compareTo(ex(h0.revision().profile().minBlockY()))>=0&&b.surfaceVolumeNumerator().compareTo(ex(h0.revision().profile().maxBlockYExclusive()))<=0);
   total=total.add(x);stock0=stock0.add(a.exactMobileVolume());stock1=stock1.add(b.exactMobileVolume());height0=height0.add(a.surfaceVolumeNumerator());height1=height1.add(b.surfaceVolumeNumerator());
   ownDelta.merge(owner(a.key()),x,BigDecimal::add);
  }
  eq(total,ZERO);eq(stock0,stock1);eq(height0,height1);ck(stock0.compareTo(ex(stock).multiply(ex(g.size())))==0);
  for(var e:ownDelta.entrySet())eq(e.getValue(),cross.getOrDefault(e.getKey(),ZERO));
  for(var receipt:r.receipts())ck(moved.contains(edge(receipt.transfer().donor(),receipt.transfer().receiver()))&&receipt.fromX()==owner(receipt.transfer().donor()).x()&&receipt.toX()==owner(receipt.transfer().receiver()).x()&&receipt.fromZ()==owner(receipt.transfer().donor()).z()&&receipt.toZ()==owner(receipt.transfer().receiver()).z());
  ck(r.evidence().maxCfl()<=.5&&r.evidence().varianceAfter()<=r.evidence().varianceBefore()+1e-10);
  barrier(d.publicationCheck(),Status.PROVISIONAL_NO_PUBLISH);provisional++;passed++;
 }
 static void checkPacketNegatives(Diagnostic d){
  var p=d.packets();var s=d.opening();var m=d.manifest();
  barrier(EpochSettlement.prepare(s,m,p),Status.PROVISIONAL_NO_PUBLISH);
  var reverse=new ArrayList<>(p);Collections.reverse(reverse);barrier(EpochSettlement.prepare(s,m,reverse),Status.PROVISIONAL_NO_PUBLISH);
  var dup=new ArrayList<>(p);dup.add(p.getFirst());barrier(EpochSettlement.prepare(s,m,dup),Status.FAILED_NO_PUBLISH);
  barrier(EpochSettlement.prepare(s,m,p.subList(1,p.size())),Status.FAILED_NO_PUBLISH);
  var first=p.getFirst();var stale=new EpochSettlement.RegionPacket(first.owner(),first.world(),first.sourceStage(),first.sourceVersion(),first.iteration()+1,first.cells(),first.incidentFaces(),first.boundaries());var list=new ArrayList<>(p);list.set(0,stale);barrier(EpochSettlement.prepare(s,m,list),Status.FAILED_NO_PUBLISH);
  if(!first.incidentFaces().isEmpty()){
   var faces=first.incidentFaces().subList(1,first.incidentFaces().size());var missing=new EpochSettlement.RegionPacket(first.owner(),first.world(),first.sourceStage(),first.sourceVersion(),first.iteration(),first.cells(),faces,first.boundaries());var bad=new ArrayList<>(p);bad.set(0,missing);barrier(EpochSettlement.prepare(s,m,bad),Status.FAILED_NO_PUBLISH);
  }
  // Even if a conditional next is supplied as current, the frozen epoch manifest is stale and cannot publish.
  barrier(EpochSettlement.prepare(d.residual().next(),m,p),Status.FAILED_NO_PUBLISH);
 }
 static Scenario trial(CandidateRevision r,Grid g,String id,double thickness,double mobility,double alpha,BoundaryPolicy p){return new Scenario(id,r,g,o(thickness),mobility,alpha,p);}
 static void negatives(Scope scope,AirReferenceScope h0,Grid g){
  var rev=h0.revision();var wrong=E1RawWitness.m(rev.profile().world().seed(),1).revision();var foreign=E1RawWitness.m(rev.profile().world().seed()==42?E1RawWitness.GOLD:42,0).revision();
  for(String id:List.of(""," ","bad|H=1","bad\nline","地脉","x".repeat(129)))bad(()->trial(rev,g,id,1,1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  bad(()->scope.run(null));bad(()->scope.run(trial(wrong,g,"wrong",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX)));bad(()->scope.run(trial(foreign,g,"foreign",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX)));
  bad(()->E1AssumedSlopeTransport.bind(h0,wrong,g));bad(()->E1AssumedSlopeTransport.bind(h0,foreign,g));bad(()->E1AssumedSlopeTransport.bind(h0,rev,new Grid(g.x0(),g.z0(),2,2,2)));bad(()->E1AssumedSlopeTransport.bind(h0,rev,new Grid(g.x0()+g.width()+1,g.z0(),1,1,1)));
  bad(()->scope.run(trial(rev,new Grid(g.x0()+1,g.z0(),g.width(),g.height(),1),"outside",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX)));
  for(double x:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
   bad(()->trial(rev,g,"badT",x,1,.125,BoundaryPolicy.SEALED_NO_FLUX));bad(()->trial(rev,g,"badM",1,x,.125,BoundaryPolicy.SEALED_NO_FLUX));bad(()->trial(rev,g,"badA",1,1,x,BoundaryPolicy.SEALED_NO_FLUX));
  }
  bad(()->trial(rev,g,"mobility",1,Math.nextUp(1.0),.125,BoundaryPolicy.SEALED_NO_FLUX));
  var raw=scope.run(new Scenario("unknown-stock",rev,g,OptionalDouble.empty(),1,.125,BoundaryPolicy.SEALED_NO_FLUX));ck(raw.status()==StudyStatus.UNKNOWN_STOCK);unknown++;
  var diag=raw.diagnostic().orElseThrow();ck(diag.residual().transfers().isEmpty()&&diag.opening().cells().stream().allMatch(a->a.domain()==Domain.UNKNOWN_DOMAIN&&a.stock()==Stock.UNKNOWN_STOCK&&a.exactMobileVolume()==null&&Double.isNaN(a.thickness())));
  barrier(diag.publicationCheck(),Status.UNKNOWN_NO_PUBLISH);
  for(var p:List.of(BoundaryPolicy.OPEN,BoundaryPolicy.UNKNOWN)){
   Study a=scope.run(trial(rev,g,"incomplete"+p,1,1,.125,p));ck(a.status()==StudyStatus.HOLD_INCOMPLETE_BOUNDARY);hold++;
   var d=a.diagnostic().orElseThrow();ck(d.residual().status()==Status.PROVISIONAL_NO_PUBLISH&&!d.residual().next().declaredClosed());barrier(d.publicationCheck(),Status.PROVISIONAL_NO_PUBLISH);
   ck(p==BoundaryPolicy.OPEN?d.residual().topology().openLength()==g.boundaryFaces():d.residual().topology().unknownLength()==g.boundaryFaces());
  }
  Study excessive=scope.run(trial(rev,g,"too-much",Double.MAX_VALUE,1,.125,BoundaryPolicy.SEALED_NO_FLUX));ck(excessive.status()==StudyStatus.FAILED_NO_PUBLISH&&excessive.diagnostic().isEmpty());failed++;
  Study big=scope.run(trial(rev,g,"overflow",1,1,Double.MAX_VALUE,BoundaryPolicy.SEALED_NO_FLUX));ck(big.status()==StudyStatus.FAILED_NO_PUBLISH);failed++;barrier(big.diagnostic().orElseThrow().publicationCheck(),Status.FAILED_NO_PUBLISH);
 }
 static void datum(boolean reverse){
  var g=new Grid(20466,9200,1,1,1);var h=E1RawWitness.h0(E1RawWitness.m(E1RawWitness.GOLD,0),g,reverse);
  double top=h.sampleAt(g.column(0)).bed().solidTopY().orElseThrow(),thick=top-h.revision().profile().minBlockY();
  ck(ex(top).subtract(ex(thick)).compareTo(ex(h.revision().profile().minBlockY()))<0);
  var s=E1AssumedSlopeTransport.bind(h,h.revision(),g);
  var no=s.run(trial(h.revision(),g,"exact-edge",thick,1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  ck(no.status()==StudyStatus.FAILED_NO_PUBLISH&&no.diagnostic().isEmpty());failed++;
  double safe=Math.nextDown(thick);
  var yes=s.run(trial(h.revision(),g,"just-inside",safe,1,.125,BoundaryPolicy.SEALED_NO_FLUX));ck(yes.status()==StudyStatus.MODEL_ASSUMED_PROVISIONAL);verify(yes.diagnostic().orElseThrow(),h,g,safe,Map.of());
  // Actual point below model sea plane remains a numeric LAND *assumption*, not a real land classification.
  var oceanG=new Grid(0,0,1,1,1);var ocean=E1RawWitness.h0(E1RawWitness.m(E1RawWitness.GOLD,0),oceanG,reverse);
  ck(ocean.sampleAt(oceanG.column(0)).bed().solidTopY().orElseThrow()<ocean.revision().profile().seaSurfaceY());
  var oceanStudy=E1AssumedSlopeTransport.bind(ocean,ocean.revision(),oceanG).run(trial(ocean.revision(),oceanG,"below-datum-assumption",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  ck(oceanStudy.status()==StudyStatus.MODEL_ASSUMED_PROVISIONAL);verify(oceanStudy.diagnostic().orElseThrow(),ocean,oceanG,1,Map.of());
  // Real source at same coordinate with narrower test datum cannot represent the old negative macro prior.
  var prof=new VerticalProfile(ocean.revision().profile().world(),"narrow-H0-test",0,320,63);var map=new InitialSurfaceH0.Mapping(prof,0,160,64,304);var missing=E1RawWitness.h0(map,oceanG,reverse);
  ck(missing.sampleAt(oceanG.column(0)).status()==InitialSurfaceH0.Status.UNREPRESENTABLE_DATUM);
  var missingStudy=E1AssumedSlopeTransport.bind(missing,missing.revision(),oceanG).run(trial(missing.revision(),oceanG,"actual-unrepresentable-H0",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  ck(missingStudy.status()==StudyStatus.UNKNOWN_SOURCE&&missingStudy.diagnostic().isEmpty());unknown++;
 }
 public static void main(String[] args)throws Exception{
  boolean reverse=args[0].equals("reverse");var expected=load(Path.of(args[1]));
  var sites=new ArrayList<>(E1RawWitness.sites());if(reverse)Collections.reverse(sites);
  var out=new TreeMap<String,String>();
  for(var site:sites){
   var g=site.grid();var h=E1RawWitness.h0(E1RawWitness.m(site.seed(),0),g,reverse);var scope=E1AssumedSlopeTransport.bind(h,h.revision(),g);
   for(String name:List.of("standard","thin","zero_stock","zero_alpha","zero_mobility")){
    double stock=name.equals("thin")?1.0/32:name.equals("zero_stock")?0:1,alpha=name.equals("zero_alpha")?0:.125,mob=name.equals("zero_mobility")?0:1;
    var sc=trial(h.revision(),g,name,stock,mob,alpha,BoundaryPolicy.SEALED_NO_FLUX);
    var study=scope.run(sc);ck(study.status()==StudyStatus.MODEL_ASSUMED_PROVISIONAL&&study.scenario()==sc);
    Diagnostic d=study.diagnostic().orElseThrow();verify(d,h,g,stock,expected.getOrDefault(site.label()+"/"+name,Map.of()));
    var repeat=scope.run(sc);ck(repeat.diagnostic().orElseThrow().residual().equals(d.residual()));
    if(name.equals("standard"))checkPacketNegatives(d);
    out.put(site.label()+"/"+name,Double.toHexString(d.residual().evidence().movedVolume())+" "+d.residual().transfers().size()+" "+d.residual().receipts().size());
   }
   negatives(scope,h,g);
  }
  datum(reverse);
  // Independent concurrent pure runs on same read-only H0 source scope.
  var g=new Grid(20860,-9604,9,9,1);var h=E1RawWitness.h0(E1RawWitness.m(E1RawWitness.GOLD,0),g,reverse);
  var scope=E1AssumedSlopeTransport.bind(h,h.revision(),g);var sc=trial(h.revision(),g,"parallel",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX);
  var ref=scope.run(sc).diagnostic().orElseThrow().residual();
  try(var pool=Executors.newFixedThreadPool(4)){
   var f=new ArrayList<Future<Boolean>>();for(int i=0;i<8;i++)f.add(pool.submit(()->scope.run(sc).diagnostic().orElseThrow().residual().equals(ref)));
   for(var x:f){ck(x.get());concurrent++;}
  }
  out.forEach((k,v)->System.out.println(k+" "+v));
  System.out.printf("E1_INDEPENDENT_PASS checks=%d illegal=%d diagnosticPassed=%d provisional=%d openHold=%d unknown=%d failed=%d barrierRejections=%d concurrent=%d%n",ckCount,illegal,passed,provisional,hold,unknown,failed,oldBarrierReject,concurrent);
 }
}
