package tw.experiment;
import tw.core.*;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import tw.land.*;
import tw.hydro.SurfaceDrainage;
import static tw.hydro.SurfaceDrainage.Grid;
import static tw.surface.SurfaceContract.*;
import java.util.*;
import java.nio.file.*;
import java.math.BigDecimal;

public class I1Independent {
 static final long GOLD=6542668978087074185L;
 static int checks,illegal;
 static void ck(boolean b){if(!b)throw new AssertionError("check#"+checks);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("accepted invalid#"+checks);}catch(IllegalArgumentException expected){illegal++;}}
 static void bits(double a,double b){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b));}
 static void exact(BigDecimal a,BigDecimal b){ck(a.compareTo(b)==0);}
 static InitialSurfaceH0.Mapping map(WorldKey w,long ep,double upper){return new InitialSurfaceH0.Mapping(new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63),ep,160,64,upper);}
 static WorldKey legacy(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
 static List<Column> cols(Grid g,boolean reverse){var x=new ArrayList<Column>();for(int i=0;i<g.size();i++)x.add(g.column(i));if(reverse)Collections.reverse(x);return x;}
 static List<H3AssumedRunoff.Supply> supply(CandidateRevision r,Grid g,boolean reverse){var x=new ArrayList<H3AssumedRunoff.Supply>();for(var c:cols(g,reverse))x.add(new H3AssumedRunoff.Supply(r,c,OptionalLong.of(4),OptionalLong.of(1)));return x;}
 static H3AssumedRunoff.Scenario hs(CandidateRevision r,Grid g){return new H3AssumedRunoff.Scenario("conditional-I1",r,g,0,1);}
 static E1AssumedSlopeTransport.Scenario es(CandidateRevision r,Grid g,LandResidual.BoundaryPolicy p){return new E1AssumedSlopeTransport.Scenario("conditional-I1",r,g,OptionalDouble.of(1),1,.125,p);}
 record Outcome(List<Double> y,List<String> routes,List<String> receivers,long open,long local,long unresolved,int changed,BigDecimal moved){}
 static Outcome run(AirReferenceScope a,Grid g,boolean reverse,Map<Column,String[]> old){
  var rev=a.revision();var h=H3AssumedRunoff.bind(a,rev,g);var e=E1AssumedSlopeTransport.bind(a,rev,g);
  var hscene=hs(rev,g);var escene=es(rev,g,LandResidual.BoundaryPolicy.SEALED_NO_FLUX);var s=supply(rev,g,reverse);
  var ht=h.route(hscene,s);ck(ht.status()==H3AssumedRunoff.Status.MODEL_ASSUMED_ROUTED);var l=ht.ledger().orElseThrow();
  var et=e.run(escene);ck(et.status()==E1AssumedSlopeTransport.StudyStatus.MODEL_ASSUMED_PROVISIONAL);
  var d=et.diagnostic().orElseThrow();var next=d.residual().next();
  ck(d.residual().status()==LandResidual.Status.PROVISIONAL_NO_PUBLISH&&next!=null);
  ck(d.publicationCheck().status()==LandResidual.Status.PROVISIONAL_NO_PUBLISH&&d.publicationCheck().next()==null&&d.publicationCheck().regions().isEmpty()&&d.publicationCheck().evidence()==null&&d.publicationCheck().transfers().isEmpty());
  ck(d.opening().world().equals(rev.profile().world()));
  var y=new ArrayList<Double>();var routes=new ArrayList<String>();var receivers=new ArrayList<String>();
  var traffic=new HashMap<Column,Long>();var terminals=new HashMap<Column,Long>();
  var before=new HashMap<LandResidual.CellKey,LandResidual.Cell>();var after=new HashMap<LandResidual.CellKey,LandResidual.Cell>();
  for(var c:d.opening().cells())before.put(c.key(),c);for(var c:next.cells())after.put(c.key(),c);
  var delta=new HashMap<LandResidual.CellKey,BigDecimal>();BigDecimal moved=BigDecimal.ZERO;
  for(var t:d.residual().transfers()){
   var v=new BigDecimal(t.acceptedVolume());ck(v.signum()>0);moved=moved.add(v);
   var from=before.get(t.donor());var to=before.get(t.receiver());ck(from.surfaceVolumeNumerator().compareTo(to.surfaceVolumeNumerator())>0);
   delta.merge(t.donor(),v.negate(),BigDecimal::add);delta.merge(t.receiver(),v,BigDecimal::add);
  }
  // Trace each local 3 quanta independently along immutable D8 edges.
  for(var c:cols(g,reverse)){
   var p=c;var visited=new HashSet<Column>();
   while(true){ck(visited.add(p));traffic.merge(p,3L,Long::sum);var n=h.geometry().node(p);
    if(n.receiver().isEmpty()){terminals.merge(p,3L,Long::sum);break;}p=n.receiver().orElseThrow();}
  }
  long open=0,local=0,unresolved=0;int changed=0;BigDecimal bsum=BigDecimal.ZERO,asum=BigDecimal.ZERO;
  for(int i=0;i<g.size();i++){
   var c=g.column(i);var original=a.sampleAt(c);var geometry=h.geometry().node(c);var li=l.nodes().get(i);
   ck(original==e.source().get(i)&&original.bed()==geometry.bed());
   ck(original.bed().column().equals(c)&&original.bed().revision().equals(rev)&&original.water().revision().equals(rev));
   ck(original.prior().source().world().equals(rev.profile().world()));
   ck(original.water().state()==WaterState.UNKNOWN&&original.water().waterHeadY().isEmpty());
   ck(li.actualWater()==WaterState.UNKNOWN&&li.actualWaterHeadY().isEmpty()&&li.column().equals(c)&&li.route()==geometry.route()&&li.receiver().equals(geometry.receiver()));
   ck(li.localSuppliedQuanta()==4&&li.localLossQuanta()==1&&li.throughputQuanta()==traffic.get(c)&&li.incomingQuanta()==li.throughputQuanta()-3&&li.terminalHeldQuanta()==terminals.getOrDefault(c,0L));
   switch(li.disposition()){case OPEN_PENDING_UNASSIGNED->open+=li.terminalHeldQuanta();case LOCAL_MINIMUM_PENDING_POTENTIAL->local+=li.terminalHeldQuanta();case UNRESOLVED_PENDING_UNASSIGNED->unresolved+=li.terminalHeldQuanta();case ROUTED_VIEW_ONLY->ck(li.terminalHeldQuanta()==0);}
   var k=new LandResidual.CellKey(c.x(),c.z(),(long)c.x()+1,(long)c.z()+1);var b=before.get(k);var f=after.get(k);
   var v=original.bed().solidTopY().orElseThrow();bits(b.worldZ(),v);
   ck(b.stock()==LandResidual.Stock.MODEL_ASSUMED&&f.stock()==LandResidual.Stock.MODEL_ASSUMED&&b.domain()==LandResidual.Domain.LAND&&f.world().equals(b.world()));
   exact(b.exactMobileVolume(),BigDecimal.ONE);exact(f.exactMobileVolume(),BigDecimal.ONE.add(delta.getOrDefault(k,BigDecimal.ZERO)));
   exact(f.exactBedrockVolume(),b.exactBedrockVolume());ck(f.exactMobileVolume().signum()>=0);
   bsum=bsum.add(b.exactMobileVolume());asum=asum.add(f.exactMobileVolume());
   var rx=geometry.receiver().map(x->x.x()+","+x.z()).orElse("NA,NA");
   y.add(v);routes.add(geometry.route().name());receivers.add(rx);if(f.surfaceVolumeNumerator().compareTo(b.surfaceVolumeNumerator())!=0)changed++;
   if(old!=null){var t=old.get(c);bits(v,Double.valueOf(t[4]));ck(t[5].equals(routes.getLast())&&rx.equals(t[6]+","+t[7]));}
  }
  exact(bsum,asum);exact(bsum,BigDecimal.valueOf(g.size()));var totals=l.totals();ck(totals.heldQuanta()==3L*g.size()&&totals.openPendingQuanta()==open&&totals.localMinimumPendingQuanta()==local&&totals.unresolvedPendingQuanta()==unresolved&&totals.residualQuanta()==0);
  // Re-evaluation produces the same diagnostic, not another accumulated transfer.
  Collections.reverse(s);ck(h.route(hscene,s).ledger().orElseThrow().equals(l));
  var again=e.run(escene).diagnostic().orElseThrow();
  ck(again.residual().next().cells().equals(next.cells())&&again.residual().transfers().equals(d.residual().transfers()));
  for(int i=0;i<g.size();i++){var c=g.column(i);ck(a.sampleAt(c)==e.source().get(i)&&a.sampleAt(c).bed()==h.geometry().node(c).bed());bits(a.sampleAt(c).bed().solidTopY().orElseThrow(),y.get(i));}
  var missing=new ArrayList<>(s);missing.set(0,new H3AssumedRunoff.Supply(rev,s.getFirst().column(),OptionalLong.empty(),OptionalLong.of(1)));
  var unknown=h.route(hscene,missing);ck(unknown.status()==H3AssumedRunoff.Status.UNKNOWN_INPUT&&unknown.ledger().isEmpty());
  var o=e.run(es(rev,g,LandResidual.BoundaryPolicy.OPEN));ck(o.status()==E1AssumedSlopeTransport.StudyStatus.HOLD_INCOMPLETE_BOUNDARY&&o.diagnostic().orElseThrow().publicationCheck().next()==null);
  for(CandidateRevision r:List.of(map(new WorldKey(rev.profile().world().identity(),rev.profile().world().seed(),"other-dim",rev.profile().world().rules()),0,304).revision(),map(new WorldKey("another",rev.profile().world().seed(),"overworld",rev.profile().world().rules()),0,304).revision(),map(rev.profile().world(),1,304).revision(),map(rev.profile().world(),0,280).revision(),map(legacy(rev.profile().world().seed()==42?GOLD:42),0,304).revision(),map(rev.profile().world().rules().equals("reference")?HillResearchRule.candidateWorld(rev.profile().world()):legacy(rev.profile().world().seed()),0,304).revision())){
   bad(()->H3AssumedRunoff.bind(a,r,g));bad(()->E1AssumedSlopeTransport.bind(a,r,g));
   bad(()->h.route(hs(r,g),s));bad(()->e.run(es(r,g,LandResidual.BoundaryPolicy.SEALED_NO_FLUX)));
   var mixed=new ArrayList<>(s);mixed.set(0,new H3AssumedRunoff.Supply(r,s.getFirst().column(),OptionalLong.of(4),OptionalLong.of(1)));bad(()->h.route(hscene,mixed));
  }
  var otherGrid=new Grid(g.x0()+1,g.z0(),g.width(),g.height(),1);
  bad(()->H3AssumedRunoff.bind(a,rev,otherGrid));bad(()->E1AssumedSlopeTransport.bind(a,rev,otherGrid));
  bad(()->h.route(hs(rev,otherGrid),s));bad(()->e.run(es(rev,otherGrid,LandResidual.BoundaryPolicy.SEALED_NO_FLUX)));
  return new Outcome(y,routes,receivers,open,local,unresolved,changed,moved);
 }
 static void anchor(long seed,Column c){
  var old=AirReferenceScope.sample(map(legacy(seed),0,304),List.of(c));var neo=AirReferenceScope.sample(map(HillResearchRule.candidateWorld(legacy(seed)),0,304),List.of(c));
  ck(!old.revision().equals(neo.revision()));double a=old.sampleAt(c).bed().solidTopY().orElseThrow(),b=neo.sampleAt(c).bed().solidTopY().orElseThrow();ck(a!=b);
  System.out.printf("anchor %d %d,%d %s -> %s%n",seed,c.x(),c.z(),Double.toHexString(a),Double.toHexString(b));
 }
 public static void main(String[] args)throws Exception{
  boolean reverse=args[0].equals("reverse");var graph=new HashMap<String,Map<Column,String[]>>();
  for(var line:Files.readAllLines(Path.of(args[1])).subList(1,877)){var t=line.split("\t");graph.computeIfAbsent(t[0],k->new HashMap<>()).put(new Column(Integer.parseInt(t[2]),Integer.parseInt(t[3])),t);}
  for(long seed:new long[]{GOLD,42}){
   var g=seed==GOLD?new Grid(20860,-9604,9,9,1):new Grid(-9308,-6128,25,25,1);
   var m=map(legacy(seed),0,304);var n=map(HillResearchRule.candidateWorld(legacy(seed)),0,304);
   var a=AirReferenceScope.sample(m,cols(g,reverse));var b=AirReferenceScope.sample(n,cols(g,!reverse));
   ck(!a.revision().equals(b.revision()));
   var x=run(a,g,reverse,graph.get(seed==GOLD?"gold9":"basin25"));var z=run(b,g,!reverse,null);
   var h0changes=0;var edgechanges=0;
   for(int i=0;i<g.size();i++){if(!x.y.get(i).equals(z.y.get(i)))h0changes++;if(!x.routes.get(i).equals(z.routes.get(i))||!x.receivers.get(i).equals(z.receivers.get(i)))edgechanges++;}
   System.out.printf("seed=%d grid=%dx%d changesH0=%d routes=%d oldHeld=%d/%d/%d newHeld=%d/%d/%d oldE1changed=%d newE1changed=%d movedOld=%s movedNew=%s%n",seed,g.width(),g.height(),h0changes,edgechanges,x.open,x.local,x.unresolved,z.open,z.local,z.unresolved,x.changed,z.changed,x.moved,z.moved);
   if(h0changes==0)anchor(seed,seed==GOLD?new Column(8192,-11264):new Column(-23040,-10752));
  }
  System.out.printf("I1_INDEPENDENT_PASS checks=%d reject=%d CONDITIONAL_PARALLEL_READ_ONLY_NO_MC%n",checks,illegal);
 }
}
