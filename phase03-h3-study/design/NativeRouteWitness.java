import java.util.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
class NativeRouteWitness {
 static final int[] dx={0,1,0,-1},dz={-1,0,1,0};
 public static void main(String...args){
  for(long seed:new long[]{6542668978087074185L,42}){
   var g=seed==42?new Grid(-9308,-6128,25,25,1):new Grid(20860,-9604,9,9,1);
   var world=new WorldKey("09-public-macro-map",seed,"overworld","reference");
   var p=new VerticalProfile(world,"S1a-test-overworld-v1",-64,320,63);
   var mapping=new InitialSurfaceH0.Mapping(p,0,160,64,304);
   var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));
   var h=AirReferenceScope.sample(mapping,cols);var rev=h.revision();var beds=new ArrayList<BedCandidate>();var edges=new ArrayList<Boundary>();
   for(int i=0;i<g.size();i++){
    var c=g.column(i);var source=h.sampleAt(c);
    if(source.water().state()!=WaterState.UNKNOWN||source.water().waterHeadY().isPresent())throw new AssertionError("water inferred");
    beds.add(source.bed());int x=i%g.width(),z=i/g.width();
    for(int k=0;k<4;k++){int nx=x+dx[k],nz=z+dz[k];if(nx<0||nx>=g.width()||nz<0||nz>=g.height())edges.add(new Boundary(rev,c,1,Face.values()[k],BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));}
   }
   var geometry=SurfaceDrainage.analyze(rev,g,beds,edges);
   var types=new TreeMap<Route,Integer>();var terminal=new TreeMap<Route,Long>();
   var slots=new TreeMap<Column,Long>(Comparator.comparingInt(Column::z).thenComparingInt(Column::x));
   int maxPath=0,diag=0,orth=0,ranked=0;
   for(var n:geometry.nodes()){
    types.merge(n.route(),1,Integer::sum);
    if(n.route()==Route.PLATEAU_RANK)ranked++;
    if(n.receiver().isPresent()){var from=n.bed().column();var to=n.receiver().orElseThrow();if(from.x()!=to.x()&&from.z()!=to.z())diag++;else orth++;}
   }
   // Independent small fixed-window witness: follow each origin's authentic receiver path; no new routing.
   // Supply4-loss1 = 3 integer quanta per origin. Only terminal inventories are summed.
   for(var c:cols){
    var seen=new HashSet<Column>();var cur=c;
    while(true){
     if(!seen.add(cur)||seen.size()>g.size())throw new AssertionError("cycle");
     var n=geometry.node(cur);
     if(n.route()==Route.DOWNHILL||n.route()==Route.PLATEAU_RANK){cur=n.receiver().orElseThrow();continue;}
     if(n.receiver().isPresent())throw new AssertionError("bad terminal receiver");
     terminal.merge(n.route(),3L,Math::addExact);slots.merge(cur,3L,Math::addExact);maxPath=Math.max(maxPath,seen.size());break;
    }
   }
   long total=terminal.values().stream().mapToLong(Long::longValue).sum();
   if(total!=g.size()*3L)throw new AssertionError("exact conservation");
   System.out.println("SEED "+seed+" grid="+g+" types="+types+" diag="+diag+" orth="+orth+" plateau="+ranked+" openFaces="+edges.size()+" terminalQuanta="+terminal+" maxPath="+maxPath+" terminalCount="+slots.size()+" total="+total+" water=UNKNOWN");
   for(var e:slots.entrySet())if(geometry.node(e.getKey()).route()==Route.LOCAL_NO_DESCENT)System.out.println("LOCAL_MIN "+e.getKey()+" quanta="+e.getValue()+" Y="+geometry.node(e.getKey()).bed().solidTopY());
   if(seed==42){
    var a=new Column(-9296,-6116);
    var b=BasinStorage.observe(geometry,a,133.10839161263326);var n=BasinStorage.observe(geometry,a,136.01862699915364);
    System.out.println("BASIN "+b.status()+" "+b.conditionalCapacityWorld3()+" diag="+b.diagnostic());
    System.out.println("NESTED "+n.status()+" "+n.conditionalCapacityWorld3()+" diag="+n.diagnostic());
   }
  }
  System.out.println("NATIVE_ROUTE_WITNESS_PASS geometry + independent path tally, not implemented H3 or natural runoff");
 }
}
