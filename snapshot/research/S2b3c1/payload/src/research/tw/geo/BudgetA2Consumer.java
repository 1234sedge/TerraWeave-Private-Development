package tw.geo;
import java.util.*;

/** Numeric A2c macro climate support and finite-cell reader.
 * These values use research macro Y; not an actual water surface, biome
 * border, server sea-level setting or final terrain. No source cache/owner.
 * Missing support is returned empty, not zero. */
final class BudgetA2Consumer {
 @FunctionalInterface interface Reader { OptionalDouble cell(int x,int z); }
 private final Reader reader;
 BudgetA2Consumer(Reader reader){this.reader=Objects.requireNonNull(reader);}
 // One existing scalar land/elevation/depth law, independent of spatial
 // aggregation. Keep the original 60..66 smoothstep about reference Y=63.
 static final double RESEARCH_SEA_REFERENCE_Y=IsostaticBase.NATIVE_SEA_DATUM_Y;
 private static final double LAND_TRANSITION_HALF_WIDTH_Y=3.0;
 private static final double LAND_TRANSITION_MIN_Y=RESEARCH_SEA_REFERENCE_Y-LAND_TRANSITION_HALF_WIDTH_Y;
 private static final double LAND_TRANSITION_SPAN_Y=2*LAND_TRANSITION_HALF_WIDTH_Y;
 // Smoothstep's maximum derivative with respect to its normalized input
 // is 1.5. This is the inverse maximum slope in research macro Y units.
 private static final double HEIGHT_PER_LAND_FRACTION=LAND_TRANSITION_SPAN_Y/1.5;
 private static final double LAND_HEIGHT_MIDPOINT=0.5*HEIGHT_PER_LAND_FRACTION;
 private static double smooth01(double t){t=t<0?0:(t>1?1:t);return t*t*(3-2*t);}
 static double land(double h){return smooth01((h-LAND_TRANSITION_MIN_Y)/LAND_TRANSITION_SPAN_Y);}
 static double elevation(double h){return Math.max(0,h-RESEARCH_SEA_REFERENCE_Y);}
 static double depth(double h){return Math.max(0,RESEARCH_SEA_REFERENCE_Y-h);}
 // Necessary signed lower bounds, also valid after averaging same-law
 // samples. Stage-specific floating tolerance is applied by the publisher.
 static double elevationLowerBound(double land){return HEIGHT_PER_LAND_FRACTION*land-LAND_HEIGHT_MIDPOINT;}
 static double depthLowerBound(double land){return LAND_HEIGHT_MIDPOINT-HEIGHT_PER_LAND_FRACTION*land;}
 OptionalDouble cell256(int x,int z){return reader.cell(x,z);}
 private static void parent(int x,int z,int stride){
  double mx=x*(double)stride+stride*.5,mz=z*(double)stride+stride*.5;
  if(Math.abs(mx)>60_000_000||Math.abs(mz)>60_000_000)throw new IllegalArgumentException("parent cell outside publicly supported domain");
 }
 OptionalDouble landFrac512(int x,int z){
  parent(x,z,512);int cx=x*2,cz=z*2;
  var h00=cell256(cx,cz);var h10=cell256(cx+1,cz);var h01=cell256(cx,cz+1);var h11=cell256(cx+1,cz+1);
  if(h00.isEmpty()||h10.isEmpty()||h01.isEmpty()||h11.isEmpty())return OptionalDouble.empty();
  return OptionalDouble.of(.25*(land(h00.getAsDouble())+land(h10.getAsDouble())+land(h01.getAsDouble())+land(h11.getAsDouble())));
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
