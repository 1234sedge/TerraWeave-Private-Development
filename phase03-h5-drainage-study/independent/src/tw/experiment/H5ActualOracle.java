package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
import java.nio.file.*;
import java.util.*;
public class H5ActualOracle{
 static final long GOLD=6542668978087074185L;static int checks;
 static void ck(boolean b){if(!b)throw new AssertionError(checks);checks++;}
 static List<Column> cols(Grid g){var a=new ArrayList<Column>();for(int i=0;i<g.size();i++)a.add(g.column(i));return a;}
 static AirReferenceScope actual(long seed,Grid g,boolean reverse){
  var p=new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63);
  var m=new InitialSurfaceH0.Mapping(p,0,160,64,304);var a=cols(g);if(reverse)Collections.reverse(a);return AirReferenceScope.sample(m,a);
 }
 static List<Boundary> faces(AirReferenceScope h,Grid g){
  var out=new ArrayList<Boundary>();
  for(int i=0;i<g.size();i++){var c=g.column(i);int x=i%g.width(),z=i/g.width();
   if(x==0)out.add(new Boundary(h.revision(),c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(x==g.width()-1)out.add(new Boundary(h.revision(),c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(z==0)out.add(new Boundary(h.revision(),c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(z==g.height()-1)out.add(new Boundary(h.revision(),c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
  }return out;
 }
 static String h(OptionalDouble x){return x.isEmpty()?"NA":Double.toHexString(x.getAsDouble());}
 static String n(OptionalInt x){return x.isEmpty()?"NA":Integer.toString(x.getAsInt());}
 static String receiver(Optional<Column> a){return a.isEmpty()?"NA\tNA":a.orElseThrow().x()+"\t"+a.orElseThrow().z();}
 static void run(long seed,Grid outer,List<Grid> grids,Column anchor,boolean reverse,List<String> rows,List<String> aas){
  var h0=actual(seed,outer,reverse);
  for(var g:grids){
   var beds=new ArrayList<BedCandidate>();for(var c:cols(g)){var s=h0.sampleAt(c);ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty());beds.add(s.bed());}
   var bound=faces(h0,g);if(reverse){Collections.reverse(beds);Collections.reverse(bound);}
   var geom=SurfaceDrainage.analyze(h0.revision(),g,beds,bound);
   ck(geom.boundaries().size()==g.boundaryFaces());
   for(var c:cols(g)){
    var s=h0.sampleAt(c);var node=geom.node(c);ck(node.bed()==s.bed()&&node.declaredEscapeY().isEmpty());
    rows.add(String.join("\t",Long.toString(seed),Integer.toString(g.width()),Integer.toString(c.x()),Integer.toString(c.z()),h(s.bed().solidTopY()),node.route().name(),receiver(node.receiver()),n(node.plateauRank()),h(node.hypotheticalEscapeY()),h(node.declaredEscapeY()),s.water().state().name()));
   }
   double e=geom.node(anchor).hypotheticalEscapeY().orElseThrow();
   var levels=new ArrayList<>(List.of(Math.nextDown(e),e,Math.nextUp(e)));
   if(seed==42){levels.add(133.10839161263326);levels.add(136.01862699915364);}
   for(double v:levels){
    var a=BasinStorage.observe(geom,anchor,v);var d=a.diagnostic();
    aas.add(String.join("\t",Long.toString(seed),Integer.toString(g.width()),Integer.toString(anchor.x()),Integer.toString(anchor.z()),Double.toHexString(v),a.status().name(),a.conditionalCapacityWorld3().map(Object::toString).orElse("NA"),d.map(x->x.sampledMinimum().x()+"\t"+x.sampledMinimum().z()+"\t"+Double.toHexString(x.minimumBedY())+"\t"+x.allBelow()+"\t"+x.componentBelow4()+"\t"+x.componentBelow8()+"\t"+x.outsideLow()+"\t"+x.otherLowAtLevel()+"\t"+x.weakDescentReach()+"\t"+x.openFacesAtOrBelow()+"\t"+h(x.ringMinimumY())+"\t"+x.componentTouchesSampleEdge()).orElse("NA\tNA\tNA\tNA\tNA\tNA\tNA\tNA\tNA\tNA\tNA\tNA")));
   }
  }
 }
 public static void main(String[] args)throws Exception{
  boolean reverse=Boolean.parseBoolean(args[0]);var rows=new ArrayList<String>();var a=new ArrayList<String>();
  rows.add("seed\twidth\tx\tz\tbed\troute\trx\trz\trank\tE8\tdeclared\twater");
  a.add("seed\twidth\tx\tz\tlevel\tstatus\tcapacity\tminX\tminZ\tminY\tallBelow\tc4\tc8\toutsideLow\totherAtLevel\tweakReach\topenFacesAtOrBelow\tringMin\ttouches");
  var g=new Grid(20852,-9612,25,25,1);var b=new Grid(-9308,-6128,25,25,1);
  run(GOLD,g,List.of(new Grid(20860,-9604,9,9,1),new Grid(20856,-9608,17,17,1),g),new Column(20864,-9600),reverse,rows,a);
  run(42,b,List.of(new Grid(-9301,-6118,9,9,1),new Grid(-9305,-6122,17,17,1),b),new Column(-9297,-6114),reverse,rows,a);
  Files.write(Path.of(args[1]),rows);Files.write(Path.of(args[2]),a);
  System.out.printf("H5_ACTUAL_BASELINE rows=%d levels=%d checks=%d original_H0_original_SurfaceDrainage%n",rows.size()-1,a.size()-1,checks);
 }
}
