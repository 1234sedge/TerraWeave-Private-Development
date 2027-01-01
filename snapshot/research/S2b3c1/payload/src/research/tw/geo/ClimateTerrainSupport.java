package tw.geo;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.Scratch;

/** Isolated A2 test-only adapter: owner-local same MacroGrid4 node source.
 * No climate/soil/world read. Missing support is returned empty; not zero.
 * First witnessed lattice range only, not full weather domain. */
final class ClimateTerrainSupport {
 final WorldKey world;final Scratch scratch;
 ClimateTerrainSupport(WorldKey world){this.world=Objects.requireNonNull(world);scratch=new Scratch(world.seed());}
 record Surface(double h,double land,double elevation,double depth){}
 record Smooth(double land,double elevation,double depth){}

 OptionalDouble cell256(int x,int z){return MacroGrid4.climateNode(world,x,z,256,scratch);}
 Optional<Surface> cell1024(int x,int z){
  var h=MacroGrid4.climateNode(world,x,z,1024,scratch);if(h.isEmpty())return Optional.empty();
  double y=h.getAsDouble();return Optional.of(new Surface(y,BudgetA2Consumer.land(y),BudgetA2Consumer.elevation(y),BudgetA2Consumer.depth(y)));
 }
 private static void parent(int x,int z,int stride){
  double mx=x*(double)stride+stride*.5,mz=z*(double)stride+stride*.5;
  if(Math.abs(mx)>60_000_000||Math.abs(mz)>60_000_000)throw new IllegalArgumentException("parent cell outside publicly supported domain");
 }
 OptionalDouble landFrac512(int x,int z){
  parent(x,z,512);int cx=x*2,cz=z*2;
  var h00=cell256(cx,cz);var h10=cell256(cx+1,cz);var h01=cell256(cx,cz+1);var h11=cell256(cx+1,cz+1);
  if(h00.isEmpty()||h10.isEmpty()||h01.isEmpty()||h11.isEmpty())return OptionalDouble.empty();
  return OptionalDouble.of(.25*(BudgetA2Consumer.land(h00.getAsDouble())+BudgetA2Consumer.land(h10.getAsDouble())+BudgetA2Consumer.land(h01.getAsDouble())+BudgetA2Consumer.land(h11.getAsDouble())));
 }
 Optional<Smooth> smooth1024(int x,int z){
  parent(x,z,1024);double sl=0,se=0,sd=0,sw=0;
  for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
   int r2=dx*dx+dz*dz;if(r2>5)continue;
   double w=Math.exp((double)(-r2)/1.875);var v=cell1024(x+dx,z+dz);if(v.isEmpty())return Optional.empty();
   var a=v.orElseThrow();sl+=w*a.land;se+=w*a.elevation;sd+=w*a.depth;sw+=w;
  }
  return Optional.of(new Smooth(sl/sw,se/sw,sd/sw));
 }
 private static void query(double x,double z){if(!Double.isFinite(x)||!Double.isFinite(z)||Math.abs(x)>60_000_000||Math.abs(z)>60_000_000)throw new IllegalArgumentException("climate query outside public domain");}
 OptionalDouble heightBilinear(double x,double z){
  query(x,z);return heightBilinearImpl(x,z);
 }
 private OptionalDouble heightBilinearImpl(double x,double z){
  double fx=x/256.0-.5,fz=z/256.0-.5;int cx=(int)Math.floor(fx),cz=(int)Math.floor(fz);double tx=fx-cx,tz=fz-cz;
  var a=cell256(cx,cz);if(a.isEmpty())return OptionalDouble.empty();double c00=a.getAsDouble();
  if(tx==0){if(tz==0)return a;var b=cell256(cx,cz+1);return b.isPresent()?OptionalDouble.of(c00+(b.getAsDouble()-c00)*tz):OptionalDouble.empty();}
  var b=cell256(cx+1,cz);if(b.isEmpty())return OptionalDouble.empty();double h0=c00+(b.getAsDouble()-c00)*tx;
  if(tz==0)return OptionalDouble.of(h0);
  var c=cell256(cx,cz+1);var d=cell256(cx+1,cz+1);if(c.isEmpty()||d.isEmpty())return OptionalDouble.empty();
  double h1=c.getAsDouble()+(d.getAsDouble()-c.getAsDouble())*tx;
  return OptionalDouble.of(h0+(h1-h0)*tz);
 }
 OptionalDouble smoothedHeight(double x,double z){
  query(x,z);
  double fx0=x/256.0-1.0,fx1=x/256.0,fz0=z/256.0-1.0,fz1=z/256.0;
  int cx0=(int)Math.floor(fx0),cx1=(int)Math.floor(fx1),cz0=(int)Math.floor(fz0),cz1=(int)Math.floor(fz1);
  if(cx1==cx0+1&&cz1==cz0+1){
   double tx0=fx0-cx0,tx1=fx1-cx1,tz0=fz0-cz0,tz1=fz1-cz1;
   if(tx0==0&&tx1==0&&tz0==0&&tz1==0){
    var a=cell256(cx0,cz0);var b=cell256(cx0+1,cz0);var c=cell256(cx0,cz0+1);var d=cell256(cx0+1,cz0+1);
    if(a.isEmpty()||b.isEmpty()||c.isEmpty()||d.isEmpty())return OptionalDouble.empty();
    return OptionalDouble.of((a.getAsDouble()+c.getAsDouble()+b.getAsDouble()+d.getAsDouble())*.25);
   }
   double[] p=new double[9];for(int iz=0;iz<3;iz++)for(int ix=0;ix<3;ix++){
    var v=cell256(cx0+ix,cz0+iz);if(v.isEmpty())return OptionalDouble.empty();p[iz*3+ix]=v.getAsDouble();
   }
   double c00=p[0],c10=p[1],c20=p[2],c01=p[3],c11=p[4],c21=p[5],c02=p[6],c12=p[7],c22=p[8];
   double h00=c00+(c10-c00)*tx0,h01=c01+(c11-c01)*tx0,h02=c02+(c12-c02)*tx0;
   double h10=c10+(c20-c10)*tx1,h11=c11+(c21-c11)*tx1,h12=c12+(c22-c12)*tx1;
   double hSum=h00+(h01-h00)*tz0;
   hSum+=h01+(h02-h01)*tz1;
   hSum+=h10+(h11-h10)*tz0;
   return OptionalDouble.of((hSum+=h11+(h12-h11)*tz1)*.25);
  }
  double sum=0;for(int a=0;a<2;a++)for(int b=0;b<2;b++){
   var v=heightBilinearImpl(x+((double)a-.5)*256,z+((double)b-.5)*256);if(v.isEmpty())return OptionalDouble.empty();sum+=v.getAsDouble();
  }
  return OptionalDouble.of(sum*.25);
 }
}
