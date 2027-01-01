package tw.core;
import java.util.OptionalDouble;
import static tw.core.WarmSaturationCapacity.*;
public final class CapacityBoundaryAudit {
  static OptionalDouble d(double x){return OptionalDouble.of(x);}
  static AssumedParcel parcel(double t,double p,double dry,OptionalDouble total) {
    return new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(dry),OptionalDouble.empty(),total);
  }
  static String h(double v){return Double.toHexString(v);}
  static void run(String name,double t,double p,double md,int dir){
    double cap=assess(parcel(t,p,md,OptionalDouble.empty())).capacity().orElseThrow().saturationVaporKg();
    double total=cap;for(int i=0;i<5;i++)total=dir<0?Math.nextDown(total):Math.nextUp(total);
    var a=assess(parcel(t,p,md,d(total)));var x=a.explicitTotal().orElseThrow();
    System.out.printf("CASE\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s%n",name,h(t),h(p),h(md),h(cap),h(total),h(x.signedOverCapacityKg()),x.relativeToCapacity(),h(x.modelRelativeHumidityFraction()),a.status());
  }
  public static void main(String[] args) {
    run("normal-dry100-down",0x1.12b02f4f27b44p+5,0x1.96a7cd3788adep+15,100,-1);
    run("normal-dry100-up",0x1.0b3152791035cp+5,0x1.7ff6653dbe918p+16,100,1);
    run("small-mass-down",0x1.0ef4fe44f5014p+5,0x1.987c9b1d95856p+16,0x1.d1d0087d32189p-7,-1);
    for(double md:new double[]{Double.MIN_VALUE,Math.scalb(Double.MIN_VALUE,6),Math.scalb(Double.MIN_VALUE,7),Double.MIN_NORMAL,1e-100,1,100,1e100,Double.MAX_VALUE}) {
      var a=assess(parcel(15,100000,md,OptionalDouble.empty()));
      System.out.printf("MASS_SWEEP\t%s\t%s\t%s%n",h(md),a.status(),a.capacity().map(c->h(c.saturationVaporKg())).orElse("NA"));
    }
  }
}
