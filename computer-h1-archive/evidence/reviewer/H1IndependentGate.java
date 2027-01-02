import java.math.BigDecimal;
import java.util.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.BasinStorage;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import tw.climate.LocalThermalPilot;
import tw.experiment.*;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

public class H1IndependentGate {
 static final long GOLD=6542668978087074185L, OTHER=-6139345139156314073L;
 static int checks,negatives,accepted,unknown;
 static void ck(boolean v,String why){if(!v)throw new AssertionError(why);checks++;}
 static boolean eq(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
 static void e(double a,double b,String msg){ck(eq(a,b),msg+" "+a+" != "+b);}
 static void b(BigDecimal a,BigDecimal b,String msg){ck(a.compareTo(b)==0,msg+" "+a+" != "+b);}
 static void reject(Runnable r,String why){try{r.run();throw new AssertionError("accepted "+why);}catch(IllegalArgumentException expected){negatives++;}}
 static OptionalDouble o(double d){return OptionalDouble.of(d);}
 static OptionalDouble nil(){return OptionalDouble.empty();}
 static H1DepositView.Scenario scenario(boolean boundary,double cooling,OptionalDouble amount){return new H1DepositView.Scenario(boundary?Optional.of(new OpenBoundaryExperiment.Request(o(40),o(.02),o(305),o(20))):Optional.empty(),o(cooling),amount);}
 static InitialSurfaceH0.Mapping map(long seed,long epoch,double q){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,q,64,304);}
 static List<Column> coords(Grid g){var a=new ArrayList<Column>();for(int i=0;i<g.size();i++)a.add(g.column(i));return a;}
 static List<Boundary> faces(Grid g,CandidateRevision rev){
  var a=new ArrayList<Boundary>();
  for(int i=0;i<g.size();i++){Column c=g.column(i);int x=i%g.width(),z=i/g.width();
   if(x==0)a.add(new Boundary(rev,c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,nil()));
   if(x==g.width()-1)a.add(new Boundary(rev,c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,nil()));
   if(z==0)a.add(new Boundary(rev,c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,nil()));
   if(z==g.height()-1)a.add(new Boundary(rev,c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,nil()));
  }return a;
 }
 static SurfaceDrainage.Result graph(AirReferenceScope h,Grid g){
 var beds=coords(g).stream().map(c->h.sampleAt(c).bed()).toList();
 return SurfaceDrainage.analyze(h.revision(),g,beds,faces(g,h.revision()));
 }
 static void path(AirReferenceScope h,H1DepositView.Scope s,SurfaceDrainage.Result g, Column start){
  var p=s.describePath(start);var steps=p.steps();ck(!steps.isEmpty()&&steps.size()<=g.grid().size(),"path bound");
  ck(steps.getFirst().column().equals(start),"path anchor");
  Set<Column> seen=new HashSet<>();
  for(int k=0;k<steps.size();k++){
   var step=steps.get(k);var node=g.node(step.column());ck(seen.add(step.column()),"path cycle");
   ck(node.bed()==h.sampleAt(step.column()).bed(),"same owned H0 bed");
   ck(step.route()==node.route()&&step.receiver().equals(node.receiver()),"route identity");
   if(k<steps.size()-1){
    ck(node.route()==Route.DOWNHILL||node.route()==Route.PLATEAU_RANK,"unresolved path continued");
    ck(node.receiver().orElseThrow().equals(steps.get(k+1).column()),"receiver trace");
   }else{
    var expectation=switch(node.route()){
     case OPEN_BOUNDARY,OPEN_NEIGHBOR->H1DepositView.PathEnd.OPEN_GEOMETRY;
     case AMBIGUOUS_DESCENT->H1DepositView.PathEnd.AMBIGUOUS_GEOMETRY;
     case LOCAL_NO_DESCENT->H1DepositView.PathEnd.LOCAL_MINIMUM_ONLY;
     case UNKNOWN_BED,NO_SOLID_BED,UNRESOLVED_FLAT->H1DepositView.PathEnd.UNRESOLVED_GEOMETRY;
     default->throw new AssertionError("not terminated: "+node.route());
    };
    ck(p.end()==expectation&&step.receiver().isEmpty(),"terminal scope");
   }
  }
 }
 static void quantity(AirReferenceScope h,H1DepositView.Scope s,Column c,H1DepositView.Scenario scenario){
  var v=s.evaluate(List.of(c),scenario);var candidate=v.candidates().getFirst(); ck(candidate.column().equals(c),"candidate column");ck(candidate.actualWater()==WaterState.UNKNOWN&&candidate.actualWaterHeadY().isEmpty(),"actual water not created");
  var ob4=WarmReequilibriumExperiment.bind(h,h.revision());
  var prep=scenario.boundary().isPresent()?ob4.prepare(c,scenario.boundary().orElseThrow(),scenario.heatRemovedJm2(),scenario.requestedLiquidKgM2()):ob4.prepare(c,scenario.heatRemovedJm2(),scenario.requestedLiquidKgM2());
  if(prep.input().isEmpty()){
   ck(candidate.alreadyAccounted().isEmpty()&&v.alreadyAccountedTotals().isEmpty(),"reject partial or unknown aggregate");unknown++;return;
  }
  var rr=ob4.equilibrate(prep.input().orElseThrow());
  if(rr.state().isEmpty()){ck(candidate.alreadyAccounted().isEmpty()&&v.alreadyAccountedTotals().isEmpty(),"unknown accepted as zero");unknown++;return;}
  var dep=rr.input().deposition(); var led=dep.ledger().orElseThrow();var cn=dep.input().condensation().input().canonical();
  ck(candidate.status()==H1DepositView.Status.CONDITIONAL_ALREADY_ACCOUNTED_VIEW,"status not actual inventory");
  var q=candidate.alreadyAccounted().orElseThrow();var t=v.alreadyAccountedTotals().orElseThrow();var profile=cn.profile();
  ck(q.originalMechanicalLedger().equals(led),"entire authentic OB3 ledger readback");
  var oldAir=dep.input().condensation().state().orElseThrow(); var depState=dep.state().orElseThrow(); var oldTank=cn.state().orElseThrow(); var post=rr.state().orElseThrow();
  e(post.receivingLiquidKgM2(),depState.receivingLiquidKgM2(),"OB4 must not alter tank water");
  e(post.receivingEnthalpyJm2(),depState.receivingEnthalpyJm2(),"OB4 must not alter tank H");
  double dm=led.transferredLiquidKgM2(),dh=led.transferredEnthalpyJm2();
  double massAir=(depState.suspendedLiquidKgM2()-oldAir.suspendedLiquidKgM2())+dm;
  double massReceiver=(depState.receivingLiquidKgM2()-oldTank.waterKgM2())-dm;
  double entAir=(depState.lowAirEnthalpyJm2()-oldAir.lowAirEnthalpyJm2())+dh;
  double entReceiver=(depState.receivingEnthalpyJm2()-oldTank.skinEnthalpyJm2())-dh;
  e(massAir,led.airWaterResidualKgM2(),"OB3 donor residual");
  e(massReceiver,led.receivingWaterResidualKgM2(),"OB3 receiver residual");
  e(massAir+massReceiver,led.totalWaterResidualKgM2(),"OB3 total water residual");
  e(entAir,led.airEnthalpyResidualJm2(),"OB3 donor heat residual");
  e(entReceiver,led.receivingEnthalpyResidualJm2(),"OB3 receiver heat residual");
  e(entAir+entReceiver,led.totalEnthalpyResidualJm2(),"OB3 total H residual");
  if(dm>0){
    ck(dh>0&&Math.abs(massAir)<=.01*dm&&Math.abs(massReceiver)<=.01*dm,"mass residual relative to increment");
    ck(Math.abs(entAir)<=.01*dh&&Math.abs(entReceiver)<=.01*dh,"heat residual relative to increment");
  }else{
    e(dh,0,"zero mechanical H");e(massAir,0,"zero donor m");e(massReceiver,0,"zero receiver m");e(entAir,0,"zero donor H");e(entReceiver,0,"zero receiver H");
  }
  e(q.transferredLiquidKgM2(),led.transferredLiquidKgM2(),"mechanical increment");
  e(q.transferredReferenceEnthalpyJm2(),led.transferredEnthalpyJm2(),"mechanical enthalpy");
  e(q.areaM2(),profile.areaM2(),"area");e(q.metresPerBlock(),profile.metresPerBlock(),"length");e(q.waterDensityKgM3(),profile.waterDensity(),"density");
  BigDecimal mass=new BigDecimal(led.transferredLiquidKgM2()).multiply(new BigDecimal(profile.areaM2()));
  BigDecimal vol=mass.divide(new BigDecimal(profile.waterDensity()));
  BigDecimal energy=new BigDecimal(led.transferredEnthalpyJm2()).multiply(new BigDecimal(profile.areaM2()));
  b(q.conditionalMassKg(),mass,"mass"); b(q.conditionalVolumeM3(),vol,"volume");b(q.conditionalVolumeWorld3(),vol.divide(new BigDecimal(profile.metresPerBlock()).pow(3)),"world volume");b(q.referenceEnthalpyJ(),energy,"enthalpy");
  b(t.conditionalMassKg(),mass,"total mass");b(t.conditionalVolumeM3(),vol,"total volume");b(t.referenceEnthalpyJ(),energy,"total H");
  ck(v.equals(s.evaluate(List.of(c),scenario)),"repeated counterfactual became inventory");
  if(c.equals(LocalThermalPilot.LOW)) ck(q.conditionalMassKg().doubleValue()<cn.state().orElseThrow().waterKgM2(),"initial pilot tank credited");
  ck(candidate.geometry().equals(s.describePath(c)),"thermal changes geometry");
  accepted++;
 }
 static void window(long seed,Grid g,boolean reverse){
  var cols=coords(g);var h=AirReferenceScope.sample(map(seed,0,160),reverse?cols.reversed():cols);
  var s=H1DepositView.bind(h,h.revision(),g);var geo=graph(h,g);
  ck(s.geometry().nodes().equals(geo.nodes())&&s.geometry().boundaries().equals(geo.boundaries()),"actual geometry differing");
  for(Column c:cols)path(h,s,geo,c);
  Column site=g.column(g.size()/2);
  double ceil=Math.min(320,h.sampleAt(site).bed().solidTopY().orElseThrow()+.2);
  var expected=BasinStorage.observe(geo,site,ceil);var cap=s.observeCapacity(site,ceil);
  ck(cap.scope()==BasinStorage.Scope.OBSERVED_RESEARCH_COMPONENT&&cap.declaredTrialSpill().isEmpty(),"assumed storage introduced");
  ck(cap.status()==expected.status()&&cap.conditionalCapacityWorld3().equals(expected.conditionalCapacityWorld3())&&cap.diagnostic().equals(expected.diagnostic()),"capacity changed");
  var pos=scenario(false,10e6,o(.125));
  reject(()->H1DepositView.bind(h,map(seed,1,160).revision(),g),"epoch");
  reject(()->H1DepositView.bind(h,map(seed,0,159).revision(),g),"mapping");
  reject(()->H1DepositView.bind(h,map(seed==GOLD?OTHER:GOLD,0,160).revision(),g),"foreign WorldKey");
  reject(()->H1DepositView.bind(h,h.revision(),new Grid(g.x0(),g.z0(),2,2,2)),"coarse pitch");
  reject(()->H1DepositView.bind(h,h.revision(),new Grid(g.x0(),g.z0(),g.width()+1,g.height(),1)),"missing registered bed");
  reject(()->s.describePath(new Column(g.x0()-1,g.z0())),"offgrid path");
  reject(()->s.evaluate(List.of(site,site),pos),"same-column duplicate");
  reject(()->s.evaluate(List.of(new Column(g.x0()-1,g.z0())),pos),"foreign column");
  reject(()->s.evaluate(List.of(),pos),"empty");
  if(seed==GOLD){
    if(g.size()>1)reject(()->s.evaluate(List.of(g.column(0)),pos),"non-pilot column");
    for(boolean boundary:new boolean[]{false,true})for(var amount:List.of(o(0),o(.125),o(.375),o(1e8),nil()))quantity(h,s,site,scenario(boundary,10e6,amount));
    quantity(h,s,site,new H1DepositView.Scenario(Optional.empty(),nil(),o(0)));
    var small=H1DepositView.bind(h,h.revision(),new Grid(site.x(),site.z(),1,1,1));
    ck(small.describePath(site).end()==H1DepositView.PathEnd.OPEN_GEOMETRY,"actual open boundary must terminate");
    quantity(h,small,site,pos);
    // An open geometric diagnostic is still no real water owner, even with accepted positive conditional quantity.
    var edge=small.evaluate(List.of(site),pos).candidates().getFirst();ck(edge.geometry().end()==H1DepositView.PathEnd.OPEN_GEOMETRY&&edge.alreadyAccounted().isPresent()&&edge.actualWater()==WaterState.UNKNOWN,"open result promoted");
  }else reject(()->s.evaluate(List.of(site),pos),"outside registered thermal seed");
 }
 static void wider(boolean reverse){
  Grid g=new Grid(LocalThermalPilot.HIGH.x(),LocalThermalPilot.HIGH.z(),1025,1,1);var cols=coords(g);
  var h=AirReferenceScope.sample(map(GOLD,0,160),reverse?cols.reversed():cols);var s=H1DepositView.bind(h,h.revision(),g);
  var sites=List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW);
  var scenario=scenario(true,10e6,o(.125));
  var batch=s.evaluate(reverse?sites.reversed():sites,scenario);var again=s.evaluate(reverse?sites:sites.reversed(),scenario);
  ck(batch.equals(again),"two-site request permutation");
  ck(batch.candidates().size()==2,"two site counts");
  var sum=batch.alreadyAccountedTotals().orElseThrow();
  b(sum.conditionalMassKg(),new BigDecimal(".25"),"two-site sum");
  b(sum.conditionalVolumeM3(),new BigDecimal(".00025"),"two-site sum volume");
  var energy=BigDecimal.ZERO;
  for(var c:batch.candidates()){ck(c.actualWater()==WaterState.UNKNOWN&&c.geometry().end()==H1DepositView.PathEnd.OPEN_GEOMETRY,"open two-site no real output");energy=energy.add(c.alreadyAccounted().orElseThrow().referenceEnthalpyJ());}
  b(sum.referenceEnthalpyJ(),energy,"two-site H sum");
  // Independent frozen actual cloud witnesses differ (.54 vs 1.24 kg/m²); .8 exceeds only HIGH.
  var mixed=s.evaluate(reverse?sites.reversed():sites,scenario(false,10e6,o(.8)));
  var high=mixed.candidates().getFirst();var low=mixed.candidates().getLast();
  ck(high.column().equals(LocalThermalPilot.HIGH)&&high.alreadyAccounted().isEmpty(),"actual HIGH overdraw must fail");
  ck(low.column().equals(LocalThermalPilot.LOW)&&low.alreadyAccounted().isPresent(),"actual LOW valid deposit");
  ck(mixed.alreadyAccountedTotals().isEmpty(),"partial aggregate must be absent, not partial total");
  reject(()->s.evaluate(List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW,LocalThermalPilot.HIGH),scenario),"same site duplicated in wider grid");
 }
 public static void main(String[]args){
  boolean reverse=args[0].equals("reverse");
  reject(()->scenario(false,Double.NaN,o(0)),"invalid cooling");reject(()->scenario(false,1,o(Double.POSITIVE_INFINITY)),"invalid transfer");reject(()->scenario(false,1,o(-1)),"negative transfer");
  for(long seed:new long[]{GOLD,OTHER})for(Column c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW))window(seed,new Grid(c.x()-2,c.z()-2,5,5,1),reverse);
  wider(reverse);
  System.out.println("H1_INDEPENDENT_PASS checks="+checks+" rejected="+negatives+" accepted="+accepted+" unknown="+unknown+" no observed hydrology, positive thermal only golden seed");
 }
}
