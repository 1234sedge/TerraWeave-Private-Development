package tw.climate;
import java.util.*;
import tw.core.*;
/** Isolated old dependency receipt consumption. No macro query, atmosphere state or cache. */
public final class SeasonalWind {
 public enum Role {LAND,ROSSBY}
 public record Request(WorldKey world,Role role,int x,int z){public Request{Objects.requireNonNull(world);Objects.requireNonNull(role);}}
 public record Receipt(Request request,double value){public Receipt{
  Objects.requireNonNull(request);if(!Double.isFinite(value)||(request.role()==Role.LAND?(value<0||value>1):Math.abs(value)>.125))throw new IllegalArgumentException("receipt value");
 }}
 @FunctionalInterface public interface Source{Optional<Receipt> get(Request r);}
 public record Directions(double surfaceUpwindX,double surfaceUpwindZ,double surfaceDownwindX,double surfaceDownwindZ,double upperUpwindX,double upperUpwindZ){}
 private static final class Missing extends RuntimeException{}
 private static double val(Source s,WorldKey w,Role role,int x,int z){
  var q=new Request(w,role,x,z);var r=Objects.requireNonNull(s.get(q)).orElseThrow(Missing::new);
  if(!q.equals(r.request()))throw new IllegalArgumentException("receipt identity");
  return r.value();
 }
 private static double clamp(double t){return t<0?0:(t>1?1:t);}
 private static double smooth(double t){t=clamp(t);return t*t*(3.0-2.0*t);}
 public static Optional<Directions> evaluate(WorldKey w,int ox,int oz,int season,Source s){
  Objects.requireNonNull(w);Objects.requireNonNull(s);
  if(ox< -117188||ox>117187||oz< -117188||oz>117187||Math.abs((long)season)!=1)throw new IllegalArgumentException("parent / season");
  var lat=ZonalForcing.backgroundAtModelZ(w.seed(),(double)(oz*512)+256.0);
  double g=lat.geographicLatitudeFraction(),poleSign=lat.polewardSign();
  try{
   double rHere=val(s,w,Role.ROSSBY,ox,oz);
   double gSlp=clamp(g-.85*rHere*smooth((g-.42)/.24));
   double pZonal=ZonalForcing.zonalPressureGradientProxy(gSlp,season)+14.0*Math.exp(-Math.pow(g/.09,2.0));
   double dTls=ZonalForcing.seasonalAmplitudeC(g,1.0)-ZonalForcing.seasonalAmplitudeC(g,0.0);
   double monLat=smooth(g/.08)*(1.0-.85*smooth((g-.35)/.18));
   double lsW=.55*(double)season*dTls*monLat*2.2;
   double midEnv=smooth((g-.33)/.17)*(1.0-.35*smooth((g-.9)/.1));
   double subOceanContrast=(season<0?40.0:8.0)*smooth((g-.54)/.18);
   double pLandMid=((season<0?1.05:-.45)*62.0+subOceanContrast)*midEnv;
   double pRossbyScale=midEnv*260.0;
   double lPx=val(s,w,Role.LAND,ox+1,oz)-val(s,w,Role.LAND,ox-1,oz);
   double lPz=val(s,w,Role.LAND,ox,oz+1)-val(s,w,Role.LAND,ox,oz-1);
   double rPx=val(s,w,Role.ROSSBY,ox+1,oz)-val(s,w,Role.ROSSBY,ox-1,oz);
   double rPz=val(s,w,Role.ROSSBY,ox,oz+1)-val(s,w,Role.ROSSBY,ox,oz-1);
   double px=.5*(-lsW+pLandMid)*lPx+.5*pRossbyScale*rPx;
   double pzWave=(.5*(-lsW+pLandMid)*lPz+.5*pRossbyScale*rPz)*poleSign;
   double pzPole=pzWave+pZonal;
   double f=Math.sin(1.5707963267948966*g),fReg=.32*Math.exp(-Math.pow(g/.12,2.0));
   double fEff=Math.sqrt(f*f+fReg*fReg);
   double gam=.28*smooth(g/.08)*(1.0-.5*smooth((g-.88)/.12));
   double denom=Math.max(1e-6,fEff*fEff+gam*gam);
   double u=(-gam*px-fEff*pzPole)/denom;
   double vp=(fEff*px-gam*pzPole)/denom,vz=vp*poleSign;
   double spd=Math.sqrt(u*u+vz*vz);
   double a,b,c,d,e,h;
   if(spd<1e-8){a=1.0;b=0.0;c=-1.0;d=0.0;}else{c=u/spd;d=vz/spd;a=-c;b=-d;}
   double hiBlend=smooth((g-.52)/.24);
   if(hiBlend<=1e-6){e=a;h=b;}else{
    double pZonal700=(1.0-hiBlend)*pZonal+hiBlend*Math.min(pZonal,-32.0);
    double pz700=pzWave+pZonal700;
    double gam700=gam*(1.0-.78*smooth((g-.45)/.25));
    double denom700=Math.max(1e-6,fEff*fEff+gam700*gam700);
    double u7=(-gam700*px-fEff*pz700)/denom700;
    double vp7=(fEff*px-gam700*pz700)/denom700,vz7=vp7*poleSign;
    double spd7=Math.sqrt(u7*u7+vz7*vz7);
    if(spd7<1e-8){e=-1.0;h=0.0;}else{e=-u7/spd7;h=-vz7/spd7;}
   }
   return Optional.of(new Directions(a,b,c,d,e,h));
  }catch(Missing e){return Optional.empty();}
 }
}
