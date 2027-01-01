package tw.core;

import java.util.OptionalDouble;
import static tw.core.WarmSaturationCapacity.*;

/** Independent ordinary public API controls plus precision-boundary probes. */
public final class WarmNumericEdgeGate{
 static int checks;
 static OptionalDouble d(double x){return OptionalDouble.of(x);}
 static OptionalDouble u(){return OptionalDouble.empty();}
 static AssumedParcel a(double t,double p,double md,OptionalDouble tag,OptionalDouble total){return new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(md),tag,total);}
 static void ck(boolean b,String label){if(!b)throw new AssertionError(label);checks++;}
 static String h(double v){return Double.toHexString(v);}
 static void dump(String label,double t,double p,double md,OptionalDouble mt){
  var v=assess(a(t,p,md,u(),mt));
  System.out.printf("%s\t%s\t%s\t%s\t%s\t%s",label,h(t),h(p),h(md),mt.isPresent()?h(mt.getAsDouble()):"NA",v.status());
  if(v.capacity().isPresent()){
   var c=v.capacity().orElseThrow();
   System.out.printf("\t%s\t%s\t%s\t%s",h(c.saturationWaterVaporPressurePa()),h(c.saturationMixingRatioKgPerKgDry()),h(c.saturationSpecificHumidityKgPerKgMoist()),h(c.saturationVaporKg()));
  }else System.out.print("\tNA\tNA\tNA\tNA");
  if(v.explicitTotal().isPresent()){
   var e=v.explicitTotal().orElseThrow();
   System.out.printf("\t%s\t%s\t%s\t%s\t%s\t%s%n",h(e.mixingRatioKgPerKgDry()),h(e.specificHumidityKgPerKgMoist()),h(e.vaporPressurePa()),h(e.modelRelativeHumidityFraction()),h(e.signedOverCapacityKg()),e.relativeToCapacity());
  }else System.out.println("\tNA\tNA\tNA\tNA\tNA\tNA");
 }
 static double shift(double m,int z){while(z>0){m=Math.nextUp(m);z--;}while(z<0){m=Math.nextDown(m);z++;}return m;}
 public static void main(String[] args){
  // All IDs ordinary candidate warm state within its publicly supported range.
  double[][] real={{32.2,80000,100},{32.2,90000,14400},{31.2,85000,14400},{33.76136428569751,88658.46148291748,0.6736538314255002}};
  for(int i=0;i<real.length;i++){
   var r=real[i];double t=r[0],p=r[1],m=r[2];
   var w=assess(a(t,p,m,d(0),u()));
   ck(w.status()==Status.CAPACITY_ONLY_ASSUMED&&w.explicitTotal().isEmpty(),"known tag not known total");
   double c=w.capacity().orElseThrow().saturationVaporKg();
   dump("NORMAL_CAP_"+i,t,p,m,u());
   for(int n:new int[]{-8,-6,-5,-4,0,4,5,6,8}){
    double total=shift(c,n);
    dump("NORMAL_BAND_"+i+"_"+n,t,p,m,d(total));
   }
  }
  // Public API accepts finite positive scales; very tiny masses are not real
  // atmospheric parcels but test its explicit UNREPRESENTABLE boundary.
  for(int N:new int[]{1,46,47,50,100}){
   double md=N*Double.MIN_VALUE;
   dump("TINY_CAP_"+N,15,100000,md,u());
   for(int v:new int[]{0,1,2,4,5})dump("TINY_TOTAL_"+N+"_"+v,15,100000,md,d(v*Double.MIN_VALUE));
  }
  // Physical dimensions and absence semantics independent of the old fixed gate.
  for(double p:new double[]{50000,85000,110000})for(double t:new double[]{0,17.125,35}){
   var parcel=a(t,p,100,u(),u());var v=assess(parcel);
   ck(v.status()==Status.CAPACITY_ONLY_ASSUMED&&parcel.totalPressurePa().getAsDouble()==p&&parcel.totalVaporKg().isEmpty()&&v.explicitTotal().isEmpty(),"conditional independent");
   var c=v.capacity().orElseThrow();double es=c.saturationWaterVaporPressurePa(),rs=c.saturationMixingRatioKgPerKgDry(),q=c.saturationSpecificHumidityKgPerKgMoist();
   ck(es>0&&es<p&&rs>q&&q>0&&q<1,"physical bounds");
   ck(Math.abs(q/(1-q)-rs)<=4*Math.ulp(rs),"dry versus moist conversion");
   double mt=0;var explicit=assess(a(t,p,100,u(),d(mt))).explicitTotal().orElseThrow();
   ck(explicit.mixingRatioKgPerKgDry()==0&&explicit.specificHumidityKgPerKgMoist()==0&&explicit.vaporPressurePa()==0&&explicit.modelRelativeHumidityFraction()==0,"explicit dry only");
  }
  var unknown=assess(new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(15),u(),d(100),d(1),u()));
  ck(unknown.status()==Status.UNKNOWN_INPUT&&unknown.capacity().isEmpty()&&unknown.explicitTotal().isEmpty(),"unknown pressure not default");
  var other=assess(new AssumedParcel(Phase.ICE,d(15),d(100000),d(100),d(1),u()));
  ck(other.status()==Status.UNSUPPORTED_RANGE_OR_PHASE&&other.capacity().isEmpty(),"ice separate");
  var missingTag=assess(a(15,100000,100,u(),d(1)));
  ck(missingTag.status()==Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED&&missingTag.explicitTotal().isPresent(),"explicit complete total independent of subset tag");
  var taggedOnly=assess(a(15,100000,100,d(1000),u()));
  ck(taggedOnly.status()==Status.CAPACITY_ONLY_ASSUMED&&taggedOnly.explicitTotal().isEmpty(),"tag greater than capacity still not complete total or RH");
  var underflow=assess(a(15,100000,Double.MAX_VALUE,u(),d(Double.MIN_VALUE)));
  ck(underflow.status()==Status.UNREPRESENTABLE&&underflow.explicitTotal().isEmpty(),"lossy total diagnostic fail closed");
  System.out.println("PASS_INDEPENDENT_ORDINARY_WARM_PHYSICS checks="+checks+"; precision diagnostics are recorded separately, not asserted pass");
 }
}
