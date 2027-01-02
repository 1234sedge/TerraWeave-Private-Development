package tw.core;

/** Closed, immutable B2b research rule, not a supported product style or
 * proof of a saved world's provenance. The full WorldKey remains the owner.
 * No string parameters, implicit latest version, global mutable config or
 * additional noise stream. Unknown identifiers in this reserved family fail
 * at WorldKey construction, before any geographical cache can observe them. */
public final class HillResearchRule {
    private HillResearchRule(){}
    public static final String PREFIX="tw-style-b2b:";
    public static final String CANONICAL="stage=TW-STYLE-001-B2b\nschema=1\nmode=RESEARCH_ONLY\nhillReliefScale=0x1.8p-1\nsource=fluxdetail-macro-nonvolcanic-v1\n";
    public static final String DIGEST="15a03b0977671cabc6e2a11d5c872c0d6fb53473367c3f5807243548ad274e7c";
    public static final String RULES=PREFIX+DIGEST;
    static void validate(String rules){
        if(rules.startsWith(PREFIX)&&!RULES.equals(rules))
            throw new IllegalArgumentException("unknown B2b research rule");
    }
    public static double scaleFor(WorldKey world){
        if(world==null)throw new IllegalArgumentException("missing research world");
        return RULES.equals(world.rules())?0.75:1.0;
    }
    /** Explicit isolated new owner with unchanged seed/dimension/identity,
     * not a mutation of a legacy world or its persistent metadata. */
    public static WorldKey candidateWorld(WorldKey legacy){
        if(legacy==null||!"reference".equals(legacy.rules()))
            throw new IllegalArgumentException("B2b requires explicit reference rule");
        return new WorldKey(legacy.identity(),legacy.seed(),legacy.dimension(),RULES);
    }
}
