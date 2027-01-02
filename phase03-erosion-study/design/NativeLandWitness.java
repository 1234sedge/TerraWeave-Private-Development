import java.util.*;
import java.math.BigDecimal;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.land.LandResidual;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;
import static tw.hydro.SurfaceDrainage.Grid;

/** Fixed H3 windows, actual H0 -> explicit assumed active stock, original step only.
 * Test direct oracle for pre-registration; not an adapter or new solver. */
class NativeLandWitness {
 static CellKey key(Column c){return new CellKey(c.x(),c.z(),(long)c.x()+1,(long)c.z()+1);}
 static double p95(List<Double> values){return values.stream().sorted().toList().get((int)Math.ceil(.95*values.size())-1);}
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 public static void main(String...args){
  for(long seed:new long[]{6542668978087074185L,42L}){
   var g=seed==42?new Grid(-9308,-6128,25,25,1):new Grid(20860,-9604,9,9,1);
   var w=new WorldKey("09-public-macro-map",seed,"overworld","reference");
   var p=new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63);
   var m=new InitialSurfaceH0.Mapping(p,0,160,64,304);
   var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));
   var h=AirReferenceScope.sample(m,cols);var cells=new ArrayList<Cell>();
   var original=new HashMap<CellKey,Cell>();
   var faces=new ArrayList<Face>();var boundaries=new ArrayList<Boundary>();
   for(int i=0;i<g.size();i++){
    var c=cols.get(i);var k=key(c);var v=h.sampleAt(c);
    check(v.water().state()==WaterState.UNKNOWN&&v.water().waterHeadY().isEmpty(),"actual water unknown");
    double y=v.bed().solidTopY().orElseThrow();
    check(y-1>=p.minBlockY()&&y<p.maxBlockYExclusive(),"assumed layer inside profile");
    var a=new Cell(w,k,Math.floorDiv(c.x(),16),Math.floorDiv(c.z(),16),y,1,Domain.LAND,Stock.MODEL_ASSUMED,1);
    cells.add(a);original.put(k,a);
    int x=i%g.width(),z=i/g.width();
    if(x+1<g.width())faces.add(new Face(w,k,key(g.column(i+1)),Axis.X,k.x1(),k.z0(),k.z1(),1,true));
    if(z+1<g.height())faces.add(new Face(w,k,key(g.column(i+g.width())),Axis.Z,k.z1(),k.x0(),k.x1(),1,true));
    if(x==0)boundaries.add(new Boundary(w,k,Axis.X,k.x0(),k.z0(),k.z1(),BoundaryPolicy.SEALED_NO_FLUX));
    if(x==g.width()-1)boundaries.add(new Boundary(w,k,Axis.X,k.x1(),k.z0(),k.z1(),BoundaryPolicy.SEALED_NO_FLUX));
    if(z==0)boundaries.add(new Boundary(w,k,Axis.Z,k.z0(),k.x0(),k.x1(),BoundaryPolicy.SEALED_NO_FLUX));
    if(z==g.height()-1)boundaries.add(new Boundary(w,k,Axis.Z,k.z1(),k.x0(),k.x1(),BoundaryPolicy.SEALED_NO_FLUX));
   }
   String stage="E1-conditional-witness",ver="real-H0-assumed-stock-single-step";
   var snap=new Snapshot(w,stage,ver,0,true,cells);var graph=new TopologyInput(w,stage,ver,faces,boundaries);
   var r=LandResidual.step(snap,graph,.125,1);
   check(r.status()==Status.PROVISIONAL_NO_PUBLISH,"no promotion: "+r.failure());
   var next=new HashMap<CellKey,Cell>();BigDecimal inv=BigDecimal.ZERO,sum=BigDecimal.ZERO;
   double max=0,maxInterior=0;int changed=0,floor=0,interior=0;
   for(Output o:r.outputs()){
    var a=original.get(o.next().key());var b=o.next();next.put(b.key(),b);
    check(b.stock()==Stock.MODEL_ASSUMED&&a.exactBedrockVolume().equals(b.exactBedrockVolume())&&b.exactMobileVolume().signum()>=0,"stock provenance/bedrock");
    check(b.worldZ()>=p.minBlockY()&&b.worldZ()<p.maxBlockYExclusive(),"next inside profile");
    inv=inv.add(b.exactMobileVolume());sum=sum.add(o.exactSignedVolume());
    double d=Math.abs(b.worldZ()-a.worldZ());max=Math.max(max,d);if(d>0)changed++;
    if(Math.floor(a.worldZ())!=Math.floor(b.worldZ()))floor++;
    var k=b.key();if(k.x0()>=g.x0()+2&&k.x0()<g.x0()+g.width()-2&&k.z0()>=g.z0()+2&&k.z0()<g.z0()+g.height()-2){maxInterior=Math.max(maxInterior,d);interior++;}
   }
   check(inv.compareTo(BigDecimal.valueOf(cells.size()))==0&&sum.signum()==0,"exact mass");
   var old=new ArrayList<Double>();var fin=new ArrayList<Double>();
   int oldSteep=0,newSteep=0,edgeIncreased=0;
   for(Face f:faces){
    double a=Math.toDegrees(Math.atan(Math.abs(original.get(f.a()).worldZ()-original.get(f.b()).worldZ())));
    double b=Math.toDegrees(Math.atan(Math.abs(next.get(f.a()).worldZ()-next.get(f.b()).worldZ())));
    old.add(a);fin.add(b);if(a>40)oldSteep++;if(b>40)newSteep++;if(b>a+1e-9)edgeIncreased++;
   }
   System.out.printf(Locale.ROOT,"ACTUAL seed=%d grid=%s status=%s cells=%d faces=%d sealed=%d stock=%s net=%s transfers=%d crossOwner=%d moved=%.12g CFL=%.12g changed=%d floorChanged=%d maxDelta=%.12g interior=%d interiorMaxDelta=%.12g slopeP95=%.9f->%.9f edges40=%d->%d edgeIncreased=%d variance=%.12g->%.12g noNaturalStock%n",seed,g,r.status(),cells.size(),faces.size(),boundaries.size(),inv.toPlainString(),sum.toPlainString(),r.transfers().size(),r.receipts().size(),r.evidence().movedVolume(),r.evidence().maxCfl(),changed,floor,max,interior,maxInterior,p95(old),p95(fin),oldSteep,newSteep,edgeIncreased,r.evidence().varianceBefore(),r.evidence().varianceAfter());
   for(var policy:List.of(BoundaryPolicy.OPEN,BoundaryPolicy.UNKNOWN)){
    var b=boundaries.stream().map(x->new Boundary(w,x.cell(),x.axis(),x.coordinate(),x.begin(),x.end(),policy)).toList();
    var s=new Snapshot(w,stage,ver,0,false,cells);
    var t=LandResidual.step(s,new TopologyInput(w,stage,ver,faces,b),.125,1);
    check(t.status()==Status.PROVISIONAL_NO_PUBLISH&&!t.next().declaredClosed(),"nonclosed trial must not be promoted");
    System.out.printf("EXTERIOR seed=%d policy=%s status=%s openLength=%d unknownLength=%d nextClosed=%s%n",seed,policy,t.status(),t.topology().openLength(),t.topology().unknownLength(),t.next().declaredClosed());
   }
  }
 }
}
