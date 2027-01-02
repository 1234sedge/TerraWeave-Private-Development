import java.util.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import tw.climate.LocalThermalPilot;
import tw.experiment.*;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

public class H1ParentWitness {
 static final long GOLD=6542668978087074185L, OTHER=-6139345139156314073L;
 static int n,failures,positive;
 static void ck(boolean v,String why){if(!v)throw new AssertionError(why);n++;}
 static boolean eq(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
 static void near(double a,double b,double tol,String why){ck(Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)<=tol,why+":"+a+" vs "+b);}
 static void reject(Runnable r,String why){try{r.run();throw new AssertionError("accepted "+why);}catch(IllegalArgumentException expected){failures++;}}
 static InitialSurfaceH0.Mapping map(long seed,long epoch,double q){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,q,64,304);}
 static List<Column> coords(Grid g){var a=new ArrayList<Column>();for(int i=0;i<g.size();i++)a.add(g.column(i));return a;}
 static List<Boundary> faces(Grid g,CandidateRevision rev){
  var a=new ArrayList<Boundary>();
  for(int i=0;i<g.size();i++){Column c=g.column(i);int x=i%g.width(),z=i/g.width();
   if(x==0)a.add(new Boundary(rev,c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(x==g.width()-1)a.add(new Boundary(rev,c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(z==0)a.add(new Boundary(rev,c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(z==g.height()-1)a.add(new Boundary(rev,c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
  }return a;
 }
 static SurfaceDrainage.Result graph(AirReferenceScope h,Grid g,boolean reverse){
 var beds=coords(g).stream().map(c->h.sampleAt(c).bed()).toList();
 var f=faces(g,h.revision());
 return SurfaceDrainage.analyze(h.revision(),g,reverse?beds.reversed():beds,reverse?f.reversed():f);
 }
 static void geo(AirReferenceScope h,Grid g,SurfaceDrainage.Result graph){
 for(int i=0;i<g.size();i++){
  Column c=g.column(i);var b=h.sampleAt(c); Node node=graph.node(c);
  ck(node.bed()==b.bed(),"sample identity");ck(b.water().state()==WaterState.UNKNOWN&&b.water().waterHeadY().isEmpty(),"unknown water retained");
  ck(node.declaredEscapeY().isEmpty(),"declared path fabricated");
  int x=i%g.width(),z=i/g.width();
  if(x==0||z==0||x==g.width()-1||z==g.height()-1){ck(node.route()==Route.OPEN_BOUNDARY&&node.receiver().isEmpty(),"open route");continue;}
  double y=b.bed().solidTopY().orElseThrow(),best=0;Column next=null;boolean tie=false,equal=false;
  for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){if(dx==0&&dz==0)continue;Column dst=new Column(c.x()+dx,c.z()+dz);double ny=h.sampleAt(dst).bed().solidTopY().orElseThrow();
  if(ny==y)equal=true;
  double score=(y-ny)*(dx==0||dz==0?Math.sqrt(2):1);
  if(score>best){best=score;next=dst;tie=false;}else if(score==best&&best>0)tie=true;
  }
  if(best>0){if(tie)ck(node.route()==Route.AMBIGUOUS_DESCENT&&node.receiver().isEmpty(),"tie treated as flow");else ck(node.route()==Route.DOWNHILL&&node.receiver().orElseThrow().equals(next),"independent local descent");}
  else if(!equal)ck(node.route()==Route.LOCAL_NO_DESCENT&&node.receiver().isEmpty(),"sink local");
  else ck(node.route()==Route.UNRESOLVED_FLAT||node.route()==Route.PLATEAU_RANK,"flat candidate");
 }
 }
 static void receipt(AirReferenceScope scope, Column c, boolean boundary, double amount){
 var s=WarmReequilibriumExperiment.bind(scope,scope.revision());
 var q=OptionalDouble.of(10e6);var r=OptionalDouble.of(amount);
 var p=boundary?s.prepare(c,new OpenBoundaryExperiment.Request(OptionalDouble.of(40),OptionalDouble.of(.02),OptionalDouble.of(305),OptionalDouble.of(20)),q,r):s.prepare(c,q,r);
 var i=p.input().orElseThrow();var result=s.equilibrate(i);
 ck(result.status()==WarmReequilibriumExperiment.Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT,"real accepted OB4");
 var ob3=i.deposition();var d=ob3.ledger().orElseThrow();var t=ob3.state().orElseThrow();var can=ob3.input().condensation().input().canonical();
 var a=ob3.input().condensation().state().orElseThrow();var tank=can.state().orElseThrow();var profile=can.profile();
 ck(can.source()==scope.sampleAt(c)&&can.revision().equals(scope.revision()),"original H0 authority");
 ck(profile==LocalThermalPilot.profile()&&profile.areaM2()==1&&profile.metresPerBlock()==1&&profile.waterDensity()==1000,"frozen physical profile");
 ck(eq(d.transferredLiquidKgM2(),amount),"explicit mechanical increment");
 near(t.receivingLiquidKgM2()-tank.waterKgM2(),amount,1e-9,"increment not inventory");
 near(a.suspendedLiquidKgM2()-t.suspendedLiquidKgM2(),amount,1e-9,"donor decrement");
 near(d.transferredEnthalpyJm2(),amount*profile.liquidCp()*(a.lowAirK()-273.15),1e-8,"reference liquid H only");
 near(t.receivingEnthalpyJm2()-tank.skinEnthalpyJm2(),d.transferredEnthalpyJm2(),1e-6,"receiver H increment");
 var after=result.state().orElseThrow();
 ck(eq(after.receivingLiquidKgM2(),t.receivingLiquidKgM2())&&eq(after.receivingEnthalpyJm2(),t.receivingEnthalpyJm2()),"OB4 must not add or debit receiver");
 if(amount>0)positive++;
 System.out.printf("RECEIPT %s %s mass=%a volume=%a H=%a originalTank=%a\n",c,boundary? "OB1":"CANONICAL",d.transferredLiquidKgM2(),amount/profile.waterDensity(),d.transferredEnthalpyJm2(),tank.waterKgM2());
 }
 public static void main(String[] args) {
  boolean reverse=args[0].equals("reverse");
  var gs=List.of(new Grid(LocalThermalPilot.HIGH.x()-2,LocalThermalPilot.HIGH.z()-2,5,5,1),new Grid(LocalThermalPilot.LOW.x()-2,LocalThermalPilot.LOW.z()-2,5,5,1));
  for(long seed:new long[]{GOLD,OTHER}){
   var cols=new ArrayList<Column>();for(Grid g:gs)cols.addAll(coords(g));if(reverse)Collections.reverse(cols);
   var h=AirReferenceScope.sample(map(seed,0,160),cols);
   for(Grid g:gs){var a=graph(h,g,reverse);geo(h,g,a);var b=graph(h,g,!reverse);
    ck(a.nodes().equals(b.nodes())&&a.boundaries().equals(b.boundaries()),"same geometry reversed");
    var node=a.node(g.column(12));System.out.println("GEOMETRY "+seed+" "+node.bed().column()+" "+node.route()+" "+node.receiver()+" "+Double.toHexString(node.bed().solidTopY().orElseThrow()));
   }
   if(seed==GOLD)for(Column c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW))for(boolean boundary:new boolean[]{false,true})for(double r:new double[]{0,.125})receipt(h,c,boundary,r);
   else reject(()->WarmReequilibriumExperiment.bind(h,h.revision()),"second seed thermal");
  }
  System.out.println("H1_PARENT_WITNESS checks="+n+" rejected="+failures+" positive="+positive+" secondSeedGeoOnly");
 }
}
