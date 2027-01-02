package tw.climate;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import tw.core.WarmSaturationCapacity;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.geo.AirReferenceScope;
import tw.geo.TectonicContext;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/**
 * Authorized finite two-column research pilot; not a weather generator.
 * The source scope owns H0. This scope owns only the declared initial water
 * and atmospheric inventories and a bounded mass/enthalpy integration.
 * Horizontal area is a single idealized column footprint, not basin extent.
 * No terrain projection, drainage inference, 2m diagnostic or world mutation.
 */
public final class LocalThermalPilot {
    private LocalThermalPilot() {}
    public static final String VERSION = "s2b3d2a-local-thermal-pilot-v1";
    public static final String PROFILE_ID = "PilotProfile-v1";
    public static final String SENSITIVITY_ID = "PilotProfile-v1-scale22-sensitivity";
    public static final Column HIGH = new Column(20864, -9600);
    public static final Column LOW = new Column(21888, -9600);
    private static final Set<Column> SITES = Set.of(HIGH, LOW);
    private static final WorldKey WORLD =
            new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile VERTICAL =
            new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final CandidateRevision REV =
            new InitialSurfaceH0.Mapping(VERTICAL,0,160,64,304).revision();
    private static final double T_REF_K = 273.15;

    // Explicit immutable profile values; defaults must never be used for actual
    // world states. Physical constants and scenario assumptions are documented
    // in the profile table. Pressure reference height is above the sea datum.
    public record Profile(String id,double metresPerBlock,double areaM2,int localSlot,
            int durationSeconds,double gravity,double topHeightM,double topPressurePa,
            double lowLayerDepthM,double dryGasConstant,double vapourGasConstant,
            double dryCp,double vapourCp,double liquidCp,double waterDensity,
            double latentReferenceJPerKg,double initialAirK,double initialDrySkinK,double initialWetSkinK,
            double initialVapourFraction,double substrateCapacityJm2K,double wetDepthM,
            double shortwaveTransmission,double shortwaveAirFraction,double dryAlbedo,
            double wetAlbedo,double shortwaveUpperFraction,double surfaceLongwaveUpWm2,
            double surfaceLongwaveDownWm2,double lowTopLongwaveUpWm2,double lowTopLongwaveDownWm2,
            double outgoingLongwaveWm2,double groundOutWm2,double lowToUpperOutWm2,
            double exchangeWm2K,double wetEvaporationKgM2PerSecond) {}
    // Values are frozen in a separate pre-registered, checked profile manifest.
    private static Profile registeredProfile(String id,double scale){
        return new Profile(id,scale,scale*scale,0,86400,9.80665,10000,26000,
                500,287.05,461.5,1005,1850,4180,1000,2500000,
                290,290,288,.006,2000000,1,.7,.05,.2,.08,.15,
                380,300,360,260,240,10,10,5,1e-5);
    }
    private static final Profile P = registeredProfile(PROFILE_ID,1);
    private static final Profile P22 = registeredProfile(SENSITIVITY_ID,22);
    public static Profile profile(){return P;}
    public static Profile sensitivityProfile(){return P22;}

    public enum Status { MODEL_SOLVED_PILOT, CONDITIONAL_NUMERICAL_REFINEMENT, CONDITIONAL_SCALE_SENSITIVITY, UNKNOWN_MODEL_LIMIT }
    public enum InitialStatus { INITIALIZED_PILOT, CONDITIONAL_SCALE_INITIALIZED, UNKNOWN_SOURCE, UNKNOWN_MODEL_LIMIT }

    /** Every mass in this receipt is per horizontal square metre (kg/m²).
     * Pressure is Pa. H0 bed is world Y; water depth is SI metres.
     * Atmospheric top/low-layer geometry is used at initialization ONLY.
     * Subsequent pressure is the actual supported column mass, not a reset
     * of the initial hypsometric relation. Upper inventory is held fixed. */
    public record State(int elapsedSeconds, double skinK,double lowAirK,
            double waterKgM2,double lowerDryKgM2,double lowerVapourKgM2,
            double upperDryKgM2,double upperVapourKgM2,
            double surfacePressurePa,double representativeLowPressurePa,
            double skinEnthalpyJm2,double lowAirEnthalpyJm2,
            double waterDepthM, WaterState pilotWaterState) {}

    /** Radiative split is horizontal-area forcing. The air/surface longwave
     * values are prescribed net exchanges with an external energy reservoir.
     * The prescribed upper layer is balanced by the explicit external bath.
     * Upper state is not solved; the active energy ledger is surface+lower. */
    public record Forcing(double toaWm2,double surfaceIncidentWm2,double reflectedSurfaceWm2,
            double surfaceAbsorbedWm2,double lowAbsorbedWm2,double upperAbsorbedWm2,
            double atmosphereReflectionWm2,double netSurfaceLongwaveWm2,double netLowLongwaveWm2,
            double netUpperLongwaveWm2,double upperBathOutWm2,
            double netSurfaceWm2,double netLowWm2) {}

    /** One cumulative horizontal-area budget; transfer terms appear once
     * and are internal. Upper atmosphere is outside the active thermal
     * subsystem and has fixed mass by explicit pilot boundary policy. */
    public record Ledger(double externalSkinJm2,double externalLowJm2,
            double sensibleSkinToAirJm2,double vapourEnthalpySkinToAirJm2,
            double evaporatedKgM2,double skinResidualJm2,double lowResidualJm2,
            double totalResidualJm2,double waterResidualKgM2,double dryResidualKgM2,
            double maxStepEnergyResidualJm2) {}

    /** Non-forgeable token: data from a distinct scope, even with equal
     * WorldKey/revision, cannot be used to step another owner. */
    public static final class Initial {
        private final Scope owner;
        private final InitialSurfaceH0.Sample source;
        private final State state;
        private final Forcing forcing;
        private Initial(Scope owner,InitialSurfaceH0.Sample source,State state,Forcing forcing){
            this.owner=owner;this.source=source;this.state=state;this.forcing=forcing;
        }
        public InitialSurfaceH0.Sample source(){return source;}
        public CandidateRevision revision(){return source.bed().revision();}
        public Column column(){return source.bed().column();}
        public State state(){return state;}
        public Forcing forcing(){return forcing;}
        public Profile profile(){return owner.profile;}
        public double bedWorldY(){return source.bed().solidTopY().orElseThrow();}
        public double initialSurfaceHeightM(){
            return (bedWorldY()-VERTICAL.seaSurfaceY())*profile().metresPerBlock()+state.waterDepthM();
        }
    }
    public static final class Initialization {
        private final InitialStatus status;
        private final Optional<Initial> initial;
        private Initialization(InitialStatus status,Optional<Initial> initial){
            this.status=status;this.initial=initial;
        }
        public InitialStatus status(){return status;}
        public Optional<Initial> initial(){return initial;}
    }
    /** Issued solution: deliberately not a public record constructor. A
     * diagnostic State or Ledger cannot claim MODEL_SOLVED_PILOT by itself.
     * Retain just its source sample and profile; no owner graph. */
    public static final class Result {
        private final Status status;
        private final InitialSurfaceH0.Sample source;
        private final Profile profile;
        private final Optional<State> state;
        private final Optional<Ledger> ledger;
        private final int subdivisions;
        private Result(Initial i,int subdivisions,Status status,Optional<State> state,Optional<Ledger> ledger){
            this.status=status;this.source=i.source();this.profile=i.profile();
            this.state=state;this.ledger=ledger;this.subdivisions=subdivisions;
        }
        public Status status(){return status;}
        public Optional<State> state(){return state;}
        public Optional<Ledger> ledger(){return ledger;}
        public int subdivisions(){return subdivisions;}
        public InitialSurfaceH0.Sample source(){return source;}
        public Profile profile(){return profile;}
        public CandidateRevision revision(){return source.bed().revision();}
        public Column column(){return source.bed().column();}
        public double bedWorldY(){return source.bed().solidTopY().orElseThrow();}
        public OptionalDouble pilotWaterHeadWorldY(){
            return state.isPresent()&&state.orElseThrow().pilotWaterState()==WaterState.WET
                    ?OptionalDouble.of(bedWorldY()+state.orElseThrow().waterDepthM()/profile.metresPerBlock())
                    :OptionalDouble.empty();
        }
        @Override public boolean equals(Object other){
            return other instanceof Result r&&r.source==source&&r.profile==profile&&r.status==status
                    &&r.subdivisions==subdivisions&&r.state.equals(state)&&r.ledger.equals(ledger);
        }
        @Override public int hashCode(){
            return java.util.Objects.hash(status,source,profile,subdivisions,state,ledger);
        }
    }

    private static void require(boolean valid,String why){
        if(!valid)throw new IllegalArgumentException(why);
    }
    private static boolean finite(double... x){
        for(double v:x)if(!Double.isFinite(v))return false;
        return true;
    }
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected,String profileId){
        require(h0!=null&&REV.equals(expected)&&expected.equals(h0.revision()),
                "foreign/missing pilot H0 revision");
        require(PROFILE_ID.equals(profileId)||SENSITIVITY_ID.equals(profileId),"unapproved pilot profile");
        return new Scope(h0,PROFILE_ID.equals(profileId)?P:P22);
    }
    public static final class Scope {
        private final AirReferenceScope h0;
        private final Profile profile;
        private Scope(AirReferenceScope h0,Profile profile){this.h0=h0;this.profile=profile;}
        public Profile profile(){return profile;}
        public CandidateRevision revision(){return h0.revision();}
        public Initialization initialize(Column c){
            require(c!=null&&SITES.contains(c),"unapproved pilot site");
            if(!h0.columns().contains(c))
                return new Initialization(InitialStatus.UNKNOWN_SOURCE,Optional.empty());
            var source=h0.sampleAt(c);
            require(source.bed().revision().equals(REV)&&source.prior().column().equals(c)
                    &&source.bed().column().equals(c)&&source.water().column().equals(c)
                    &&source.prior().profile().equals(VERTICAL)
                    &&source.water().state()==WaterState.UNKNOWN
                    &&source.water().waterHeadY().isEmpty()
                    &&source.stage().equals(InitialSurfaceH0.STAGE),"wrong pilot source identity");
            if(source.status()!=InitialSurfaceH0.Status.RESOLVED_H0
                    ||source.bed().solidTopY().isEmpty()
                    ||source.bed().solidTopY().getAsDouble()<=VERTICAL.minBlockY())
                return new Initialization(InitialStatus.UNKNOWN_SOURCE,Optional.empty());
            Profile P=profile;
            boolean wet=c.equals(LOW);
            double water=wet?P.wetDepthM()*P.waterDensity():0;
            double height=(source.bed().solidTopY().orElseThrow()-VERTICAL.seaSurfaceY())*P.metresPerBlock()
                    +water/P.waterDensity();
            // No invented terrain water: wetness is ONLY an explicitly
            // supplied finite initial inventory in an idealized tank.
            double head=source.bed().solidTopY().orElseThrow()+water/P.waterDensity()/P.metresPerBlock();
            if(!finite(height,head)||head>VERTICAL.maxBlockYExclusive()
                    ||P.topHeightM()-height<=P.lowLayerDepthM())
                return new Initialization(InitialStatus.UNKNOWN_MODEL_LIMIT,Optional.empty());
            double q=P.initialVapourFraction();
            double rm=P.dryGasConstant()*(1-q)+P.vapourGasConstant()*q;
            double expFactor=P.gravity()/(rm*P.initialAirK());
            double topLowP=P.topPressurePa()*StrictMath.exp(expFactor*(P.topHeightM()-height-P.lowLayerDepthM()));
            // expm1 retains thin-layer pressure increments.
            double lower=topLowP*StrictMath.expm1(expFactor*P.lowLayerDepthM())/P.gravity();
            double upper=P.topPressurePa()*StrictMath.expm1(expFactor*(P.topHeightM()-height-P.lowLayerDepthM()))/P.gravity();
            double ld=lower*(1-q),lv=lower*q,ud=upper*(1-q),uv=upper*q;
            var state=state(P,0,wet?P.initialWetSkinK():P.initialDrySkinK(),P.initialAirK(),water,ld,lv,ud,uv);
            var forcing=forcing(P,c,wet);
            if(!valid(P,state)||!validForcing(P,forcing))
                return new Initialization(InitialStatus.UNKNOWN_MODEL_LIMIT,Optional.empty());
            return new Initialization(P==LocalThermalPilot.P?InitialStatus.INITIALIZED_PILOT:InitialStatus.CONDITIONAL_SCALE_INITIALIZED,
                    Optional.of(new Initial(this,source,state,forcing)));
        }
        /** Pure one-day integration. A token is never advanced in place.
         * Only the registered local slot and time window are accepted. */
        public Result step(Initial initial,int localSlot,int durationSeconds,int subdivisions){
            require(initial!=null&&initial.owner==this&&initial.source==h0.sampleAt(initial.column()),
                    "foreign pilot initial owner");
            require(localSlot==profile.localSlot()&&durationSeconds==profile.durationSeconds()
                    &&initial.state.elapsedSeconds()==0,"unapproved pilot local time");
            require(subdivisions==16||subdivisions==32||subdivisions==64,
                    "unapproved pilot integration budget");
            return integrate(initial,subdivisions);
        }
    }

    private static double capacitySkin(Profile P,double ml){
        return P.substrateCapacityJm2K()+ml*P.liquidCp();
    }
    private static double capacityAir(Profile P,double md,double mv){
        return md*P.dryCp()+mv*P.vapourCp();
    }
    private static State state(Profile P,int seconds,double ts,double ta,double water,double md,
            double mv,double ud,double uv){
        double pLowTop=P.topPressurePa()+P.gravity()*(ud+uv);
        double pSurface=pLowTop+P.gravity()*(md+mv);
        double pRepresentative=pLowTop+.5*P.gravity()*(md+mv);
        return new State(seconds,ts,ta,water,md,mv,ud,uv,pSurface,pRepresentative,
                capacitySkin(P,water)*(ts-T_REF_K),
                capacityAir(P,md,mv)*(ta-T_REF_K)+mv*P.latentReferenceJPerKg(),
                water/P.waterDensity(),water>0?WaterState.WET:WaterState.DRY);
    }
    private static Forcing forcing(Profile P,Column c,boolean wet){
        double q=ZonalForcing.dailyMeanToaWm2AtModelZ(WORLD.seed(),
                TectonicContext.modelCoordinate(c.z()),P.localSlot());
        double incident=q*P.shortwaveTransmission();
        double reflected=incident*(wet?P.wetAlbedo():P.dryAlbedo());
        double absorbed=incident-reflected,air=q*P.shortwaveAirFraction();
        double upper=q*P.shortwaveUpperFraction();
        double reflectedAtmosphere=q*(1-P.shortwaveTransmission()-P.shortwaveAirFraction()-P.shortwaveUpperFraction());
        double surfaceLw=P.surfaceLongwaveDownWm2()-P.surfaceLongwaveUpWm2();
        double lowLw=P.surfaceLongwaveUpWm2()+P.lowTopLongwaveDownWm2()
                -P.surfaceLongwaveDownWm2()-P.lowTopLongwaveUpWm2();
        double upperLw=P.lowTopLongwaveUpWm2()-P.lowTopLongwaveDownWm2()-P.outgoingLongwaveWm2();
        // Upper state is not solved. The explicit bath receives whatever
        // enters upper external layer (negative value = bath supplies heat).
        double bath=upper+upperLw+P.lowToUpperOutWm2();
        return new Forcing(q,incident,reflected,absorbed,air,upper,reflectedAtmosphere,
                surfaceLw,lowLw,upperLw,bath,absorbed+surfaceLw-P.groundOutWm2(),
                air+lowLw-P.lowToUpperOutWm2());
    }
    private static boolean validForcing(Profile P,Forcing f){
        return finite(f.toaWm2(),f.surfaceIncidentWm2(),f.reflectedSurfaceWm2(),
                f.surfaceAbsorbedWm2(),f.lowAbsorbedWm2(),f.upperAbsorbedWm2(),
                f.atmosphereReflectionWm2(),f.netSurfaceWm2(),f.netLowWm2(),f.upperBathOutWm2())
                &&f.toaWm2()>=0&&f.surfaceAbsorbedWm2()>=0&&f.reflectedSurfaceWm2()>=0
                &&f.lowAbsorbedWm2()>=0&&f.upperAbsorbedWm2()>=0&&f.atmosphereReflectionWm2()>=0
                &&Math.abs(f.toaWm2()-(f.surfaceAbsorbedWm2()+f.reflectedSurfaceWm2()
                    +f.lowAbsorbedWm2()+f.upperAbsorbedWm2()+f.atmosphereReflectionWm2()))
                    <=8*Math.ulp(f.toaWm2())
                &&Math.abs(f.netSurfaceWm2()+f.netLowWm2()-
                    (f.toaWm2()-f.reflectedSurfaceWm2()-f.atmosphereReflectionWm2()
                     -P.outgoingLongwaveWm2()-P.groundOutWm2()-f.upperBathOutWm2()))
                    <=1e-10;
    }
    private static boolean valid(Profile P,State s){
        if(!finite(s.skinK(),s.lowAirK(),s.waterKgM2(),s.lowerDryKgM2(),s.lowerVapourKgM2(),
                s.upperDryKgM2(),s.upperVapourKgM2(),s.surfacePressurePa(),
                s.representativeLowPressurePa(),s.skinEnthalpyJm2(),s.lowAirEnthalpyJm2())
                ||s.skinK()<T_REF_K||s.skinK()>T_REF_K+35||s.lowAirK()<T_REF_K
                ||s.lowAirK()>T_REF_K+35||s.waterKgM2()<0||s.lowerDryKgM2()<=0
                ||s.upperDryKgM2()<=0||s.lowerVapourKgM2()<0||s.upperVapourKgM2()<0
                ||s.surfacePressurePa()<=s.representativeLowPressurePa()
                ||s.representativeLowPressurePa()<=P.topPressurePa()
                ||s.surfacePressurePa()<50000||s.surfacePressurePa()>110000)return false;
        // Capacity-only guard using maximum low-layer pressure (surface).
        // It does not authorize meteorological RH, condensation or rainfall.
        var a=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,
                OptionalDouble.of(s.lowAirK()-T_REF_K),OptionalDouble.of(s.surfacePressurePa()),
                OptionalDouble.of(s.lowerDryKgM2()),OptionalDouble.empty(),
                OptionalDouble.of(s.lowerVapourKgM2())));
        return a.status()==WarmSaturationCapacity.Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED
                &&a.explicitTotal().orElseThrow().relativeToCapacity()
                    ==WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY;
    }
    private static Result unknown(Initial i,int subdivisions){
        return new Result(i,subdivisions,Status.UNKNOWN_MODEL_LIMIT,Optional.empty(),Optional.empty());
    }
    private static double tolerance(double... items){
        double scale=0;
        for(double x:items)scale+=Math.abs(x);
        return Math.max(1e-6,1e-10*scale);
    }
    /** Verification seam for the one pure numerical kernel used by the
     * authority. These relative temperatures are not issued model states.
     * h=K*dt and v=delta*cpv both have units J/(m² K). */
    record NodeTemperatures(double skinRelativeK,double airRelativeK) {}
    static Optional<NodeTemperatures> solveNodes(double cs,double ca,double h,double v,double rs,double ra){
        if(!finite(cs,ca,h,v,rs,ra)||cs<Double.MIN_NORMAL||ca<Double.MIN_NORMAL||h<0||v<0)
            return Optional.empty();
        double a=cs+h+v,b=ca+h;
        // Avoid determinant cancellation: a*b-h*(h+v).
        double det=cs*b+(h+v)*ca;
        if(!finite(a,b,det)||det<Double.MIN_NORMAL)return Optional.empty();
        double ts=(rs*b+h*ra)/det,ta=(a*ra+(h+v)*rs)/det;
        return finite(ts,ta)?Optional.of(new NodeTemperatures(ts,ta)):Optional.empty();
    }
    private static Result integrate(Initial i,int n){
        Profile P=i.profile();
        State start=i.state,s=start;
        Forcing f=i.forcing;
        int dt=P.durationSeconds()/n;
        double eSkin=0,eAir=0,hsum=0,vsum=0,evap=0,maxResidual=0;
        double delta=i.column().equals(LOW)?P.wetEvaporationKgM2PerSecond()*dt:0;
        for(int k=0;k<n;k++){
            double water=s.waterKgM2()-delta,mv=s.lowerVapourKgM2()+delta;
            if(water<0||delta>0&&(water>=s.waterKgM2()||mv<=s.lowerVapourKgM2()))
                return unknown(i,n);
            double cs=capacitySkin(P,water),ca=capacityAir(P,s.lowerDryKgM2(),mv);
            double h=dt*P.exchangeWm2K(),v=delta*P.vapourCp();
            // Backward-Euler enthalpy update with *new* capacities:
            // transfer vapor at new skin T, same amount leaves surface and
            // enters low atmosphere including its reference latent enthalpy.
            double rs=s.skinEnthalpyJm2()+dt*f.netSurfaceWm2()-delta*P.latentReferenceJPerKg();
            double ra=capacityAir(P,s.lowerDryKgM2(),s.lowerVapourKgM2())*(s.lowAirK()-T_REF_K)
                    +dt*f.netLowWm2();
            var temperatures=solveNodes(cs,ca,h,v,rs,ra);
            if(temperatures.isEmpty())return unknown(i,n);
            double ts=T_REF_K+temperatures.orElseThrow().skinRelativeK();
            double ta=T_REF_K+temperatures.orElseThrow().airRelativeK();
            State next=state(P,(k+1)*dt,ts,ta,water,s.lowerDryKgM2(),mv,
                    s.upperDryKgM2(),s.upperVapourKgM2());
            if(!valid(P,next))return unknown(i,n);
            double hs=h*(ts-ta);
            double vs=delta*(P.latentReferenceJPerKg()+P.vapourCp()*(ts-T_REF_K));
            double x=dt*f.netSurfaceWm2(),y=dt*f.netLowWm2();
            double reS=(next.skinEnthalpyJm2()-s.skinEnthalpyJm2())-x+hs+vs;
            double reA=(next.lowAirEnthalpyJm2()-s.lowAirEnthalpyJm2())-y-hs-vs;
            if(!finite(reS,reA)||Math.abs(reS)>tolerance(next.skinEnthalpyJm2(),s.skinEnthalpyJm2(),x,hs,vs)
                    ||Math.abs(reA)>tolerance(next.lowAirEnthalpyJm2(),s.lowAirEnthalpyJm2(),y,hs,vs))return unknown(i,n);
            maxResidual=Math.max(maxResidual,Math.max(Math.abs(reS),Math.abs(reA)));
            eSkin+=x;eAir+=y;hsum+=hs;vsum+=vs;evap+=delta;s=next;
        }
        double rs=(s.skinEnthalpyJm2()-start.skinEnthalpyJm2())-eSkin+hsum+vsum;
        double ra=(s.lowAirEnthalpyJm2()-start.lowAirEnthalpyJm2())-eAir-hsum-vsum;
        double rWater=(s.waterKgM2()-start.waterKgM2())+(s.lowerVapourKgM2()-start.lowerVapourKgM2())
                +(s.upperVapourKgM2()-start.upperVapourKgM2());
        double rDry=(s.lowerDryKgM2()-start.lowerDryKgM2())+(s.upperDryKgM2()-start.upperDryKgM2());
        if(!finite(rs,ra,rWater,rDry)||Math.abs(rs)>tolerance(s.skinEnthalpyJm2(),start.skinEnthalpyJm2(),eSkin,hsum,vsum)
                ||Math.abs(ra)>tolerance(s.lowAirEnthalpyJm2(),start.lowAirEnthalpyJm2(),eAir,hsum,vsum)
                ||Math.abs(rWater)>1e-9||rDry!=0)return unknown(i,n);
        // The canonical 16-substep run alone issues the approved pilot.
        // Alternative resolutions are convergence/sensitivity controls.
        Status presentation=P!=LocalThermalPilot.P?Status.CONDITIONAL_SCALE_SENSITIVITY:
                n==16?Status.MODEL_SOLVED_PILOT:Status.CONDITIONAL_NUMERICAL_REFINEMENT;
        return new Result(i,n,presentation,Optional.of(s),
                Optional.of(new Ledger(eSkin,eAir,hsum,vsum,evap,rs,ra,rs+ra,rWater,rDry,maxResidual)));
    }
}
