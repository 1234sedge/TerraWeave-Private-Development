package tw.core;
import java.util.OptionalDouble;
import static tw.core.WarmSaturationCapacity.*;

/** Research-only public API diagnostic at the numerical contract boundaries.
 * Independent Decimal verifier validates the raw rows, not a second model in
 * the research implementation. No weather or phase change. */
public final class WarmPrecisionBoundaryGate {
    private int count;
    private static OptionalDouble d(double x){return OptionalDouble.of(x);}
    private static OptionalDouble u(){return OptionalDouble.empty();}
    private static String h(double x){return Double.toHexString(x);}
    private Assessment assessAt(double t,double p,double md,OptionalDouble mt){
        return assess(new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(md),u(),mt));
    }
    private void row(String id,double t,double p,double md,OptionalDouble mt){
        var a=assessAt(t,p,md,mt);
        System.out.printf("EDGE\t%s\t%s\t%s\t%s\t%s\t%s",id,h(t),h(p),h(md),mt.isPresent()?h(mt.getAsDouble()):"NA",a.status());
        if(a.capacity().isPresent()){
            var c=a.capacity().orElseThrow();
            System.out.printf("\t%s\t%s\t%s\t%s",h(c.saturationWaterVaporPressurePa()),h(c.saturationMixingRatioKgPerKgDry()),h(c.saturationSpecificHumidityKgPerKgMoist()),h(c.saturationVaporKg()));
        }else System.out.print("\tNA\tNA\tNA\tNA");
        if(a.explicitTotal().isPresent()){
            var r=a.explicitTotal().orElseThrow();
            System.out.printf("\t%s\t%s\t%s\t%s\t%s\t%s%n",h(r.mixingRatioKgPerKgDry()),h(r.specificHumidityKgPerKgMoist()),h(r.vaporPressurePa()),h(r.modelRelativeHumidityFraction()),h(r.signedOverCapacityKg()),r.relativeToCapacity());
        }else System.out.println("\tNA\tNA\tNA\tNA\tNA\tNA");
        count++;
    }
    private void around(String id,double t,double p,double md){
        var v=assessAt(t,p,md,u());
        row(id+"/capacity",t,p,md,u());
        if(v.capacity().isEmpty())return;
        double m=v.capacity().orElseThrow().saturationVaporKg();
        // Inputs around endpoints of the proposed contract. The independent
        // oracle independently builds exact model capacity and proves no
        // definite reversed side; it checks the actual returned labels.
        double error=Math.nextUp(Math.scalb(m,-47)+2*Double.MIN_VALUE);
        double lo=Math.max(0.0,Math.nextDown(m-error)),hi=Math.nextUp(m+error);
        double down=m,up=m;
        for(int i=0;i<5;i++){down=Math.nextDown(down);up=Math.nextUp(up);}
        double[] totals={0,Math.nextDown(lo),lo,Math.nextUp(lo),down,m,up,Math.nextDown(hi),hi,Math.nextUp(hi),Double.MAX_VALUE,Double.MIN_VALUE};
        String[] names={"zero","outsideLo","lo","insideLo","minus5","mid","plus5","insideHi","hi","outsideHi","maxTotal","minTotal"};
        for(int i=0;i<totals.length;i++)row(id+"/"+names[i],t,p,md,d(totals[i]));
    }
    private void run(){
        double[][] fixed={{32.2,80000,100},{32.2,90000,14400},{31.2,85000,14400},
            {33.76136428569751,88658.46148291748,0.6736538314255002},
            {0x1.12b02f4f27b44p+5,0x1.96a7cd3788adep+15,100},
            {0x1.0b3152791035cp+5,0x1.7ff6653dbe918p+16,100},
            {0x1.0ef4fe44f5014p+5,0x1.987c9b1d95856p+16,0x1.d1d0087d32189p-7}};
        for(int i=0;i<fixed.length;i++){var a=fixed[i];around("review"+i,a[0],a[1],a[2]);}
        // Temperatures and p at, and just inside, support endpoints; normal
        // powers span large/small masses including the smallest normal capacity.
        int n=0;
        for(double t:new double[]{0,Double.MIN_VALUE,Math.nextDown(35.0),35})
          for(double p:new double[]{50000,Math.nextUp(50000.0),Math.nextDown(110000.0),110000})
            for(double md:new double[]{Math.scalb(1.0,-1014),Math.scalb(1.0,-1000),1,100,Math.scalb(1.0,1000),Double.MAX_VALUE})
                around("support"+(n++),t,p,md);
        for(double md:new double[]{Double.MIN_VALUE,50*Double.MIN_VALUE,64*Double.MIN_VALUE,65*Double.MIN_VALUE,
                Math.nextDown(Double.MIN_NORMAL),Double.MIN_NORMAL,Math.nextUp(Double.MIN_NORMAL),2*Double.MIN_NORMAL,
                10*Double.MIN_NORMAL,1000*Double.MIN_NORMAL,Double.MAX_VALUE})
          for(double mt:new double[]{0,Double.MIN_VALUE,Math.nextDown(Double.MIN_NORMAL),Double.MIN_NORMAL,
                Math.nextUp(Double.MIN_NORMAL),1,Double.MAX_VALUE})
                row("range"+(n++),15,100000,md,d(mt));
        // Normal explicit positive total but subnormal ratio is not reliable.
        for(double md:new double[]{1,2,100,Double.MAX_VALUE})
          for(double mt:new double[]{Double.MIN_NORMAL,Math.nextUp(Double.MIN_NORMAL),1,Double.MAX_VALUE})
                row("ratio"+(n++),15,100000,md,d(mt));
        // Tag-only known minimum positive input is exactly preserved as a
        // constraint; no modeled total or humidity is created from it.
        var a=new AssumedParcel(Phase.LIQUID_WATER_REFERENCE,d(15),d(100000),d(100),d(Double.MIN_VALUE),u());
        var v=assess(a);
        if(v.status()!=Status.CAPACITY_ONLY_ASSUMED||v.explicitTotal().isPresent()||
                Double.doubleToLongBits(a.taggedVaporKg().orElseThrow())!=Double.doubleToLongBits(Double.MIN_VALUE))
            throw new AssertionError("tag-only must remain exact input/unknown total");
        System.out.printf("PASS_PRECISION_BOUNDARY_RAW\t%d\tTAG_ONLY_EXACT_INPUT_NOT_HUMIDITY%n",count);
    }
    public static void main(String[] args){if(args.length!=0)throw new IllegalArgumentException("no args");new WarmPrecisionBoundaryGate().run();}
}
