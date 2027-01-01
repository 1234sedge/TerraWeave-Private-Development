package tw.geo;

import java.nio.file.Path;
import java.io.PrintStream;
import java.util.*;
import tw.climate.RossbyBackground;
import tw.climate.SeasonalWind;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.surface.InitialSurfaceH0;
import static tw.geo.ChunkSupportBudget.*;
import static tw.surface.SurfaceContract.*;

/**
 * S2b2e TEST ONLY. Fixed GOLD five-parent plus 28-parent downwind funnel; private H0 scope; no new
 * production owner, receipt type, climate model, water or public domain.
 * Reuses the actual A2c numerical kernel and B1/B2 receipt consumers.
 */
public final class GoldMarineWindFunnelProbe {
    private static final long SEED = 6542668978087074185L;
    private static final K TARGET = new K(81, -38);
    private static final Set<K> TARGETS = targets();
    private static Set<K> targets(){
        var q=new HashSet<K>();for(int x=81;x<=85;x++)q.add(new K(x,-38));
        for(int x=80;x<=83;x++)for(int z=-45;z<=-39;z++)q.add(new K(x,z));
        return Set.copyOf(q);
    }
    private static final WorldKey WORLD = new WorldKey("09-public-macro-map", SEED, "overworld", "reference");
    private static final WorldKey OLD = new WorldKey("combo115", SEED, "overworld", "A2c+B1+B2");
    private static final VerticalProfile PROFILE = new VerticalProfile(WORLD, "S1a-test-overworld-v1", -64, 320, 63);
    private static final InitialSurfaceH0.Mapping MAP = new InitialSurfaceH0.Mapping(PROFILE, 0, 160, 64, 304);
    private static final Comparator<K> ORDER = Comparator.comparingInt(K::z).thenComparingInt(K::x);
    private int checks;
    private final PrintStream out;
    private GoldMarineWindFunnelProbe(PrintStream out){this.out=Objects.requireNonNull(out);}
    private void ck(boolean pass, String why) {
        if (!pass) throw new AssertionError(why);
        checks++;
    }
    private void bit(double a, double b, String why) {
        ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b), why+" "+hex(a)+" / "+hex(b));
    }
    private static String hex(double d) {return Double.toHexString(d);}
    private void bad(Runnable work, String why) {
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
    private final class Plan {
        final Set<K> ross, parents, corners, nodes;
        final Map<K, Set<K>> land, elev;
        final Set<Column> columns;
        Plan() {
            var rs=new HashSet<K>();for(K t:TARGETS){rs.add(t);rs.add(at(t,1,0));rs.add(at(t,-1,0));rs.add(at(t,0,1));rs.add(at(t,0,-1));}ross=Set.copyOf(rs);
            var ls=new HashMap<K,Set<K>>(); var es=new HashMap<K,Set<K>>();
            var ps=new HashSet<K>(); var cs=new HashSet<K>(); var ns=new HashSet<K>();
            for (K r:ross) {
                var l=new HashSet<K>();
                // Exactly fixed expected old B1 active-band provenance; actual
                // requests and ZonalForcing branch remain separately checked.
                if(r.z()>=-40||r.z()==-46){
                    l.add(r);
                    for(int dx:new int[]{-14,-9,-5,-2,2,5,9,14})
                        for(int dz:new int[]{-2,0,2})l.add(at(r,dx,dz));
                }
                var e=new HashSet<K>();
                // Fixed expected branch for this preregistered corridor, not a new Rossby formula.
                if(r.z()==-37)for(int d=0;d<10;d++)for(int dz=-1;dz<=1;dz++)e.add(at(r,-d,dz));
                ls.put(r,Set.copyOf(l));es.put(r,Set.copyOf(e));ps.addAll(l);ps.addAll(e);
            }
            for(K t:TARGETS){ps.add(at(t,1,0));ps.add(at(t,-1,0));ps.add(at(t,0,1));ps.add(at(t,0,-1));}
            land=Map.copyOf(ls);elev=Map.copyOf(es);parents=Set.copyOf(ps);
            for(K p:parents)for(int i=0;i<4;i++)cs.add(corner(p,i));
            corners=Set.copyOf(cs);
            for(K c:corners)for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++)
                if(dx*dx+dz*dz<=5)ns.add(at(c,dx,dz));
            nodes=Set.copyOf(ns);
            var cols=new HashSet<Column>();
            for(K n:nodes)cols.add(nodeColumn(n));for(K t:TARGETS)cols.add(parentColumn(t));
            columns=Set.copyOf(cols);
            ck(ross.size()==59&&parents.size()==381&&corners.size()==166&&nodes.size()==288&&columns.size()==321,"fixed support footprint");
            for(K r:ross) {
                var g=ZonalForcing.backgroundAtModelZ(SEED,r.z()*512.0+256.0).geographicLatitudeFraction();
                ck(((g>.12)==(r.z()>=-40||r.z()==-46))&&((g>.26)==(r.z()==-37)),"fixed GOLD B1 early-zero and orographic branch expectation");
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
    private final class Scope {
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
        Optional<SeasonalWind.Receipt> b2(K from,int season, SeasonalWind.Request q) {
            K p=center(q);
            if(!world.equals(q.world())||!TARGETS.contains(from)||!plan.ross.contains(p)||Math.abs(p.x()-from.x())+Math.abs(p.z()-from.z())>1||(q.role()==SeasonalWind.Role.LAND&&p.equals(from)))
                throw new IllegalArgumentException("wrong B2 request owner/role/coordinate");
            OptionalDouble v;
            if(q.role()==SeasonalWind.Role.LAND) {
                b2Land++;var t=planet(p);v=t.isPresent()?OptionalDouble.of(t.orElseThrow().land()):OptionalDouble.empty();
            } else {b2Ross++;v=ross(p);}
            if(v.isEmpty())return Optional.empty();
            trace.add("B2\t"+from.x()+"\t"+from.z()+"\t"+season+"\t"+q.role()+"\t"+p.x()+"\t"+p.z()+"\t"+hex(v.getAsDouble()));
            return Optional.of(new SeasonalWind.Receipt(q,v.getAsDouble()));
        }
        Optional<SeasonalWind.Directions> wind(K from,int season) {
            if(!TARGETS.contains(from))throw new IllegalArgumentException("outside fixed B2 corridor");
            return SeasonalWind.evaluate(world,from.x(),from.z(),season,q->b2(from,season,q));
        }
        void cardinality(){
            ck(planetCache.keySet().equals(plan.parents)&&cornerCache.keySet().equals(plan.corners)
                    &&rossCache.keySet().equals(plan.ross),"complete actual role coverage");
            ck(leafReads==166*21&&b1Land==725&&b1Elev==150&&b2Land==264&&b2Ross==330,"exact actual visit counts");
        }
    }
    /** S2b3a test-only owner. Reuse the same private Plan/Scope and its
     * existing A2/B1/B2 receipts; no alternative wind formula or producer.
     * BoundDirection can only be issued from a real scoped evaluation. */
    static final class LabelScope {
        private final GoldMarineWindFunnelProbe verification;
        private final Plan plan;
        LabelScope(PrintStream out){verification=new GoldMarineWindFunnelProbe(out);plan=verification.new Plan();}
        private final Object owner = new Object();
        Set<Column> columns() { return plan.columns; }
        Set<K> targets() { return TARGETS; }
        CandidateRevision revision() { return MAP.revision(); }
        VerticalProfile profile() { return PROFILE; }
        InitialSurfaceH0.Mapping mapping() { return MAP; }
        boolean owns(BoundDirection v) { return v != null && v.owner == owner; }
        List<BoundDirection> evaluate(CandidateRevision rev, Map<Column,InitialSurfaceH0.Sample> joined, boolean reverse) {
            if (!rev.profile().equals(PROFILE) || !rev.producerVersion().equals(MAP.revision().producerVersion()))
                throw new IllegalArgumentException("wrong GOLD direction field world/profile/producer");
            var subset = new HashMap<Column,InitialSurfaceH0.Sample>();
            for (Column c: plan.columns) {
                var sample=joined.get(c);
                if (sample==null) throw new IllegalArgumentException("missing actual planned H0 leaf");
                verification.ck(sample.prior().source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"joined actual aligned wind source");
                subset.put(c,sample);
            }
            var scope=verification.new Scope(plan,rev,subset);
            var ordered=new ArrayList<>(order(TARGETS));if(reverse)Collections.reverse(ordered);
            int[] seasons=reverse?new int[]{-1,1}:new int[]{1,-1};
            var out=new ArrayList<BoundDirection>();
            for(K p:ordered)for(int season:seasons){
                var v=scope.wind(p,season).orElseThrow();verification.directions(v);
                var h=scope.h0(parentColumn(p)).orElseThrow();
                out.add(new BoundDirection(owner,rev,p,season,h,v));
            }
            scope.cardinality();
            return List.copyOf(out);
        }
    }
    static final class BoundDirection {
        private final Object owner;
        private final CandidateRevision revision;
        private final K parent;
        private final int season;
        private final double centerH0;
        private final SeasonalWind.Directions direction;
        private BoundDirection(Object owner,CandidateRevision revision,K parent,int season,double centerH0,SeasonalWind.Directions direction){
            this.owner=owner;this.revision=revision;this.parent=parent;this.season=season;this.centerH0=centerH0;this.direction=direction;
        }
        CandidateRevision revision(){return revision;}
        K parent(){return parent;}
        int season(){return season;}
        double centerH0(){return centerH0;}
        SeasonalWind.Directions direction(){return direction;}
    }

    private static double[] fields(SeasonalWind.Directions v) {
        return new double[]{v.surfaceUpwindX(),v.surfaceUpwindZ(),v.surfaceDownwindX(),v.surfaceDownwindZ(),v.upperUpwindX(),v.upperUpwindZ()};
    }
    private void directions(SeasonalWind.Directions v) {
        double[] a=fields(v);
        ck(Arrays.stream(a).allMatch(Double::isFinite),"finite direction");
        ck(a[0]==-a[2]&&a[1]==-a[3],"surface opposition");
        ck(Math.abs(Math.hypot(a[0],a[1])-1)<=4e-15&&Math.abs(Math.hypot(a[4],a[5])-1)<=4e-15,"direction norm, not speed");
    }
    private Map<Column,InitialSurfaceH0.Sample> fresh(Plan plan,boolean reverse) {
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
    private void rejects(Plan plan, Map<Column,InitialSurfaceH0.Sample> samples, Scope a){
        Column c=parentColumn(TARGET);var actual=samples.get(c);
        var later=new InitialSurfaceH0.Mapping(PROFILE,1,160,64,304);
        var stale=InitialSurfaceH0.generate(later,later.revision(),c,actual.prior());
        bad(()->new Scope(plan,MAP.revision(),Map.of(c,stale)),"stale epoch");
        var foreignWorld=new WorldKey(WORLD.identity(),42L,WORLD.dimension(),WORLD.rules());
        var foreignProfile=new VerticalProfile(foreignWorld,PROFILE.version(),-64,320,63);
        var wrong=new InitialSurfaceH0.Mapping(foreignProfile,0,160,64,304);
        bad(()->new Scope(plan,wrong.revision(),samples),"different seed full world");
        bad(()->a.b2(TARGET,1,new SeasonalWind.Request(WORLD,SeasonalWind.Role.LAND,85,-38)),"out-of-parent role even if other corridor member");
        bad(()->a.b2(TARGET,1,new SeasonalWind.Request(WORLD,SeasonalWind.Role.LAND,81,-38)),"self LAND role");
        bad(()->a.b2(TARGET,1,new SeasonalWind.Request(OLD,SeasonalWind.Role.ROSSBY,81,-38)),"historical world not re-labeled");
        bad(()->a.wind(new K(78,-34),1),"unregistered far peak");
        Column required=nodeColumn(corner(TARGET,0));
        var sparse=new HashMap<>(samples);ck(sparse.remove(required)!=null,"required leaf exists prior negative");
        Scope lost=new Scope(plan,MAP.revision(),sparse);
        ck(lost.h0(required).isEmpty()&&lost.wind(TARGET,1).isEmpty()&&lost.wind(TARGET,-1).isEmpty(),"missing authentic leaf -> both seasons UNKNOWN");
        var targetRegion=order(plan.nodes).getFirst();Column wrongColumn=nodeColumn(targetRegion);
        bad(()->new Scope(plan,MAP.revision(),Map.of(wrongColumn,actual)),"wrong real absolute coordinate");
    }
    private void overlaps(Path path, Map<Column,InitialSurfaceH0.Sample> samples) throws Exception {
        var seen=new HashSet<Column>();
        for(String line:java.nio.file.Files.readAllLines(path)){
            if(line.startsWith("x\t"))continue;var q=line.split("\t");
            if(q.length!=4)throw new IllegalArgumentException("overlap format");
            var c=new Column(Integer.parseInt(q[0]),Integer.parseInt(q[1]));var a=samples.get(c);
            ck(a!=null&&seen.add(c),"registered previous true witness");
            bit(a.prior().macroY().orElseThrow(),Double.valueOf(q[2]),"real raw regression");
            bit(a.bed().solidTopY().orElseThrow(),Double.valueOf(q[3]),"real H0 regression");
        }
        ck(seen.contains(new Column(21760,-9472))&&java.util.stream.IntStream.rangeClosed(81,85).mapToObj(x->parentColumn(new K(x,-38))).allMatch(seen::contains),"includes real root and all 5 prior corridor centers");
        out.println("OVERLAP_ACTUAL\t"+seen.size());
    }
    static void runOnce(String[] args,PrintStream out) throws Exception {new GoldMarineWindFunnelProbe(out).runLegacy(args);}
    public static void main(String[] args) throws Exception {runOnce(args,System.out);}
    private void runLegacy(String[] args) throws Exception {
        if(args.length!=2||(!args[1].equals("forward")&&!args[1].equals("reverse")))throw new IllegalArgumentException("reference-overlap.tsv forward|reverse");
        var plan=new Plan();var samples=fresh(plan,args[1].equals("reverse"));
        Scope a=new Scope(plan,MAP.revision(),samples);
        out.printf("H0_ID\t%s\t%s\t%s\t%s\t%s\t%s\t%d\t%d\t%d\t%d%n",WORLD.identity(),WORLD.seed(),WORLD.dimension(),WORLD.rules(),PROFILE.version(),MAP.revision().producerVersion(),PROFILE.minBlockY(),PROFILE.maxBlockYExclusive(),PROFILE.seaSurfaceY(),MAP.revision().epoch());
        overlaps(Path.of(args[0]),samples);
        var cols=samples.keySet().stream().sorted(Comparator.comparingInt(Column::z).thenComparingInt(Column::x)).toList();
        for(Column c:cols){
            var v=samples.get(c);double raw=v.prior().macroY().orElseThrow(), h=a.h0(c).orElseThrow();
            bit(BudgetA2Consumer.land(raw),BudgetA2Consumer.land(h),"same land geometry proxy");
            bit(BudgetA2Consumer.depth(raw),BudgetA2Consumer.depth(h),"same depth geometry proxy");
            ck(v.water().state()==WaterState.UNKNOWN&&h<=raw+Math.ulp(raw),"real H0 only");
            out.printf("H0_LEAF\t%d\t%d\t%s\t%s\t%s%n",c.x(),c.z(),hex(raw),hex(h),v.water().state());
        }
        var winds=new TreeMap<String,SeasonalWind.Directions>();
        for(K t:order(TARGETS))for(int season:new int[]{1,-1}){
            var d=a.wind(t,season).orElseThrow();directions(d);winds.put(t.x()+":"+t.z()+":"+season,d);
            var lat=ZonalForcing.backgroundAtModelZ(SEED,t.z()*512.0+256.0);
            out.printf("WIND\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s%n",t.x(),t.z(),season,hex(lat.geographicLatitudeFraction()),hex(lat.polewardSign()),hex(a.h0(parentColumn(t)).orElseThrow()),hex(d.surfaceUpwindX()),hex(d.surfaceUpwindZ()),hex(d.surfaceDownwindX()),hex(d.surfaceDownwindZ()),hex(d.upperUpwindX()),hex(d.upperUpwindZ()));
        }
        a.cardinality();
        for(K p:order(plan.parents)){
            var t=a.planet(p).orElseThrow();out.printf("PLANET\t%d\t%d\t%s\t%s\t%s%n",p.x(),p.z(),hex(t.land()),hex(t.elevation()),hex(t.depth()));
        }
        for(K p:order(plan.ross))out.printf("ROSSBY\t%d\t%d\t%s%n",p.x(),p.z(),hex(a.ross(p).orElseThrow()));
        for(String x:a.trace)out.println(x);
        rejects(plan,samples,a);
        out.printf("SUPPORT\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d%n",samples.size(),plan.nodes.size(),a.leafReads,a.planetCache.size(),a.cornerCache.size(),a.rossCache.size(),a.b1Land,a.b1Elev,a.b2Land,a.b2Ross);
        out.printf("PASS_RESEARCH_DIRECTIONS_ONLY\tchecks=%d\tNO_WATER_P_RUNOFF_TEMPERATURE_OR_WIND_SPEED%n",checks);
    }
}
