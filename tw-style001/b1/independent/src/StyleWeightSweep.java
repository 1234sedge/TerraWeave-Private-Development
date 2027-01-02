import tw.style.experiment.StyleConfigExperiment;
import java.util.*;
public final class StyleWeightSweep{
 static String fmt(String p,List<String> opt){return "STYLE/1\nmode=MIXED_INSPIRED\nprimary="+p+"@1\n"+String.join("",opt);}
 static String line(String s,int n){return "inspiration="+s+"@1:"+n+"\n";}
 public static void main(String[]args){
  String[] names={"test:legacy_h0","test:diagnostic_h0","test:alternate_h0"};int[] upp={304,280,292};
  int n=0,fail=0;List<String>witness=new ArrayList<>();
  for(int p=0;p<3;p++)for(int i=0;i<3;i++)if(i!=p)for(int s=0;s<=1000;s++){
   n++;String text=fmt(names[p],List.of(line(names[i],s)));
   double expect=(upp[p]*2000L+(long)s*(upp[i]-upp[p]))/2000.0;
   try{var x=StyleConfigExperiment.resolveTest(text);
    if(Double.doubleToRawLongBits(x.mappingParams().upperCandidateY())!=Double.doubleToRawLongBits(expect))throw new AssertionError("upper mismatch");
   }catch(IllegalArgumentException e){fail++;if(witness.size()<12)witness.add("FAIL "+names[p]+" "+names[i]+" "+s+" expected="+expect+" "+e);}
  }
  for(int p=0;p<3;p++){
   int i=(p+1)%3,j=(p+2)%3;
   for(int a=0;a<=1000;a+=7)for(int b=0;b<=1000;b+=11){
    n++;double div=2*Math.max(1000,a+b),ex=(upp[p]*div+(long)a*(upp[i]-upp[p])+(long)b*(upp[j]-upp[p]))/div;
    String t=fmt(names[p],List.of(line(names[i],a),line(names[j],b)));
    try{var x=StyleConfigExperiment.resolveTest(t);if(Double.doubleToRawLongBits(x.mappingParams().upperCandidateY())!=Double.doubleToRawLongBits(ex))throw new AssertionError("upper mismatch");}
    catch(IllegalArgumentException e){fail++;if(witness.size()<12)witness.add("FAIL "+names[p]+" "+names[i]+" "+a+" "+names[j]+" "+b+" expected="+ex+" "+e);}
   }
  }
  for(String x:witness)System.out.println(x);System.out.println("SWEEP checked="+n+" invalid-rejects="+fail);
  if(fail>0)System.exit(1);
 }
}
