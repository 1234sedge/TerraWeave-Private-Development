package tw.experiment;
import tw.climate.LocalThermalPilot;
import java.math.BigDecimal;
import java.util.OptionalDouble;
public final class H2RoundingBaseline {
 static OptionalDouble o(double v){return OptionalDouble.of(v);}
 public static void main(String[] arg){
  var m=H2ParentBaseline.mapping(6542668978087074185L,0);var c=LocalThermalPilot.LOW;var h0=H2ParentBaseline.scope(m,H2ParentBaseline.g(c));
  var s=WarmReequilibriumExperiment.bind(h0,h0.revision());
  for(double r:new double[]{.1,.2,.3,.3333333333333333,.00001,.0000001}){
   var p=s.prepare(c,o(1e7),o(r));
   if(p.input().isEmpty()){System.out.println(Double.toHexString(r)+"\t"+p.status());continue;}
   var a=s.equilibrate(p.input().orElseThrow());if(a.state().isEmpty()){System.out.println(Double.toHexString(r)+"\t"+a.status());continue;}
   var ob3=a.input().deposition();var base=ob3.input().condensation().input().canonical().state().orElseThrow().waterKgM2();
   var after=a.state().orElseThrow().receivingLiquidKgM2();
   BigDecimal exact=new BigDecimal(after).subtract(new BigDecimal(base)),nominal=new BigDecimal(r),safe=nominal.min(exact);
   // Find largest binary64 that does not exceed exact decimal safe budget.
   double m2=safe.doubleValue();if(new BigDecimal(m2).compareTo(safe)>0)m2=Math.nextDown(m2);
   System.out.printf("%s\t%s\t%s\t%s\t%s\t%s%n",Double.toHexString(r),a.status(),exact.toPlainString(),exact.subtract(nominal).toPlainString(),safe.toPlainString(),Double.toHexString(m2));
  }
 }
}
