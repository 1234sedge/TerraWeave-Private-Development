package tw.core;
import java.util.*;
import java.io.PrintStream;
import static tw.core.WarmSaturationCapacity.*;
/** Fixed preregistered conditional thermodynamic cases, no weather or water. */
public final class WarmSaturationCapacityGate {
    private int checks,rejected;
    private final PrintStream out;
    private WarmSaturationCapacityGate(PrintStream out){this.out=out;}
    private void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private void bad(Runnable r,String message){
        try{r.run();}catch(IllegalArgumentException e){ck(e.getMessage().contains(message),"wrong negative reason "+e.getMessage());rejected++;return;}
        throw new AssertionError("accepted invalid "+message);
    }
    private static OptionalDouble d(double x){return OptionalDouble.of(x);}
    private static OptionalDouble u(){return OptionalDouble.empty();}
    private static String h(double x){return Double.toHexString(x);}
    private static AssumedParcel a(double t,double p,double md,OptionalDouble tag,OptionalDouble total){
        return new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(md),tag,total);
    }
    private void unavailable(AssumedParcel a,Status expected){
        var v=assess(a);ck(v.status()==expected&&v.capacity().isEmpty()&&v.explicitTotal().isEmpty(),"unknown/unsupported remains empty "+expected);
    }
    private void run(String[] args){
        if(args.length!=1||!Set.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("forward|reverse");
        var temps=new ArrayList<>(List.of(0,5,10,15,20,30,35));var pressures=new ArrayList<>(List.of(50000,60000,80000,100000,101325,110000));
        if(args[0].equals("reverse")){Collections.reverse(temps);Collections.reverse(pressures);}
        var grid=new TreeMap<Integer,TreeMap<Integer,Capacity>>();
        for(int t:temps)for(int p:pressures){
            var v=assess(a(t,p,100,d(1),u()));
            ck(v.status()==Status.CAPACITY_ONLY_ASSUMED&&v.explicitTotal().isEmpty(),"tag-only is not total vapor");
            var c=v.capacity().orElseThrow();
            ck(c.saturationWaterVaporPressurePa()>0&&c.saturationWaterVaporPressurePa()<p&&
                    c.saturationMixingRatioKgPerKgDry()>c.saturationSpecificHumidityKgPerKgMoist()&&
                    Math.abs(c.saturationVaporKg()-100*c.saturationMixingRatioKgPerKgDry())<=Math.ulp(c.saturationVaporKg()),"physical dimensions/ratio");
            ck(grid.computeIfAbsent(t,k->new TreeMap<>()).put(p,c)==null,"unique prescribed case");
        }
        for(var row:grid.entrySet()){
            Capacity prior=null;
            for(var col:row.getValue().entrySet()){
                var c=col.getValue();if(prior!=null)ck(c.saturationMixingRatioKgPerKgDry()<prior.saturationMixingRatioKgPerKgDry()&&
                        c.saturationWaterVaporPressurePa()==prior.saturationWaterVaporPressurePa(),"p effect independent e_s");
                var prev=grid.lowerEntry(row.getKey());if(prev!=null)ck(c.saturationMixingRatioKgPerKgDry()>prev.getValue().get(col.getKey()).saturationMixingRatioKgPerKgDry(),"warm T raises capacity");
                out.printf("WARM_CASE\t%d\t%d\t%s\t%s\t%s\t%s\tCAPACITY_ONLY_ASSUMED\tACTUAL_RH_P_UNKNOWN%n",row.getKey(),col.getKey(),
                        h(c.saturationWaterVaporPressurePa()),h(c.saturationMixingRatioKgPerKgDry()),h(c.saturationSpecificHumidityKgPerKgMoist()),h(c.saturationVaporKg()));
                prior=c;
            }
        }
        var cap=assess(a(15,100000,100,d(1),u())).capacity().orElseThrow();
        for(double total:new double[]{1,1.2,0,Math.nextDown(cap.saturationVaporKg()),cap.saturationVaporKg(),Math.nextUp(cap.saturationVaporKg())}){
            var v=assess(a(15,100000,100,d(total==0?0:1),d(total))).explicitTotal().orElseThrow();
            var want=total==1||total==0?RelativeToCapacity.BELOW_MODEL_CAPACITY:total==1.2?RelativeToCapacity.ABOVE_MODEL_CAPACITY:RelativeToCapacity.AT_OR_NUMERIC_BOUNDARY;
            ck(v.relativeToCapacity()==want,"model-boundary diagnostic only");
            out.printf("EXPLICIT_TOTAL\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tNO_CONDENSATION_OR_RAIN%n",
                    h(total),h(v.mixingRatioKgPerKgDry()),h(v.specificHumidityKgPerKgMoist()),h(v.vaporPressurePa()),
                    h(v.modelRelativeHumidityFraction()),h(v.signedOverCapacityKg()),v.relativeToCapacity());
        }
        ck(assess(a(15,100000,100,d(0),u())).explicitTotal().isEmpty(),"zero tag does not create dry actual weather");
        for(var parcel:List.of(new AssumedParcel(Phase.UNKNOWN,d(15),d(100000),d(100),d(1),u()),
                new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,u(),d(100000),d(100),d(1),u()),
                new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(15),u(),d(100),d(1),u()),
                new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(15),d(100000),u(),d(1),u())))
            unavailable(parcel,Status.UNKNOWN_INPUT);
        for(var phase:List.of(Phase.ICE,Phase.MIXED))unavailable(new AssumedParcel(phase,d(15),d(100000),d(100),d(1),u()),Status.UNSUPPORTED_RANGE_OR_PHASE);
        for(double t:new double[]{Math.nextDown(0.0),Math.nextUp(35.0),-60,55})unavailable(a(t,100000,100,d(1),u()),Status.UNSUPPORTED_RANGE_OR_PHASE);
        for(double p:new double[]{Math.nextDown(50000.0),Math.nextUp(110000.0),1000}) {
            if(p==1000)bad(()->assess(a(15,p,100,d(1),u())),"total pressure must exceed");
            else unavailable(a(15,p,100,d(1),u()),Status.UNSUPPORTED_RANGE_OR_PHASE);
        }
        double es=100*ZonalForcing.waterSaturationPressureHpa(15);
        bad(()->assess(a(15,es,100,d(1),u())),"total pressure must exceed");
        bad(()->assess(a(15,Math.nextDown(es),100,d(1),u())),"total pressure must exceed");
        unavailable(a(15,Math.nextUp(es),100,d(1),u()),Status.UNSUPPORTED_RANGE_OR_PHASE);
        for(double bad:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY}){
            bad(()->a(bad,100000,100,d(1),u()),"nonfinite temperature");
            bad(()->a(15,bad,100,d(1),u()),"total pressure must be positive finite");
            bad(()->a(15,100000,bad,d(1),u()),"dry air must be positive finite");
            bad(()->a(15,100000,100,d(bad),u()),"tagged vapor must be nonnegative finite");
            bad(()->a(15,100000,100,u(),d(bad)),"total vapor must be nonnegative finite");
        }
        bad(()->a(15,0,100,d(1),u()),"total pressure must be positive finite");
        bad(()->a(15,100000,0,d(1),u()),"dry air must be positive finite");
        bad(()->a(15,100000,100,d(-1),u()),"tagged vapor must be nonnegative finite");
        bad(()->a(15,100000,100,u(),d(-1)),"total vapor must be nonnegative finite");
        bad(()->a(15,100000,100,d(1),d(.9)),"explicit total must include the known tag");
        bad(()->new AssumedParcel(null,d(15),d(100000),d(100),u(),u()),"missing optional or phase");
        bad(()->assess(null),"missing assumed parcel");
        unavailable(a(15,100000,Double.MIN_VALUE,u(),u()),Status.UNREPRESENTABLE);
        unavailable(a(15,100000,1e-300,u(),d(Double.MAX_VALUE)),Status.UNREPRESENTABLE);
        for(int s:new int[]{1,12,16,22}){
            double md=100.0*s*s,tag=s*s;var c=assess(a(15,100000,md,d(tag),u())).capacity().orElseThrow();
            ck(c.saturationMixingRatioKgPerKgDry()==cap.saturationMixingRatioKgPerKgDry()&&
                    c.saturationSpecificHumidityKgPerKgMoist()==cap.saturationSpecificHumidityKgPerKgMoist()&&
                    Math.abs(c.saturationVaporKg()-cap.saturationVaporKg()*s*s)<=4*Math.ulp(c.saturationVaporKg()),"same effective scale area mass, no change ratio");
            out.printf("SCALE\t%d\t%s\t%s\t%s\tASSUMED_UNKNOWN_TOTAL%n",s,h(tag),h(md),h(c.saturationVaporKg()));
        }
        out.printf("PASS_S2B3B_WARM_CAPACITY_ONLY\tchecks=%d\trejected=%d\t42_WARM_CASES\tACTUAL_HUMIDITY_WATER_RAIN_UNKNOWN%n",checks,rejected);
    }
    public static void main(String[] args){new WarmSaturationCapacityGate(System.out).run(args);}
}
