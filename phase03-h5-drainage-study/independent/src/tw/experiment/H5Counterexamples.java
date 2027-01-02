package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import java.util.*;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
public class H5Counterexamples{
 static int checks,bad;
 static void ck(boolean b){if(!b)throw new AssertionError("check "+checks);checks++;}
 static void no(Runnable r){try{r.run();throw new AssertionError("accepted");}catch(IllegalArgumentException e){bad++;}}
 public static void main(String[] args){
  var g=new Grid(-9301,-6118,9,9,1);var anchor=new Column(-9297,-6114);var h=H5ActualOracle.actual(42,g,false);var rev=h.revision();
  var orig=H3AssumedRunoff.bind(h,rev,g).geometry();var b=new ArrayList<>(orig.nodes().stream().map(Node::bed).toList());
  var f=orig.boundaries();var v=new Column(anchor.x()+1,anchor.z());int i=(v.z()-g.z0())*g.width()+v.x()-g.x0();
  var old=b.get(i);ck(old==h.sampleAt(v).bed());
  for(var y:List.of(OptionalDouble.empty(),OptionalDouble.of(rev.profile().minBlockY()))){
   var changed=new ArrayList<>(b);changed.set(i,new BedCandidate(rev,v,y));var r=SurfaceDrainage.analyze(rev,g,changed,f);
   ck(r.node(v).route()==(y.isPresent()?Route.NO_SOLID_BED:Route.UNKNOWN_BED));
   ck(r.node(v).hypotheticalEscapeY().isEmpty()&&r.node(v).declaredEscapeY().isEmpty());
   ck(r.node(anchor).route()==Route.OPEN_NEIGHBOR&&r.node(anchor).receiver().isEmpty()&&r.node(anchor).declaredEscapeY().isEmpty());
   ck(r.node(anchor).hypotheticalEscapeY().orElseThrow()==orig.node(anchor).bed().solidTopY().orElseThrow());
   var cap=BasinStorage.observe(r,anchor,133.10839161263326);
   ck(cap.status()==BasinStorage.GeometryStatus.UNAVAILABLE_BED&&cap.conditionalCapacityWorld3().isEmpty());
   ck(h.sampleAt(v).bed()==old&&orig.node(anchor).route()==Route.LOCAL_NO_DESCENT);
  }
  var allClosed=f.stream().map(x->new Boundary(rev,x.column(),1,x.face(),BoundaryKind.DECLARED_CLOSED,OptionalDouble.empty())).toList();
  var closed=SurfaceDrainage.analyze(rev,g,b,allClosed);
  ck(closed.node(anchor).hypotheticalEscapeY().isEmpty()&&closed.node(anchor).declaredEscapeY().isEmpty());no(()->BasinStorage.observe(closed,anchor,133.10839161263326));
  var other=new Grid(g.x0()+1,g.z0(),g.width(),g.height(),1);no(()->H3AssumedRunoff.bind(h,rev,other));
  no(()->H3AssumedRunoff.bind(h,rev,new Grid(g.x0(),g.z0(),2,2,2)));
  var p=rev.profile();
  for(var k:List.of(new WorldKey(p.world().identity(),42,"foreign","reference"),new WorldKey("foreign",42,"overworld","reference"),new WorldKey(p.world().identity(),42,"overworld","other-rules"),new WorldKey(p.world().identity(),H5ActualOracle.GOLD,"overworld","reference"))){
   var x=new InitialSurfaceH0.Mapping(new VerticalProfile(k,p.version(),-64,320,63),0,160,64,304).revision();
   no(()->H3AssumedRunoff.bind(h,x,g));no(()->SurfaceDrainage.analyze(x,g,b,f));
  }
  for(var c:h.columns())ck(h.sampleAt(c).water().state()==WaterState.UNKNOWN&&h.sampleAt(c).water().waterHeadY().isEmpty());
  System.out.printf("H5_COUNTEREXAMPLES realH0_controlledMissingAndNoSolid_noWater checks=%d reject=%d%n",checks,bad);
 }
}
