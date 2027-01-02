package tw.experiment;
import tw.core.*;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import java.math.*;
import java.nio.file.*;
import java.util.*;

public class I2Oracle {
 public static final long GOLD=6542668978087074185L;
 public static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
 public static WorldKey world(long seed,boolean style){var a=new WorldKey("09-public-macro-map",seed,"overworld","reference");return style?HillResearchRule.candidateWorld(a):a;}
 public static InitialSurfaceH0.Mapping mapping(long seed,boolean style,int min,long epoch){return new InitialSurfaceH0.Mapping(new VerticalProfile(world(seed,style),"S1a-test-overworld-v1",min,320,63),epoch,160,64,304);}
 public static int[] origin(long seed){return seed==GOLD?new int[]{511,-705}:new int[]{-1441,-673};}
 // Independent Euclidean division, not floorDiv/floorMod or bit masking.
 public static int local(int n){int r=n%16;return r<0?r+16:r;}
 public static int chunk(int n){return (n-local(n))/16;}
 public static Column absolute(int cx,int cz,int lx,int lz){
  if(lx<0||lx>15||lz<0||lz>15)throw new IllegalArgumentException("local");
  long x=16L*cx+lx,z=16L*cz+lz;
  if(x<-30000000L||x>30000000L||z<-30000000L||z>30000000L)throw new IllegalArgumentException("absolute");
  return new Column((int)x,(int)z);
 }
 public static int ceil(double v){return new BigDecimal(v).setScale(0,RoundingMode.CEILING).intValueExact();}
 public static List<Column> columns(long seed,boolean reverse){
  var a=origin(seed);var x=new ArrayList<Column>();
  // Independent absolute raster, not nested candidate chunk/local loops.
  for(int z=16*a[1];z<16*a[1]+32;z++)for(int c=16*a[0];c<16*a[0]+32;c++)x.add(new Column(c,z));
  if(reverse)Collections.reverse(x);return x;
 }
 public static String row(InitialSurfaceH0.Sample s){
  var r=s.bed().revision();var c=s.bed().column();var p=r.profile();var w=p.world();
  var m=s.prior().macroY();var h=s.bed().solidTopY();
  var b=discretize(r,c,s.bed(),s.water());String top="NA",first="NA",highest="NA";
  if(h.isPresent()){
   var y=h.orElseThrow();int n=ceil(y);if(b.isEmpty()||b.orElseThrow().firstAirAboveSolidY()!=n)throw new AssertionError("native WholeBlocks mismatch");
   var q=b.orElseThrow();if(q.bed()!=s.bed()||q.water()!=s.water()||q.waterBlockCount().isPresent()||q.highestWaterBlockY().isPresent()||q.quantizedWaterBoundaryY().isPresent())throw new AssertionError("source water");
   top=Double.toHexString(y);first=Integer.toString(n);
   if(n==p.minBlockY()){if(q.highestSolidBlockY().isPresent())throw new AssertionError("empty column");}
   else {highest=Integer.toString(n-1);if(q.highestSolidBlockY().orElseThrow()!=n-1)throw new AssertionError("highest");}
  }else if(b.isPresent())throw new AssertionError("unknown bed");
  if(s.water().state()!=WaterState.UNKNOWN||s.water().waterHeadY().isPresent()||!s.prior().source().world().equals(w))throw new AssertionError("source identity");
  return String.join("\t",w.identity(),Long.toString(w.seed()),w.dimension(),w.rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),r.producerVersion(),Long.toString(r.epoch()),Integer.toString(c.x()),Integer.toString(c.z()),Integer.toString(chunk(c.x())),Integer.toString(chunk(c.z())),Integer.toString(local(c.x())),Integer.toString(local(c.z())),s.status().name(),m.isPresent()?Double.toHexString(m.getAsDouble()):"NA",top,first,highest,"UNKNOWN","NA","UNKNOWN");
 }
 public static void main(String[] a)throws Exception{
  var rows=new ArrayList<String>();
  rows.add("identity\tseed\tdimension\trules\tprofile\tmin\tmax\tsea\tproducer\tepoch\tx\tz\tcx\tcz\tlx\tlz\tstatus\tmacro\th0\tfirst\thighest\twater\twaterHead\tmaterial");
  int n=0,neg=0;boolean reverse=Boolean.parseBoolean(a[1]);
  for(long seed:new long[]{GOLD,42})for(boolean style:new boolean[]{false,true}){
   var m=mapping(seed,style,-64,0);var h=AirReferenceScope.sample(m,columns(seed,reverse));var cols=new ArrayList<>(h.columns());cols.sort(ORDER);
   for(var c:cols){rows.add(row(h.sampleAt(c)));n++;}
  }
  var c=new Column(-9168,-6244);
  for(int min:new int[]{-64,0}){var s=AirReferenceScope.sample(mapping(42,false,min,0),List.of(c)).sampleAt(c);rows.add(row(s));neg++;}
  Files.write(Path.of(a[0]),rows);
  System.out.println("I2_ORACLE_ACTUAL columns="+n+" negativeDatumControls="+neg+" UNKNOWN water/material");
 }
}
