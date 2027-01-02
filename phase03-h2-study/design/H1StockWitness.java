import java.util.*;
import java.math.BigDecimal;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.climate.LocalThermalPilot;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import tw.hydro.SurfaceDrainage.Grid;
import tw.experiment.H1DepositView;
import tw.experiment.WarmReequilibriumExperiment;
class H1StockWitness {
 static BigDecimal d(double x){return x==0?BigDecimal.ZERO:new BigDecimal(x);}
 public static void main(String... args) {
  var world=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
  var p=new VerticalProfile(world,"S1a-test-overworld-v1",-64,320,63);var m=new InitialSurfaceH0.Mapping(p,0,160,64,304);
  var cols=new ArrayList<Column>();var grids=new ArrayList<Grid>();
  for(var site:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){var g=new Grid(site.x()-2,site.z()-2,5,5,1);grids.add(g);for(int i=0;i<g.size();i++)cols.add(g.column(i));}
  var h0=AirReferenceScope.sample(m,cols);int index=0;
  for(var site:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){
   var g=grids.get(index++);var geo=H1DepositView.bind(h0,h0.revision(),g);var route=geo.describePath(site);
   var ob4=WarmReequilibriumExperiment.bind(h0,m.revision());
   var prep=ob4.prepare(site,OptionalDouble.of(10e6),OptionalDouble.of(.125));var result=ob4.equilibrate(prep.input().orElseThrow());
   if(result.status()!=WarmReequilibriumExperiment.Status.CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT)throw new AssertionError("unknown");
   var dep=result.input().deposition();var can=dep.input().condensation().input().canonical();var pp=can.profile();
   var before=d(result.state().orElseThrow().receivingLiquidKgM2());var previous=d(can.state().orElseThrow().waterKgM2());
   var avail=before.subtract(previous).min(d(dep.ledger().orElseThrow().transferredLiquidKgM2()));var e=d(.0625);
   var skin=d(result.state().orElseThrow().receivingSkinK());var H=d(result.state().orElseThrow().receivingEnthalpyJm2());
   var eh=e.multiply(d(pp.liquidCp())).multiply(skin.subtract(d(273.15)));
   if(e.compareTo(avail)>0||before.subtract(e).compareTo(previous)<0||H.compareTo(eh)<0||h0.sampleAt(site).water().state()!=WaterState.UNKNOWN)throw new AssertionError("identity");
   System.out.println("SITE "+site+" last="+route.steps().getLast().column()+"/"+route.steps().getLast().route()+" steps="+route.steps().size()+" end="+route.end());
   System.out.println("PRE_MASS="+previous+" POST_TANK="+before+" DEPOSIT="+d(dep.ledger().orElseThrow().transferredLiquidKgM2())+" ELIGIBLE="+avail+" TANK_TEMP="+skin+" TANK_H="+H);
   System.out.println("PROJECTION export="+e+" remaining="+before.subtract(e)+" mixed_H_credit="+eh+" remaining_reference_H="+H.subtract(eh)+" volume="+e.multiply(d(pp.areaM2())).divide(d(pp.waterDensity()))+" original_mechanical_H="+d(dep.ledger().orElseThrow().transferredEnthalpyJm2()));
  }
  System.out.println("H1_STOCK_WITNESS_PASS conditional parent/route only, not actual H2 transaction");
 }
}
