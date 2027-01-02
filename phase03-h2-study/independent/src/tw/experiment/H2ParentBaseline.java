package tw.experiment;
import tw.core.WorldKey;
import tw.climate.LocalThermalPilot;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import java.util.*;
public final class H2ParentBaseline {
 static OptionalDouble o(double v){return OptionalDouble.of(v);}
 static InitialSurfaceH0.Mapping mapping(long seed,long epoch){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);}
 static Grid g(Column c){return new Grid(c.x()-2,c.z()-2,5,5,1);}
 static AirReferenceScope scope(InitialSurfaceH0.Mapping m,Grid g){var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));return AirReferenceScope.sample(m,cols);}
 static H1DepositView.Scenario scenario(boolean boundary,double q,double r){return new H1DepositView.Scenario(boundary?Optional.of(new OpenBoundaryExperiment.Request(o(40),o(.02),o(305),o(20))):Optional.empty(),o(q),o(r));}
 public static void main(String[] arg){
  long seed=6542668978087074185L;var m=mapping(seed,0);
  System.out.println("site\tboundary\tQ\tr\tstatus\tS0\tS\tHs\tTs\tcp\trLedger\tEoriginal\tpath");
  for(var c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){
   var g=g(c);var h0=scope(m,g);var geom=H1DepositView.bind(h0,h0.revision(),g);var h1=geom.describePath(c);
   for(boolean b:new boolean[]{false,true})for(double q:new double[]{4e6,8e6,10e6,10.5e6})for(double r:new double[]{0,.125,.25,.5,1.0}){
    var sc=scenario(b,q,r);var scope=WarmReequilibriumExperiment.bind(h0,h0.revision());
    var prep=b?scope.prepare(c,sc.boundary().orElseThrow(),sc.heatRemovedJm2(),sc.requestedLiquidKgM2()):scope.prepare(c,sc.heatRemovedJm2(),sc.requestedLiquidKgM2());
    var row=new StringJoiner("\t");for(String s:new String[]{c.equals(LocalThermalPilot.HIGH)?"HIGH":"LOW",Boolean.toString(b),Double.toHexString(q),Double.toHexString(r)})row.add(s);
    if(prep.input().isEmpty()){row.add(prep.status().name());for(int i=0;i<8;i++)row.add("NA");}
    else {
     var result=scope.equilibrate(prep.input().orElseThrow());
     row.add(result.status().name());
     if(result.state().isEmpty()){for(int i=0;i<8;i++)row.add("NA");}
     else{
      var ob3=result.input().deposition();var orig=ob3.input().condensation().input().canonical();
      var s=result.state().orElseThrow();var l=ob3.ledger().orElseThrow();
      for(double n:new double[]{orig.state().orElseThrow().waterKgM2(),s.receivingLiquidKgM2(),s.receivingEnthalpyJm2(),s.receivingSkinK(),orig.profile().liquidCp(),l.transferredLiquidKgM2(),l.transferredEnthalpyJm2()})row.add(Double.toHexString(n));
      row.add(h1.end().name()+"-"+h1.steps().getLast().column().x()+","+h1.steps().getLast().column().z());
     }
    }
    System.out.println(row);
   }
  }
 }
}
