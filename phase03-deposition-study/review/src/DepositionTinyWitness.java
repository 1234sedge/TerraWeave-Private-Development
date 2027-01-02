import java.util.*;
import java.lang.reflect.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.climate.LocalThermalPilot;
import tw.experiment.WarmCondensationExperiment;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.CondensateDepositionExperiment.*;
/** Locate accepted small positive shifts that have severe individual-debit/credit relative error. */
public final class DepositionTinyWitness {
 static final WorldKey W=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
 static final VerticalProfile V=new VerticalProfile(W,"S1a-test-overworld-v1",-64,320,63);
 static final InitialSurfaceH0.Mapping M=new InitialSurfaceH0.Mapping(V,0,160,64,304);
 static final double TR=273.15,CD=1005,CV=1850,CL=4180,LV=2500000,C0=2000000,G=9.80665;
 static OptionalDouble d(double x){return OptionalDouble.of(x);}
 static String hex(double x){return Double.toHexString(x);}
 static double sat(double md,double p,double t){double u=t-TR,e=611.2*Math.exp(17.67*u/(u+243.5));return md*.622*e/(p-e);}
 static double H(double md,double v,double l,double t){return (md*CD+v*CV+l*CL)*(t-TR)+v*LV;}
 static double qMax(WarmCondensationExperiment.Anchor a){double w=a.lowerVapourKgM2(),v=Math.min(w,sat(a.lowerDryKgM2(),a.surfacePressurePa(),TR));return a.lowAirEnthalpyJm2()-H(a.lowerDryKgM2(),v,w-v,TR);}
 static double qDew(WarmCondensationExperiment.Anchor a){double lo=TR,hi=a.lowAirK(),w=a.lowerVapourKgM2();for(int j=0;j<100;j++){double m=(lo+hi)/2;if(sat(a.lowerDryKgM2(),a.surfacePressurePa(),m)<w)lo=m;else hi=m;}return a.lowAirEnthalpyJm2()-H(a.lowerDryKgM2(),w,0,(lo+hi)/2);}
 static String rec(Object o){try{StringJoiner j=new StringJoiner("\t");for(var c:o.getClass().getRecordComponents()){Object x=c.getAccessor().invoke(o);j.add(c.getName()+"="+(x instanceof Double z?hex(z):x));}return j.toString();}catch(Exception e){throw new AssertionError(e);}}
 static double rel(double y,double exp){return Math.abs(y-exp)/exp;}
 static void run(Scope sc,Column col,String tag,double Q){var in=sc.prepare(col,d(Q)).input().orElseThrow();var ob=in.condensation();var a=ob.state().orElseThrow();var s=ob.input().canonical().state().orElseThrow();double liq=a.suspendedLiquidKgM2();int ok=0,reject=0;double best=Double.POSITIVE_INFINITY,worst=-1,wr=0;Result first=null,bad=null;String worstLeg="";double[] worstByLeg=new double[7];
  for(int i=0;i<=382;i++){
   double r=i==381?Math.nextDown(liq):i==382?liq:Math.pow(10,-18+.05*i);if(r>liq)continue;
   var res=sc.transfer(in,d(r));if(res.status()!=Status.CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT){reject++;continue;}
   ok++;var y=res.state().orElseThrow();double e=r*CL*(a.lowAirK()-TR),hgRecovered=(C0+CL*y.receivingLiquidKgM2())*(y.receivingSkinK()-TR);
   double[] errors={rel(a.suspendedLiquidKgM2()-y.suspendedLiquidKgM2(),r),rel(y.receivingLiquidKgM2()-s.waterKgM2(),r),rel(a.lowAirEnthalpyJm2()-y.lowAirEnthalpyJm2(),e),rel(y.receivingEnthalpyJm2()-s.skinEnthalpyJm2(),e),rel(hgRecovered-s.skinEnthalpyJm2(),e),rel(a.surfacePressurePa()-y.surfacePressurePa(),G*r),rel(a.representativeLowPressurePa()-y.representativeLowPressurePa(),G*r/2)};
   String[] legs={"air_mass","ground_mass","air_H","ground_H","ground_H_reconstructed","p_s","p_mid"};
   System.out.println("ACCEPTED\t"+col.x()+"\t"+tag+"\t"+i+"\tr="+hex(r)+"\t"+rec(y));
   if(r<best){best=r;first=res;}
   for(int j=0;j<errors.length;j++){worstByLeg[j]=Math.max(worstByLeg[j],errors[j]);if(errors[j]>worst){worst=errors[j];wr=r;bad=res;worstLeg=legs[j];}}
  }
  System.out.println("BASE\t"+col.x()+"\t"+tag+"\t"+"Q="+hex(Q)+"\t"+rec(a));System.out.println("GROUND\t"+col.x()+"\t"+tag+"\t"+rec(s));
  System.out.println("SWEEP\t"+col.x()+"\t"+tag+"\tok="+ok+"\treject="+reject+"\tmin="+hex(best)+"\tworst="+hex(wr)+"\tworst_rel="+hex(worst)+"\tleg="+worstLeg+"\tper_leg="+Arrays.toString(worstByLeg));
  if(first!=null){System.out.println("WITNESS\t"+col.x()+"\t"+tag+"\tfirst\tr="+hex(best)+"\t"+rec(first.state().orElseThrow()));System.out.println("LEDGER\t"+col.x()+"\t"+tag+"\tfirst\t"+rec(first.ledger().orElseThrow()));}
  if(bad!=null){System.out.println("WITNESS\t"+col.x()+"\t"+tag+"\tworst\tr="+hex(wr)+"\t"+rec(bad.state().orElseThrow()));System.out.println("LEDGER\t"+col.x()+"\t"+tag+"\tworst\t"+rec(bad.ledger().orElseThrow()));}
 }
 public static void main(String[] args){var h=AirReferenceScope.sample(M,List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW));var scope=bind(h,M.revision());for(var c:List.of(LocalThermalPilot.HIGH,LocalThermalPilot.LOW)){var old=scope.prepare(c,d(1e7)).input().orElseThrow().condensation().input().initial();run(scope,c,"Q10",1e7);run(scope,c,"near_ice",qMax(old)-1);run(scope,c,"near_dew",qDew(old)+1);}}
}
