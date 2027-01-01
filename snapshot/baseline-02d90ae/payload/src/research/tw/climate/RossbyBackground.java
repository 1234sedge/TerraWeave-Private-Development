package tw.climate;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
/** Isolated old-receipt consumer. Does not request a MacroGrid or widen any domain. */
public final class RossbyBackground {
 public enum Role { LAND,ELEV }
 public record Request(WorldKey world,Role role,int x,int z) {
  public Request {Objects.requireNonNull(world);Objects.requireNonNull(role);}
 }
 public record Receipt(Request request,double value) {
  public Receipt {Objects.requireNonNull(request);if(!Double.isFinite(value)||value<0||(request.role()==Role.LAND&&value>1))throw new IllegalArgumentException("invalid receipt");}
 }
 @FunctionalInterface public interface Source {Optional<Receipt> get(Request r);}
 private static double smooth(double t){t=t<0?0:(t>1?1:t);return t*t*(3.0-2.0*t);}
 private static final class Missing extends RuntimeException {}
 private static double val(Source s,WorldKey w,Role type,int x,int z){
  var q=new Request(w,type,x,z);var r=Objects.requireNonNull(s.get(q)).orElseThrow(Missing::new);
  if(!q.equals(r.request()))throw new IllegalArgumentException("receipt identity");
  return r.value();
 }
 public static OptionalDouble evaluate(WorldKey w,int ox,int oz,Source s){
  Objects.requireNonNull(w); Objects.requireNonNull(s);
  if(ox < -117188 || ox>117187 || oz < -117188 || oz>117187)throw new IllegalArgumentException("parent outside finite model support");
  double wz=(double)(oz*512)+256.0;
  double g=ZonalForcing.backgroundAtModelZ(w.seed(),wz).geographicLatitudeFraction();
  if(g<=.12)return OptionalDouble.of(0.0);
  try{
   double landLocal=val(s,w,Role.LAND,ox,oz);
   int[] offs={2,5,9,14};double[] rWts={.3,.28,.24,.18};
   double landWest=0,landEast=0;
   for(int i=0;i<offs.length;i++){
    int off=offs[i];
    double lw=.25*val(s,w,Role.LAND,ox-off,oz-2)+.5*val(s,w,Role.LAND,ox-off,oz)+.25*val(s,w,Role.LAND,ox-off,oz+2);
    double le=.25*val(s,w,Role.LAND,ox+off,oz-2)+.5*val(s,w,Role.LAND,ox+off,oz)+.25*val(s,w,Role.LAND,ox+off,oz+2);
    landWest+=rWts[i]*lw;landEast+=rWts[i]*le;
   }
   double zonalContrast=landEast-landWest;
   double hiLatBoost=1.0+.55*smooth((g-.5)/.18);
   double thermalWave=.088*zonalContrast*hiLatBoost+.022*(.38-(.58*landLocal+.42*landWest));
   double wBelt=smooth((g-.26)/.14)*(1.0-.25*smooth((g-.84)/.14));
   double[] kOro={.22,.1,-.18,-.52,-.82,-1.0,-.92,-.68,-.42,-.2};
   double oroAcc=0;
   if(wBelt>1e-4)for(int n=0;n<kOro.length;n++){
    double elevS=.25*val(s,w,Role.ELEV,ox-n,oz-1)+.5*val(s,w,Role.ELEV,ox-n,oz)+.25*val(s,w,Role.ELEV,ox-n,oz+1);
    double hNorm=smooth((elevS-28.0)/140.0);
    oroAcc+=kOro[n]*hNorm;
   }
   double oroWave=.075*(oroAcc/4.74);
   double posEnv=smooth((g-.34)/.16),negEnv=smooth((g-.16)/.18),polEnv=1.0-.08*smooth((g-.92)/.08);
   double raw=thermalWave+wBelt*oroWave;
   double shaped=raw>=0.0?raw*posEnv*polEnv:raw*negEnv*polEnv;
   double maxAmp=.088+.037*smooth((g-.48)/.14);
   return OptionalDouble.of(Math.max(-maxAmp,Math.min(maxAmp,shaped)));
  }catch(Missing e){return OptionalDouble.empty();}
 }
}
