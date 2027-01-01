package tw.audit;
import java.util.*;
import java.math.BigDecimal;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.climate.ConditionalDryReferenceAtmosphere;
import static tw.geo.MarinePotential.*;
import static tw.surface.SurfaceContract.*;
import static tw.geo.AirReferenceScope.*;
public final class AdjacentNormalBoundary {
    static final WorldKey W=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    static final RootKey K=new RootKey(W,42,-19);
    static String h(double x){return Double.toHexString(x);}
    static String h(OptionalDouble x){return x.isPresent()?h(x.getAsDouble()):"NA";}
    static void emit(String name,Reference r,ConditionalDryReferenceAtmosphere.Result a){
        var rev=r.revision();var p=rev.profile();var w=p.world();
        System.out.printf("CONTROL\t%s\t%s\t%d\t%s\t%s\t%s\t%s\t%d\t%d\t%d\t%d\t%d\t%d\tAUTHENTIC_ROOT_CENTER\t%s\t%s\t%s\t42:-19\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN%n",
            name,w.identity(),w.seed(),w.dimension(),w.rules(),p.version(),rev.producerVersion(),rev.epoch(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY(),
            r.column().x(),r.column().z(),r.scenario().version(),h(r.scenario().metersPerWorldBlock()),h(r.scenario().offsetMeters()),h(r.conditionalSurfaceY()),h(r.conditionalAirSampleY()),
            r.status(),a.modelVersion(),a.status(),h(a.representedHeightM()),h(a.referenceTemperatureK()),h(a.referencePressurePa()));
    }
    static void run(int shift,int e){
        var m=new InitialSurfaceH0.Mapping(new VerticalProfile(W,"S1a-test-overworld-v1",-64+shift,320+shift,63+shift),0,160,64,304+shift);
        var cs=new HashSet<>(wideColumns(K));cs.addAll(patchColumns(K));
        var owner=AirReferenceScope.sample(m,cs.stream().sorted(Comparator.comparingInt(Column::z).thenComparingInt(Column::x)).toList());
        var proof=owner.marine(K,289);
        if(!proof.orElseThrow().complete())throw new AssertionError("true proof");
        double normalScale=Math.scalb(Double.MIN_NORMAL,e),downScale=Math.nextDown(Math.nextDown(normalScale));
        int head=m.revision().profile().seaSurfaceY();
        for(boolean normal:new boolean[]{false,true}){
            double scale=normal?normalScale:downScale;
            var scene=new Scenario("independent-adjacent-normal-v1",scale,Double.MIN_NORMAL);
            var r=owner.reference(m.revision(),K.column(),proof,scene);
            var a=ConditionalDryReferenceAtmosphere.evaluate(owner,m.revision(),K.column(),scene,r);
            double y=r.conditionalAirSampleY().orElseThrow(),z=(y-head)*scale;
            var exact=new BigDecimal(y).subtract(BigDecimal.valueOf(head)).multiply(new BigDecimal(scale));
            if(z!=(normal?Double.MIN_NORMAL:Math.nextDown(Double.MIN_NORMAL))||a.reference()!=r||a.status()!=ConditionalDryReferenceAtmosphere.Status.NUMERIC_UNREPRESENTABLE
                ||a.representedHeightM().isPresent()!=normal||a.referenceTemperatureK().isPresent()||a.referencePressurePa().isPresent())
                throw new AssertionError("actual near normal boundary contract");
            emit("adjacent-"+head+"-"+(normal?"normal":"subnormal"),r,a);
            System.err.printf("TRUE_ADJACENT\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",head,e,normal,h(scale),h(y),h(z),h(a.representedHeightM()));
        }
    }
    public static void main(String[] args){run(0,1);run(-104,2);run(4096,3);}
}
