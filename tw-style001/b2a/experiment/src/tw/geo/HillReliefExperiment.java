package tw.geo;

import java.util.HexFormat;
import java.util.Optional;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import tw.core.WorldKey;

/** One finite conditional experiment on the original non-volcanic center composition.
 * No replacement MacroHeight.Sample, public grid, climate receipt, H0 or game surface.
 * The fixed source WorldKey remains the legacy owner; the digest identifies only this
 * experiment, not a new generation rule or a supported Western Europe product style. */
public final class HillReliefExperiment {
    private HillReliefExperiment(){}
    public static final String PARENT="3e3a3334a8787d96d66f83b152ed526c5adbe6b1";
    public static final String VERSION="b2a-hill-relief-center-v1";
    public enum Status { CONDITIONAL_CENTER_DIAGNOSTIC, UNKNOWN_SOURCE }
    public static Scope bind(WorldKey sourceWorld,double factor){
        if(sourceWorld==null||!sourceWorld.identity().equals("09-public-macro-map")
                ||!sourceWorld.dimension().equals("overworld")||!sourceWorld.rules().equals("reference")
                ||(sourceWorld.seed()!=6542668978087074185L&&sourceWorld.seed()!=42L))
            throw new IllegalArgumentException("unsupported source world");
        if(factor!=1.0&&factor!=0.75)throw new IllegalArgumentException("unsupported hill experiment factor");
        return new Scope(sourceWorld,factor);
    }
    public static final class Scope {
        private final WorldKey sourceWorld;
        private final double factor;
        private final String canonical,digest;
        private Scope(WorldKey world,double factor){
            this.sourceWorld=world;this.factor=factor;
            canonical="HILL_RELIEF_EXPERIMENT/1\nparent="+PARENT+"\nversion="+VERSION
                    +"\nsource="+NonVolcanicMacro.VERSION+"\nsource.raw="+MacroHeight.VERSION
                    +"\noperation=NONVOLCANIC_CENTER_RECOMPOSE\nhotspot=0x0.0p0\narc=0x0.0p0\nhill.factor="
                    +Double.toHexString(factor)+"\n";
            try{digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8)));}
            catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
        }
        public WorldKey sourceWorld(){return sourceWorld;}
        public double factor(){return factor;}
        public String canonical(){return canonical;}
        public String digest(){return digest;}
        /** The actual source receipt is issued only by TectonicContext; no caller-supplied
         * geometry, coordinate, cap or elevation is accepted. Scope is immutable. */
        public Result compare(MacroHeight.Sample source){
            if(source==null||!sourceWorld.equals(source.world())
                    ||!MacroHeight.STAGE.equals(source.sourceStage())||!MacroHeight.VERSION.equals(source.sourceVersion())
                    ||!NonVolcanicMacro.STAGE.equals(source.geometry().sourceStage())
                    ||!NonVolcanicMacro.VERSION.equals(source.geometry().sourceVersion())
                    ||!sourceWorld.equals(source.geometry().world())
                    ||!source.position().equals(source.geometry().position()))
                throw new IllegalArgumentException("incompatible source receipt");
            var geom=source.geometry().geometry();
            var center=source.geometry().centerBase();
            if(source.status()!=MacroHeight.Status.RESOLVED||geom.isEmpty()||center.isEmpty()||source.values().isEmpty())
                return new Result(source,factor,digest,Status.UNKNOWN_SOURCE,Optional.empty(),Optional.empty());
            var p=source.position();
            double x=TectonicContext.modelCoordinate(p.worldX()),z=TectonicContext.modelCoordinate(p.worldZ());
            var g=geom.orElseThrow();
            var baseline=NonVolcanicMacro.compose(sourceWorld.seed(),x,z,g,0.0,0.0);
            if(!baseline.equals(center.orElseThrow()))throw new IllegalStateException("source center mismatch");
            var candidate=NonVolcanicMacro.compose(sourceWorld.seed(),x,z,g,0.0,0.0,factor);
            if(!finite(baseline)||!finite(candidate))throw new IllegalStateException("nonfinite center composition");
            return new Result(source,factor,digest,Status.CONDITIONAL_CENTER_DIAGNOSTIC,Optional.of(baseline),Optional.of(candidate));
        }
    }
    private static boolean finite(NonVolcanicMacro.Components c){
        return Double.isFinite(c.base())&&Double.isFinite(c.tect())&&Double.isFinite(c.detail())
                &&Double.isFinite(c.coastGate())&&Double.isFinite(c.coastRelief())
                &&Double.isFinite(c.uncappedY())&&Double.isFinite(c.queryWithoutVisibleVolcanoY());
    }
    public static final class Result{
        private final MacroHeight.Sample source;
        private final double factor;private final String digest;private final Status status;
        private final Optional<NonVolcanicMacro.Components> baseline,candidate;
        private Result(MacroHeight.Sample source,double factor,String digest,Status status,
                       Optional<NonVolcanicMacro.Components> baseline,Optional<NonVolcanicMacro.Components> candidate){
            this.source=source;this.factor=factor;this.digest=digest;this.status=status;this.baseline=baseline;this.candidate=candidate;
        }
        public MacroHeight.Sample source(){return source;}
        public double factor(){return factor;}
        public String digest(){return digest;}
        public Status status(){return status;}
        public Optional<NonVolcanicMacro.Components> baseline(){return baseline;}
        public Optional<NonVolcanicMacro.Components> candidate(){return candidate;}
    }
}
