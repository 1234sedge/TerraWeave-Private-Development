package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/**
 * S2b2c fixed 5 existing and separately selected 9 coarse seed42 real anchors. Test-only geology provenance,
 * no marine reservoir authority, classification threshold, water source,
 * connectivity solver or production change. Use actual MacroGrid4 public
 * prior, H0 and independent aligned raw same-source geology.
 */
public final class MarineBasinGeologyProbe {
    private static final WorldKey WORLD=new WorldKey("09-public-macro-map",42L,"overworld","reference");
    private static final VerticalProfile PROFILE=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(PROFILE,0,160,64,304);
    private record Anchor(String role,Column column,OptionalDouble priorObservedH0){
        private Anchor(String role,Column column,double priorObservedH0){
            this(role,column,OptionalDouble.of(priorObservedH0));
        }
    }
    private static final List<Anchor> ANCHORS=List.of(
        new Anchor("DEEP_CANDIDATE_BOUNDARY",new Column(-9168,-6244),-0x1.a1fe30c90bb62p5),
        new Anchor("DEEP_CANDIDATE_INTERIOR",new Column(-9236,-6198),-0x1.5c773947bdae6p3),
        new Anchor("BELOW_DATUM_NEAR_SHORE_PROXY",new Column(-9280,-6174),0x1.f7fa22aceacfbp5),
        new Anchor("ABOVE_DATUM_NEAR_SHORE_PROXY",new Column(-9266,-6168),0x1.f84778f1e5527p5),
        new Anchor("INLAND_BASIN_CONTROL",new Column(-9296,-6116),0x1.074e79eb4e13p7));
    // Pre-registered 1024-model source centers (512 world spacing). No
    // numeric prior observation or physical shared-face claim exists here.
    private static List<Anchor> coarseAnchors(){
        var out=new ArrayList<Anchor>(9);
        for(int z:new int[]{-6912,-6400,-5888})
            for(int x:new int[]{-9472,-8960,-8448})
                out.add(new Anchor("COARSE_GEOLOGY_CANDIDATE_ONLY",new Column(x,z),OptionalDouble.empty()));
        return List.copyOf(out);
    }
    private static int checks;
    private static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    private static String hex(double v){return Double.toHexString(v);}
    private static void bit(double a,double b,String why){
        ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),why+" "+hex(a)+" vs "+hex(b));
    }
    private static void bad(Runnable work,String why){
        try {work.run();}catch(IllegalArgumentException expected){checks++;return;}
        throw new AssertionError("invalid accepted: "+why);
    }
    private static String od(OptionalDouble d){return d.isPresent()?hex(d.getAsDouble()):"UNKNOWN";}
    private static String source(Optional<TectonicContext.ContinentalSource> s){
        return s.map(v->v.gridX()+":"+v.gridZ()).orElse("NONE_IN_THIS_QUERY");
    }
    private static void field(Anchor a,String stage,String key,double value){
        ck(Double.isFinite(value),"nonfinite raw geology evidence "+key);
        System.out.printf("FIELD\t%s\t%d\t%d\t%s\t%s\t%s%n",a.role,a.column.x(),a.column.z(),stage,key,hex(value));
    }
    private static void text(Anchor a,String stage,String key,Object value){
        System.out.printf("FIELD\t%s\t%d\t%d\t%s\t%s\t%s%n",a.role,a.column.x(),a.column.z(),stage,key,value);
    }
    // This is a diagnostic join, not a source receipt mint. Compile-time
    // distinction between the H0 public prior and raw geology remains.
    private static void join(CandidateRevision expected,MacroPrior prior,InitialSurfaceH0.Sample h,MacroHeight.Sample raw){
        if(expected==null||prior==null||h==null||raw==null
                ||!expected.profile().equals(prior.profile())||!expected.equals(h.bed().revision())
                ||!expected.equals(h.water().revision())||!prior.equals(h.prior())||!prior.column().equals(h.bed().column())
                ||!prior.column().equals(h.water().column())||!expected.profile().world().equals(raw.world())
                ||!prior.column().point().equals(raw.position())
                ||!MacroHeight.STAGE.equals(raw.sourceStage())||!MacroHeight.VERSION.equals(raw.sourceVersion())
                ||prior.source().mode()!=MacroGrid4.Mode.ALIGNED_EXACT)
            throw new IllegalArgumentException("foreign coordinate/world/revision/stage or nonaligned interpolation");
        ck(h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&h.water().state()==WaterState.UNKNOWN
            &&raw.status()==MacroHeight.Status.RESOLVED,"actual source/initial candidate known, water still unknown");
        bit(prior.macroY().orElseThrow(),raw.values().orElseThrow().macroY(),"aligned public prior vs same-location raw macro");
    }
    private static void same(Anchor a,WorldKey w,TectonicContext.Point p,String label){
        ck(WORLD.equals(w)&&a.column.point().equals(p),"actual same-coordinate "+label);
    }
    private static void ledger(Anchor a,MacroPrior prior,InitialSurfaceH0.Sample h,MacroHeight.Sample raw){
        join(MAP.revision(),prior,h,raw);
        if(a.priorObservedH0().isPresent()){
            bit(prior.macroY().orElseThrow(),a.priorObservedH0().getAsDouble(),"previous exact real anchor raw");
            bit(h.bed().solidTopY().orElseThrow(),a.priorObservedH0().getAsDouble(),"previous exact real H0 anchor");
        }else{
            // A novel real anchor has no historic value. The typed join above
            // still requires real same-location public prior and raw macro.
            ck(h.bed().solidTopY().isPresent()&&h.bed().solidTopY().getAsDouble()>PROFILE.minBlockY(),
                "coarse observed entity top, not no-solid or missing bed");
        }
        var m=raw.values().orElseThrow();var gSample=raw.geometry();var g=gSample.geometry().orElseThrow();
        var source=gSample.source();var sed=source.sediment();var sv=sed.values().orElseThrow();
        var base=sed.base();var b=base.values().orElseThrow();
        var st=source.pair().structure();var sag=st.sag();var p=sag.base();
        var pair=p.supportedPair().pair();var bg=pair.background();var bv=bg.values().orElseThrow();
        var late=base.lateCrust().orElseThrow();var lv=late.values().orElseThrow();
        var ocean=p.supportedPair().oceanSupport().orElseThrow();var bs=p.baseSupport().orElseThrow();
        var age=p.oceanAge().orElseThrow();var sut=p.suture().orElseThrow();
        var morph=sag.morphology().orElseThrow();var struct=st.structure().orElseThrow();
        var relief=source.pair().relief().orElseThrow();var lip=source.lip().orElseThrow();
        ck(source.sediment()==gSample.sediment()&&base.baseSource()==p&&base.pair()==pair
            &&late.pair()==pair&&pair.background()==bg,"same-call shared upstream geology objects");
        same(a,gSample.world(),gSample.position(),NonVolcanicMacro.STAGE);
        same(a,sed.world(),sed.position(),SedimentBase.STAGE);
        same(a,base.world(),base.position(),IsostaticBase.STAGE);
        same(a,pair.world(),pair.position(),PairCrust.STAGE);
        same(a,late.world(),late.position(),LateCrust.STAGE);
        same(a,bg.world(),bg.position(),CrustBackground.STAGE);
        ck(gSample.status()==NonVolcanicMacro.Status.RESOLVED&&sed.status()==SedimentBase.Status.RESOLVED
            &&base.status()==IsostaticBase.Status.RESOLVED&&late.status()==LateCrust.Status.RESOLVED
            &&bg.status()==CrustBackground.Status.RESOLVED,"complete actual geological chain");
        ck(pair.status()==PairCrust.Status.RESOLVED||pair.status()==PairCrust.Status.NOT_APPLIED_SINGLE_PLATE,
            "actual pair either resolved or explicitly no applicable pair, not unknown");
        // Exact source-accounting checks, not independent physical models.
        bit(b.prepairCrustProxy(),bv.crustProxy(),"base uses drifted prepair crust");
        bit(b.blendedOceanAgeProxy(),age.ageProxy(),"base uses shared blended age proxy");
        bit(((IsostaticBase.RHO_MANTLE-b.nominalDensityProxy())/IsostaticBase.RHO_MANTLE)
                *b.nominalBaseThicknessKmProxy(),b.nominalBuoyancyKmProxy(),"nominal base buoyancy identity");
        bit(IsostaticBase.airyElevation(b.nominalBuoyancyKmProxy(),b.thermalBuoyancyKmProxy()),b.preSedimentBaseY(),"base Airy identity");
        bit(sv.afterSagY(),g.base(),"macro source after-sag base");
        bit(Math.max(0,b.preSedimentBaseY()-sv.afterSagY()),g.sedimentSag(),"sediment sag is height change, not sediment volume");
        bit(b.nominalBaseThicknessKmProxy()+g.nominalSialThicknessKm()+struct.accrThickKm()
                +lip.lipOcThickKm()+struct.trThickKm(),g.nominalTotalThicknessKm(),"same-call source nominal total thickness");
        bit(IsostaticBase.airyElevation(g.buoyancyTotal(),g.thermalTotal())-g.sedimentSag(),g.isoFull(),"macro full isostatic term identity");
        bit(g.coastCrust(),b.coastCrustProxy(),"coast crust not a second water source");
        bit(m.base()+m.tect()+m.detail(),m.uncappedY(),"raw macro additive terms");
        bit(NonVolcanicMacro.cap(m.uncappedY()),m.macroY(),"raw source macro cap");
        ck(sv.landSag().isPresent()==(sv.land()>0),"land sag optional source not silently zeroed");

        System.out.printf("ANCHOR\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s\tG1_POINT_SOURCE_MATCH_ONLY\tUNKNOWN_MARINE_RESERVOIR\tUNKNOWN_WATER%n",
            a.role,a.column.x(),a.column.z(),prior.source().mode(),hex(prior.macroY().orElseThrow()),
            hex(h.bed().solidTopY().orElseThrow()),raw.sourceStage(),raw.sourceVersion());
        String B="DRIFTED_PREPAIR";
        text(a,B,"winningPlateId_NOT_LITHOLOGY",bg.frame().winningPlateId());
        field(a,B,"crustProxy",bv.crustProxy());field(a,B,"shiftedCoreProxy",bv.shiftedCoreProxy());
        field(a,B,"submergedMicroProxy",bv.submergedMicroProxy());
        field(a,B,"warpedXModel",bg.frame().warpedXModel());field(a,B,"warpedZModel",bg.frame().warpedZModel());
        text(a,B,"activeCount",bg.frame().active());field(a,B,"rawWeightTotal",bg.frame().rawWeightTotal());
        for(var t:bg.contributions())if(t.source().isPresent()){
            var v=t.source().orElseThrow();
            System.out.printf("DRIFT_SOURCE\t%s\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s%n",
                a.role,a.column.x(),a.column.z(),t.plateId(),t.selection(),hex(t.rawWeight()),
                hex(v.sourceXModel()),hex(v.sourceZModel()),hex(v.shiftedCoreProxy()),hex(v.crustProxy()),
                source(v.dominantSource())); // dominant mother is not marine basin id
        }
        String P="PAIR_STRUCTURE";
        text(a,P,"pairStatus",pair.status());text(a,P,"softE1ModelOptional",od(p.softE1Model()));
        text(a,P,"rawCorrectionProxyOptional",od(pair.rawCorrectionProxy()));text(a,P,"correctedCrustProxyOptional",od(pair.correctedCrustProxy()));
        field(a,P,"ridgeProxy",ocean.ridge());field(a,P,"trenchProxy",ocean.trench());field(a,P,"backArcW",ocean.backArcW());
        field(a,P,"openThinFactor",bs.openThinFactor());field(a,P,"riftThinKmProxy",bs.riftThinKm());
        field(a,P,"backArcTransitionHorstKmProxy",bs.baTransHorstKm());field(a,P,"backArcStraitThinW",bs.baStraitThinW());
        field(a,P,"microM1W",bs.microM1W());field(a,P,"microM1SpineW",bs.microM1SpineW());
        field(a,P,"arcRepW",bs.arcRepW());field(a,P,"arcThickKmProxy",bs.arcThickKm());
        field(a,P,"sutureNarrowLegacyProxy",sut.narrow());field(a,P,"sutureWideLegacyProxy",sut.wide());
        field(a,P,"thickRidgeKmProxy",struct.thickRidgeKm());field(a,P,"thickPlatKmProxy",struct.thickPlatKm());
        field(a,P,"accrThickKmProxy",struct.accrThickKm());field(a,P,"trThickKmProxy",struct.trThickKm());
        field(a,P,"foldProxy",relief.fold());field(a,P,"basinRangeAccumProxy",relief.brAcc());field(a,P,"forearcProxy",relief.forearc());
        for(var t:pair.evaluatedTerms())System.out.printf("PAIR_TERM\t%s\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",a.role,a.column.x(),a.column.z(),t.plateA(),t.plateB(),
            hex(t.eModel()),hex(t.weight()),hex(t.convergenceProxy()),hex(t.shearProxy()),hex(t.oceanMiscProxy()));
        for(var slot:age.activeSlots())System.out.printf("AGE_SLOT\t%s\t%d\t%d\t%d\t%d\t%s\t%s\t%s%n",
            a.role,a.column.x(),a.column.z(),slot.slot(),slot.plateId(),hex(slot.weight()),hex(slot.ageProxy()),hex(slot.ridgeOnlyProxy()));
        String L="LATE_CRUST";
        field(a,L,"crustProxy",lv.crustProxy());field(a,L,"oceanLipWeight",lv.oceanLipWeight());
        field(a,L,"passiveMicroShelfWeight",lv.passiveMicroShelfWeight());field(a,L,"passiveMicroSpineWeight",lv.passiveMicroSpineWeight());
        field(a,L,"lipOcThickKmProxy",lip.lipOcThickKm());field(a,L,"landLipThickKmProxy",lip.landLipThickKm());
        String I="BASE_ISOSTASY";
        field(a,I,"rawLateCrustProxy",b.rawLateCrustProxy());field(a,I,"coastCrustProxy",b.coastCrustProxy());
        field(a,I,"prepairCrustProxy",b.prepairCrustProxy());field(a,I,"coastBaseCrustProxy",b.coastBaseCrustProxy());
        field(a,I,"passiveMarginProxy",b.passiveMarginProxy());field(a,I,"effectivePassiveProxy",b.effectivePassiveProxy());
        field(a,I,"shelfGate",b.shelfGate());field(a,I,"backArcThinningProxy",b.backArcThinningProxy());
        field(a,I,"representationWeightSum",b.representationWeightSum());field(a,I,"arcRepresentationWeight",b.arcRepresentationWeight());
        field(a,I,"nominalBaseThicknessKmProxy",b.nominalBaseThicknessKmProxy());
        field(a,I,"nominalDensityProxy",b.nominalDensityProxy());field(a,I,"nominalBuoyancyKmProxy",b.nominalBuoyancyKmProxy());
        field(a,I,"oceanThermalMaskProxy",b.oceanThermalMaskProxy());field(a,I,"blendedOceanAgeProxy",b.blendedOceanAgeProxy());
        field(a,I,"thermalBuoyancyKmProxy",b.thermalBuoyancyKmProxy());field(a,I,"preSedimentBaseY",b.preSedimentBaseY());
        String S="SEDIMENT_SAG";
        field(a,S,"landGeometricLegacyProxy",sv.land());field(a,S,"reactThicknessKmProxy",sv.reactThicknessKm());
        field(a,S,"pairMtnProxy",morph.mtn());field(a,S,"forelandProxy",sv.foreland());field(a,S,"afterSagY",sv.afterSagY());
        text(a,S,"landSagStatus",sv.landSag().isPresent()?"PRESENT":"NOT_APPLIED");
        if(sv.landSag().isPresent()){
            var t=sv.landSag().orElseThrow();field(a,S,"cratProxy",t.crat());field(a,S,"platformProxy",t.platform());
            field(a,S,"forelandBProxy",t.forelandB());field(a,S,"coastalProxy",t.coastal());
            field(a,S,"marineSedShapeProxy_NOT_WATER",t.marineSed());field(a,S,"sedShapeProxy_NOT_VOLUME",t.sed());
        }
        String G="NONVOLCANIC_MACRO";
        field(a,G,"nominalSialThicknessKmProxy",g.nominalSialThicknessKm());field(a,G,"nominalTotalThicknessKmProxy",g.nominalTotalThicknessKm());
        field(a,G,"buoyancyTotalProxy",g.buoyancyTotal());field(a,G,"thermalTotalProxy",g.thermalTotal());
        field(a,G,"wedgeDbProxy",g.wedgeDb());field(a,G,"isoFullY",g.isoFull());
        field(a,G,"sedimentSagY",g.sedimentSag());field(a,G,"mountainEnvelope",g.mountainEnvelope());
        field(a,G,"foldsRelief",g.folds());field(a,G,"basinRangeRelief",g.basinRange());field(a,G,"forelandRelief",g.foreland());
        field(a,G,"trenchRelief",g.trench());field(a,G,"forearcRelief",g.forearc());field(a,G,"transformRelief",g.transform());
        field(a,G,"oceanExtraRel",g.oceanExtraRel());field(a,G,"landLipRel",g.landLipRel());field(a,G,"microM1Rel",g.microM1Rel());
        String R="RAW_MACRO";
        field(a,R,"hotspotRelief",m.hotspotRelief());field(a,R,"arcReliefRaw",m.arcReliefRaw());
        field(a,R,"arcRelief",m.arcRelief());field(a,R,"coreBaseDelta",m.coreBaseDelta());
        field(a,R,"base",m.base());field(a,R,"tect",m.tect());field(a,R,"detail",m.detail());
        field(a,R,"uncappedY",m.uncappedY());field(a,R,"macroY",m.macroY());
    }
    public static void main(String[] args){
        boolean coarse=args.length>0&&args[0].equals("coarse");
        if(coarse)args=Arrays.copyOfRange(args,1,args.length);
        if(args.length>1||args.length==1&&!args[0].equals("reverse"))throw new IllegalArgumentException("[coarse] [reverse]");
        var anchors=coarse?coarseAnchors():ANCHORS;
        var ordered=new ArrayList<>(anchors);
        if(args.length==1)Collections.reverse(ordered);
        var priors=samplePriors(PROFILE,ordered.stream().map(Anchor::column).toList());
        var ps=new HashMap<Column,MacroPrior>();
        var hs=new HashMap<Column,InitialSurfaceH0.Sample>();
        var rs=new HashMap<Column,MacroHeight.Sample>();
        try(var read=new TectonicContext(WORLD).openSession()){
            for(int i=0;i<ordered.size();i++){
                Anchor a=ordered.get(i);Column c=a.column;var p=priors.get(i);
                ck(p.column().equals(c),"source batch absolute order");
                var h=InitialSurfaceH0.generate(MAP,MAP.revision(),c,p);var raw=read.rawMacro(c.point());
                ck(ps.put(c,p)==null&&hs.put(c,h)==null&&rs.put(c,raw)==null,"fixed real anchors only");
            }
        }
        System.out.printf("SCOPE\t%s\t%d\t%s\t%s\t%s\t%s\t%d%n",WORLD.identity(),WORLD.seed(),WORLD.dimension(),WORLD.rules(),PROFILE.version(),MAP.revision().producerVersion(),MAP.revision().epoch());
        for(Anchor a:anchors)ledger(a,ps.get(a.column),hs.get(a.column),rs.get(a.column));
        Column first=anchors.get(0).column,other=anchors.get(1).column;
        var alt=new InitialSurfaceH0.Mapping(PROFILE,1,160,64,304);
        var foreignProfile=new VerticalProfile(new WorldKey("foreign",42L,"overworld","reference"),PROFILE.version(),-64,320,63);
        var foreign=new InitialSurfaceH0.Mapping(foreignProfile,0,160,64,304);
        bad(()->join(MAP.revision(),ps.get(first),hs.get(first),rs.get(other)),"same-world wrong raw coordinate");
        bad(()->join(alt.revision(),ps.get(first),hs.get(first),rs.get(first)),"different candidate epoch");
        bad(()->join(foreign.revision(),ps.get(first),hs.get(first),rs.get(first)),"same seed foreign full WorldKey");
        bad(()->new MacroPrior(foreignProfile,first,ps.get(first).source()),"foreign prior profile");
        // No code path mints a domain ID or sea reservoir from point geology.
        System.out.printf("PASS_G1_GEOLOGY_SOURCE_PROVENANCE_ONLY\t%d\t%d\tMARINE_DOMAIN_UNKNOWN\tRESERVOIR_POLICY_UNKNOWN\tSHARED_FACE_PATH_UNKNOWN\tNO_WATER%n",anchors.size(),checks);
    }
}
