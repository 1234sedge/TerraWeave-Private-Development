package tw.core;
import java.util.OptionalDouble;
import static tw.core.WarmSaturationCapacity.*;
/** Reproduce original Windows Codex's independently reported fixed grid and
 * tiny public-input case using the exact reported input/total construction.
 * Research-only verification, not a new atmospheric model. */
public final class CodexWarmNumericAudit {
    static OptionalDouble d(double x){return OptionalDouble.of(x);}
    static OptionalDouble u(){return OptionalDouble.empty();}
    static Assessment a(double t,double p,double md,OptionalDouble mt){
        return assess(new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(md),u(),mt));
    }
    static String h(double x){return Double.toHexString(x);}
    public static void main(String[] args){
        int n=0;
        for(int i=0;i<=350;i++)for(int p=50000;p<=110000;p+=1000){
            double t=i/10.,md=100,cap=a(t,p,md,u()).capacity().orElseThrow().saturationVaporKg();
            double mt=cap-5*Math.ulp(cap);
            var x=a(t,p,md,d(mt)).explicitTotal().orElseThrow();
            System.out.printf("CODEX_GRID\t%s\t%d\t%s\t%s\t%s\t%s%n",h(t),p,h(md),h(cap),h(mt),x.relativeToCapacity());n++;
        }
        var y=a(32.2,80000,13*Double.MIN_VALUE,d(Double.MIN_VALUE));
        System.out.printf("CODEX_TINY\t%s\t%s\t%s\t%s\t%s%n",h(13*Double.MIN_VALUE),h(Double.MIN_VALUE),y.status(),
            y.capacity().map(v->h(v.saturationVaporKg())).orElse("NA"),y.explicitTotal().map(v->h(v.modelRelativeHumidityFraction())+"/"+v.relativeToCapacity()).orElse("NA"));
        System.out.println("CODEX_GRID_COVERAGE\t"+n);
    }
}
