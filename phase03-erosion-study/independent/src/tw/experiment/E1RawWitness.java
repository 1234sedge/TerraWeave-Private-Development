package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage.Grid;
import tw.land.LandResidual;
import tw.land.EpochSettlement;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;
import java.util.*;
import java.math.*;

public final class E1RawWitness {
 static final long GOLD=6542668978087074185L;
 record Site(String label,long seed,Grid grid){}
 static List<Site> sites(){return List.of(new Site("gold9",GOLD,new Grid(20860,-9604,9,9,1)),new Site("basin25",42,new Grid(-9308,-6128,25,25,1)),new Site("gold7",GOLD,new Grid(20464,9200,7,7,1)),new Site("basin11",42,new Grid(-9302,-6119,11,11,1)));}
 static InitialSurfaceH0.Mapping m(long seed,long epoch){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);}
 static AirReferenceScope h0(InitialSurfaceH0.Mapping m,Grid g,boolean rev){
  var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));if(rev)Collections.reverse(cols);return AirReferenceScope.sample(m,cols);
 }
 static CellKey key(Column c){return new CellKey(c.x(),c.z(),c.x()+1L,c.z()+1L);}
 static String hx(double d){return Double.toHexString(d);}
 static Snapshot open(AirReferenceScope h,Grid g,double stock,boolean reverse){
  var cells=new ArrayList<Cell>();for(int i=0;i<g.size();i++){
   var c=g.column(i);var a=h.sampleAt(c);if(a.water().state()!=WaterState.UNKNOWN||a.water().waterHeadY().isPresent())throw new AssertionError("actual water");
   cells.add(new Cell(h.revision().profile().world(),key(c),Math.floorDiv(c.x(),16),Math.floorDiv(c.z(),16),a.bed().solidTopY().orElseThrow(),1,Domain.LAND,Stock.MODEL_ASSUMED,stock));
  }
  if(reverse)Collections.reverse(cells);return new Snapshot(h.revision().profile().world(),"E1_RAW_WITNESS",h.revision().producerVersion(),0,true,cells);
 }
 static TopologyInput topology(Snapshot s,Grid g,BoundaryPolicy p,boolean reverse){
  var faces=new ArrayList<Face>();var external=new ArrayList<Boundary>();var w=s.world();
  for(int i=0;i<g.size();i++){
   Column c=g.column(i);int x=i%g.width(),z=i/g.width();var a=key(c);
   if(x+1<g.width()){var b=key(g.column(i+1));faces.add(new Face(w,a,b,Axis.X,a.x1(),a.z0(),a.z1(),1,true));}
   if(z+1<g.height()){var b=key(g.column(i+g.width()));faces.add(new Face(w,a,b,Axis.Z,a.z1(),a.x0(),a.x1(),1,true));}
   if(x==0)external.add(new Boundary(w,a,Axis.X,a.x0(),a.z0(),a.z1(),p));
   if(x+1==g.width())external.add(new Boundary(w,a,Axis.X,a.x1(),a.z0(),a.z1(),p));
   if(z==0)external.add(new Boundary(w,a,Axis.Z,a.z0(),a.x0(),a.x1(),p));
   if(z+1==g.height())external.add(new Boundary(w,a,Axis.Z,a.z1(),a.x0(),a.x1(),p));
  }
  if(reverse){Collections.reverse(faces);Collections.reverse(external);}
  return new TopologyInput(w,s.sourceStage(),s.sourceVersion(),faces,external);
 }
 static void report(Site site,String name,Result r){
  if(r.status()!=Status.PROVISIONAL_NO_PUBLISH||r.next()==null)throw new AssertionError("condition status "+r.status()+"/"+r.failure());
  for(var t:r.transfers()){
   System.out.printf("%s\t%s\t%d\t%d\t%d\t%d\t%s%n",site.label,name,t.donor().x0(),t.donor().z0(),t.receiver().x0(),t.receiver().z0(),hx(t.acceptedVolume()));
  }
 }
 public static void main(String[] arg){
  var reverse=arg.length>0&&arg[0].equals("reverse");System.out.println("window\tcase\tdx\tdz\trx\trz\tactual");
  for(var site:sites()){
   var h=h0(m(site.seed(),0),site.grid(),reverse);
   for(String name:List.of("standard","thin","zero_stock","zero_alpha")){
    double stock=name.equals("thin")?1.0/32:name.equals("zero_stock")?0:1,alpha=name.equals("zero_alpha")?0:.125;
    var s=open(h,site.grid(),stock,reverse);var t=topology(s,site.grid(),BoundaryPolicy.SEALED_NO_FLUX,reverse);
    report(site,name,LandResidual.step(s,t,alpha,1));
   }
  }
 }
}
