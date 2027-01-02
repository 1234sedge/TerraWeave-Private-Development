import java.util.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

class NativeCropWitness {
 static boolean perimeter(Grid g,int i){int x=i%g.width(),z=i/g.width();return x==0||x==g.width()-1||z==0||z==g.height()-1;}
 static Result bind(AirReferenceScope h, Grid g){
  var b=new ArrayList<BedCandidate>();var edges=new ArrayList<Boundary>();
  for(int i=0;i<g.size();i++){
   var c=g.column(i);var s=h.sampleAt(c);
   if(s.water().state()!=WaterState.UNKNOWN||s.water().waterHeadY().isPresent())throw new AssertionError("actual water");
   b.add(s.bed());int x=i%g.width(),z=i/g.width();
   if(z==0)edges.add(new Boundary(h.revision(),c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(x==g.width()-1)edges.add(new Boundary(h.revision(),c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(z==g.height()-1)edges.add(new Boundary(h.revision(),c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
   if(x==0)edges.add(new Boundary(h.revision(),c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
  }
  return SurfaceDrainage.analyze(h.revision(),g,b,edges);
 }
 static boolean flood(Grid g,double[] y,int anchor,double level,boolean diagonal){
  if(y[anchor]>level)return false;
  var q=new ArrayDeque<Integer>();var seen=new boolean[y.length];q.add(anchor);seen[anchor]=true;
  while(!q.isEmpty()){
   int i=q.remove();if(perimeter(g,i))return true;
   for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
    if(dx==0&&dz==0||!diagonal&&dx!=0&&dz!=0)continue;
    int x=i%g.width()+dx,z=i/g.width()+dz;if(x<0||z<0||x>=g.width()||z>=g.height())continue;
    int j=z*g.width()+x;if(!seen[j]&&y[j]<=level){seen[j]=true;q.add(j);}
   }
  }
  return false;
 }
 static double minFlood(Grid g,double[] y,Column c,boolean diagonal){
  // Independent test-only threshold connectivity on complete real finite grid.
  int a=(c.z()-g.z0())*g.width()+c.x()-g.x0();
  double[] levels=Arrays.stream(y).distinct().sorted().toArray();int l=0,r=levels.length-1;
  while(l<r){int m=(l+r)/2;if(flood(g,y,a,levels[m],diagonal))r=m;else l=m+1;}
  return levels[l];
 }
 public static void main(String...args){
  for(long seed:new long[]{6542668978087074185L,42L}){
   var anchor=seed==42?new Column(-9297,-6114):new Column(20864,-9600);
   Grid out=seed==42?new Grid(-9308,-6128,25,25,1):new Grid(20852,-9612,25,25,1);
   var grids=List.of(new Grid(anchor.x()-4,anchor.z()-4,9,9,1),new Grid(anchor.x()-8,anchor.z()-8,17,17,1),out);
   var world=new WorldKey("09-public-macro-map",seed,"overworld","reference");
   var map=new InitialSurfaceH0.Mapping(new VerticalProfile(world,"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
   var cols=new ArrayList<Column>();for(int i=0;i<out.size();i++)cols.add(out.column(i));
   var h=AirReferenceScope.sample(map,cols);double last=Double.NEGATIVE_INFINITY;
   for(Grid g:grids){
    var r=bind(h,g);var node=r.node(anchor);double e=node.hypotheticalEscapeY().orElseThrow();
    if(e<last)throw new AssertionError("nested threshold decreased");last=e;
    var heights=r.nodes().stream().mapToDouble(n->n.bed().solidTopY().orElseThrow()).toArray();
    if(Arrays.stream(heights).anyMatch(y->y<=map.revision().profile().minBlockY()))throw new AssertionError("all complete finite geometry needed");
    double e8=minFlood(g,heights,anchor,true),e4=minFlood(g,heights,anchor,false);
    if(e!=e8||e4<e8||r.nodes().stream().anyMatch(n->n.declaredEscapeY().isPresent()))throw new AssertionError("escape semantics");
    String route=node.route().name();int steps=0;var seen=new HashSet<Column>();while(node.receiver().isPresent()){
     if(!seen.add(node.bed().column()))throw new AssertionError("cycle");node=r.node(node.receiver().orElseThrow());steps++;
    }
    System.out.printf(Locale.ROOT,"CROP seed=%d grid=%s anchor=%s bed=%a route=%s directedTerminal=%s:%s steps=%d E8=%a E4=%a Delta=%a trueHead=UNKNOWN%n",seed,g,anchor,r.node(anchor).bed().solidTopY().orElseThrow(),route,node.bed().column(),node.route(),steps,e8,e4,e4-e8);
    var levels=new ArrayList<Double>(List.of(Math.nextDown(e),e,Math.nextUp(e)));if(seed==42)levels.addAll(List.of(133.10839161263326,136.01862699915364));
    for(double u:levels){
     var v=BasinStorage.observe(r,anchor,u);
     System.out.printf(" LEVEL %a %s cap=%s diag=%s%n",u,v.status(),v.conditionalCapacityWorld3().map(java.math.BigDecimal::toPlainString).orElse("NA"),v.diagnostic());
    }
   }
  }
 }
}
