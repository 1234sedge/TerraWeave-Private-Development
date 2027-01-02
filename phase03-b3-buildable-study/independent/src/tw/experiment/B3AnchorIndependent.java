package tw.experiment;
import tw.core.WorldKey;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import java.util.*;
import java.nio.file.*;
public final class B3AnchorIndependent{
 static final long GOLD=6542668978087074185L;
 static int checks;
 static void ck(boolean b){if(!b)throw new AssertionError("anchor check "+checks);checks++;}
 static String h(double y){return Double.toHexString(y);}
 static void sample(long seed,int x0,int z0,Column old,List<String> out){
  var w=new WorldKey("09-public-macro-map",seed,"overworld","reference");
  var p=new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63);
  var m=new InitialSurfaceH0.Mapping(p,0,160,64,304);
  var cols=new ArrayList<Column>();for(int z:new int[]{0,64,124})for(int x:new int[]{0,64,124})cols.add(new Column(x0+x,z0+z));cols.add(old);
  ck(new HashSet<>(cols).size()==10);
  var scope=AirReferenceScope.sample(m,cols);
  try(var session=new TectonicContext(w).openSession()){
   for(var c:cols){
    var s=scope.sampleAt(c);var raw=session.rawMacro(c.point());var ng=raw.geometry();var g=ng.geometry().orElseThrow();var sd=ng.sediment().values().orElseThrow();var v=raw.values().orElseThrow();var crust=ng.sediment().base().lateCrust().orElseThrow().values().orElseThrow();
    ck(raw.world().equals(w)&&raw.position().equals(c.point())&&s.prior().profile().equals(p)&&s.prior().column().equals(c)&&s.bed().revision().equals(m.revision())&&s.water().revision().equals(m.revision()));
    ck(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty());
    // All aligned p4 anchors; original complete raw and public grid heights must match.
    ck(s.prior().macroY().orElseThrow()==v.macroY());
    var wb=discretize(m.revision(),c,s.bed(),s.water()).orElseThrow();ck(wb.waterBlockCount().isEmpty());
    out.add(String.join("\t",Long.toString(seed),Integer.toString(c.x()),Integer.toString(c.z()),h(v.macroY()),s.prior().source().mode().name(),h(s.bed().solidTopY().orElseThrow()),Integer.toString(wb.firstAirAboveSolidY()),h(crust.crustProxy()),h(sd.land()),h(g.mountainEnvelope()),h(g.hillRelief()),h(g.folds()),h(g.basinRange()),h(g.dome()),h(g.sedimentSag()),h(v.hotspotRelief()),h(v.arcRelief()),h(v.coreBaseDelta()),"UNKNOWN","UNKNOWN"));
   }
  }
 }
 public static void main(String[] args)throws Exception{
  var rows=new ArrayList<String>();rows.add("seed\tx\tz\tmacro\tmacroMode\tH0\tfirstFree\tcrustProxy\tlandProxy\tmountainEnvelope\thillRelief\tfolds\tbasinRange\tdome\tsedimentSag\thotspotRelief\tarcRelief\tcoreBaseDelta\twater\tmaterial");
  sample(GOLD,20416,9152,new Column(20464,9200),rows);sample(42,-9328,-6240,new Column(-9216,-6144),rows);
  Files.write(Path.of(args[0]),rows);System.out.printf("B3_ANCHOR_INDEPENDENT rows=%d checks=%d ACTUAL_PROXY_ONLY%n",rows.size()-1,checks);
 }
}
