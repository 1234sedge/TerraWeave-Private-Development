package tw.experiment;
import tw.core.WorldKey;
import tw.climate.LocalThermalPilot;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.experiment.H2SurfaceEscrow.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class H2Independent {
 static int checks,badCount,accepted,unknown,zero,over,foreign,replays,concurrent;
 static final BigDecimal ZERO=BigDecimal.ZERO;
 static final BigDecimal TREF=new BigDecimal(273.15),CP=new BigDecimal(4180),SUB=new BigDecimal(2000000),RHO=new BigDecimal(1000);
 static OptionalDouble o(double v){return OptionalDouble.of(v);}
 static BigDecimal ex(double v){return v==0?ZERO:new BigDecimal(v);}
 static BigDecimal f(String s){return ex(Double.valueOf(s));}
 static void ck(boolean v){if(!v)throw new AssertionError("check "+checks);checks++;}
 static void eq(BigDecimal a,BigDecimal b){if(a.compareTo(b)!=0)throw new AssertionError(a+" != "+b);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("accepted illegal");}catch(IllegalArgumentException expected){badCount++;}}
 static void no(Trial t,Outcome out,Status status,Snapshot before){ck(out.status()==status&&out.receipt().isEmpty()&&t.snapshot()==before);if(status==Status.REPLAY_REJECTED)replays++;if(status==Status.NO_TRANSFER)zero++;if(status==Status.REJECTED_OVERDRAW)over++;}
 static Grid grid(Column c,int n){return new Grid(c.x()-n/2,c.z()-n/2,n,n,1);}
 static AirReferenceScope scope(InitialSurfaceH0.Mapping m,Grid g,boolean reverse){
  var l=new ArrayList<Column>();for(int i=0;i<g.size();i++)l.add(g.column(i));if(reverse)Collections.reverse(l);
  return AirReferenceScope.sample(m,l);
 }
 static H1DepositView.Scenario scenario(boolean b,double q,double amount){return H2ParentBaseline.scenario(b,q,amount);}
 static BigDecimal residual(BigDecimal h,BigDecimal s,BigDecimal t){return h.subtract(SUB.add(s.multiply(CP)).multiply(t.subtract(TREF)));}
 static void initCheck(Trial t,Column c,H1DepositView.Scenario sc,AirReferenceScope h0,BigDecimal s0,BigDecimal s,BigDecimal H,BigDecimal Ts,BigDecimal r){
  var st=t.sourceStock();var expected=min(r,s.subtract(s0));
  eq(st.canonicalMassKg(),s0);eq(st.nominalDepositKg(),r);eq(st.representedIncrementKg(),s.subtract(s0));eq(st.eligibleMassKg(),expected);
  eq(st.donorMassKg(),s);eq(st.donorReferenceEnthalpyJ(),H);eq(st.mixedSkinK(),Ts);eq(st.referenceK(),TREF);eq(st.liquidCpJkgK(),CP);eq(st.substrateCapacityJK(),SUB);eq(st.areaM2(),BigDecimal.ONE);eq(st.waterDensityKgM3(),RHO);eq(st.metresPerBlock(),BigDecimal.ONE);eq(st.sourceThermalResidualJ(),residual(H,s,Ts));
  var old=t.initial();ck(t.snapshot()==old&&!old.spent()&&old.destination().isEmpty()&&old.pendingTerminal().isEmpty());
  eq(old.donorMassKg(),s);eq(old.donorReferenceEnthalpyJ(),H);eq(old.eligibleRemainingKg(),expected);eq(old.escrowMassKg(),ZERO);eq(old.escrowReferenceEnthalpyJ(),ZERO);eq(old.escrowVolumeM3(),ZERO);eq(old.escrowVolumeWorld3(),ZERO);eq(old.donorThermalResidualJ(),residual(H,s,Ts));
  ck(t.column().equals(c)&&t.revision().equals(h0.revision())&&t.scenario().equals(sc));
  var ob4=t.sourceReceipt();var parent=ob4.input().deposition().input().condensation().input().canonical();
  ck(parent.source()==h0.sampleAt(c)&&parent.column().equals(c)&&parent.revision().equals(h0.revision())&&parent.profile()==LocalThermalPilot.profile());
  ck(h0.sampleAt(c).water().state()==WaterState.UNKNOWN&&h0.sampleAt(c).water().waterHeadY().isEmpty());
  var gpath=t.path();ck(gpath.steps().getFirst().column().equals(c)&&gpath.steps().size()<=25);
  var terminal=gpath.steps().getLast();ck(gpath.end()==H1DepositView.PathEnd.OPEN_GEOMETRY&&terminal.route()==Route.OPEN_BOUNDARY&&terminal.receiver().isEmpty());
  ck(t.path().steps().stream().map(H1DepositView.Step::column).distinct().count()==t.path().steps().size());
 }
 static BigDecimal min(BigDecimal a,BigDecimal b){return a.min(b);}
 static void verifyCommit(Trial t,Outcome out,Destination d,double e,BigDecimal base,BigDecimal S,BigDecimal H,BigDecimal Ts,BigDecimal avail){
  ck(out.status()==Status.CONDITIONAL_ESCROW_COMMITTED&&out.receipt().isPresent());var receipt=out.receipt().orElseThrow();var before=receipt.before();var after=receipt.after();
  ck(before==t.initial()&&after==t.snapshot()&&before!=after&&after.spent()&&receipt.source().equals(t.column())&&receipt.revision().equals(t.revision())&&receipt.scenario().equals(t.scenario())&&receipt.destination()==d);
  BigDecimal E=ex(e),en=E.multiply(CP).multiply(Ts.subtract(TREF));
  eq(after.donorMassKg(),S.subtract(E));eq(after.donorReferenceEnthalpyJ(),H.subtract(en));eq(after.eligibleRemainingKg(),avail.subtract(E));
  eq(after.escrowMassKg(),E);eq(after.escrowReferenceEnthalpyJ(),en);eq(after.escrowVolumeM3(),E.divide(RHO));eq(after.escrowVolumeWorld3(),E.divide(RHO));
  eq(after.donorMassKg().add(after.escrowMassKg()),S);eq(after.donorReferenceEnthalpyJ().add(after.escrowReferenceEnthalpyJ()),H);
  eq(after.donorThermalResidualJ(),residual(H,S,Ts));eq(after.donorThermalResidualJ(),residual(after.donorReferenceEnthalpyJ(),after.donorMassKg(),Ts));
  eq(receipt.massResidualKg(),ZERO);eq(receipt.enthalpyResidualJ(),ZERO);ck(after.donorMassKg().compareTo(base)>=0);
  ck(after.destination().orElseThrow()==d);
  if(d==Destination.OPEN_BOUNDARY_PENDING)ck(after.pendingTerminal().orElseThrow().equals(t.path().steps().getLast().column()));
  else ck(after.pendingTerminal().isEmpty());
  ck(t.sourceReceipt().state().orElseThrow().receivingLiquidKgM2()==S.doubleValue());eq(ex(t.sourceReceipt().state().orElseThrow().receivingEnthalpyJm2()),H);eq(ex(t.sourceReceipt().state().orElseThrow().receivingSkinK()),Ts);
  ck(!t.initial().spent()&&t.initial().escrowMassKg().signum()==0);
  no(t,t.commit(t.permit(),o(e),d),Status.REPLAY_REJECTED,after);no(t,t.commit(t.permit(),o(0),d),Status.REPLAY_REJECTED,after);
  no(t,t.commit(t.permit(),null,null),Status.REPLAY_REJECTED,after);
  accepted++;
 }
 static void scenarioCases(Path baseline,boolean reverse)throws Exception{
  var m=H2ParentBaseline.mapping(6542668978087074185L,0);
  var source=new HashMap<Column,AirReferenceScope>();var grids=new HashMap<Column,Grid>();
  var lines=Files.readAllLines(baseline);var work=new ArrayList<>(lines.subList(1,lines.size()));
  var indexed=new ArrayList<Integer>();for(int i=0;i<work.size();i++)indexed.add(i);if(reverse)Collections.reverse(indexed);
  String[] out=new String[work.size()];
  for(int i:indexed){
   String[] p=work.get(i).split("\t");Column c=p[0].equals("HIGH")?LocalThermalPilot.HIGH:LocalThermalPilot.LOW;
   var g=grids.computeIfAbsent(c,k->grid(k,5));var h0=source.computeIfAbsent(c,k->scope(m,g,reverse));
   var sc=scenario(Boolean.parseBoolean(p[1]),Double.valueOf(p[2]),Double.valueOf(p[3]));
   var prep=H2SurfaceEscrow.prepare(h0,h0.revision(),g,c,sc);
   if(!p[4].equals("CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT")){
    ck(prep.status().toString().equals(p[4])&&prep.trial().isEmpty());unknown++;out[i]=p[0]+" "+p[1]+" "+p[2]+" "+p[3]+" "+prep.status();continue;
   }
   ck(prep.status()==PreparationStatus.READY);
   var trial=prep.trial().orElseThrow();BigDecimal b=f(p[5]),s=f(p[6]),H=f(p[7]),Ts=f(p[8]),r=f(p[10]);initCheck(trial,c,sc,h0,b,s,H,Ts,r);
   var before=trial.snapshot();var permit=trial.permit();var d=(i&1)==0?Destination.SOURCE_SURFACE_ESCROW:Destination.OPEN_BOUNDARY_PENDING;
   no(trial,trial.commit(permit,OptionalDouble.empty(),d),Status.UNKNOWN_INPUT,before);
   no(trial,trial.commit(permit,o(-0.0),d),Status.NO_TRANSFER,before);
   no(trial,trial.commit(permit,o(Double.MIN_VALUE),d),Status.UNKNOWN_MODEL_LIMIT,before);
   no(trial,trial.commit(permit,o(Double.MAX_VALUE),d),Status.REJECTED_OVERDRAW,before);
   BigDecimal avail=r.min(s.subtract(b));
   if(avail.signum()==0){no(trial,trial.commit(permit,o(.125),d),Status.REJECTED_OVERDRAW,before);out[i]=p[0]+" "+p[1]+" "+p[2]+" "+p[3]+" ZERO";continue;}
   double e=avail.doubleValue();if(ex(e).compareTo(avail)>0)e=Math.nextDown(e);
   if(i%3==0)e*=.5;else if(i%3==1)e*=.25;
   verifyCommit(trial,trial.commit(permit,o(e),d),d,e,b,s,H,Ts,avail);
   out[i]=p[0]+" "+p[1]+" "+p[2]+" "+p[3]+" "+d+" "+Double.toHexString(e)+" "+trial.snapshot().escrowReferenceEnthalpyJ().toPlainString();
  }
  for(String row:out)System.out.println(row);
 }
 static Trial valid(AirReferenceScope h0,Grid g,Column c,double r){
  return H2SurfaceEscrow.prepare(h0,h0.revision(),g,c,scenario(false,1e7,r)).trial().orElseThrow();
 }
 static void roundsAndIdentity(boolean rev)throws Exception{
  var m=H2ParentBaseline.mapping(6542668978087074185L,0);var c=LocalThermalPilot.LOW;var g=grid(c,5);var h0=scope(m,g,rev);
  var a=valid(h0,g,c,.3);var before=a.snapshot();var st=a.sourceStock();
  ck(st.representedIncrementKg().compareTo(ex(.3))<0);
  no(a,a.commit(a.permit(),o(.3),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,before);
  double exactMax=Double.valueOf("0x1.3333333333p-2");eq(st.eligibleMassKg(),ex(exactMax));
  no(a,a.commit(a.permit(),o(Math.nextUp(exactMax)),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,before);
  verifyCommit(a,a.commit(a.permit(),o(exactMax),Destination.SOURCE_SURFACE_ESCROW),Destination.SOURCE_SURFACE_ESCROW,exactMax,st.canonicalMassKg(),st.donorMassKg(),st.donorReferenceEnthalpyJ(),st.mixedSkinK(),st.eligibleMassKg());
  var b=valid(h0,g,c,.1);var sb=b.sourceStock();ck(sb.representedIncrementKg().compareTo(ex(.1))>0);
  no(b,b.commit(b.permit(),o(Math.nextUp(.1)),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,b.initial());
  verifyCommit(b,b.commit(b.permit(),o(.1),Destination.SOURCE_SURFACE_ESCROW),Destination.SOURCE_SURFACE_ESCROW,.1,sb.canonicalMassKg(),sb.donorMassKg(),sb.donorReferenceEnthalpyJ(),sb.mixedSkinK(),sb.eligibleMassKg());
  var same=valid(h0,g,c,.3);var ss=same.sourceStock();var s0=same.snapshot();
  bad(()->same.commit(a.permit(),o(.125),Destination.SOURCE_SURFACE_ESCROW));bad(()->a.commit(same.permit(),o(.125),Destination.SOURCE_SURFACE_ESCROW));bad(()->same.commit(null,o(.125),Destination.SOURCE_SURFACE_ESCROW));foreign+=3;ck(same.snapshot()==s0);
  for(double invalid:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})bad(()->same.commit(same.permit(),o(invalid),Destination.SOURCE_SURFACE_ESCROW));
  bad(()->same.commit(same.permit(),null,Destination.SOURCE_SURFACE_ESCROW));bad(()->same.commit(same.permit(),o(.125),null));ck(same.snapshot()==s0);
  verifyCommit(same,same.commit(same.permit(),o(Double.MIN_NORMAL),Destination.SOURCE_SURFACE_ESCROW),Destination.SOURCE_SURFACE_ESCROW,Double.MIN_NORMAL,ss.canonicalMassKg(),ss.donorMassKg(),ss.donorReferenceEnthalpyJ(),ss.mixedSkinK(),ss.eligibleMassKg());
  var foreignM=H2ParentBaseline.mapping(42,0);var hForeign=scope(foreignM,g,rev);var wrongM=H2ParentBaseline.mapping(6542668978087074185L,1);var hWrong=scope(wrongM,g,rev);
  bad(()->H2SurfaceEscrow.prepare(h0,foreignM.revision(),g,c,scenario(false,1e7,.2)));
  bad(()->H2SurfaceEscrow.prepare(hForeign,hForeign.revision(),g,c,scenario(false,1e7,.2)));
  bad(()->H2SurfaceEscrow.prepare(hWrong,hWrong.revision(),g,c,scenario(false,1e7,.2)));
  bad(()->H2SurfaceEscrow.prepare(h0,h0.revision(),g,new Column(c.x()+1,c.z()),scenario(false,1e7,.2)));
  bad(()->H2SurfaceEscrow.prepare(h0,h0.revision(),new Grid(c.x()-2,c.z()-2,3,3,2),c,scenario(false,1e7,.2)));
  bad(()->H2SurfaceEscrow.prepare(h0,h0.revision(),new Grid(c.x()+1,c.z()+1,1,1,1),c,scenario(false,1e7,.2)));
  bad(()->H2SurfaceEscrow.prepare(h0,h0.revision(),g,c,null));
  ck(H2SurfaceEscrow.prepare(h0,h0.revision(),g,c,new H1DepositView.Scenario(Optional.empty(),OptionalDouble.empty(),o(.2))).status()==PreparationStatus.UNKNOWN_INPUT);
  ck(H2SurfaceEscrow.prepare(h0,h0.revision(),g,c,new H1DepositView.Scenario(Optional.empty(),o(1e7),OptionalDouble.empty())).status()==PreparationStatus.UNKNOWN_INPUT);
  ck(Trial.class.getConstructors().length==0&&Permit.class.getConstructors().length==0&&Receipt.class.getConstructors().length==0);
  ck(!H1DepositView.Batch.class.isAssignableFrom(Receipt.class));
 }
 static void concurrentTest(boolean reverse)throws Exception{
  var m=H2ParentBaseline.mapping(6542668978087074185L,0);var c=LocalThermalPilot.HIGH;var g=grid(c,5);var h0=scope(m,g,reverse);
  for(int rep=0;rep<4;rep++){
   var t=valid(h0,g,c,.25);var initial=t.initial();var st=t.sourceStock();var d=Destination.OPEN_BOUNDARY_PENDING;
   CountDownLatch start=new CountDownLatch(1);var writes=new ArrayList<Future<Outcome>>();
   try(var pool=Executors.newFixedThreadPool(9)){
    for(int i=0;i<8;i++)writes.add(pool.submit(()->{start.await();return t.commit(t.permit(),o(.125),d);}));
    var reader=pool.submit(()->{start.await();for(int j=0;j<500;j++){var now=t.snapshot();if(now.spent()){
     if(now.escrowMassKg().compareTo(ex(.125))!=0||now.donorMassKg().add(now.escrowMassKg()).compareTo(st.donorMassKg())!=0||now.donorReferenceEnthalpyJ().add(now.escrowReferenceEnthalpyJ()).compareTo(st.donorReferenceEnthalpyJ())!=0)return false;
    }else if(now!=initial)return false;}return true;});
    start.countDown();Outcome winner=null;int spent=0,loser=0;
    for(var f:writes){var res=f.get();if(res.status()==Status.CONDITIONAL_ESCROW_COMMITTED){spent++;winner=res;}else if(res.status()==Status.REPLAY_REJECTED&&res.receipt().isEmpty())loser++;}
    ck(spent==1&&loser==7&&reader.get());concurrent+=8;verifyCommit(t,winner,d,.125,st.canonicalMassKg(),st.donorMassKg(),st.donorReferenceEnthalpyJ(),st.mixedSkinK(),st.eligibleMassKg());
   }
  }
 }
 public static void main(String[] args)throws Exception{
  boolean reverse=args[0].equals("reverse");
  scenarioCases(Path.of(args[1]),reverse);roundsAndIdentity(reverse);concurrentTest(reverse);
  System.out.printf("H2_INDEPENDENT_PASS checks=%d invalid=%d accepted=%d upstreamUnknown=%d zero=%d overdraw=%d foreign=%d replay=%d concurrentAttempts=%d%n",checks,badCount,accepted,unknown,zero,over,foreign,replays,concurrent);
 }
}
