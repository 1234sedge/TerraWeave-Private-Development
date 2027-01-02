package tw.experiment;
import tw.core.*;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import java.nio.file.*;
import java.util.*;
public class M1Independent{
 static final long GOLD=6542668978087074185L;
 static int checks,rejects,nonalignedDifferent,positiveVolcano,negativeBed;
 record Site(long seed,Column c){}
 static List<Site> sites(){return List.of(new Site(GOLD,new Column(8192,-11264)),new Site(GOLD,new Column(8193,-11263)),new Site(42,new Column(-23040,-10752)),new Site(42,new Column(-23039,-10751)),new Site(42,new Column(-9168,-6244)),new Site(42,new Column(7680,-7424)));}
 static void ck(boolean b){if(!b)throw new AssertionError(checks);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("accepted");}catch(IllegalArgumentException ok){rejects++;}}
 static void bits(double a,double b){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b));}
 static String hx(double v){return Double.toHexString(v);}
 static String hx(OptionalDouble v){return v.isPresent()?hx(v.getAsDouble()):"NA";}
 static InitialSurfaceH0.Mapping map(long seed,boolean style){var k=new WorldKey("09-public-macro-map",seed,"overworld","reference");if(style)k=HillResearchRule.candidateWorld(k);return new InitialSurfaceH0.Mapping(new VerticalProfile(k,"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
 public static void main(String[] args)throws Exception{
  var out=new ArrayList<String>();out.add("seed\trules\tx\tz\tmode\trawMacro\tgridMacro\th0\tfirst\tpreCrust\tpairCrust\tlateCrust\tbaseDensity\tbaseThickness\tsagLand\tlandSagSed\tgeomSedimentSag\thillRelief\thotspotRelief\tarcRelief\tcoreBaseDelta\twater\tmaterial");
  var i2=Files.readAllLines(Path.of(args[1]));Map<String,String[]> priorRows=new HashMap<>();
  for(var line:i2.subList(1,i2.size()-2)){var a=line.split("\t");priorRows.put(a[1]+"|"+a[3]+"|"+a[10]+"|"+a[11],a);}
  var cases=new ArrayList<>(sites());if(Boolean.parseBoolean(args[0]))Collections.reverse(cases);
  var rows=new TreeMap<String,String>();
  for(var site:cases)for(boolean style:new boolean[]{false,true}){
   var m=map(site.seed,style);var rev=m.revision();var w=rev.profile().world();var c=site.c;var p=c.point();
   // No new producer: independent actual public prior and exact diagnostic sampling.
   var context=new TectonicContext(w);var h=AirReferenceScope.sample(m,List.of(c));var s=h.sampleAt(c);
   var direct=context.macroHeight(p);var raw=context.rawMacro(p);
   ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.prior().source().equals(direct)&&direct.world().equals(w)&&direct.position().equals(p));
   ck(raw.world().equals(w)&&raw.position().equals(p)&&raw.sourceStage().equals(MacroHeight.STAGE)&&raw.sourceVersion().equals(MacroHeight.VERSION)&&direct.sourceStage().equals(MacroGrid4.STAGE)&&direct.sourceVersion().equals(MacroGrid4.VERSION));
   var sed=raw.geometry().sediment();var base=sed.base();var pair=base.pair();var pre=pair.background();var late=base.lateCrust().orElseThrow();
   for(var identity:List.of(sed.world(),base.world(),pair.world(),pre.world(),late.world()))ck(identity.equals(w));
   for(var position:List.of(sed.position(),base.position(),pair.position(),pre.position(),late.position()))ck(position.equals(p));
   ck(pre.sourceStage().equals(CrustBackground.STAGE)&&pre.sourceVersion().equals(CrustBackground.SOURCE_VERSION)&&sed.sourceStage().equals(SedimentBase.STAGE)&&base.sourceStage().equals(IsostaticBase.STAGE)&&late.sourceStage().equals(LateCrust.STAGE));
   // Compare independent public calls to the proxy payload embedded in raw chain.
   ck(context.prepair(p).values().equals(pre.values()));
   ck(context.pairCrust(p).correctedCrustProxy().equals(pair.correctedCrustProxy()));
   ck(context.lateCrust(p).values().equals(late.values()));
   var v=raw.values().orElseThrow();var g=raw.geometry().geometry().orElseThrow();var sv=sed.values().orElseThrow();var bv=base.values().orElseThrow();
   double rawY=v.macroY(),gridY=direct.heightY().orElseThrow(),h0=s.bed().solidTopY().orElseThrow();
   if(direct.mode()==MacroGrid4.Mode.ALIGNED_EXACT){bits(rawY,gridY);}
   else{
    ck(direct.mode()==MacroGrid4.Mode.BILINEAR||direct.mode()==MacroGrid4.Mode.VOLCANO_EXACT||direct.mode()==MacroGrid4.Mode.LINEAR_X||direct.mode()==MacroGrid4.Mode.LINEAR_Z);
    if(Double.doubleToRawLongBits(rawY)!=Double.doubleToRawLongBits(gridY))nonalignedDifferent++;
   }
   if(v.hotspotRelief()>0||v.arcRelief()>0){positiveVolcano++;}
   if(h0<63){negativeBed++;}
   var wb=discretize(rev,c,s.bed(),s.water()).orElseThrow();int first=new java.math.BigDecimal(h0).setScale(0,java.math.RoundingMode.CEILING).intValueExact();
   ck(wb.firstAirAboveSolidY()==first&&wb.waterBlockCount().isEmpty()&&wb.highestWaterBlockY().isEmpty()&&wb.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty());
   ck(wb.bed()==s.bed()&&wb.water()==s.water());
   String key=site.seed+"|"+w.rules()+"|"+c.x()+"|"+c.z();
   if(priorRows.containsKey(key)){var q=priorRows.get(key);ck(q[17].equals(hx(gridY))&&q[18].equals(hx(h0))&&q[19].equals(Integer.toString(first)));}
   // Identity negative same seed other rule; same coord values may coincide but authority differs.
   var wrong=map(site.seed,!style);
   bad(()->InitialSurfaceH0.generate(wrong,wrong.revision(),c,s.prior()));
   bad(()->discretize(wrong.revision(),c,s.bed(),s.water()));
   bad(()->new MacroPrior(wrong.revision().profile(),c,direct));
   // Same profile, wrong coordinate; same seed local noise does not confer sample.
   bad(()->new MacroPrior(rev.profile(),new Column(c.x()+1,c.z()),direct));
   rows.put(key,String.join("\t",Long.toString(site.seed),w.rules(),Integer.toString(c.x()),Integer.toString(c.z()),direct.mode().name(),hx(rawY),hx(gridY),hx(h0),Integer.toString(first),
      hx(pre.values().orElseThrow().crustProxy()),hx(pair.correctedCrustProxy()),hx(late.values().orElseThrow().crustProxy()),hx(bv.nominalDensityProxy()),hx(bv.nominalBaseThicknessKmProxy()),hx(sv.land()),
      sv.landSag().isPresent()?hx(sv.landSag().orElseThrow().sed()):"NA",hx(g.sedimentSag()),hx(g.hillRelief()),hx(v.hotspotRelief()),hx(v.arcRelief()),hx(v.coreBaseDelta()),"UNKNOWN","UNKNOWN"));
  }
  ck(rows.size()==12&&nonalignedDifferent>0&&positiveVolcano>0&&negativeBed>0);
  out.addAll(rows.values());Files.write(Path.of(args[2]),out);
  System.out.printf("M1_INDEPENDENT_PASS checks=%d reject=%d columns=%d rawGridDifferent=%d positiveVolcano=%d belowReferenceSea=%d MATERIAL_UNKNOWN%n",checks,rejects,rows.size(),nonalignedDifferent,positiveVolcano,negativeBed);
 }
}
