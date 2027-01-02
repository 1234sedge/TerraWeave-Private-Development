package tw.experiment;
import tw.core.WorldKey;
import static tw.surface.SurfaceContract.*;
import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.*;
public final class H7BoundaryIndependent{
 static int checks,rejects;
 static void ck(boolean t){if(!t)throw new AssertionError("check "+checks);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("invalid accepted");}catch(IllegalArgumentException e){rejects++;}}
 public static void main(String[] args)throws Exception{
  var p=new VerticalProfile(new WorldKey("09-public-macro-map",42,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63);
  var r=new CandidateRevision(p,"CONTROLLED_BOUNDARY_ONLY",0);var c=new Column(-9290,-6113);
  var water=new WaterCandidate(r,c,WaterState.UNKNOWN,OptionalDouble.empty());
  var vals=new double[]{-64,Math.nextUp(-64.0),-63.00000000000001,-63,-.7,-0.0,0.0,Math.nextUp(0.0),Math.nextDown(1.0),1,Math.nextUp(1.0),318,319,Math.nextUp(319.0),Math.nextDown(320.0),320};
  var rows=new ArrayList<String>();rows.add("case\tbedHex\tfirstFree\thighestSolid\tinterpretation\tactualWater");
  for(double y:vals){var b=new BedCandidate(r,c,OptionalDouble.of(y));var q=discretize(r,c,b,water).orElseThrow();
   int ceil=new BigDecimal(y).setScale(0,RoundingMode.CEILING).intValueExact();ck(ceil==q.firstAirAboveSolidY());ck(q.bed()==b&&q.water()==water&&q.waterBlockCount().isEmpty()&&q.quantizedWaterBoundaryY().isEmpty());
   ck(q.highestSolidBlockY().equals(ceil==-64?OptionalInt.empty():OptionalInt.of(ceil-1)));
   String interpretation=ceil==-64?"NO_SOLID":ceil==320?"NO_FREE_BOUNDARY":"CANDIDATE_ONLY";
   rows.add("CONTROLLED\t"+Double.toHexString(y)+"\t"+ceil+"\t"+(ceil==-64?"NA":Integer.toString(ceil-1))+"\t"+interpretation+"\tUNKNOWN");
  }
  var unknown=new BedCandidate(r,c,OptionalDouble.empty());ck(discretize(r,c,unknown,water).isEmpty());rows.add("CONTROLLED\tNA\tNA\tNA\tUNKNOWN_BED\tUNKNOWN");
  for(double y:new double[]{Math.nextDown(-64.0),Math.nextUp(320.0),Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY})bad(()->new BedCandidate(r,c,OptionalDouble.of(y)));
  var b=new BedCandidate(r,c,OptionalDouble.of(145));var old=new CandidateRevision(p,"CONTROLLED_BOUNDARY_ONLY",1);var elsewhere=new Column(c.x()+1,c.z());bad(()->discretize(old,c,b,water));bad(()->discretize(r,elsewhere,b,water));
  Files.write(Path.of(args[0]),rows);System.out.printf("H7_BOUNDARY_ORACLE checks=%d rejects=%d cases=%d CONTROLLED_ONLY%n",checks,rejects,rows.size()-1);
 }
}
