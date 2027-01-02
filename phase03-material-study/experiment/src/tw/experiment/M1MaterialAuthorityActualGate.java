package tw.experiment;

import java.nio.file.*;
import java.util.*;
import java.security.MessageDigest;
import tw.core.WorldKey;
import tw.core.HillResearchRule;
import tw.geo.AirReferenceScope;
import tw.geo.TectonicContext;
import tw.geo.MacroGrid4;
import tw.geo.MacroHeight;
import tw.geo.NonVolcanicMacro;
import tw.geo.SedimentBase;
import tw.geo.IsostaticBase;
import tw.geo.CrustBackground;
import tw.geo.PairCrust;
import tw.geo.LateCrust;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/** Read-only provenance audit of actual H0 and independent geological
 * context. No material resolver, rock inventory, soil classifier, resource
 * packet, placement adapter or new source authority. */
public final class M1MaterialAuthorityActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks,invalid,aligned,nonAligned,differ,rows;
    record Site(long seed,Column c,String purpose,boolean inI2){}
    static final List<Site> SITES=List.of(
        new Site(GOLD,new Column(8192,-11264),"gold-strong-anchor",true),
        new Site(GOLD,new Column(8193,-11263),"gold-odd-neighbor",true),
        new Site(42,new Column(-23040,-10752),"42-strong-anchor",true),
        new Site(42,new Column(-23039,-10751),"42-odd-neighbor",true),
        new Site(42,new Column(-9168,-6244),"42-negative",false),
        new Site(42,new Column(7680,-7424),"42-volcano-context",false));
    static final String I2_SHA="a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208";
    static void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static void bad(Runnable f){try{f.run();}catch(IllegalArgumentException expected){invalid++;return;}throw new AssertionError("expected reject");}
    static String n(double x){return Double.toHexString(x);}
    static String y(OptionalDouble x){return x.isPresent()?n(x.getAsDouble()):"NA";}
    static long bits(double x){return Double.doubleToRawLongBits(x);}
    static void finite(double... x){for(double v:x)ck(Double.isFinite(v),"finite actual proxy");}
    static InitialSurfaceH0.Mapping mapping(long seed,boolean style){
        WorldKey k=new WorldKey("09-public-macro-map",seed,"overworld","reference");
        if(style)k=HillResearchRule.candidateWorld(k);
        return new InitialSurfaceH0.Mapping(new VerticalProfile(k,"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
    }
    static String key(long seed,String rules,Column c){return seed+"/"+rules+"/"+c.x()+"/"+c.z();}
    static Map<String,Map<String,String>> fixture(Path file)throws Exception{
        ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))).equals(I2_SHA),"exact I2 oracle identity");
        var all=Files.readAllLines(file);var fields=all.getFirst().split("\t",-1);
        var out=new HashMap<String,Map<String,String>>();
        for(var line:all.subList(1,all.size())){
            var v=line.split("\t",-1);ck(v.length==fields.length,"frozen row schema");
            var m=new HashMap<String,String>();for(int i=0;i<v.length;i++)m.put(fields[i],v[i]);
            var c=new Column(Integer.parseInt(m.get("absoluteX")),Integer.parseInt(m.get("absoluteZ")));
            long seed=Long.parseLong(m.get("seed"));
            if(SITES.stream().anyMatch(s->s.inI2&&s.seed==seed&&s.c.equals(c)))
                ck(out.put(key(seed,m.get("rules"),c),Map.copyOf(m))==null,"unique fixed fixture row");
        }
        ck(out.size()==8,"4 fixed I2 points x2 rules");
        return out;
    }
    static void sameLocation(WorldKey w,Column c,WorldKey actual,TectonicContext.Point p){
        if(!w.equals(actual)||!c.point().equals(p))throw new IllegalArgumentException("foreign actual geometry context");
    }
    static void record(Site site,InitialSurfaceH0.Sample h,MacroHeight.Sample r,Map<String,Map<String,String>> fixtures,StringBuilder out){
        var c=site.c;var rev=h.bed().revision();var p=rev.profile();var w=p.world();
        ck(h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"actual H0, unresolved water");
        ck(h.prior().column().equals(c)&&h.bed().column().equals(c)&&h.water().column().equals(c)&&h.water().revision().equals(rev)&&h.prior().profile().equals(p),"exact genuine sample lineage");
        sameLocation(w,c,r.world(),r.position());
        var gg=r.geometry();var sed=gg.sediment();var base=sed.base();var pair=base.pair();var bg=pair.background();var late=base.lateCrust().orElseThrow();
        sameLocation(w,c,gg.world(),gg.position());sameLocation(w,c,sed.world(),sed.position());sameLocation(w,c,base.world(),base.position());
        sameLocation(w,c,pair.world(),pair.position());sameLocation(w,c,bg.world(),bg.position());sameLocation(w,c,late.world(),late.position());
        ck(late.pair()==pair,"actual same-call geology context chain");
        ck(r.status()==MacroHeight.Status.RESOLVED&&gg.status()==NonVolcanicMacro.Status.RESOLVED&&sed.status()==SedimentBase.Status.RESOLVED&&base.status()==IsostaticBase.Status.RESOLVED&&bg.status()==CrustBackground.Status.RESOLVED&&late.status()==LateCrust.Status.RESOLVED,"actual geometry source resolves");
        ck(pair.status()==PairCrust.Status.RESOLVED||pair.status()==PairCrust.Status.NOT_APPLIED_SINGLE_PLATE,"actual pair stage state");
        var rv=r.values().orElseThrow();var gv=gg.geometry().orElseThrow();var sv=sed.values().orElseThrow();var bv=base.values().orElseThrow();var cv=bg.values().orElseThrow();var lv=late.values().orElseThrow();
        var hp=h.prior();
        ck(hp.source().sourceStage().equals(MacroGrid4.STAGE)&&hp.source().sourceVersion().equals(MacroGrid4.VERSION)&&!r.sourceStage().equals(hp.source().sourceStage()),"distinct actual raw/public source stage");
        var wblocks=discretize(rev,c,h.bed(),h.water()).orElseThrow();
        ck(wblocks.waterBlockCount().isEmpty()&&wblocks.highestWaterBlockY().isEmpty(),"no actual water number");
        double macro=hp.macroY().orElseThrow(),h0=h.bed().solidTopY().orElseThrow();
        finite(macro,h0,rv.macroY(),rv.hotspotRelief(),rv.arcRelief(),rv.coreBaseDelta(),gv.hillRelief(),cv.crustProxy(),lv.crustProxy(),bv.nominalBaseThicknessKmProxy(),bv.nominalDensityProxy(),sv.land(),sv.afterSagY());
        String relation;
        if(hp.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT){
            ck(bits(macro)==bits(rv.macroY()),"exact aligned raw/public actual coordinate proof");
            relation="ALIGNED_HEIGHT_EQUAL_DIAGNOSTIC_ONLY";aligned++;
        }else{
            relation="NONALIGNED_RAW_CONTEXT_NOT_H0_PRIOR";nonAligned++;
            if(bits(macro)!=bits(rv.macroY()))differ++;
        }
        if(site.inI2){
            var f=fixtures.get(key(site.seed,w.rules(),c));ck(f!=null,"fixed actual I2 reference");
            ck(f.get("identity").equals(w.identity())&&f.get("dimension").equals(w.dimension())&&f.get("producerVersion").equals(rev.producerVersion())&&f.get("epoch").equals(Long.toString(rev.epoch()))&&f.get("profileVersion").equals(p.version())&&f.get("macroMode").equals(hp.source().mode().name())&&f.get("macroYHex").equals(n(macro))&&f.get("H0YHex").equals(n(h0)),"fixed prior I2 actual output exact");
        }
        if(site.purpose.endsWith("strong-anchor")){
            ck(gv.hillRelief()==("reference".equals(w.rules())?20:15),"existing B2b actual hill component only");
            String expected=site.seed==GOLD?("reference".equals(w.rules())?"0x1.14f3643935a8bp7":"0x1.0af3643935a8bp7"):("reference".equals(w.rules())?"0x1.a4353d71e3a07p6":"0x1.90353d71e3a07p6");
            ck(n(h0).equals(expected),"real prior strong anchor exact");
        }
        if(site.purpose.equals("42-negative"))ck(n(h0).equals("-0x1.a1fe30c90bb62p5"),"actual prior negative H0 does not decide land/water");
        if(site.purpose.equals("42-volcano-context")){
            double priorCore="reference".equals(w.rules())?-1.152555788:-1.123540830;
            ck(Math.abs(rv.coreBaseDelta()-priorCore)<1e-8&&rv.hotspotRelief()>0,"real independently frozen active volcanic witness");
        }
        // No interpretation of crust fraction, nominal density/thickness,
        // sag or volcanic addend as material. No material receipt/source in
        // the inspected actual core; unavailable is explicitly distinguished
        // from zero, empty layer or a default vanilla block.
        out.append(String.join("\t",site.purpose,Long.toString(site.seed),w.identity(),w.dimension(),w.rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),rev.producerVersion(),Long.toString(rev.epoch()),Integer.toString(c.x()),Integer.toString(c.z()),hp.source().sourceStage(),hp.source().sourceVersion(),hp.source().mode().name(),n(macro),n(h0),Integer.toString(wblocks.firstAirAboveSolidY()),r.sourceStage(),r.sourceVersion(),relation,n(rv.macroY()),bg.sourceStage(),bg.sourceVersion(),Long.toString(bg.frame().winningPlateId()),n(cv.crustProxy()),late.sourceStage(),late.sourceVersion(),n(lv.crustProxy()),base.sourceStage(),base.sourceVersion(),n(bv.nominalBaseThicknessKmProxy()),n(bv.nominalDensityProxy()),sed.sourceStage(),sed.sourceVersion(),n(sv.land()),sv.landSag().isPresent()?n(sv.landSag().orElseThrow().sed()):"NA",n(sv.afterSagY()),n(gv.hillRelief()),n(rv.hotspotRelief()),n(rv.arcRelief()),n(rv.coreBaseDelta()),h.water().state().name(),"NA","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","HOLD_NO_MATERIAL_AUTHORITY")).append('\n');
        rows++;
    }
    static void runSeed(long seed,Map<String,Map<String,String>> fixtures,boolean reverse,StringBuilder out){
        var s=SITES.stream().filter(x->x.seed==seed).toList();var columns=s.stream().map(Site::c).toList();
        var old=mapping(seed,false);var style=mapping(seed,true);
        var h0=AirReferenceScope.sample(old,reverse?columns.reversed():columns);
        var h1=AirReferenceScope.sample(style,reverse?columns.reversed():columns);
        var a=new TectonicContext(old.revision().profile().world());var b=new TectonicContext(style.revision().profile().world());
        try(var x=a.openSession();var z=b.openSession()){
            var m0=new HashMap<Column,MacroHeight.Sample>();var m1=new HashMap<Column,MacroHeight.Sample>();
            for(var c:reverse?columns.reversed():columns){m0.put(c,x.rawMacro(c.point()));m1.put(c,z.rawMacro(c.point()));}
            for(var site:s){
                var c=site.c;
                record(site,h0.sampleAt(c),m0.get(c),fixtures,out);
                record(site,h1.sampleAt(c),m1.get(c),fixtures,out);
                bad(()->sameLocation(old.revision().profile().world(),c,m1.get(c).world(),m1.get(c).position()));
                bad(()->sameLocation(style.revision().profile().world(),c,m0.get(c).world(),m0.get(c).position()));
                var other=columns.getFirst().equals(c)?columns.getLast():columns.getFirst();
                bad(()->sameLocation(old.revision().profile().world(),c,m0.get(other).world(),m0.get(other).position()));
                bad(()->InitialSurfaceH0.generate(style,style.revision(),c,h0.sampleAt(c).prior()));
                bad(()->discretize(old.revision(),c,h0.sampleAt(c).bed(),h1.sampleAt(c).water()));
                ck(h0.sampleAt(c).water().state()==WaterState.UNKNOWN&&h1.sampleAt(c).water().state()==WaterState.UNKNOWN,"raw context does not upgrade actual water");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("order I2-tsv output");
        boolean reverse=args[0].equals("reverse");var f=fixture(Path.of(args[1]));
        var out=new StringBuilder("site\tseed\tidentity\tdimension\trules\tprofile\tminY\tmaxYExclusive\tseaReferenceY\tproducerVersion\tepoch\tx\tz\tpublicMacroStage\tpublicMacroVersion\tpublicMacroMode\tpublicMacroYHex\tH0YHex\tfirstFreeSolidBoundary\trawStage\trawVersion\trawContextRelation\trawMacroYHex\tcrustStage\tcrustVersion\tplateIdProxy\tcrustProxyHex\tlateStage\tlateVersion\tlateCrustProxyHex\tisostaticStage\tisostaticVersion\tnominalThicknessKmProxyHex\tnominalDensityProxyHex\tsedimentStage\tsedimentVersion\tlandProxyHex\tsedimentSagShapeProxyHex\tafterSagYHex\thillReliefHex\thotspotReliefHex\tarcReliefHex\tcoreDeltaHex\tactualWater\twaterHead\tactualRock\tactualSoil\tactualStrata\tactualActiveStock\tactualOre\tactualMaterialId\tactualBiome\tactualColor\tpublication\n");
        runSeed(GOLD,f,reverse,out);runSeed(42,f,reverse,out);
        ck(rows==12&&aligned+nonAligned==12&&nonAligned>=4&&differ>=1,"fixed actual raw/public nonaligned counterexample");
        Files.writeString(Path.of(args[2]),out);
        System.out.println("PASS M1 actualOwnerColumns="+rows+" aligned="+aligned+" nonaligned="+nonAligned+" rawPublicDifferent="+differ+" checks="+checks+" invalid="+invalid+" MATERIAL_UNKNOWN HOLD_NO_MATERIAL_AUTHORITY");
    }
}
