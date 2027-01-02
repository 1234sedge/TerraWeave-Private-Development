package tw.style.experiment;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import tw.core.WorldKey;
import tw.geo.MacroGrid4;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/** STYLE-001 B1 research-only configuration/identity test. No world loader,
 * production style, dynamic geographic mask, extra generator or runtime
 * registry mutation. Product catalog is PLAN only. Test definitions are
 * deliberately separate and do not stand for actual geographic styles. */
public final class StyleConfigExperiment {
    private StyleConfigExperiment(){}
    public enum Availability { PLAN }
    public record CatalogEntry(String id,int revision,String label,Availability availability){}
    public enum LegacyDisposition { LEGACY_VERIFIED_RESEARCH, HOLD_UNKNOWN_LEGACY }
    public static final String WESTERN="terraweave:western_europe_natural";
    private static final int MAX_TEXT=4096,MAX_LINES=24;
    private static final String FORMAT="STYLE/1",MODE="MIXED_INSPIRED",ALGORITHM="b1-constant-test-eligibility-half-budget-v1";
    private static final List<CatalogEntry> PLAN=List.of(
            plan(WESTERN,"Western Europe Natural"),
            plan("terraweave:british_lake_district","英国湖区 British Lake District"),
            plan("terraweave:swiss_bernese_oberland","瑞士伯尔尼高地 Swiss Bernese Oberland"),
            plan("terraweave:bavarian_mountains","巴伐利亚山地 Bavarian Mountains"),
            plan("terraweave:scottish_highlands","苏格兰高地 Scottish Highlands"),
            plan("terraweave:norwegian_fjords","挪威峡湾 Norwegian Fjords"),
            plan("terraweave:tuscany","托斯卡纳丘陵 Tuscany"),
            plan("terraweave:hokkaido","日本北海道 Hokkaido"),
            plan("terraweave:kamikochi","日本上高地 Kamikochi"),
            plan("terraweave:yunnan_plateau","云南高原 Yunnan Plateau"),
            plan("terraweave:taiwan_central_range","台湾中央山脉 Taiwan Central Range"),
            plan("terraweave:canadian_rockies","加拿大落基山脉 Canadian Rockies"),
            plan("terraweave:yosemite","优胜美地 Yosemite"),
            plan("terraweave:patagonia","巴塔哥尼亚 Patagonia"),
            plan("terraweave:appalachians","阿巴拉契亚 Appalachians"),
            plan("terraweave:new_zealand_south_island","新西兰南岛 New Zealand South Island"),
            plan("terraweave:new_zealand_fjord_rainforest","新西兰峡湾雨林 New Zealand Fjord Rainforest"));
    // IDs are only provisional PLAN labels for future review; a PLAN ID is
    // never recognized as a usable style. Version 1 here labels the plan,
    // not approved model parameters.
    private static CatalogEntry plan(String id,String label){return new CatalogEntry(id,1,label,Availability.PLAN);}
    public static List<CatalogEntry> catalog(){return PLAN;}
    public record MappingParams(double identityThroughMacroY,double transitionWidthY,double upperCandidateY){}
    private record Definition(String id,int revision,int upper){
        String content(){return "id="+id+"\nrevision="+revision+"\nidentity="+Double.toHexString(160.0)+"\nwidth="+Double.toHexString(64.0)+"\nupper="+Double.toHexString((double)upper)+"\n";}
        String sha(){return digest(content());}
    }
    // Isolated mathematical fixtures, not part of product catalog.
    private static final Map<String,Definition> TEST=Map.of(
            "test:legacy_h0",new Definition("test:legacy_h0",1,304),
            "test:diagnostic_h0",new Definition("test:diagnostic_h0",1,280),
            "test:alternate_h0",new Definition("test:alternate_h0",1,292));
    private record Ref(String id,int revision){}
    private record Inspiration(Ref ref,int strengthPermille){}
    private record Request(Ref primary,List<Inspiration> inspirations){}
    private static void require(boolean b,String what){if(!b)throw new IllegalArgumentException(what);}
    private static String digest(String s){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException unavailable){throw new IllegalStateException(unavailable);}
    }
    private static final String ID="[a-z][a-z0-9_]{0,31}:[a-z][a-z0-9_]{0,63}";
    private static Ref ref(String s){
        require(s.matches(ID+"@[1-9][0-9]{0,8}"),"invalid style id/revision");
        int at=s.indexOf('@');return new Ref(s.substring(0,at),Integer.parseInt(s.substring(at+1)));
    }
    /** Dedicated bounded B1 text grammar, not a production JSON parser.
     * ASCII LF only, exact header/mode/primary fields, then zero+ inspirations.
     * Fixed key order; inspiration order is free; duplicate IDs are forbidden
     * including across primary/optional or versions/zero. */
    private static Request parse(String text){
        require(text!=null&&text.length()<=MAX_TEXT&&text.endsWith("\n"),"missing/over-budget config or final LF");
        for(int k=0;k<text.length();k++){char c=text.charAt(k);require(c=='\n'||c>=32&&c<=126,"non-ASCII or illegal config character");}
        String[] lines=text.substring(0,text.length()-1).split("\n",-1);
        require(lines.length>=3&&lines.length<=MAX_LINES&&lines[0].equals(FORMAT)&&lines[1].equals("mode="+MODE)
                &&lines[2].startsWith("primary="),"invalid config schema/mode/primary");
        Ref primary=ref(lines[2].substring("primary=".length()));
        var seen=new HashSet<String>();seen.add(primary.id());
        var opts=new ArrayList<Inspiration>();
        for(int k=3;k<lines.length;k++){
            String line=lines[k];require(line.startsWith("inspiration="),"unknown/duplicate config field");
            String value=line.substring("inspiration=".length());
            int cut=value.lastIndexOf(':');require(cut>=0,"missing inspiration intensity");
            Ref r=ref(value.substring(0,cut));String n=value.substring(cut+1);
            require(n.matches("0|[1-9][0-9]{0,3}"),"invalid canonical permille");
            int strength=Integer.parseInt(n);require(strength<=1000,"permille outside [0,1000]");
            require(seen.add(r.id()),"duplicate style id");
            opts.add(new Inspiration(r,strength));
        }
        return new Request(primary,List.copyOf(opts));
    }
    private static Definition find(Ref ref,boolean test){
        if(PLAN.stream().anyMatch(p->p.id().equals(ref.id())))throw new IllegalArgumentException("PLAN style unavailable: "+ref.id());
        Definition d=TEST.get(ref.id());
        if(d!=null&&!test)throw new IllegalArgumentException("TEST-ONLY definition forbidden in product");
        require(d!=null&&d.revision()==ref.revision(),"unknown style id/revision: "+ref.id());
        return d;
    }
    /** Product entry has no usable definition in B1. It cannot return
     * a test fixture, choose a default, or silently drop unknown options. */
    public static Effective resolveProduct(String text){return resolve(parse(text),false);}
    public static Effective resolveTest(String text){return resolve(parse(text),true);}
    public static final class Effective {
        private final MappingParams mappingParams;private final String canonical,digest;
        private Effective(MappingParams params,String canonical){mappingParams=params;this.canonical=canonical;digest=StyleConfigExperiment.digest(canonical);}
        public MappingParams mappingParams(){return mappingParams;}
        public String canonical(){return canonical;}
        public String digest(){return digest;}
        public String rules(){return "style-b1-test-v1@"+digest;}
        /** Explicit separate owner. Old native receipts are not valid for it. */
        public VerticalProfile bindProfile(VerticalProfile legacy){
            requireLegacyProfile(legacy);var w=legacy.world();
            return new VerticalProfile(new WorldKey(w.identity(),w.seed(),w.dimension(),rules()),legacy.version(),
                    legacy.minBlockY(),legacy.maxBlockYExclusive(),legacy.seaSurfaceY());
        }
        public InitialSurfaceH0.Mapping mapping(VerticalProfile legacy){
            return make(bindProfile(legacy));
        }
        /** Same-owner sensitivity diagnosis, not styled world installation. */
        public InitialSurfaceH0.Mapping diagnosticMapping(VerticalProfile legacy){
            requireLegacyProfile(legacy);return make(legacy);
        }
        private InitialSurfaceH0.Mapping make(VerticalProfile p){
            return new InitialSurfaceH0.Mapping(p,0,mappingParams.identityThroughMacroY(),mappingParams.transitionWidthY(),mappingParams.upperCandidateY());
        }
    }
    private static Effective resolve(Request q,boolean test){
        var primary=find(q.primary(),test);
        // All IDs/revisions validated before the relative strength zero is
        // dropped; unsupported future styles cannot bypass registry checks.
        for(var a:q.inspirations())find(a.ref(),test);
        require(test,"no supported product style");
        var active=q.inspirations().stream().filter(a->a.strengthPermille()>0)
                .sorted(Comparator.comparing(a->a.ref().id())).toList();
        // Constant suitability = 1 is a test-only fixture. Half is a
        // mathematical primary-dominance bound, not a physical calibration.
        long sum=0,weightedDelta=0;
        for(var a:active){sum+=a.strengthPermille();weightedDelta+=(long)a.strengthPermille()*(find(a.ref(),true).upper()-primary.upper());}
        long divisor=2*Math.max(1000,sum);
        double upper=(primary.upper()*divisor+weightedDelta)/(double)divisor;
        var p=new MappingParams(160,64,upper);
        var canon=new StringBuilder(FORMAT+"\nmode="+MODE+"\nnamespace=TEST_ONLY\nalgorithm="+ALGORITHM+"\n");
        canon.append("primary=").append(primary.id()).append('@').append(primary.revision()).append(':').append(primary.sha()).append('\n');
        for(var a:active){var d=find(a.ref(),true);canon.append("inspiration=").append(d.id()).append('@').append(d.revision()).append(':')
                .append(a.strengthPermille()).append(':').append(d.sha()).append('\n');}
        canon.append("effective.identity=").append(Double.toHexString(p.identityThroughMacroY())).append('\n')
             .append("effective.width=").append(Double.toHexString(p.transitionWidthY())).append('\n')
             .append("effective.upper=").append(Double.toHexString(p.upperCandidateY())).append('\n')
             .append("mapping.version=").append(InitialSurfaceH0.VERSION).append('\n')
             .append("macro.version=").append(MacroGrid4.VERSION).append('\n')
             .append("datum=-64,320,63\nepoch=0\n");
        // Validate the effective Mapping using the existing contract before
        // issuance, not by inventing a second arithmetic range checker.
        var e=new Effective(p,canon.toString());
        e.diagnosticMapping(legacyProfile(6542668978087074185L));
        return e;
    }
    public static VerticalProfile legacyProfile(long seed){
        require(seed==6542668978087074185L||seed==42L,"unapproved research seed");
        return new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),
                "S1a-test-overworld-v1",-64,320,63);
    }
    private static void requireLegacyProfile(VerticalProfile p){
        require(p!=null&&p.equals(legacyProfile(p.world().seed())),"foreign legacy research profile");
    }
    public static InitialSurfaceH0.Mapping legacyMapping(VerticalProfile p){
        requireLegacyProfile(p);return new InitialSurfaceH0.Mapping(p,0,160,64,304);
    }
    public static final class LegacyProof{
        private final VerticalProfile profile;
        private LegacyProof(VerticalProfile p){profile=p;}
        public VerticalProfile profile(){return profile;}
    }
    /** One real pinned research anchor per approved seed. Only a previously
     * generated authentic macro sample matching the frozen raw oracle can
     * establish this finite legacy research proof. Never a Minecraft save
     * preflight, nor mere caller claim. */
    public static LegacyProof verifyLegacy(VerticalProfile p,InitialSurfaceH0.Mapping m,MacroPrior witness){
        requireLegacyProfile(p);
        require(m!=null&&m.revision().equals(legacyMapping(p).revision()),"different legacy mapping");
        boolean gold=p.world().seed()==6542668978087074185L;
        Column at=gold?new Column(20480,-8192):new Column(12288,-10752);
        double frozen=gold?0x1.7886fa7786e15p8:0x1.5227156c0cb25p8;
        require(witness!=null&&witness.profile().equals(p)&&witness.column().equals(at)&&
                witness.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT&&witness.macroY().isPresent()&&
                Double.doubleToRawLongBits(witness.macroY().orElseThrow())==Double.doubleToRawLongBits(frozen),"missing/foreign frozen legacy witness");
        return new LegacyProof(p);
    }
    public static LegacyDisposition legacyDisposition(VerticalProfile p,Optional<LegacyProof> proof){
        require(proof!=null,"missing legacy proof optional");
        return proof.isPresent()&&p!=null&&proof.orElseThrow().profile.equals(p)?
                LegacyDisposition.LEGACY_VERIFIED_RESEARCH:LegacyDisposition.HOLD_UNKNOWN_LEGACY;
    }
}
