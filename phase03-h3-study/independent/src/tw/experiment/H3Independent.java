package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.BasinStorage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.experiment.H3AssumedRunoff.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class H3Independent {
 static int checks,bad,accepted,unknown,overflow,concurrent;
 static OptionalLong l(long n){return OptionalLong.of(n);}
 static void ck(boolean v){if(!v)throw new AssertionError("check "+checks);checks++;}
 static void eq(long a,long b){if(a!=b)throw new AssertionError(a+" != "+b);checks++;}
 static void fail(Runnable r){try{r.run();throw new AssertionError("accepted invalid");}catch(IllegalArgumentException expected){bad++;}}
 static void hold(Trial t,Status s){ck(t.status()==s&&t.ledger().isEmpty());if(s==Status.UNKNOWN_INPUT)unknown++;else if(s==Status.UNKNOWN_MODEL_LIMIT)overflow++;}
 static long n(String[] t,int i){return Long.parseLong(t[i]);}
 static Column col(String[] t){return new Column(Integer.parseInt(t[2]),Integer.parseInt(t[3]));}
 record Expected(String window,String caseId,List<String[]> rows){}
 static List<Expected> load(Path p)throws Exception{
  var rows=Files.readAllLines(p);var cases=new LinkedHashMap<String,List<String[]>>();
  for(String line:rows.subList(1,rows.size())){var t=line.split("\t");cases.computeIfAbsent(t[0]+"/"+t[1],k->new ArrayList<>()).add(t);}
  var out=new ArrayList<Expected>();for(var en:cases.entrySet()){var x=en.getKey().split("/");out.add(new Expected(x[0],x[1],en.getValue()));}return out;
 }
 static List<Supply> original(CandidateRevision r,List<String[]> rows){
  var out=new ArrayList<Supply>();for(var t:rows)out.add(new Supply(r,col(t),l(n(t,4)),l(n(t,5))));return out;
 }
 static Trial verify(Scope scope,Scenario sc,List<Supply> input,List<String[]> ex){
  var trial=scope.route(sc,input);ck(trial.status()==Status.MODEL_ASSUMED_ROUTED&&trial.scenario()==sc);
  var ledger=trial.ledger().orElseThrow();ck(ledger.scenario()==sc&&ledger.nodes().size()==ex.size());
  long totalS=0,totalL=0,totalHeld=0,open=0,min=0,other=0;int edges=0;
  var expect=new HashMap<Column,String[]>();for(var t:ex)ck(expect.put(col(t),t)==null);
  int i=0;
  for(var b:ledger.nodes()){
   ck(b.column().equals(sc.grid().column(i++)));
   var t=expect.get(b.column());ck(t!=null&&b.route().name().equals(t[10]));
   var n=scope.geometry().node(b.column());ck(n.route()==b.route()&&n.receiver().equals(b.receiver()));
   eq(b.localSuppliedQuanta(),n(t,4));eq(b.localLossQuanta(),n(t,5));eq(b.incomingQuanta(),n(t,8));eq(b.throughputQuanta(),n(t,7));eq(b.terminalHeldQuanta(),n(t,9));
   ck(b.actualWater()==WaterState.UNKNOWN&&b.actualWaterHeadY().isEmpty());
   totalS=Math.addExact(totalS,n(t,4));totalL=Math.addExact(totalL,n(t,5));totalHeld=Math.addExact(totalHeld,n(t,9));
   switch(b.route()){
    case DOWNHILL,PLATEAU_RANK -> {ck(b.disposition()==Disposition.ROUTED_VIEW_ONLY&&b.receiver().isPresent()&&b.terminalHeldQuanta()==0);edges++;}
    case OPEN_BOUNDARY,OPEN_NEIGHBOR -> {ck(b.disposition()==Disposition.OPEN_PENDING_UNASSIGNED&&b.receiver().isEmpty());open+=n(t,9);}
    case LOCAL_NO_DESCENT -> {ck(b.disposition()==Disposition.LOCAL_MINIMUM_PENDING_POTENTIAL&&b.receiver().isEmpty());min+=n(t,9);}
    default -> {ck(b.disposition()==Disposition.UNRESOLVED_PENDING_UNASSIGNED&&b.receiver().isEmpty());other+=n(t,9);}
   }
  }
  var total=ledger.totals();eq(total.suppliedQuanta(),totalS);eq(total.localLossQuanta(),totalL);eq(total.heldQuanta(),totalHeld);eq(total.openPendingQuanta(),open);eq(total.localMinimumPendingQuanta(),min);eq(total.unresolvedPendingQuanta(),other);eq(total.residualQuanta(),0);eq(total.visitedColumns(),ex.size());eq(total.routedEdges(),edges);eq(totalHeld,totalS-totalL);eq(totalHeld,open+min+other);
  var repeat=scope.route(sc,input);ck(repeat.ledger().orElseThrow().equals(ledger)&&repeat!=trial);accepted++;return trial;
 }
 static void invalids(Scope scope,H3ActualBaseline.Site s,AirReferenceScope h0){
  var r=h0.revision();var g=s.grid();var sc=new Scenario("negative-controls",r,g,0,1);
  List<Supply> valid=new ArrayList<>();for(int i=0;i<g.size();i++)valid.add(new Supply(r,g.column(i),l(0),l(0)));
  int last=g.size()-1;
  fail(()->new Scenario("",r,g,0,1));fail(()->new Scenario("invalid",r,g,1,1));fail(()->new Scenario("invalid",r,g,-1,0));fail(()->new Scenario("invalid",r,g,1,0));
  fail(()->new Supply(r,g.column(0),l(-1),l(0)));fail(()->new Supply(r,g.column(0),l(1),l(-1)));fail(()->new Supply(r,g.column(0),l(1),l(2)));fail(()->new Supply(r,g.column(0),null,l(1)));fail(()->scope.route(sc,null));
  fail(()->scope.route(sc,valid.subList(0,last)));fail(()->scope.route(sc,List.of()));
  var duplicate=new ArrayList<>(valid);duplicate.set(last,duplicate.getFirst());fail(()->scope.route(sc,duplicate));
  var unknownFirst=new ArrayList<>(valid);unknownFirst.set(0,new Supply(r,g.column(0),OptionalLong.empty(),l(0)));hold(scope.route(sc,unknownFirst),Status.UNKNOWN_INPUT);
  var unknownLast=new ArrayList<>(valid);unknownLast.set(last,new Supply(r,g.column(last),l(0),OptionalLong.empty()));hold(scope.route(sc,unknownLast),Status.UNKNOWN_INPUT);
  var malformed=new ArrayList<>(unknownFirst);malformed.set(last,unknownFirst.getFirst());fail(()->scope.route(sc,malformed));
  Collections.reverse(malformed);fail(()->scope.route(sc,malformed));
  var nullInput=new ArrayList<>(unknownFirst);nullInput.set(last,null);fail(()->scope.route(sc,nullInput));
  var outgrid=new ArrayList<>(unknownFirst);outgrid.set(last,new Supply(r,new Column(g.x0()+g.width(),g.z0()),l(0),l(0)));fail(()->scope.route(sc,outgrid));
  CandidateRevision badR=H3ActualBaseline.m(s.seed(),1).revision();
  CandidateRevision foreign=H3ActualBaseline.m(s.seed()==42?H3ActualBaseline.GOLD:42,0).revision();
  CandidateRevision dim=new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey(r.profile().world().identity(),s.seed(),"other-dim","reference"),r.profile().version(),-64,320,63),0,160,64,304).revision();
  for(CandidateRevision x:List.of(badR,foreign,dim)){
   fail(()->scope.route(new Scenario("other",x,g,0,1),valid));
   var mixed=new ArrayList<>(unknownFirst);mixed.set(last,new Supply(x,g.column(last),l(0),l(0)));fail(()->scope.route(sc,mixed));
   fail(()->H3AssumedRunoff.bind(h0,x,g));
  }
  fail(()->scope.route(null,valid));fail(()->scope.route(new Scenario("different-grid",r,new Grid(g.x0()+1,g.z0(),g.width(),g.height(),1),0,1),valid));
  fail(()->H3AssumedRunoff.bind(h0,r,new Grid(g.x0(),g.z0(),2,2,2)));fail(()->H3AssumedRunoff.bind(h0,r,new Grid(g.x0()+g.width(),g.z0(),1,1,1)));
  // Gross p overflow even if both huge local losses make each net zero.
  var gross=new ArrayList<>(valid);gross.set(0,new Supply(r,g.column(0),l(Long.MAX_VALUE),l(Long.MAX_VALUE)));gross.set(last,new Supply(r,g.column(last),l(1),l(1)));
  hold(scope.route(sc,gross),Status.UNKNOWN_MODEL_LIMIT);Collections.reverse(gross);hold(scope.route(sc,gross),Status.UNKNOWN_MODEL_LIMIT);
  // One maximal exact source may safely traverse and reach exactly one terminal.
  var maxOne=new ArrayList<>(valid);int mid=g.size()/2;maxOne.set(mid,new Supply(r,g.column(mid),l(Long.MAX_VALUE),l(0)));var max=scope.route(sc,maxOne);
  ck(max.status()==Status.MODEL_ASSUMED_ROUTED);var led=max.ledger().orElseThrow();eq(led.totals().suppliedQuanta(),Long.MAX_VALUE);eq(led.totals().heldQuanta(),Long.MAX_VALUE);eq(led.totals().residualQuanta(),0);eq(led.nodes().stream().filter(x->x.terminalHeldQuanta()==Long.MAX_VALUE).count(),1);
  var minLoss=new ArrayList<>(valid);minLoss.set(mid,new Supply(r,g.column(mid),l(Long.MAX_VALUE),l(Long.MAX_VALUE)));var cancelled=scope.route(sc,minLoss).ledger().orElseThrow();eq(cancelled.totals().suppliedQuanta(),Long.MAX_VALUE);eq(cancelled.totals().localLossQuanta(),Long.MAX_VALUE);eq(cancelled.totals().heldQuanta(),0);
  // Restore no state: zero counterfactual independent after overflow/max/unknown.
  var z=scope.route(sc,valid).ledger().orElseThrow();eq(z.totals().heldQuanta(),0);eq(z.totals().suppliedQuanta(),0);
  ck(z.nodes().stream().allMatch(x->x.actualWater()==WaterState.UNKNOWN&&x.actualWaterHeadY().isEmpty()&&x.throughputQuanta()==0));
 }
 public static void main(String[] args)throws Exception{
  boolean reverse=args[0].equals("reverse");var tests=load(Path.of(args[1]));
  var scopes=new HashMap<String,Scope>();var h0s=new HashMap<String,AirReferenceScope>();var sites=new HashMap<String,H3ActualBaseline.Site>();
  for(var s:H3ActualBaseline.sites()){
   sites.put(s.label(),s);var m=H3ActualBaseline.m(s.seed(),0);var h=H3ActualBaseline.h0(m,s.grid(),reverse);var sc=H3AssumedRunoff.bind(h,h.revision(),s.grid());scopes.put(s.label(),sc);h0s.put(s.label(),h);
   var old=H3ActualBaseline.graph(h,s.grid());ck(old.nodes().equals(sc.geometry().nodes())&&old.boundaries().equals(sc.geometry().boundaries()));
   ck(sc.geometry().nodes().stream().allMatch(n->n.bed()==h.sampleAt(n.bed().column()).bed()));
   ck(sc.geometry().boundaries().stream().allMatch(b->b.kind()==BoundaryKind.OPEN_UNKNOWN&&b.outsideBarrierY().isEmpty()));
   invalids(sc,s,h);
   if(s.label().equals("basin25")){
    var a=sc.observeCapacity(new Column(-9296,-6116),133.10839161263326);
    ck(a.status()==BasinStorage.GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY&&a.conditionalCapacityWorld3().orElseThrow().compareTo(new java.math.BigDecimal("20.433717076475431895232759416103363037109375"))==0);
    var b=sc.observeCapacity(new Column(-9296,-6116),136.01862699915364);
    ck(b.status()==BasinStorage.GeometryStatus.SECOND_SINK_OR_NESTED&&b.conditionalCapacityWorld3().isEmpty());
   }
  }
  var ord=new ArrayList<>(tests);if(reverse)Collections.reverse(ord);var outcomes=new TreeMap<String,Ledger>();
  for(var test:ord){
   var scope=scopes.get(test.window());var r=h0s.get(test.window()).revision();var sc=new Scenario(test.window()+"/"+test.caseId(),r,sites.get(test.window()).grid(),0,1);
   var input=original(r,test.rows());if(reverse)Collections.reverse(input);
   var trial=verify(scope,sc,input,test.rows());
   outcomes.put(sc.id(),trial.ledger().orElseThrow());
  }
  // Same immutable read-only scope with distinct explicit scenarios and independent request ordering.
  try(var pool=Executors.newFixedThreadPool(4)){
   var tasks=new ArrayList<Callable<Boolean>>();
   for(var test:tests){var scope=scopes.get(test.window());var ldg=outcomes.get(test.window()+"/"+test.caseId());
    tasks.add(()->{var list=original(ldg.scenario().revision(),test.rows());Collections.reverse(list);return scope.route(ldg.scenario(),list).ledger().orElseThrow().equals(ldg);});
   }
   for(var f:pool.invokeAll(tasks)){ck(f.get());concurrent++;}
  }
  for(var ent:outcomes.entrySet()){
   var ldg=ent.getValue();var t=ldg.totals();System.out.printf("%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d%n",ent.getKey(),t.suppliedQuanta(),t.localLossQuanta(),t.heldQuanta(),t.openPendingQuanta(),t.localMinimumPendingQuanta(),t.unresolvedPendingQuanta(),t.visitedColumns(),t.routedEdges());
  }
  System.out.printf("H3_INDEPENDENT_PASS checks=%d illegal=%d successfulScenarios=%d missing=%d overflow=%d concurrent=%d quantum=%d; MODEL_ASSUMED_ONLY%n",checks,bad,accepted,unknown,overflow,concurrent,QUANTA_PER_WORLD_BLOCK3);
 }
}
