package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.Grid;
import static tw.experiment.H4aMonthlyRunoffArithmetic.*;
import java.math.*;
import java.time.YearMonth;
import java.util.*;
import java.nio.file.*;

public class H4aIndependent{
 static final long GOLD=6542668978087074185L;
 static int checks,bad,unknown,limits,unmapped,accepted,repeats;
 static void ck(boolean b){if(!b)throw new AssertionError("check "+checks);checks++;}
 static void no(Runnable r){try{r.run();throw new AssertionError("accepted");}catch(IllegalArgumentException e){bad++;}}
 static BigDecimal d(String s){return new BigDecimal(s);}
 static AirReferenceScope h0(long seed,Grid g){var p=new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63);var m=new InitialSurfaceH0.Mapping(p,0,160,64,304);var a=new ArrayList<Column>();for(int i=0;i<g.size();i++)a.add(g.column(i));return AirReferenceScope.sample(m,a);}
 static Scenario sc(Scope s,YearMonth m,Scale scale,InputMode mode){return new Scenario("independent-controlled",s.revision(),s.grid(),m,scale,mode);}
 static Row row(Scenario s,Column c,Optional<BigDecimal> rate,Optional<BigDecimal> area){return new Row(s.revision(),c,s.period(),s.mode(),Dataset.ERA5_LAND,Variable.SURFACE_RUNOFF,Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS,Unit.METRE_WATER_EQUIVALENT_PER_DAY,rate,area);}
 static List<Row> rows(Scenario s,List<Optional<BigDecimal>> rates){var a=new ArrayList<Row>();for(int i=0;i<s.grid().size();i++)a.add(row(s,s.grid().column(i),rates.get(i),i%2==0?Optional.empty():Optional.of(s.scale().cellSquareMetres())));return a;}
 static void hold(Result r,Status q){ck(r.status()==q&&r.arithmetic().isEmpty());if(q==Status.UNKNOWN_INPUT)unknown++;if(q==Status.UNKNOWN_MODEL_LIMIT)limits++;if(q==Status.SOURCE_NOT_MAPPED)unmapped++;}
 static void emit(Scope scope,Scenario s,List<Row> input,boolean reverse,String tag,List<String> data,List<String> totals){
  if(reverse)Collections.reverse(input);
  var res=scope.evaluate(s,input);ck(res.scenario()==s&&res.status()==Status.CONTROLLED_ARITHMETIC_ONLY);
  var a=res.arithmetic().orElseThrow();ck(a.scenario()==s&&a.columns().size()==s.grid().size());
  var other=new ArrayList<>(input);Collections.reverse(other);ck(scope.evaluate(s,other).arithmetic().orElseThrow().equals(a));repeats++;
  var x=a.totals();
  String key=s.revision().profile().world().seed()+"/"+s.period()+"/"+s.scale()+"/"+tag;
  totals.add(String.join("\t",key,s.period().toString(),s.scale().metrePerWorldBlock().toPlainString(),Integer.toString(a.days()),a.areaM2().toPlainString(),a.oneWorldBlockCubeM3().toPlainString(),a.quantumM3().toPlainString(),Long.toString(x.potentialWholeQuanta()),x.physicalM3().toPlainString(),x.quantizedM3().toPlainString(),x.unassignedSubquantumM3().toPlainString()));
  for(int i=0;i<a.columns().size();i++){
   var c=a.columns().get(i);ck(c.column().equals(s.grid().column(i))&&scope.source().get(i).bed().column().equals(c.column()));
   data.add(String.join("\t",key,Integer.toString(i),Integer.toString(c.column().x()),Integer.toString(c.column().z()),s.period().toString(),s.scale().metrePerWorldBlock().toPlainString(),c.dailyDepthM().toPlainString(),Integer.toString(c.days()),c.areaM2().toPlainString(),c.monthDepthM().toPlainString(),c.physicalM3().toPlainString(),c.oneWorldBlockCubeM3().toPlainString(),Long.toString(c.potentialWholeQuanta()),c.quantizedM3().toPlainString(),c.unassignedSubquantumM3().toPlainString()));
  }accepted++;
 }
 static void badRows(Scope scope,AirReferenceScope actual){
  var r=scope.revision();var g=scope.grid();var m=YearMonth.of(2024,2);var s=sc(scope,m,Scale.CONDITIONAL_ONE_METRE,InputMode.CONTROLLED_ARITHMETIC);
  var good=rows(s,Collections.nCopies(4,Optional.of(d("0.001"))));var c=g.column(0);
  no(()->new Scenario("bad|id",r,g,m,s.scale(),s.mode()));
  no(()->new Scenario("bad\n",r,g,m,s.scale(),s.mode()));
  no(()->new Scenario("bad-year",r,g,YearMonth.of(0,1),s.scale(),s.mode()));
  no(()->new Scenario("bad-year",r,g,YearMonth.of(10000,1),s.scale(),s.mode()));
  no(()->new Scenario("external",r,g,m,s.scale(),InputMode.EXTERNAL_REVIEWED));
  no(()->scope.evaluate(s,List.of()));no(()->scope.evaluate(s,good.subList(0,3)));no(()->scope.evaluate(s,null));
  no(()->row(s,c,Optional.of(d("-0.0001")),Optional.empty()));no(()->row(s,c,Optional.of(d("1E-65")),Optional.empty()));no(()->row(s,c,Optional.of(d("1E65")),Optional.empty()));
  no(()->row(s,c,Optional.of(d("9".repeat(65))),Optional.empty()));no(()->row(s,c,Optional.empty(),Optional.of(BigDecimal.ZERO)));
  var missing=new ArrayList<>(good);missing.set(0,row(s,c,Optional.empty(),Optional.empty()));
  hold(scope.evaluate(s,missing),Status.UNKNOWN_INPUT);
  var dup=new ArrayList<>(missing);dup.set(3,dup.getFirst());no(()->scope.evaluate(s,dup));
  var nullLast=new ArrayList<>(missing);nullLast.set(3,null);no(()->scope.evaluate(s,nullLast));
  var outside=new ArrayList<>(missing);outside.set(3,row(s,new Column(g.x0()+2,g.z0()),Optional.empty(),Optional.empty()));no(()->scope.evaluate(s,outside));
  // Unknown early cannot hide wrong late row/metadata.
  for(var v:Variable.values())if(v!=Variable.SURFACE_RUNOFF){
   var a=new ArrayList<>(missing);
   a.set(3,new Row(r,g.column(3),m,s.mode(),Dataset.ERA5_LAND,v,Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS,Unit.METRE_WATER_EQUIVALENT_PER_DAY,Optional.empty(),Optional.empty()));no(()->scope.evaluate(s,a));
  }
  for(var acc:Accumulation.values())if(acc!=Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS){
   var a=new ArrayList<>(missing);a.set(3,new Row(r,g.column(3),m,s.mode(),Dataset.ERA5_LAND,Variable.SURFACE_RUNOFF,acc,Unit.METRE_WATER_EQUIVALENT_PER_DAY,Optional.empty(),Optional.empty()));no(()->scope.evaluate(s,a));
  }
  for(var u:Unit.values())if(u!=Unit.METRE_WATER_EQUIVALENT_PER_DAY){
   var a=new ArrayList<>(missing);a.set(3,new Row(r,g.column(3),m,s.mode(),Dataset.ERA5_LAND,Variable.SURFACE_RUNOFF,Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS,u,Optional.empty(),Optional.empty()));no(()->scope.evaluate(s,a));
  }
  var wrongDataset=new ArrayList<>(missing);wrongDataset.set(3,new Row(r,g.column(3),m,s.mode(),Dataset.OTHER,Variable.SURFACE_RUNOFF,Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS,Unit.METRE_WATER_EQUIVALENT_PER_DAY,Optional.empty(),Optional.empty()));no(()->scope.evaluate(s,wrongDataset));
  var stale=new ArrayList<>(missing);stale.set(3,new Row(r,g.column(3),m.minusMonths(1),s.mode(),Dataset.ERA5_LAND,Variable.SURFACE_RUNOFF,Accumulation.MODA_MONTHLY_MEAN_OF_DAILY_ACCUMULATIONS,Unit.METRE_WATER_EQUIVALENT_PER_DAY,Optional.empty(),Optional.empty()));no(()->scope.evaluate(s,stale));
  var wrongArea=new ArrayList<>(missing);wrongArea.set(3,row(s,g.column(3),Optional.empty(),Optional.of(d("484"))));no(()->scope.evaluate(s,wrongArea));
  var mr=sc(scope,m,s.scale(),InputMode.SOURCE_NOT_MAPPED);
  var mm=rows(mr,Collections.nCopies(4,Optional.empty()));hold(scope.evaluate(mr,mm),Status.SOURCE_NOT_MAPPED);
  var claimed=new ArrayList<>(mm);claimed.set(3,row(mr,g.column(3),Optional.of(BigDecimal.ZERO),Optional.empty()));no(()->scope.evaluate(mr,claimed));
  no(()->scope.evaluate(s,mm));no(()->scope.evaluate(mr,good));
  var over=rows(s,Collections.nCopies(4,Optional.of(d("1000000000000000"))));hold(scope.evaluate(s,over),Status.UNKNOWN_MODEL_LIMIT); // sum overflow with each individually fitting
  var max=rows(s,List.of(Optional.of(d("1000000000000000")),Optional.of(BigDecimal.ZERO),Optional.of(BigDecimal.ZERO),Optional.of(BigDecimal.ZERO)));
  ck(scope.evaluate(s,max).status()==Status.CONTROLLED_ARITHMETIC_ONLY);
  var beyond=rows(s,List.of(Optional.of(d("1E64")),Optional.of(BigDecimal.ZERO),Optional.of(BigDecimal.ZERO),Optional.of(BigDecimal.ZERO)));hold(scope.evaluate(s,beyond),Status.UNKNOWN_MODEL_LIMIT);
  // After UNKNOWN/overflow no mutable commit, exact repeated diagnostic.
  ck(scope.evaluate(s,good).arithmetic().orElseThrow().equals(scope.evaluate(s,good).arithmetic().orElseThrow()));
  for(var world:List.of(new WorldKey(r.profile().world().identity(),r.profile().world().seed(),"other-dim","reference"),new WorldKey("other-owner",r.profile().world().seed(),"overworld","reference"),new WorldKey(r.profile().world().identity(),r.profile().world().seed(),"overworld","other-rule"),new WorldKey(r.profile().world().identity(),r.profile().world().seed()==42?GOLD:42,"overworld","reference"))){
   var wrong=new InitialSurfaceH0.Mapping(new VerticalProfile(world,r.profile().version(),-64,320,63),0,160,64,304).revision();
   no(()->H4aMonthlyRunoffArithmetic.bind(actual,wrong,g));
   no(()->scope.evaluate(new Scenario("foreign",wrong,g,m,s.scale(),s.mode()),good));
  }
  no(()->H4aMonthlyRunoffArithmetic.bind(actual,r,new Grid(g.x0(),g.z0(),2,2,2)));
  no(()->H4aMonthlyRunoffArithmetic.bind(actual,r,new Grid(g.x0()+1,g.z0(),2,2,1)));
  for(int i=0;i<g.size();i++){ck(scope.source().get(i)==actual.sampleAt(g.column(i))&&scope.source().get(i).water().state()==WaterState.UNKNOWN&&scope.source().get(i).water().waterHeadY().isEmpty());}
 }
 public static void main(String[] args)throws Exception{
  boolean reverse=Boolean.parseBoolean(args[0]);var data=new ArrayList<String>();var totals=new ArrayList<String>();
  for(long seed:new long[]{GOLD,42}){
   var g=seed==GOLD?new Grid(20864,-9600,2,2,1):new Grid(-9297,-6114,2,2,1);var h=h0(seed,g);var scope=bind(h,h.revision(),g);badRows(scope,h);
   for(var scale:Scale.values())for(var date:List.of(YearMonth.of(2024,2),YearMonth.of(2023,2),YearMonth.of(2000,2),YearMonth.of(1900,2),YearMonth.of(2024,1),YearMonth.of(2024,4))){
    var s=sc(scope,date,scale,InputMode.CONTROLLED_ARITHMETIC);
    for(List<String> rates:List.of(List.of("0","0.0001","0.001","0.1"),List.of("1","0.00390625","0.00008","0.00008"),List.of("1E-64","0.01","1.000000000000000000000000000000000000000000000000000000000000001","0.000000000001"))){
     var x=rates.stream().map(v->Optional.of(d(v))).toList();emit(scope,s,rows(s,x),reverse,rates.getFirst(),data,totals);
    }
   }
   // Adjacent months controlled .00008 depth/day; floors zero but combined could emit whole quantum. Pure results retain exact unassigned volume, no mutable carry.
   var a=sc(scope,YearMonth.of(2024,1),Scale.CONDITIONAL_ONE_METRE,InputMode.CONTROLLED_ARITHMETIC);var z=sc(scope,YearMonth.of(2024,2),Scale.CONDITIONAL_ONE_METRE,InputMode.CONTROLLED_ARITHMETIC);
   for(var s:List.of(a,z)){var x=rows(s,Collections.nCopies(4,Optional.of(d("0.00008"))));emit(scope,s,x,reverse,"carry-not-supported",data,totals);}
  }
  Collections.sort(data);Collections.sort(totals);
  data.addFirst("case\tindex\tx\tz\tperiod\tscale\trate\tdays\tarea\tdepth\tphysical\tcube\tquanta\tquantized\tremainder");
  totals.addFirst("case\tperiod\tscale\tdays\tarea\tcube\tquantum\tquanta\tphysical\tquantized\tremainder");
  Files.write(Path.of(args[1]),data);Files.write(Path.of(args[2]),totals);
  System.out.printf("H4A_INDEPENDENT checks=%d reject=%d accepted=%d repeat=%d unknown=%d unmapped=%d limits=%d noCrossMonthCarry%n",checks,bad,accepted,repeats,unknown,unmapped,limits);
 }
}
