package tw.core;
/** Old actual legacy API bit witness across clamp/height boundaries. */
public final class LegacySaturationSweep {
 public static void main(String[] args){
  double[] y={-64,0,Math.nextDown(63.0),63,Math.nextUp(63.0),64,100,200,304,320,1000000};
  int n=0;
  for(double t=-70;t<=65;t+=2.5)for(double h:y){
    System.out.printf("%s\t%s\t%s%n",Double.toHexString(t),Double.toHexString(h),Double.toHexString(ZonalForcing.satSpecificHumidity(t,h)));n++;
  }
  for(double t:new double[]{Math.nextDown(-60),Math.nextUp(-60),Math.nextDown(55),Math.nextUp(55)})
   for(double h:y){System.out.printf("%s\t%s\t%s%n",Double.toHexString(t),Double.toHexString(h),Double.toHexString(ZonalForcing.satSpecificHumidity(t,h)));n++;}
  System.out.println("LEGACY_WATER_HPA_RESEARCH_BITS "+n);
 }
}
