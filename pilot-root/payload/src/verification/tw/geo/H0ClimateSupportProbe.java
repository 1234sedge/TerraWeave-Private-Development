package tw.geo;

import java.nio.file.Path;
import java.util.*;
import tw.climate.RossbyBackground;
import tw.climate.SeasonalWind;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.surface.InitialSurfaceH0;
import static tw.geo.ChunkSupportBudget.*;
import static tw.surface.SurfaceContract.*;

/**
 * S2b2a TEST ONLY. One fixed interior target; private H0 scope; no new
 * production owner, receipt type, climate model, water or public domain.
 * Reuses the actual A2c numerical kernel and B1/B2 receipt consumers.
 */
public final class H0ClimateSupportProbe {
    private static final long SEED = -6139345139156314073L;
    private static final K TARGET = new K(-71, -55);
    private static final WorldKey WORLD = new WorldKey("09-public-macro-map", SEED, "overworld", "reference");
    private static final WorldKey OLD = new WorldKey("combo115", SEED, "overworld", "A2c+B1+B2");
    private static final VerticalProfile PROFILE = new VerticalProfile(WORLD, "S1a-test-overworld-v1", -64, 320, 63);
    private static final InitialSurfaceH0.Mapping MAP = new InitialSurfaceH0.Mapping(PROFILE, 0, 160, 64, 304);
    private static final Comparator<K> ORDER = Comparator.comparingInt(K::z).thenComparingInt(K::x);
    private static int checks;
    private static void ck(boolean pass, String why) {
        if (!pass) throw new AssertionError(why);
        checks++;
    }
    private static void bit(double a, double b, String why) {
        ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b), why+" "+hex(a)+" / "+hex(b));
    }
    private static String hex(double d) {return Double.toHexString(d);}
    private static void bad(Runnable work, String why) {
        try {work.run();} catch (IllegalArgumentException expected) {checks++;return;}
        throw new AssertionError("accepted invalid "+why);
    }
    private static K at(K p, int dx, int dz) {return new K(p.x()+dx,p.z()+dz);}
    private static List<K> order(Collection<K> in) {return in.stream().sorted(ORDER).toList();}
    private static K center(RossbyBackground.Request r){return new K(r.x(),r.z());}
    private static K center(SeasonalWind.Request r){return new K(r.x(),r.z());}
    private static Column nodeColumn(K n) {
        // 1024-model grid center -> absolute world anchor; no tile-local origin.
        return new Column(Math.addExact(Math.multiplyExact(n.x(),512),256),
                          Math.addExact(Math.multiplyExact(n.z(),512),256));
    }
    private static Column parentColumn(K p) {
        return new Column(Math.addExact(Math.multiplyExact(p.x(),256),128),
                          Math.addExact(Math.multiplyExact(p.z(),256),128));
    }
    private static final class Plan {
        final Set<K> ross, parents, corners, nodes;
        final Map<K, Set<K>> land, elev;
        final Set<Column> columns;
        Plan() {
            ross=Set.of(TARGET, at(TARGET,1,0),at(TARGET,-1,0),at(TARGET,0,1),at(TARGET,0,-1));
            var ls=new HashMap<K,Set<K>>(); var es=new HashMap<K,Set<K>>();
            var ps=new HashSet<K>(); var cs=new HashSet<K>(); var ns=new HashSet<K>();
            for (K r:ross) {
                var l=new HashSet<K>(); l.add(r);
                for(int dx:new int[]{-14,-9,-5,-2,2,5,9,14})
                    for(int dz:new int[]{-2,0,2})l.add(at(r,dx,dz));
                var e=new HashSet<K>();
                for(int d=0;d<10;d++)for(int dz=-1;dz<=1;dz++)e.add(at(r,-d,dz));
                ls.put(r,Set.copyOf(l));es.put(r,Set.copyOf(e));ps.addAll(l);ps.addAll(e);
            }
            land=Map.copyOf(ls);elev=Map.copyOf(es);parents=Set.copyOf(ps);
            for(K p:parents)for(int i=0;i<4;i++)cs.add(corner(p,i));
            corners=Set.copyOf(cs);
            for(K c:corners)for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++)
                if(dx*dx+dz*dz<=5)ns.add(at(c,dx,dz));
            nodes=Set.copyOf(ns);
            var cols=new HashSet<Column>();
            for(K n:nodes)cols.add(nodeColumn(n));cols.add(parentColumn(TARGET));
            columns=Set.copyOf(cols);
            ck(ross.size()==5&&parents.size()==128&&corners.size()==83&&nodes.size()==183&&columns.size()==184,"fixed support footprint");
            for(K r:ross) {
                var g=ZonalForcing.backgroundAtModelZ(SEED,r.z()*512.0+256.0).geographicLatitudeFraction();
                ck(g>.42,"full B1 orographic role expected at fixed high-latitude target");
            }
            for(K n:nodes) {
                Column c=nodeColumn(n);
                bit(TectonicContext.modelCoordinate(c.x()),n.x()*1024.0+512.0,"exact x lattice adapter");
                bit(TectonicContext.modelCoordinate(c.z()),n.z()*1024.0+512.0,"exact z lattice adapter");
            }
        }
    }

    /** Only authentic H0 samples may enter. Missing keys / unresolved or
     * empty-solid H0 fail closed; neither is a fabricated sea or zero leaf.
     * Existing scalar receipt kernels do not carry an H0 revision, so this
     * private one-run scope is the seal. Nothing here can mint a pre-H0
     * PlanetaryScope.SettledPlanet or publish a transferable receipt. */
    private static final class Scope {
        final Plan plan;
        final CandidateRevision revision;
        final WorldKey world;
        private final Map<Column,InitialSurfaceH0.Sample> samples;
        private final Map<K,PlanetaryBlend.Triple> cornerCache=new HashMap<>(), planetCache=new HashMap<>();
        private final Map<K,Double> rossCache=new HashMap<>();
        long leafReads, b1Land, b1Elev, b2Land, b2Ross;
        final List<String> trace=new ArrayList<>();
        Scope(Plan plan, CandidateRevision revision, Map<Column,InitialSurfaceH0.Sample> samples) {
            this.plan=plan;this.revision=revision;world=revision.profile().world();
            if(revision.profile().seaSurfaceY()!=BudgetA2Consumer.RESEARCH_SEA_REFERENCE_Y)
                throw new IllegalArgumentException("this A2c law assumes the unchanged sea datum");
            if(!plan.columns.containsAll(samples.keySet()))
                throw new IllegalArgumentException("outside fixed climate source footprint");
            for(var row:samples.entrySet()){
                Column c=row.getKey();var h=row.getValue();
                if(!revision.equals(h.bed().revision())||!revision.equals(h.water().revision())
                    ||!revision.profile().equals(h.prior().profile())||!world.equals(h.prior().source().world())
                    ||!c.equals(h.prior().column())||!c.equals(h.bed().column())||!c.equals(h.water().column())
                    ||h.water().state()!=WaterState.UNKNOWN||!InitialSurfaceH0.STAGE.equals(h.stage()))
                    throw new IllegalArgumentException("foreign H0 owner/revision/coordinate/stage");
            }
            this.samples=Map.copyOf(samples);
        }
        OptionalDouble h0(Column c) {
            if(!plan.columns.contains(c))throw new IllegalArgumentException("unplanned H0 column");
            var v=samples.get(c);
            if(v==null||v.status()!=InitialSurfaceH0.Status.RESOLVED_H0) return OptionalDouble.empty();
            var h=v.bed().solidTopY();
            return h.isPresent()&&h.getAsDouble()>revision.profile().minBlockY()?h:OptionalDouble.empty();
        }
        Optional<PlanetaryBlend.Triple> planet(K p) {
            if(!plan.parents.contains(p))throw new IllegalArgumentException("outside planned parent");
            var cached=planetCache.get(p);if(cached!=null)return Optional.of(cached);
            var input=new ArrayList<PlanetaryBlend.Corner>(4);
            for(int i=0;i<4;i++){
                final int ci=i;K co=corner(p,i);var v=cornerCache.get(co);
                if(v==null){
                    Optional<PlanetaryBlend.Triple> m=gaussian(p,i,q->{
                        if(!p.equals(q.parent())||q.corner()!=ci||Math.abs(q.dx())>2||Math.abs(q.dz())>2
                                ||q.dx()*q.dx()+q.dz()*q.dz()>5)
                            throw new IllegalArgumentException("foreign corner stencil");
                        K n=at(co,q.dx(),q.dz());
                        if(!plan.nodes.contains(n))throw new IllegalArgumentException("outside planned leaf");
                        leafReads++;
                        return h0(nodeColumn(n));
                    });
                    if(m.isEmpty())return Optional.empty();
                    v=m.orElseThrow();cornerCache.put(co,v);
                }
                input.add(new PlanetaryBlend.Corner(world,co.x(),co.z(),Optional.of(v)));
            }
            var out=PlanetaryBlend.blend(world,p.x(),p.z(),input);
            out.ifPresent(v->planetCache.put(p,v));return out;
        }
        Optional<RossbyBackground.Receipt> b1(K from, RossbyBackground.Request q) {
            K p=center(q);
            if(!world.equals(q.world())||!plan.ross.contains(from)
                    ||!(q.role()==RossbyBackground.Role.LAND?plan.land:plan.elev).get(from).contains(p))
                throw new IllegalArgumentException("wrong B1 request owner/role/coordinate");
            if(q.role()==RossbyBackground.Role.LAND)b1Land++;else b1Elev++;
            return planet(p).map(v->{
                double value=q.role()==RossbyBackground.Role.LAND?v.land():v.elevation();
                trace.add("B1\t"+from.x()+"\t"+from.z()+"\t"+q.role()+"\t"+p.x()+"\t"+p.z()+"\t"+hex(value));
                return new RossbyBackground.Receipt(q,value);
            });
        }
        OptionalDouble ross(K p) {
            if(!plan.ross.contains(p))throw new IllegalArgumentException("outside planned Rossby parent");
            Double v=rossCache.get(p);if(v!=null)return OptionalDouble.of(v);
            var out=RossbyBackground.evaluate(world,p.x(),p.z(),q->b1(p,q));
            if(out.isPresent())rossCache.put(p,out.getAsDouble());return out;
        }
        Optional<SeasonalWind.Receipt> b2(int season, SeasonalWind.Request q) {
            K p=center(q);
            if(!world.equals(q.world())||!plan.ross.contains(p)||(q.role()==SeasonalWind.Role.LAND&&p.equals(TARGET)))
                throw new IllegalArgumentException("wrong B2 request owner/role/coordinate");
            OptionalDouble v;
            if(q.role()==SeasonalWind.Role.LAND) {
                b2Land++;var t=planet(p);v=t.isPresent()?OptionalDouble.of(t.orElseThrow().land()):OptionalDouble.empty();
            } else {b2Ross++;v=ross(p);}
            if(v.isEmpty())return Optional.empty();
            trace.add("B2\t"+season+"\t"+q.role()+"\t"+p.x()+"\t"+p.z()+"\t"+hex(v.getAsDouble()));
            return Optional.of(new SeasonalWind.Receipt(q,v.getAsDouble()));
        }
        Optional<SeasonalWind.Directions> wind(int season) {
            return SeasonalWind.evaluate(world,TARGET.x(),TARGET.z(),season,q->b2(season,q));
        }
        void cardinality(){
            ck(planetCache.keySet().equals(plan.parents)&&cornerCache.keySet().equals(plan.corners)
                    &&rossCache.keySet().equals(plan.ross),"complete actual role coverage");
            ck(leafReads==83*21&&b1Land==125&&b1Elev==150&&b2Land==8&&b2Ross==10,"exact actual visit counts");
        }
    }
    private static double[] fields(SeasonalWind.Directions v) {
        return new double[]{v.surfaceUpwindX(),v.surfaceUpwindZ(),v.surfaceDownwindX(),v.surfaceDownwindZ(),v.upperUpwindX(),v.upperUpwindZ()};
    }
    private static void directions(SeasonalWind.Directions v) {
        double[] a=fields(v);
        ck(Arrays.stream(a).allMatch(Double::isFinite),"finite direction");
        ck(a[0]==-a[2]&&a[1]==-a[3],"surface opposition");
        ck(Math.abs(Math.hypot(a[0],a[1])-1)<=4e-15&&Math.abs(Math.hypot(a[4],a[5])-1)<=4e-15,"direction norm, not speed");
    }
    private static Map<Column,InitialSurfaceH0.Sample> fresh(Plan plan,boolean reverse) {
        var cols=new ArrayList<>(plan.columns);
        cols.sort(Comparator.comparingInt(Column::z).thenComparingInt(Column::x));
        if(reverse)Collections.reverse(cols);
        var priors=samplePriors(PROFILE,cols);
        var result=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(int i=0;i<cols.size();i++){
            var c=cols.get(i);var p=priors.get(i);
            ck(p.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"actual aligned raw macro node");
            var h=InitialSurfaceH0.generate(MAP,MAP.revision(),c,p);
            ck(result.put(c,h)==null,"unique absolute H0 sample");
        }
        return Map.copyOf(result);
    }
    private static boolean rejectCases(Plan plan, Map<Column,InitialSurfaceH0.Sample> samples, Scope a) {
        // Same number, wrong source revision or full identity must never enter scope.
        Column c=parentColumn(TARGET);var actual=samples.get(c);var revised=new InitialSurfaceH0.Mapping(PROFILE,1,160,64,304);
        var wrong=InitialSurfaceH0.generate(revised,revised.revision(),c,actual.prior());
        bad(()->new Scope(plan,MAP.revision(),Map.of(c,wrong)),"stale/future revision");
        var foreignProfile=new VerticalProfile(OLD,PROFILE.version(),-64,320,63);
        var foreign=new InitialSurfaceH0.Mapping(foreignProfile,0,160,64,304);
        bad(()->new Scope(plan,foreign.revision(),samples),"same seed but foreign full WorldKey");
        var n=nodeColumn(order(plan.nodes).get(0));
        bad(()->new Scope(plan,MAP.revision(),Map.of(n,actual)),"wrong absolute column");
        bad(()->a.b1(TARGET,new RossbyBackground.Request(OLD,RossbyBackground.Role.LAND,TARGET.x(),TARGET.z())),"B1 wrong WorldKey");
        bad(()->a.b2(1,new SeasonalWind.Request(OLD,SeasonalWind.Role.ROSSBY,TARGET.x(),TARGET.z())),"B2 wrong WorldKey");
        bad(()->a.b1(TARGET,new RossbyBackground.Request(WORLD,RossbyBackground.Role.ELEV,TARGET.x()+14,TARGET.z())),"B1 wrong role coordinate");
        bad(()->a.b2(1,new SeasonalWind.Request(WORLD,SeasonalWind.Role.LAND,TARGET.x(),TARGET.z())),"B2 wrong role coordinate");
        bad(()->a.planet(new K(TARGET.x()+50,TARGET.z())),"unplanned planetary parent");

        // Missing H0 leaf unrelated to numeric zero: choose a first required
        // B1 parent corner, so the propagation path is deterministic.
        Column required=nodeColumn(corner(TARGET,0));
        var sparse=new HashMap<>(samples);ck(sparse.remove(required)!=null,"real planned missing leaf fault");
        Scope lost=new Scope(plan,MAP.revision(),sparse);
        ck(lost.h0(required).isEmpty()&&lost.wind(1).isEmpty()&&lost.wind(-1).isEmpty(),"missing actual H0 leaf propagates to both seasons");
        for(var role:RossbyBackground.Role.values()){
            var q=RossbyBackground.evaluate(WORLD,TARGET.x(),TARGET.z(),r->r.role()==role?Optional.empty():a.b1(TARGET,r));
            ck(q.isEmpty(),"missing declared B1 "+role);
        }
        for(var role:SeasonalWind.Role.values()){
            var q=SeasonalWind.evaluate(WORLD,TARGET.x(),TARGET.z(),1,r->r.role()==role?Optional.empty():a.b2(1,r));
            ck(q.isEmpty(),"missing declared B2 "+role);
        }
        // Demonstrate unresolved H0 with a real prior, not a fabricated Sample.
        // At this test-only datum min=sea, a genuine sub-sea macro prior
        // cannot be represented. No extra physical source query is required.
        var sub=order(plan.nodes).stream().map(H0ClimateSupportProbe::nodeColumn)
            .filter(k->samples.get(k).prior().macroY().orElseThrow()<63).findFirst();
        if(sub.isPresent()) {
            Column q=sub.orElseThrow();var shortProfile=new VerticalProfile(WORLD,"negative-no-subsea",63,320,63);
            var shortMap=new InitialSurfaceH0.Mapping(shortProfile,0,160,64,304);
            var prior=new MacroPrior(shortProfile,q,samples.get(q).prior().source());
            var invalid=InitialSurfaceH0.generate(shortMap,shortMap.revision(),q,prior);
            ck(invalid.status()==InitialSurfaceH0.Status.UNREPRESENTABLE_DATUM,"real prior not representable in alternate test datum");
            Scope noValue=new Scope(plan,shortMap.revision(),Map.of(q,invalid));
            ck(noValue.h0(q).isEmpty(),"unrepresentable real H0 not a numeric land/depth leaf");
            System.out.println("NEGATIVE_H0_UNREPRESENTABLE\t"+q.x()+"\t"+q.z());
            return true;
        } else {
            System.out.println("NEGATIVE_H0_UNREPRESENTABLE\tNOT_WITNESSED_NO_SUBSEA_RAW_WITHIN_FIXED_SCOPE");
            return false;
        }
    }


    // S2b2b fixed 20 local 256-model centers, using existing typed H0 and
    // A2c local numeric reader. Existing 184-node Scope is unchanged.
    private static Column localColumn(K q) {
        return new Column(Math.addExact(Math.multiplyExact(q.x(),128),64),
                          Math.addExact(Math.multiplyExact(q.z(),128),64));
    }
    private static void requireLocal(CandidateRevision rev,K q,InitialSurfaceH0.Sample h) {
        Column c=localColumn(q);
        if(h==null||!rev.equals(h.bed().revision())||!rev.equals(h.water().revision())
            ||!rev.profile().equals(h.prior().profile())||!c.equals(h.bed().column())
            ||!c.equals(h.prior().column())||!c.equals(h.water().column())
            ||h.water().state()!=WaterState.UNKNOWN)
            throw new IllegalArgumentException("wrong local H0 source/revision");
    }
    private static BudgetA2Consumer localReader(Set<K> allowed,Map<K,InitialSurfaceH0.Sample> values) {
        if(!allowed.containsAll(values.keySet()))throw new IllegalArgumentException("unplanned local H0 source");
        for(var row:values.entrySet())requireLocal(MAP.revision(),row.getKey(),row.getValue());
        return new BudgetA2Consumer((x,z)->{
            K k=new K(x,z);
            if(!allowed.contains(k))throw new IllegalArgumentException("unplanned local 256 role");
            var s=values.get(k);
            if(s==null||s.status()!=InitialSurfaceH0.Status.RESOLVED_H0)return OptionalDouble.empty();
            var h=s.bed().solidTopY();
            return h.isPresent()&&h.getAsDouble()>PROFILE.minBlockY()?h:OptionalDouble.empty();
        });
    }
    private static double smooth(double v){v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);}
    private static double clamp(double v){return Math.max(0,Math.min(1,v));}
    // Geometry-only extraction of the existing localThermal expressions.
    // The original independent-seed gate and GOLD support gate share them;
    // neither geometry nor normalized directions constitute actual air/water.
    record CoastGeometry(double landHere,double near,double landSmooth,double cont,double mxg,double mzg,double wCoast){}
    static CoastGeometry coastGeometry(K target,Map<K,Double> localLand,
            java.util.function.Function<K,PlanetaryBlend.Triple> planet) {
        K xp=at(target,1,0),xm=at(target,-1,0),zp=at(target,0,1),zm=at(target,0,-1);
        double landHere=localLand.get(target),landSmooth=planet.apply(target).land();
        double near=.2*(landHere+localLand.get(xp)+localLand.get(xm)+localLand.get(zp)+localLand.get(zm));
        double mxg=.5*(1-planet.apply(xp).land()-(1-planet.apply(xm).land()));
        double mzg=.5*(1-planet.apply(zp).land()-(1-planet.apply(zm).land()));
        double cont=clamp(landSmooth*(.55+.45*near)+.15*Math.max(0,landHere-landSmooth));
        double wCoast=Math.max(-1,Math.min(1,-mxg*2.4
            +.4*(planet.apply(at(target,3,0)).land()-planet.apply(at(target,-3,0)).land())
            +.35*(planet.apply(at(target,6,0)).land()-planet.apply(at(target,-6,0)).land())
            +.25*(planet.apply(at(target,10,0)).land()-planet.apply(at(target,-10,0)).land())));
        return new CoastGeometry(landHere,near,landSmooth,cont,mxg,mzg,wCoast);
    }
    private static void localThermal(Scope a, Map<Integer,SeasonalWind.Directions> wind, boolean reverse) {
        // Fixed role geometry from target + 4 neighbours; no ray expansion.
        var allowed=new HashSet<K>();
        for(K p:a.plan.ross)allowed.addAll(land(p));
        ck(allowed.size()==20,"fixed 20 distinct local cells");
        var keys=new ArrayList<>(order(allowed));
        if(reverse)Collections.reverse(keys);
        var columns=keys.stream().map(H0ClimateSupportProbe::localColumn).toList();
        var priors=samplePriors(PROFILE,columns);
        var values=new HashMap<K,InitialSurfaceH0.Sample>();
        for(int i=0;i<keys.size();i++){
            var k=keys.get(i);var c=columns.get(i);var prior=priors.get(i);
            bit(TectonicContext.modelCoordinate(c.x()),k.x()*256.0+128,"local256 x adapter");
            bit(TectonicContext.modelCoordinate(c.z()),k.z()*256.0+128,"local256 z adapter");
            ck(prior.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"local256 actual aligned sample");
            ck(!a.plan.columns.contains(c),"new local source, not old 184");
            var h=InitialSurfaceH0.generate(MAP,MAP.revision(),c,prior);
            ck(values.put(k,h)==null,"local256 unique");
        }
        var reader=localReader(Set.copyOf(allowed),Map.copyOf(values));
        for(K k:order(allowed)){
            var h=values.get(k);double raw=h.prior().macroY().orElseThrow();
            double y=reader.cell256(k.x(),k.z()).orElseThrow();
            bit(BudgetA2Consumer.land(raw),BudgetA2Consumer.land(y),"local H0 land proxy stays geometric");
            System.out.printf("LOCAL_H0_256\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\n",
                    k.x(),k.z(),localColumn(k).x(),localColumn(k).z(),hex(raw),hex(y),h.status(),h.water().state());
        }
        var localLand=new HashMap<K,Double>();
        for(K p:order(a.plan.ross)){
            double l=reader.landFrac512(p.x(),p.z()).orElseThrow();
            localLand.put(p,l);
            System.out.printf("LOCAL_LAND_FRAC512\t%d\t%d\t%s\n",p.x(),p.z(),hex(l));
        }
        double mx=TARGET.x()*512.0+256,mz=TARGET.z()*512.0+256;
        double h=a.h0(parentColumn(TARGET)).orElseThrow();
        double sm=reader.smoothedHeight(mx,mz).orElseThrow();
        var cs=land(TARGET);
        // Existing smoothedHeight's fixed central 4 order.
        double manual=(reader.cell256(cs.get(0).x(),cs.get(0).z()).orElseThrow()
            +reader.cell256(cs.get(2).x(),cs.get(2).z()).orElseThrow()
            +reader.cell256(cs.get(1).x(),cs.get(1).z()).orElseThrow()
            +reader.cell256(cs.get(3).x(),cs.get(3).z()).orElseThrow())*.25;
        bit(sm,manual,"shared four local cells, not independent terrain height");
        System.out.printf("LOCAL_SMOOTH_H0\t%s\t%s\n",hex(h),hex(sm));

        // Partial geometric factors extracted from old evalCoastCell. Not
        // a full coast14, and no coast dt nor actual marine semantics.
        var geometry=coastGeometry(TARGET,localLand,p->a.planet(p).orElseThrow());
        double landHere=geometry.landHere(),landSmooth=geometry.landSmooth(),near=geometry.near();
        double mxg=geometry.mxg(),mzg=geometry.mzg();
        var lat=ZonalForcing.backgroundAtModelZ(SEED,mz);
        double g=lat.geographicLatitudeFraction(),pole=lat.polewardSign();
        var su=wind.get(1);var wi=wind.get(-1);
        double f=Math.sqrt(Math.pow(Math.sin(Math.PI*.5*g),2)+.0324);
        double ekX=.5*(su.surfaceDownwindZ()+wi.surfaceDownwindZ())*pole/f;
        double ekZ=-.5*(su.surfaceDownwindX()+wi.surfaceDownwindX())/f*pole;
        double grad=Math.sqrt(mxg*mxg+mzg*mzg);
        double band=Math.max(4*landSmooth*(1-landSmooth),smooth((grad*4.5-.08)/(.45-.08)));
        double upwellRaw=clamp(Math.max(0,ekX*mxg+ekZ*mzg)*4.2)*band;
        double upwellTerm=-3.2*upwellRaw*(1-.65*landSmooth);
        double onshore=Math.max(0,-(su.surfaceDownwindX()*mxg+su.surfaceDownwindZ()*mzg)*3.5);
        double windRev=.5*(1-(su.surfaceDownwindX()*wi.surfaceDownwindX()+su.surfaceDownwindZ()*wi.surfaceDownwindZ()));
        double monsoon=clamp(landSmooth*(.45+.55*windRev)*smooth((onshore+.25*near-.04)/(.35-.04))*(1-smooth((g-.36)/(.54-.36))));
        double pMulProxy=1-.45*upwellRaw*smooth((landSmooth-.08)/(.35-.08));
        double cont=geometry.cont(),wCoast=geometry.wCoast();
        ck(cont>=0&&cont<=1&&monsoon==0,"actual high-latitude geometry continentality and monsoon proxy");
        System.out.printf("LOCAL_COAST_GEOMETRY\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN_MARINE_DT\tUNKNOWN_COAST_DT\tUNKNOWN_SUBHIGH_ASYM\tUNKNOWN_SEA\n",
            hex(landHere),hex(near),hex(landSmooth),hex(cont),hex(mxg),hex(mzg),hex(upwellRaw),hex(upwellTerm),hex(pMulProxy),hex(monsoon),hex(wCoast));

        double ross=a.ross(TARGET).orElseThrow();
        var t=tw.core.LocalThermalTermsProbe.evaluate(lat,ross,cont,h,sm,PROFILE.seaSurfaceY());
        ck(t.actualLocalTemperatureC().isEmpty()&&t.actualSeaLevelTemperatureC().isEmpty(),"missing marine/Foehn/noise means actual temperatures unknown");
        System.out.printf("LOCAL_THERMAL_TERMS\t%s\t%s\t%s\t%s\t%s\tUNKNOWN_COAST_DT\tUNKNOWN_FOEHN\tUNKNOWN_LOCAL_T\tUNKNOWN_SEA_LEVEL_T\tUNKNOWN_HUMIDITY\tUNKNOWN_P\tUNKNOWN_RUNOFF\n",
            hex(t.zonalShiftedReferenceTemperatureC()),hex(t.seasonalAmplitudeFromGeometricContinentalityC()),
            hex(t.possibleLapseCoolingLowC()),hex(t.possibleLapseCoolingHighC()),hex(t.plateauHeatLegacyProxyC()));
        for(double sy:new double[]{1,22}){
            var scenario=new tw.core.LocalThermalTermsProbe.PressureScenario(sy,1013.25,8400);
            double dz=h-PROFILE.seaSurfaceY(),p=scenario.pressureHpa(dz).orElseThrow();
            ck(p<scenario.seaReferenceHpa()&&scenario.pressureHpa(-1).isEmpty(),"conditional pressure only above datum");
            bit(scenario.pressureHpa(0).orElseThrow(),scenario.seaReferenceHpa(),"pressure reference plane");
            System.out.printf("LOCAL_PRESSURE_SCENARIO\t%s\t%s\t%s\t%s\t%s\tRESEARCH_ASSUMPTION_NOT_ACTUAL_ATMOSPHERE\n",
                hex(sy),hex(scenario.seaReferenceHpa()),hex(scenario.scaleHeightMetres()),hex(dz*sy),hex(p));
        }
        bad(()->new tw.core.LocalThermalTermsProbe.PressureScenario(0,1013.25,8400),"unknown/nonpositive calibration");
        K first=cs.get(0);
        var sparse=new HashMap<>(values);var missing=sparse.remove(first);
        var lost=localReader(Set.copyOf(allowed),sparse);
        ck(lost.landFrac512(TARGET.x(),TARGET.z()).isEmpty()&&lost.smoothedHeight(mx,mz).isEmpty(),"missing local H0 leaf not renormalized");
        bad(()->localReader(Set.copyOf(allowed),Map.of(cs.get(1),missing)),"local wrong coordinate");
        var alt=new InitialSurfaceH0.Mapping(PROFILE,1,160,64,304);
        var wrong=InitialSurfaceH0.generate(alt,alt.revision(),localColumn(first),missing.prior());
        bad(()->localReader(Set.copyOf(allowed),Map.of(first,wrong)),"local wrong revision");
        bad(()->reader.cell256(9999,9999),"local out of scope");
        System.out.println("LOCAL_SCOPE_PASS\t20\t5\t4\tNO_MARINE_DT_T_P_OR_HYDROLOGY");
    }

    // Independent historical reference world, NOT an input or a cache for
    // H0. Only compare finished reads/numbers. Do not relabel old receipts.
    private static void compareOld(Path nativePath, Plan plan, Map<Column,InitialSurfaceH0.Sample> samples, Scope h0) throws Exception {
        var fixture=StageCombo115.load(nativePath);
        try(var old=new StageCombo115.Owner(OLD,Set.of(TARGET))) {
            for(int season:new int[]{1,-1}){
                var e=fixture.get(new StageCombo115.NativeKey(SEED,TARGET,season));ck(e!=null,"actual old fixture target");
                var lat=ZonalForcing.backgroundAtModelZ(SEED,TARGET.z()*512.0+256);
                bit(lat.geographicLatitudeFraction(),e.g(),"reference latitude");
                bit(lat.polewardSign(),e.pole(),"reference pole");
                int[] i={0};
                var v=old.wind(TARGET,season,(q,x)->{
                    var ex=e.receipts().get(i[0]++);
                    ck(q.world().equals(OLD)&&ex.role().equals(q.role().name())&&ex.coord().equals(center(q)),"historical reference identity/order");
                    bit(x,ex.value(),"historical original role value");
                }).orElseThrow();
                ck(i[0]==9,"historical original role count");
                for(int j=0;j<6;j++)bit(fields(v)[j],e.direction()[j],"historical original direction");
                System.out.printf("REF_WIND\t%d\t%s%n",season,v);
            }
            old.cap();ck(old.raw1024.keySet().equals(plan.nodes),"historical reference uses same 183 leaf coordinates");
            for(K n:plan.nodes)bit(old.raw1024.get(n),samples.get(nodeColumn(n)).prior().macroY().orElseThrow(),"old support vs fresh public macro source");
            int decreased=0;
            for(K p:order(plan.parents)){
                var reference=old.planet(p).orElseThrow();var current=h0.planet(p).orElseThrow();
                bit(reference.land(),current.land(),"aggregated datum-anchored land proxy");
                bit(reference.depth(),current.depth(),"aggregated datum-anchored depth proxy");
                ck(current.elevation()<=reference.elevation()+64*Math.ulp(381.0),"candidate elevation proxy does not increase");
                if(current.elevation()<reference.elevation())decreased++;
                System.out.printf("REF_PLANET\t%d\t%d\t%s\t%s\t%s%n",p.x(),p.z(),hex(reference.land()),hex(reference.elevation()),hex(reference.depth()));
            }
            System.out.printf("REF_COMPARE\tparents=%d\televDecreased=%d\n",plan.parents.size(),decreased);
        }
    }
    public static void main(String[] args) throws Exception {
        // Keep the independently frozen S2b2a command and outputs exactly
        // intact. Only the explicit research extension invokes local terms.
        boolean local=args.length>0&&args[args.length-1].equals("local");
        if(local)args=Arrays.copyOf(args,args.length-1);
        if(args.length>2)throw new IllegalArgumentException("[native.tsv or -] [reverse] [local]");
        Plan plan=new Plan();
        boolean reverse=args.length==2&&args[1].equals("reverse");
        if(args.length==2&&!reverse)throw new IllegalArgumentException("second argument must be reverse");
        var samples=fresh(plan,reverse);
        Scope a=new Scope(plan,MAP.revision(),samples);
        System.out.printf("H0_ID\t%s\t%s\t%s\t%s\t%s\t%s\n",WORLD.identity(),WORLD.seed(),WORLD.dimension(),WORLD.rules(),MAP.revision().profile().version(),MAP.revision().producerVersion());
        System.out.printf("H0_DATUM\t%d\t%d\t%d\t%d\n",PROFILE.minBlockY(),PROFILE.maxBlockYExclusive(),PROFILE.seaSurfaceY(),MAP.revision().epoch());
        var cols=samples.keySet().stream().sorted(Comparator.comparingInt(Column::z).thenComparingInt(Column::x)).toList();
        int high=0;
        for(Column c:cols){
            var v=samples.get(c);double raw=v.prior().macroY().orElseThrow(), h=a.h0(c).orElseThrow();
            bit(BudgetA2Consumer.land(raw),BudgetA2Consumer.land(h),"unchanged land proxy at actual leaf");
            bit(BudgetA2Consumer.depth(raw),BudgetA2Consumer.depth(h),"unchanged depth proxy at actual leaf");
            ck(h<=raw+Math.ulp(raw),"H0 not amplifying at actual source");if(h<raw)high++;
            System.out.printf("H0_LEAF\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s\n",c.equals(parentColumn(TARGET))?"TARGET_CENTER":"A2C_NODE1024",c.x(),c.z(),v.prior().source().mode(),v.status(),hex(raw),hex(h),v.water().state());
        }
        var lat=ZonalForcing.backgroundAtModelZ(SEED,TARGET.z()*512.0+256);
        System.out.printf("H0_LATITUDE\t%d\t%d\t%s\t%s\t%s\n",TARGET.x(),TARGET.z(),hex(lat.zModel()),hex(lat.geographicLatitudeFraction()),hex(lat.polewardSign()));
        Map<Integer,SeasonalWind.Directions> winds=new TreeMap<>();
        for(int season:new int[]{1,-1}){var d=a.wind(season).orElseThrow();directions(d);winds.put(season,d);}
        a.cardinality();
        for(K p:order(plan.parents)){
            var t=a.planet(p).orElseThrow();
            // Same old scalar law but this H0 mapping has a lower envelope.
            // Test-only aggregate feasibility, not a new source or cap.
            double eps=128*Math.ulp(241.0), eMax=MAP.upperCandidateY()-PROFILE.seaSurfaceY();
            double dMax=PROFILE.seaSurfaceY()-InitialSurfaceH0.MACRO_MIN_Y;
            ck(t.elevation()<=eMax*t.land()+eps&&t.depth()<=dMax*(1-t.land())+eps
                &&t.elevation()+eps>=BudgetA2Consumer.elevationLowerBound(t.land())
                &&t.depth()+eps>=BudgetA2Consumer.depthLowerBound(t.land()),"H0 planetary proxy joint bounds");
            System.out.printf("H0_PLANET\t%d\t%d\t%s\t%s\t%s\n",p.x(),p.z(),hex(t.land()),hex(t.elevation()),hex(t.depth()));
        }
        for(K p:order(plan.ross))System.out.printf("H0_ROSSBY\t%d\t%d\t%s\n",p.x(),p.z(),hex(a.ross(p).orElseThrow()));
        for(String s:a.trace)System.out.println(s);
        for(var e:winds.entrySet())System.out.printf("H0_WIND\t%d\t%s\n",e.getKey(),e.getValue());
        System.out.printf("SUPPORT\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\n",samples.size(),plan.nodes.size(),a.leafReads,a.planetCache.size(),a.cornerCache.size(),a.rossCache.size(),a.b1Land,a.b1Elev,a.b2Land,a.b2Ross);
        System.out.println("H0_REDUCED\t"+high);
        if(local)localThermal(a,winds,reverse);
        // Historical comparison is optional only to allow staged CPU work.
        if(args.length>=1&&!args[0].equals("-")) compareOld(Path.of(args[0]),plan,samples,a);
        boolean negativeWitnessed=rejectCases(plan,samples,a);
        System.out.printf("%s\tchecks=%d\tNO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED\n",
                negativeWitnessed?"PASS_RESEARCH_DIRECTION_ONLY":"HOLD_UNREPRESENTABLE_H0_NEGATIVE_NOT_WITNESSED",checks);
    }
}
