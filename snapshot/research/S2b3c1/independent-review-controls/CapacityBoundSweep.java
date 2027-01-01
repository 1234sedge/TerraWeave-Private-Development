package tw.core;
import java.util.OptionalDouble;
import java.util.SplittableRandom;
import static tw.core.WarmSaturationCapacity.*;
/** Pure review diagnostic; evaluates frozen research API, never changes it. */
public final class CapacityBoundSweep {
  static OptionalDouble d(double v){return OptionalDouble.of(v);}
  static AssumedParcel p(double t,double pressure,double m,OptionalDouble mt){
    return new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(pressure),d(m),OptionalDouble.empty(),mt);
  }
  static String h(double v){return Double.toHexString(v);}
  public static void main(String[] args) {
    SplittableRandom r=new SplittableRandom(20270101L);
    for(int i=0;i<4096;i++){
      double t=i%5==0?0:i%5==1?35:r.nextDouble(0,35);
      double pressure=i%7==0?50000:i%7==1?110000:r.nextDouble(50000,110000);
      double m=i%3==0?100:Math.scalb(r.nextDouble(1,2),r.nextInt(-1000,1001));
      var a=assess(p(t,pressure,m,OptionalDouble.empty()));
      if(a.status()!=Status.CAPACITY_ONLY_ASSUMED)throw new AssertionError("normal finite supported input "+i);
      double sat=a.capacity().orElseThrow().saturationVaporKg(),lo=sat,hi=sat;
      for(int j=0;j<5;j++){lo=Math.nextDown(lo);hi=Math.nextUp(hi);}
      var al=assess(p(t,pressure,m,d(lo))).explicitTotal().orElseThrow().relativeToCapacity();
      var ah=assess(p(t,pressure,m,d(hi))).explicitTotal().orElseThrow().relativeToCapacity();
      System.out.printf("%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s%n",i,h(t),h(pressure),h(m),h(sat),h(lo),al,h(hi),ah);
    }
  }
}
