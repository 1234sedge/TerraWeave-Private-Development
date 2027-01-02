package tw.experiment;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import java.util.*;

public class H3ActualBaseline {
 static final long GOLD=6542668978087074185L;
 record Site(String label,long seed,Grid grid){}
 static List<Site> sites(){return List.of(new Site("gold9",GOLD,new Grid(20860,-9604,9,9,1)),new Site("basin25",42,new Grid(-9308,-6128,25,25,1)),new Site("gold7",GOLD,new Grid(20464,9200,7,7,1)),new Site("basin11",42,new Grid(-9302,-6119,11,11,1)));}
 static InitialSurfaceH0.Mapping m(long seed,long epoch){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);}
 static AirReferenceScope h0(InitialSurfaceH0.Mapping m,Grid g,boolean reverse){
  var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));if(reverse)Collections.reverse(cols);return AirReferenceScope.sample(m,cols);
 }
 static SurfaceDrainage.Result graph(AirReferenceScope a,Grid g){
  var beds=new ArrayList<BedCandidate>();var face=new ArrayList<Boundary>();
  for(int i=0;i<g.size();i++){
   var c=g.column(i);beds.add(a.sampleAt(c).bed());
   if(i%g.width()==0)face.add(new Boundary(a.revision(),c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(i%g.width()==g.width()-1)face.add(new Boundary(a.revision(),c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(i/g.width()==0)face.add(new Boundary(a.revision(),c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(i/g.width()==g.height()-1)face.add(new Boundary(a.revision(),c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
  }
  return SurfaceDrainage.analyze(a.revision(),g,beds,face);
 }
 public static void main(String[] arg){
  System.out.println("window\tseed\tx\tz\theight\troute\treceiverX\treceiverZ\trank\twater\tprecipIndex");
  for(var s:sites()){
   var a=h0(m(s.seed,0),s.grid,false);var graph=graph(a,s.grid);
   for(var n:graph.nodes()){
    var c=n.bed().column();var wat=a.sampleAt(c).water();if(wat.state()!=WaterState.UNKNOWN||wat.waterHeadY().isPresent())throw new AssertionError("old water authority violated");
    String rx=n.receiver().isPresent()?Integer.toString(n.receiver().orElseThrow().x()):"NA",rz=n.receiver().isPresent()?Integer.toString(n.receiver().orElseThrow().z()):"NA";
    double idx=ZonalForcing.latitudePrecipAt(s.seed,c.z()*2.0);
    System.out.printf("%s\t%d\t%d\t%d\t%a\t%s\t%s\t%s\t%s\t%s\t%a%n",s.label,s.seed,c.x(),c.z(),n.bed().solidTopY().orElseThrow(),n.route(),rx,rz,n.plateauRank().isPresent()?Integer.toString(n.plateauRank().getAsInt()):"NA",wat.state(),idx);
   }
   if(s.label.equals("basin25")){
    var basin=BasinStorage.observe(graph,new Column(-9296,-6116),133.10839161263326);var nested=BasinStorage.observe(graph,new Column(-9296,-6116),136.01862699915364);
    if(basin.status()!=BasinStorage.GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY||nested.status()!=BasinStorage.GeometryStatus.SECOND_SINK_OR_NESTED)throw new AssertionError("baseline basin changed");
   }
  }
 }
}
