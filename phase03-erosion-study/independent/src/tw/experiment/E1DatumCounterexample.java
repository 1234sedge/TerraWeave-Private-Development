package tw.experiment;
import tw.hydro.SurfaceDrainage.Grid;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;
import java.util.OptionalDouble;
import java.math.BigDecimal;
public class E1DatumCounterexample{
 public static void main(String[] args){
  var g=new Grid(20466,9200,1,1,1);var h=E1RawWitness.h0(E1RawWitness.m(E1RawWitness.GOLD,0),g,false);
  var c=g.column(0);double top=h.sampleAt(c).bed().solidTopY().orElseThrow();
  double thickness=top-h.revision().profile().minBlockY();
  var exact=new BigDecimal(top).subtract(new BigDecimal(thickness));
  var s=E1AssumedSlopeTransport.bind(h,h.revision(),g);
  var a=s.run(new E1AssumedSlopeTransport.Scenario("exact-datum-edge",h.revision(),g,OptionalDouble.of(thickness),1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  System.out.println("realTop="+Double.toHexString(top)+" H="+Double.toHexString(thickness)+" exactB="+exact.toPlainString()+" status="+a.status());
  if(a.diagnostic().isPresent())System.out.println("issued exactB="+a.diagnostic().orElseThrow().opening().cells().getFirst().exactBedrockVolume());
  if(exact.compareTo(new BigDecimal(h.revision().profile().minBlockY()))<0&&a.status()!=E1AssumedSlopeTransport.StudyStatus.FAILED_NO_PUBLISH)throw new AssertionError("accepted out-of-datum exact assumed layer");
 }
}
