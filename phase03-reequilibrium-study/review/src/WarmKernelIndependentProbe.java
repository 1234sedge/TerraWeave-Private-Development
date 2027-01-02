package tw.experiment;
import tw.climate.LocalThermalPilot;
/** Synthetic numerical-only package-level controls. No world receipts, no public token construction. */
public final class WarmKernelIndependentProbe {
 static final double REF=273.15;
 static double cap(double d,double p,double t){double z=t-REF,e=611.2*Math.exp(17.67*z/(z+243.5));return d*.622*e/(p-e);}
 static double h(double d,double w,double p,double t){double v=Math.min(w,cap(d,p,t)),l=w-v;return (d*1005+v*1850+l*4180)*(t-REF)+v*2500000;}
 public static void main(String[] args){
  int checks=0,roots=0,limits=0;
  var prof=LocalThermalPilot.profile();
  for(double p:new double[]{50000,50000.000001,80000,109999.999999,110000}){
   for(double d:new double[]{600,1000,1300}){
    for(double w:new double[]{cap(d,p,REF)*.5,cap(d,p,REF+10)*1.3,cap(d,p,REF+35)*1.2}){
     double old=REF+35;
     var upper=WarmCondensationExperiment.equilibrium(prof,d,w,p,old);
     if(upper==null)throw new AssertionError("upper");checks++;
     double prev=Double.NEGATIVE_INFINITY;
     for(int k=0;k<=35;k++){
      double t=REF+k;var trial=WarmCondensationExperiment.equilibrium(prof,d,w,p,t);
      if(trial==null||trial.enthalpy()<=prev||Math.abs(trial.enthalpy()-h(d,w,p,t))>1e-5)throw new AssertionError("monotonic "+p+" "+d+" "+w+" "+t);checks++;prev=trial.enthalpy();
     }
     for(double t:new double[]{REF+.000001,REF+.1,REF+2,REF+15,REF+30,REF+34.999999}){
      double target=h(d,w,p,t);var s=WarmCondensationExperiment.solveEquilibrium(prof,d,w,p,old,target,upper);
      if(s==null||Math.abs(s.trial().t()-t)>1e-10||Math.abs(s.trial().enthalpy()-target)>1e-5||s.iterations()>64)throw new AssertionError("root "+p+" "+d+" "+w+" "+t+" "+s);checks++;roots++;
     }
     double low=WarmCondensationExperiment.equilibrium(prof,d,w,p,REF).enthalpy();
     var at=WarmCondensationExperiment.solveEquilibrium(prof,d,w,p,old,low,upper);
     var below=WarmCondensationExperiment.solveEquilibrium(prof,d,w,p,old,low-10,upper);
     // The public callers also enforce strict T>REF and earlier oldT.
     if(at!=null&&at.trial().t()>REF||below!=null&&below.trial().t()>REF)throw new AssertionError("warm-boundary");checks+=2;limits+=2;
    }
   }
  }
  System.out.println("SYNTHETIC_KERNEL_PASS checks="+checks+" roots="+roots+" lower_limits="+limits+" (not actual H0 or public receipt)");
 }
}
