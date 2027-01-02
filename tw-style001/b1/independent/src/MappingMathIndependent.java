package tw.surface;
import tw.core.WorldKey;
import java.util.OptionalDouble;
import static tw.surface.SurfaceContract.*;
/** Independent synthetic scalar controls only; no generated MacroPrior or new style authority. */
public final class MappingMathIndependent {
 static double formula(double h,double upper){
  if(h<=160)return h;
  double u=h-63,q=(upper-192)/252.0;
  if(h<224){double t=(u-97)/64;return 160+64*(t-(1-q)*t*t*t*(1-.5*t));}
  return 192+q*(h-192);
 }
 static void ck(boolean q,String s){if(!q)throw new AssertionError(s);}
 static double calc(InitialSurfaceH0.Mapping m,double x){return InitialSurfaceH0.mapPrior(m,OptionalDouble.of(x)).topY().orElseThrow();}
 static boolean bit(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
 public static void main(String[] args){
  var p=new VerticalProfile(new WorldKey("09-public-macro-map",42,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63);
  int n=0;
  for(double upper:new double[]{304,280}){
   var m=new InitialSurfaceH0.Mapping(p,0,160,64,upper);
   double last=Double.NEGATIVE_INFINITY;
   for(int k=0;k<=8000;k++){
    double x=-56+k*.0625,y=calc(m,x);
    ck(y>last&&y>=-64&&y<=upper,"monotone bound "+x);n++;
    ck((x<63)==(y<63)&&(x>63)==(y>63),"sea datum sign");n++;
    ck(Math.abs(y-formula(x,upper))<=3*Math.ulp(Math.max(1,Math.abs(y))),"independent algebra "+x);n++;
    if(x<=160){ck(bit(x,y),"low identity");n++;}
    last=y;
   }
   ck(bit(calc(m,444),upper),"upper endpoint");n++;
   ck(bit(calc(m,160),160)&&bit(calc(m,63),63),"joins");n++;
   for(double join:new double[]{160,224}){
    double l=calc(m,Math.nextDown(join)),c=calc(m,join),r=calc(m,Math.nextUp(join));
    ck(l<=c&&c<=r,"ulp monotone around join");n++;
    double ep=0x1p-10,dl=(c-calc(m,join-ep))/ep,dr=(calc(m,join+ep)-c)/ep;
    double deriv=join==160?1:(upper-192)/252;
    ck(Math.abs(dl-deriv)<2e-6&&Math.abs(dr-deriv)<2e-6,"C1 endpoint");n++;
   }
   System.out.println("SYNTHETIC_MAPPING upper="+upper+" slope="+m.terminalSlope());
  }
  System.out.println("SYNTHETIC_MAPPING_PASS checks="+n+" no actual geography or style claim");
 }
}
