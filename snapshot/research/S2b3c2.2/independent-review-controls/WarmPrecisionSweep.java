package tw.core;
import java.util.*;
import static tw.core.WarmSaturationCapacity.*;
/** Deterministic independent numerical probes of the fixed public input contract. */
public final class WarmPrecisionSweep {
 static OptionalDouble d(double x){return OptionalDouble.of(x);}
 static OptionalDouble u(){return OptionalDouble.empty();}
 static AssumedParcel a(double t,double p,double m,OptionalDouble total){return new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(m),u(),total);}
 static String h(double v){return Double.toHexString(v);}
 static double shift(double v,int n){while(n>0){v=Math.nextUp(v);n--;}while(n<0){v=Math.nextDown(v);n++;}return v;}
 public static void main(String[] args){
  int normal=0,tiny=0;
  int[] pressure={50000,55000,60000,65000,70000,75000,80000,85000,90000,95000,100000,101325,105000,110000};
  for(int i=0;i<=350;i++)for(int p:pressure)for(int md:new int[]{1,10,100,14400}){
   double t=i/10.0;
   var c=assess(a(t,p,md,u())).capacity().orElseThrow();double m=c.saturationVaporKg();
   double lo=shift(m,-5),hi=shift(m,5);
   var l=assess(a(t,p,md,d(lo))).explicitTotal().orElseThrow();
   var r=assess(a(t,p,md,d(hi))).explicitTotal().orElseThrow();
   System.out.printf("NORMAL\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",h(t),p,md,h(m),h(lo),l.relativeToCapacity(),h(hi),r.relativeToCapacity());
   normal++;
  }
  for(int t:new int[]{0,15,35})for(int p:new int[]{50000,100000,110000}){
   for(int n=1;n<=200;n++){
    double m=n*Double.MIN_VALUE;var v=assess(a(t,p,m,u()));
    System.out.printf("TINY\t%d\t%d\t%s\t%s\t%s%n",t,p,h(m),v.status(),v.capacity().map(x->h(x.saturationVaporKg())).orElse("NA"));tiny++;
   }
   for(double n:new double[]{.5,1,2,10,20,50,100,1000}){
    double m=n*Double.MIN_NORMAL;var v=assess(a(t,p,m,u()));
    System.out.printf("TINY\t%d\t%d\t%s\t%s\t%s%n",t,p,h(m),v.status(),v.capacity().map(x->h(x.saturationVaporKg())).orElse("NA"));tiny++;
   }
  }
  for(double md:new double[]{1,100})for(double mt:new double[]{Double.MIN_VALUE,2*Double.MIN_VALUE,100*Double.MIN_VALUE,Double.MIN_NORMAL}){
   var v=assess(a(15,100000,md,d(mt)));
   System.out.printf("EXTREME_TOTAL\t%s\t%s\t%s",h(md),h(mt),v.status());
   if(v.explicitTotal().isPresent()){var e=v.explicitTotal().orElseThrow();System.out.printf("\t%s\t%s\t%s\t%s\n",h(e.mixingRatioKgPerKgDry()),h(e.specificHumidityKgPerKgMoist()),h(e.vaporPressurePa()),h(e.modelRelativeHumidityFraction()));}
   else System.out.println("\tNA\tNA\tNA\tNA");
  }
  System.out.println("COVERAGE\t"+normal+"\t"+tiny+"\t8");
 }
}
