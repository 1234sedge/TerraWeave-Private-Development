package tw.climate;
import java.util.*;
import java.math.BigDecimal;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import static tw.geo.AirReferenceScope.*;
/** Separate verification-only probe. No locked Java source/class is modified. */
public final class DrySubnormalHeightProbe {
    private static final WorldKey W=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final RootKey K=new RootKey(W,42,-19);
    private static String h(double d){return Double.toHexString(d);}
    private static String h(OptionalDouble d){return d.isPresent()?h(d.orElseThrow()):"NA";}
    private static void run(int shift,double scale){
        var m=new InitialSurfaceH0.Mapping(new VerticalProfile(W,"S1a-test-overworld-v1",-64+shift,320+shift,63+shift),0,160,64,304+shift);
        var all=new HashSet<>(wideColumns(K));all.addAll(patchColumns(K));
        var cols=all.stream().sorted(Comparator.comparingInt(Column::z).thenComparingInt(Column::x)).toList();
        var owner=AirReferenceScope.sample(m,cols);
        var proof=owner.marine(K,289);
        if(proof.isEmpty()||!proof.orElseThrow().complete()||proof.orElseThrow().result().visited()!=289)throw new AssertionError("real 289 column root proof");
        var s=new Scenario("dry-tool-genuine-subnormal-v1",scale,Double.MIN_NORMAL);
        var r=owner.reference(owner.revision(),K.column(),proof,s);
        double head=r.conditionalSurfaceY().orElseThrow(), y=r.conditionalAirSampleY().orElseThrow();
        double rounded=(y-head)*scale;
        var exact=new BigDecimal(y).subtract(new BigDecimal(head)).multiply(new BigDecimal(scale));
        var result=ConditionalDryReferenceAtmosphere.evaluate(owner,m.revision(),K.column(),s,r);
        if(!(exact.signum()>0&&exact.compareTo(new BigDecimal(Double.MIN_NORMAL))<0&&rounded>0&&rounded<Double.MIN_NORMAL
                &&r.status()==Status.CONDITIONAL_MARINE_HEAD&&r.source()==owner.sampleAt(K.column())
                &&result.reference()==r&&result.status()==ConditionalDryReferenceAtmosphere.Status.NUMERIC_UNREPRESENTABLE
                &&result.representedHeightM().isEmpty()&&result.referenceTemperatureK().isEmpty()&&result.referencePressurePa().isEmpty()
                &&r.actualWaterState()==WaterState.UNKNOWN&&r.actualWaterHeadY().isEmpty()&&r.actualAirSurfaceY().isEmpty()&&r.actualAirSampleY().isEmpty()))
            throw new AssertionError("real exact-positive subnormal input must have empty conditional thermodynamics "+shift);
        var rev=r.revision();var p=rev.profile();
        System.out.printf("CONTROL\ttool-subnormal-head-%d\t%s\t%d\t%s\t%s\t%s\t%s\t%d\t%d\t%d\t%d\t%d\t%d\tAUTHENTIC_ROOT_CENTER\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN%n",
            (int)head,W.identity(),W.seed(),W.dimension(),W.rules(),p.version(),rev.producerVersion(),rev.epoch(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY(),r.column().x(),r.column().z(),s.version(),h(s.metersPerWorldBlock()),h(s.offsetMeters()),K.ix()+":"+K.iz(),
            h(r.conditionalSurfaceY()),h(r.conditionalAirSampleY()),r.status(),result.modelVersion(),result.status(),h(result.representedHeightM()),h(result.referenceTemperatureK()),h(result.referencePressurePa()));
        System.err.printf("TRUE_SUBNORMAL_CONTROL\thead=%d\trounded=%s\texact=%s\tminimumNormal=%s\t289_PROOF\tALL_OPTIONAL_EMPTY%n",(int)head,h(rounded),exact.toEngineeringString(),h(Double.MIN_NORMAL));
    }
    public static void main(String[] args){
        run(0,Double.valueOf("0x1.89ad4c2ca8e32p-1018"));
        run(-104,Double.valueOf("0x1.732e98ae78027p-1016"));
        run(4096,Double.valueOf("0x1.b55810d00645p-1017"));
    }
}
