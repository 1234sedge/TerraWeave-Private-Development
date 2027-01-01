package tw.geo;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.function.Function;
import tw.core.WorldKey;
import tw.core.WarmSaturationCapacity;
import tw.core.LocalThermalTermsProbe;
import tw.hydro.SurfaceDrainage.Grid;
import tw.hydro.SurfaceDrainage.Boundary;
import tw.hydro.SurfaceDrainage.BoundaryKind;
import tw.hydro.SurfaceDrainage.Face;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import static tw.geo.ChunkSupportBudget.*;
import tw.geo.GoldMarineWindFunnelProbe.LabelScope;
import tw.geo.GoldMarineWindFunnelProbe.BoundDirection;

/**
 * S2b3a validation only: finite one-time assumed tracer/carrier inventory
 * through already measured H0-derived surface directions. Not a climate
 * field, evaporation, precipitation, water body, or persisted boundary
 * receipt. No source is obtained from a table, a raw direction scalar, an
 * unlimited-head reservoir or an unobserved part of the world.
 */
public final class GoldVaporTagProbe {
    private static final String DIRECTION_SOURCE_SHA="97205c18614bab48a24d2bd16be6974039e9c9b32204b6764303ae177bfc3be2";
    private static final K SOURCE_PARENT=new K(85,-38);
    private static final int PITCH=256, SOURCE_COUNT=72, MAX_HOPS=33;
    private static final Comparator<Column> CO=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static final Comparator<K> KO=Comparator.comparingInt(K::z).thenComparingInt(K::x);
    private static final int[] DX={0,1,0,-1},DZ={-1,0,1,0};
    private int checks,rejected;
    private final PrintStream out;
    private final boolean capacityStudy;
    private final Set<K> capacityPathParents=new HashSet<>();
    private int capacityTrials;
    private GoldVaporTagProbe(PrintStream out,boolean capacityStudy){this.out=Objects.requireNonNull(out);this.capacityStudy=capacityStudy;}
    private static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
    private void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private void bad(Runnable work,String why) {
        try {work.run();}catch(IllegalArgumentException x){ck(x.getMessage().contains(why),"wrong rejection: "+x.getMessage()+" / "+why);rejected++;return;}
        throw new AssertionError("invalid input accepted: "+why);
    }
    private static String hex(double v){return Double.toHexString(v);}
    private static K parent(Column c){return new K(Math.floorDiv(c.x(),PITCH),Math.floorDiv(c.z(),PITCH));}
    private static String key(K p){return p.x()+":"+p.z();}
    private static List<Column> order(Collection<Column> cols,boolean reverse){
        var v=new ArrayList<>(cols);v.sort(CO);if(reverse)Collections.reverse(v);return v;
    }
    private List<Boundary> exterior(CandidateRevision r,Grid g,boolean reverse){
        var v=new ArrayList<Boundary>();
        for(int i=0;i<g.size();i++){
            int x=i%g.width(),z=i/g.width();
            for(int j=0;j<4;j++)if(x+DX[j]<0||x+DX[j]>=g.width()||z+DZ[j]<0||z+DZ[j]>=g.height())
                v.add(new Boundary(r,g.column(i),1,Face.values()[j],BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
        }
        if(reverse)Collections.reverse(v);
        ck(v.size()==68&&v.size()==g.boundaryFaces(),"actual open margin");
        return v;
    }

    /** Exact finite arithmetic only for ray/face crossing; never used to
     * replace a core climate/geography algorithm. Exact binary64 directions
     * are preserved rather than invent a floating corner tolerance. */
    private record R(BigInteger n,BigInteger d) implements Comparable<R> {
        R {
            if(d.signum()==0)throw new ArithmeticException("zero denominator");
            if(d.signum()<0){n=n.negate();d=d.negate();}
            var g=n.gcd(d);n=n.divide(g);d=d.divide(g);
        }
        static R of(long n){return new R(BigInteger.valueOf(n),BigInteger.ONE);}
        static R of(double x){
            require(Double.isFinite(x),"nonfinite direction");
            var a=new BigDecimal(x);
            return new R(a.unscaledValue(),BigInteger.TEN.pow(a.scale()));
        }
        R add(R b){return new R(n.multiply(b.d).add(b.n.multiply(d)),d.multiply(b.d));}
        R sub(R b){return new R(n.multiply(b.d).subtract(b.n.multiply(d)),d.multiply(b.d));}
        R mul(R b){return new R(n.multiply(b.n),d.multiply(b.d));}
        R div(R b){return new R(n.multiply(b.d),d.multiply(b.n));}
        int sign(){return n.signum();}
        @Override public int compareTo(R b){return n.multiply(b.d).compareTo(b.n.multiply(d));}
        @Override public String toString(){return n+"/"+d;}
    }
    private static final R ZERO=R.of(0),HALF=R.of(1).div(R.of(2));
    private record Motion(R dx,R dz,boolean highCenter){
        static Motion of(double dx,double dz,boolean high){
            require(Double.isFinite(dx)&&Double.isFinite(dz)&&Math.abs(Math.hypot(dx,dz)-1)<=4e-15,"nonunit motion");
            return new Motion(R.of(dx),R.of(dz),high);
        }
    }
    private enum Stop {RETAINED,EXTERIOR_UNRESOLVED,PENDING_MISSING_DIRECTION,PENDING_BUDGET,PENDING_CORNER,PENDING_REENTRY}
    private record Crossing(K from,K to,R cumulative){
        @Override public String toString(){return key(from)+">"+key(to)+"@"+cumulative;}
    }
    private record Route(Stop stop,K parent,R x,R z,R used,List<Crossing> faces,int highCenters){}
    private static Route stopped(Stop state,K parent,R x,R z,R used,List<Crossing> faces,int high){
        return new Route(state,parent,x,z,used,List.copyOf(faces),high);
    }
    private static R bound(int slot,int sign){return R.of((long)slot*PITCH+(sign>0?PITCH:0));}
    private static R crossing(R position,int slot,R velocity){
        return velocity.sign()==0?null:bound(slot,velocity.sign()).sub(position).div(velocity);
    }
    private static boolean inClosedParent(R p,int slot){
        return p.compareTo(bound(slot,-1))>=0&&p.compareTo(bound(slot,1))<=0;
    }
    private Route route(Column start,Set<K> domain,Function<K,Optional<Motion>> field,R limit,int hopBudget){
        require(start!=null&&domain!=null&&field!=null&&domain.contains(parent(start))&&limit.sign()>=0
                &&hopBudget>=0&&hopBudget<=MAX_HOPS,"invalid finite ray scope/budget");
        K p=parent(start);R x=R.of(start.x()).add(HALF),z=R.of(start.z()).add(HALF),used=ZERO;
        var faces=new ArrayList<Crossing>();int high=0;
        while(true){
            ck(inClosedParent(x,p.x())&&inClosedParent(z,p.z()),"exact position in admitted parent closure");
            R remain=limit.sub(used);
            ck(remain.sign()>=0,"not beyond finite horizon");
            if(remain.sign()==0)return stopped(Stop.RETAINED,p,x,z,used,faces,high);
            if(faces.size()>=hopBudget)return stopped(Stop.PENDING_BUDGET,p,x,z,used,faces,high);
            var dir=field.apply(p);
            if(dir.isEmpty())return stopped(Stop.PENDING_MISSING_DIRECTION,p,x,z,used,faces,high);
            var m=dir.orElseThrow();if(m.highCenter())high++;
            R tx=crossing(x,p.x(),m.dx()),tz=crossing(z,p.z(),m.dz());
            require(tx!=null||tz!=null,"no moving direction");
            ck((tx==null||tx.sign()>=0)&&(tz==null||tz.sign()>=0),"positive boundary ray");
            boolean corner=tx!=null&&tz!=null&&tx.compareTo(tz)==0;
            boolean takeX=tz==null||(tx!=null&&tx.compareTo(tz)<0);
            R step=takeX?tx:tz;
            if(remain.compareTo(step)<0){
                return stopped(Stop.RETAINED,p,x.add(remain.mul(m.dx())),z.add(remain.mul(m.dz())),limit,faces,high);
            }
            if(step.sign()==0)return stopped(corner?Stop.PENDING_CORNER:Stop.PENDING_REENTRY,p,x,z,used,faces,high);
            x=x.add(step.mul(m.dx()));z=z.add(step.mul(m.dz()));used=used.add(step);
            if(corner)return stopped(Stop.PENDING_CORNER,p,x,z,used,faces,high);
            K next=takeX?new K(Math.addExact(p.x(),m.dx().sign()),p.z()):new K(p.x(),Math.addExact(p.z(),m.dz().sign()));
            ck(Math.abs((long)next.x()-p.x())+Math.abs((long)next.z()-p.z())==1,"one cardinal face only");
            faces.add(new Crossing(p,next,used));p=next;
            if(!domain.contains(p))return stopped(Stop.EXTERIOR_UNRESOLVED,p,x,z,used,faces,high);
        }
    }

    /** Issued only by real ModelRoot + its finite unit-column result; no
     * permission or volume inferred from the unlimited model reservoir. */
    private record Footprint(ModelRoot root,List<Column> columns){}
    private static List<Column> registered(RootKey root){
        return order(patchColumns(root).stream().filter(c->parent(c).equals(SOURCE_PARENT)).toList(),false);
    }
    private static Footprint source(ModelRoot root,CandidateRevision rev,Result proof,List<Column> request){
        require(root!=null&&rev!=null&&proof!=null&&request!=null&&root.revision().equals(rev)&&proof.revision().equals(rev)
                &&root.key().world().equals(rev.profile().world())&&root.policy().equals(POLICY)&&proof.policy().equals(POLICY),
                "model root/proof revision identity");
        var fixed=registered(root.key());var offered=new HashSet<>(request);
        require(fixed.size()==SOURCE_COUNT&&request.size()==SOURCE_COUNT&&offered.size()==SOURCE_COUNT&&offered.equals(new HashSet<>(fixed)),
                "source must be exact unique registered unit columns");
        var patch=patchColumns(root.key());
        require(proof.visited()==289&&proof.grid().size()==289&&proof.grid().pitch()==1&&proof.cells().size()==289,
                "incomplete qualified patch proof");
        var by=new HashMap<Column,Cell>();
        for(var c:proof.cells())require(patch.contains(c.column())&&by.put(c.column(),c)==null,"wrong/duplicate proof column");
        for(Column c:fixed){
            var v=by.get(c);
            require(v!=null&&v.state()==State.SEA_CONNECTED_POTENTIAL&&v.extent()==Extent.OPEN_UNKNOWN
                    &&v.root().isPresent()&&v.root().orElseThrow().equals(root.key()),"source not proven positive root potential");
        }
        return new Footprint(root,List.copyOf(fixed));
    }
    private record Slot(K parent,BoundDirection evidence){}
    private record Field(CandidateRevision revision,int season,Set<K> domain,Map<K,Motion> motion) {
        Optional<Motion> at(K p){return Optional.ofNullable(motion.get(p));}
    }
    private static Field field(LabelScope owner,CandidateRevision revision,int season,Set<K> domain,List<Slot> slots){
        require(owner!=null&&revision!=null&&(season==1||season==-1)&&domain!=null&&domain.contains(SOURCE_PARENT)
                &&domain.size()<=MAX_HOPS&&owner.targets().containsAll(domain),"fixed direction domain/season");
        require(slots!=null&&slots.size()<=domain.size(),"excess or duplicated direction input");
        var motion=new HashMap<K,Motion>();
        for(var s:slots){
            require(s!=null&&s.parent()!=null,"missing bound direction slot");
            var b=s.evidence();
            require(owner.owns(b)&&revision.equals(b.revision())&&b.season()==season&&s.parent().equals(b.parent())
                    &&domain.contains(s.parent()),"bound direction owner/revision/season/parent mismatch");
            var dir=b.direction();
            require(motion.put(s.parent(),Motion.of(dir.surfaceDownwindX(),dir.surfaceDownwindZ(),
                    b.centerH0()>=revision.profile().seaSurfaceY()))==null,"duplicate direction parent");
        }
        return new Field(revision,season,Set.copyOf(domain),Map.copyOf(motion));
    }
    private record Scenario(String scope,int season,int scale,int seconds,int speed,int dose,int budget){
        Scenario {
            require(scope!=null&&!scope.isBlank()&&(season==1||season==-1)&&
                    Set.of(1,12,16,22).contains(scale)&&seconds>=0&&seconds<=6000&&speed>=0&&speed<=8&&
                    (dose==0||dose==1)&&budget>=0&&budget<=MAX_HOPS,"invalid finite assumed scenario");
        }
        R distance(){return R.of((long)seconds*speed).div(R.of(scale));}
        String id(){return scope+":"+season+":"+scale+":"+seconds+":"+speed+":"+dose+":"+budget;}
        long perTag(){return (long)scale*scale*dose;}
        long perDry(){return (long)scale*scale*100;}
    }
    private record Packet(Column source,Route trace,long tag,long dry){}
    private record Trial(Scenario scenario,List<Packet> packets,long tagInput,long dryInput,long retained,long exported,long pending,
                         long dryRetained,long dryExported,long dryPending){}
    private Trial run(Footprint source,Scenario scenario,Field field){
        require(source!=null&&scenario!=null&&field!=null&&field.domain().contains(SOURCE_PARENT),"missing finite tagged route input");
        require(source.root().revision().equals(field.revision())&&scenario.season()==field.season(),
                "trial source/direction revision or season mismatch");
        require((scenario.scope().equals("expanded33")&&field.domain().size()==33)||
                ((scenario.scope().equals("short5")||scenario.scope().startsWith("control-"))&&field.domain().equals(shortDomain())),
                "trial scope differs from bound direction domain");
        List<Packet> packets=new ArrayList<>();var once=new HashSet<Column>();
        long tagInput=Math.multiplyExact(source.columns().size(),scenario.perTag()),dryInput=Math.multiplyExact(source.columns().size(),scenario.perDry());
        long unissuedTag=tagInput,unissuedDry=dryInput,retained=0,exported=0,pending=0,dryRetained=0,dryExported=0,dryPending=0;
        for(Column c:source.columns()){
            require(once.add(c),"duplicate source packet");
            long tag=scenario.perTag(),dry=scenario.perDry();
            unissuedTag=Math.subtractExact(unissuedTag,tag);unissuedDry=Math.subtractExact(unissuedDry,dry);
            var trace=route(c,field.domain(),field::at,scenario.distance(),scenario.budget());
            switch(trace.stop()){
                case RETAINED -> {retained=Math.addExact(retained,tag);dryRetained=Math.addExact(dryRetained,dry);}
                case EXTERIOR_UNRESOLVED -> {exported=Math.addExact(exported,tag);dryExported=Math.addExact(dryExported,dry);}
                default -> {pending=Math.addExact(pending,tag);dryPending=Math.addExact(dryPending,dry);}
            }
            ck(tag>=0&&dry>=0&&unissuedTag>=0&&unissuedDry>=0,"finite explicit initial inventory");
            packets.add(new Packet(c,trace,tag,dry));
        }
        ck(packets.size()==SOURCE_COUNT&&once.size()==SOURCE_COUNT&&unissuedTag==0&&unissuedDry==0,"each source packet issued exactly once");
        ck(Math.addExact(Math.addExact(retained,exported),pending)==tagInput&&
                Math.addExact(Math.addExact(dryRetained,dryExported),dryPending)==dryInput,"independent exact kg budgets");
        return new Trial(scenario,List.copyOf(packets),tagInput,dryInput,retained,exported,pending,dryRetained,dryExported,dryPending);
    }
    private void emit(Trial v){
        var s=v.scenario();
        out.printf("TRIAL\t%s\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\tASSUMED_TEST\tACTUAL_TOTAL_HUMIDITY_T_p_P_UNKNOWN\tarea_m2=%d\tt0_s=0\tdry_dose_kg_m2=100\tremaining_initial_tag_kg=0\tremaining_initial_dry_kg=0%n",
                s.id(),s.scope(),s.season(),s.scale(),s.seconds(),s.speed(),s.dose(),s.budget(),v.tagInput(),v.dryInput(),v.retained(),
                v.exported(),v.pending(),v.dryRetained(),v.dryExported(),v.dryPending(),v.packets().size(),(long)v.packets().size()*s.scale()*s.scale());
        for(var p:v.packets()){
            var t=p.trace();
            out.printf("PACKET\t%s\t%d\t%d\t%d\t%d\t%s\t%d\t%d\t%s\t%s\t%s\t%d\t%s\tNO_RAIN%n",
                    s.id(),p.source().x(),p.source().z(),p.tag(),p.dry(),t.stop(),t.parent().x(),t.parent().z(),
                    t.x(),t.z(),t.used(),t.highCenters(),String.join(",",t.faces().stream().map(Crossing::toString).toList()));
        }
        capacityDiagnostic(v);
    }
    /** S2b3b only: observe the actual retained label inventory under one
     * separately declared synthetic T,p. Never modify the tag/dry account,
     * never recover an unresolved external or pending packet, no actual
     * total water vapor or parcel vertical state. */
    private WarmSaturationCapacity.AssumedParcel assumedWarm(long dry,long tag){
        return new WarmSaturationCapacity.AssumedParcel(WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,
                OptionalDouble.of(15),OptionalDouble.of(100000),OptionalDouble.of(dry),OptionalDouble.of(tag),OptionalDouble.empty());
    }
    private void capacityDiagnostic(Trial trial){
        Scenario s=trial.scenario();
        if(!capacityStudy||!(s.scope().equals("short5")||s.scope().equals("expanded33")))return;
        for(Packet p:trial.packets()){
            for(Crossing c:p.trace().faces())capacityPathParents.add(c.from());
            if(p.trace().stop()==Stop.RETAINED)capacityPathParents.add(p.trace().parent());
        }
        if(s.season()!=-1||s.scale()!=12||s.seconds()!=600||s.speed()!=8||s.dose()!=1||s.budget()!=MAX_HOPS)return;
        ++capacityTrials;
        long dry=0,tag=0;int retained=0,unassigned=0;double sum=0;
        for(Packet packet:trial.packets()){
            if(packet.trace().stop()!=Stop.RETAINED){
                unassigned++;
                out.printf("CAPACITY_UNASSIGNED\t%s\t%d\t%d\t%s\t%d\t%d\tUNKNOWN_ACTUAL_TOTAL_OR_CAPACITY%n",
                        s.id(),packet.source().x(),packet.source().z(),packet.trace().stop(),packet.tag(),packet.dry());
                continue;
            }
            var a=WarmSaturationCapacity.assess(assumedWarm(packet.dry(),packet.tag()));
            ck(a.status()==WarmSaturationCapacity.Status.CAPACITY_ONLY_ASSUMED&&a.explicitTotal().isEmpty(),
                    "retained assumed tag cannot determine explicit total vapor or RH");
            var c=a.capacity().orElseThrow();
            dry=Math.addExact(dry,packet.dry());tag=Math.addExact(tag,packet.tag());retained++;sum+=c.saturationVaporKg();
            out.printf("CAPACITY_PACKET\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\tASSUMED_T15C_P100KPA_TOTAL_UNKNOWN%n",
                    s.id(),packet.source().x(),packet.source().z(),packet.trace().parent().x(),packet.trace().parent().z(),packet.tag(),packet.dry(),
                    hex(c.saturationWaterVaporPressurePa()),hex(c.saturationMixingRatioKgPerKgDry()),hex(c.saturationSpecificHumidityKgPerKgMoist()),hex(c.saturationVaporKg()));
        }
        ck(retained+unassigned==72&&tag==trial.retained()&&dry==trial.dryRetained(),"capacity only for existing retained inventory once");
        ck((s.scope().equals("short5")&&retained==45&&unassigned==27)||(s.scope().equals("expanded33")&&retained==72&&unassigned==0),"actual finite partition sensitivity retained");
        var combined=WarmSaturationCapacity.assess(assumedWarm(dry,tag));
        ck(combined.explicitTotal().isEmpty(),"aggregate assumed total remains unknown");
        var cap=combined.capacity().orElseThrow();
        ck(Math.abs(sum-cap.saturationVaporKg())<=retained*2*Math.ulp(cap.saturationVaporKg()),"approximate model capacity linear in fixed dry mass");
        out.printf("CAPACITY_TRIAL\t%s\t%d\t%d\t%d\t%d\t%s\t%s\tASSUMED_T15C_P100KPA_TOTAL_UNKNOWN_NO_RAIN%n",
                s.id(),retained,unassigned,tag,dry,hex(cap.saturationVaporKg()),hex(sum));
    }
    private void pressureDiagnostic(CandidateRevision rev,List<BoundDirection> winds){
        if(!capacityStudy)return;
        var centres=new TreeMap<K,Double>(KO);
        for(var w:winds){
            ck(rev.equals(w.revision()),"same authentic H0 revision for diagnostic");
            var old=centres.putIfAbsent(w.parent(),w.centerH0());
            ck(old==null||Double.doubleToRawLongBits(old)==Double.doubleToRawLongBits(w.centerH0()),"both seasons share H0");
        }
        int high=0,low=0,unknownPath=0;
        for(var q:centres.entrySet()){
            double dz=q.getValue()-rev.profile().seaSurfaceY();
            if(dz>=0)high++;else low++;
            for(int scale:new int[]{1,12,16,22}){
                var model=new LocalThermalTermsProbe.PressureScenario(scale,1013.25,8400);
                var value=model.pressureHpa(dz);
                ck(value.isPresent()==(dz>=0),"subdatum ground cannot be an air pressure reference");
                if(capacityPathParents.contains(q.getKey())){ck(value.isEmpty(),"actual reached path has no known above-datum centre");unknownPath++;}
                out.printf("PRESSURE_REFERENCE\t%d\t%d\t%s\t%d\t%s\tH0_REFERENCE_ONLY_ACTUAL_AIR_LEVEL_UNKNOWN%n",
                        q.getKey().x(),q.getKey().z(),hex(q.getValue()),scale,value.isPresent()?hex(value.getAsDouble()*100):"NA");
            }
        }
        ck(high==8&&low==25&&capacityPathParents.size()==11&&unknownPath==44&&capacityTrials==2,"fixed actual high/low and finite path evidence");
        out.printf("PRESSURE_PATH_SUMMARY\t%d\t%d\t%d\t%d\tNO_ACTUAL_T_PRESSURE_HUMIDITY_RAIN%n",high,low,capacityPathParents.size(),unknownPath);
    }
    private static List<Slot> slots(List<BoundDirection> winds,Set<K> domain,int season,boolean reverse){
        var out=new ArrayList<Slot>();
        for(var w:winds)if(w.season()==season&&domain.contains(w.parent()))out.add(new Slot(w.parent(),w));
        out.sort(Comparator.comparing(Slot::parent,KO));if(reverse)Collections.reverse(out);
        return out;
    }
    private static Set<K> shortDomain(){
        var out=new HashSet<K>();for(int i=81;i<=85;i++)out.add(new K(i,-38));return Set.copyOf(out);
    }
    private void syntheticRoutes(){
        // These are pure geometry controls, NOT actual wind, source or moisture.
        Column c=new Column(0,0);K a=new K(0,0),east=new K(1,0);
        var diagonal=Motion.of(Math.sqrt(.5),Math.sqrt(.5),false);
        var corner=route(c,Set.of(a),p->Optional.of(diagonal),R.of(1000),MAX_HOPS);
        ck(corner.stop()==Stop.PENDING_CORNER&&corner.faces().isEmpty()&&corner.x().equals(R.of(256))&&corner.z().equals(R.of(256)),
                "exact simultaneous corner does not invent diagonal crossing");
        var right=Motion.of(1,0,false);var left=Motion.of(-1,0,false);
        var reentry=route(c,Set.of(a,east),p->Optional.of(p.equals(a)?right:left),R.of(1000),MAX_HOPS);
        ck(reentry.stop()==Stop.PENDING_REENTRY&&reentry.faces().size()==1,"zero-distance reentry is pending, no infinite bouncing");
        var terminal=route(c,Set.of(a,east),p->Optional.of(right),R.of(255).add(HALF),MAX_HOPS);
        ck(terminal.stop()==Stop.RETAINED&&terminal.parent().equals(east)&&terminal.faces().size()==1&&terminal.x().equals(R.of(256)),
                "exact horizon at shared face is assigned once to entered parent");
        var exit=route(c,Set.of(a),p->Optional.of(right),R.of(255).add(HALF),MAX_HOPS);
        ck(exit.stop()==Stop.EXTERIOR_UNRESOLVED&&exit.parent().equals(east)&&exit.faces().size()==1,
                "exact horizon at exterior face is booked once as unresolved export");
        var high=route(c,Set.of(a),p->Optional.of(Motion.of(1,0,true)),R.of(1),MAX_HOPS);
        ck(high.stop()==Stop.RETAINED&&high.highCenters()==1,"higher center remains only a path annotation, not rain");
        bad(()->Motion.of(0,0,false),"nonunit motion");
        bad(()->route(c,Set.of(a),p->Optional.of(right),R.of(1000),MAX_HOPS+1),"invalid finite ray");
        out.println("SYNTHETIC_GEOMETRY\tCORNER_PENDING\tREENTRY_PENDING\tEXACT_FACE_HORIZON_ONCE\tHIGH_CENTER_NOT_RAIN\tNO_ACTUAL_WIND");
    }
    static void runOnce(String[] args,PrintStream out){new GoldVaporTagProbe(out,false).execute(args);}
    public static void main(String[] args){
        if(args.length==2&&args[0].equals("--capacity-study"))new GoldVaporTagProbe(System.out,true).execute(new String[]{args[1]});
        else runOnce(args,System.out);
    }
    private void execute(String[] args){
        require(args.length==1&&Set.of("forward","reverse").contains(args[0]),"forward|reverse required");
        boolean reverse=args[0].equals("reverse");
        var owner=new LabelScope(out);var rev=owner.revision();var rootKey=new RootKey(rev.profile().world(),42,-19);
        var wide=wideColumns(rootKey);var patch=patchColumns(rootKey);var anchors=geologyColumns(rootKey);
        var union=new HashSet<>(wide);union.addAll(patch);ck(union.size()==337&&anchors.size()==5,"frozen marine footprint");
        union.addAll(owner.columns());ck(union.size()==657&&owner.columns().size()==321,"one true joined 657-column input");
        var coords=order(union,reverse);var priors=samplePriors(owner.profile(),coords);
        var samples=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(int i=0;i<coords.size();i++){
            var c=coords.get(i);var p=priors.get(i);var v=InitialSurfaceH0.generate(owner.mapping(),rev,c,p);
            ck(c.equals(p.column())&&rev.equals(v.bed().revision())&&rev.equals(v.water().revision())&&v.water().state()==WaterState.UNKNOWN
                    &&v.status()==InitialSurfaceH0.Status.RESOLVED_H0&&samples.put(c,v)==null,"authentic joined sample");
        }
        var raw=new HashMap<Column,MacroHeight.Sample>();
        try(var read=new TectonicContext(rev.profile().world()).openSession()){
            for(Column c:order(anchors,reverse))ck(raw.put(c,read.rawMacro(c.point()))==null,"five authentic raw geological roles");
        }
        var root=qualifyRoot(rootKey,rev,order(wide,reverse).stream().map(samples::get).toList(),
                order(patch,reverse).stream().map(samples::get).toList(),order(anchors,reverse).stream().map(raw::get).toList()).root().orElseThrow();
        var center=rootKey.column();var grid=new Grid(center.x()-8,center.z()-8,17,17,1);
        var beds=order(patch,reverse).stream().map(samples::get).toList();var outside=exterior(rev,grid,reverse);
        var proof=analyze(rev,grid,beds,outside,Optional.of(root),289);
        var source=source(root,rev,proof,order(registered(rootKey),reverse));
        var winds=owner.evaluate(rev,samples,reverse);
        ck(winds.size()==66&&root.revision().equals(rev),"same H0 revision root and both-season directions");
        var w=rev.profile().world();
        out.printf("IDENTITY\t%s\t%d\t%s\t%s\t%s\t%s\t%d\t%d\t%d\t%d\t%s\t%s\t%d\t%d\t%s\tASSUMED_TEST_ONLY%n",
                w.identity(),w.seed(),w.dimension(),w.rules(),rev.profile().version(),rev.producerVersion(),rev.epoch(),
                rev.profile().minBlockY(),rev.profile().maxBlockYExclusive(),rev.profile().seaSurfaceY(),root.policy(),root.key().geologyVersion(),
                root.key().ix(),root.key().iz(),DIRECTION_SOURCE_SHA);
        out.printf("ROOT_PROOF\t%d\t%d\t%d\t%s\t%s\t%d\t%s\t%s%n",
                root.headY(),proof.visited(),outside.size(),hex(root.minWideDepth()),hex(root.minFaceDepth()),root.minWholeFaceDepth(),root.policy(),root.boundaryModel());
        for(var c:proof.cells())out.printf("POTENTIAL\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\tNO_WATER%n",
                c.column().x(),c.column().z(),c.state(),c.extent(),c.root().map(k->k.ix()+":"+k.iz()).orElse("NA"),
                c.towardRoot().map(p->p.x()+":"+p.z()).orElse("NA"),
                c.predecessorFaceContinuousDepth().isPresent()?hex(c.predecessorFaceContinuousDepth().getAsDouble()):"NA",
                c.predecessorFaceWholeDepth().isPresent()?Integer.toString(c.predecessorFaceWholeDepth().getAsInt()):"NA");
        for(var c:order(union,false)){
            var h=samples.get(c);
            out.printf("H0\t%d\t%d\t%s\t%s\t%s\t%s%n",c.x(),c.z(),h.prior().source().mode(),
                    hex(h.prior().macroY().orElseThrow()),hex(h.bed().solidTopY().orElseThrow()),h.water().state());
        }
        for(var c:order(anchors,false)){
            var a=raw.get(c).geometry().sediment().base().values().orElseThrow();
            out.printf("RAW\t%d\t%d\t%s\t%s\t%s\t%s%n",c.x(),c.z(),hex(a.prepairCrustProxy()),hex(a.nominalBaseThicknessKmProxy()),hex(a.oceanThermalMaskProxy()),hex(a.shelfGate()));
        }
        for(var c:source.columns())out.printf("SOURCE\t%d\t%d\t%d\t%d\tSEA_CONNECTED_POTENTIAL\tOPEN_UNKNOWN\tACTUAL_WATER_UNKNOWN%n",c.x(),c.z(),parent(c).x(),parent(c).z());
        for(var b:winds.stream().sorted(Comparator.comparing(BoundDirection::parent,KO).thenComparingInt(BoundDirection::season)).toList()){
            var d=b.direction();
            out.printf("BOUND_WIND\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tDIRECTION_ONLY%n",
                    b.parent().x(),b.parent().z(),b.season(),hex(b.centerH0()),hex(d.surfaceUpwindX()),hex(d.surfaceUpwindZ()),
                    hex(d.surfaceDownwindX()),hex(d.surfaceDownwindZ()),hex(d.upperUpwindX()),hex(d.upperUpwindZ()));
        }
        var shortDom=shortDomain();var longDom=owner.targets();
        for(String name:List.of("short5","expanded33"))for(int season:new int[]{1,-1}){
            var domain=name.equals("short5")?shortDom:longDom;
            var field=field(owner,rev,season,domain,slots(winds,domain,season,reverse));
            for(int scale:new int[]{1,12,16,22})for(int dt:new int[]{600,6000}){
                var t=run(source,new Scenario(name,season,scale,dt,8,1,MAX_HOPS),field);
                ck(t.packets().stream().allMatch(p->p.trace().highCenters()==0&&(p.trace().stop()==Stop.RETAINED||p.trace().stop()==Stop.EXTERIOR_UNRESOLVED)),
                        "known actual trajectories neither high center nor pending within fixed horizon");
                int expectedExit=dt==6000||scale==1?72:name.equals("short5")&&season==-1&&scale==12?27:0;
                ck(t.packets().stream().filter(p->p.trace().stop()==Stop.EXTERIOR_UNRESOLVED).count()==expectedExit,"preregistered scenario outcome");
                emit(t);
            }
        }
        var good=slots(winds,shortDom,1,reverse);var base=field(owner,rev,1,shortDom,good);
        var missing=new ArrayList<>(good);missing.removeIf(s->s.parent().equals(SOURCE_PARENT));
        var incomplete=field(owner,rev,1,shortDom,missing);
        for(var s:List.of(new Scenario("control-zero-dose",1,12,600,8,0,MAX_HOPS),
                new Scenario("control-zero-speed",1,12,600,0,1,MAX_HOPS),new Scenario("control-zero-time",1,12,0,8,1,MAX_HOPS),
                new Scenario("control-budget-zero",1,12,600,8,1,0),new Scenario("control-budget-one",1,12,6000,8,1,1),
                new Scenario("control-missing-source-direction",1,12,600,8,1,MAX_HOPS))){
            var t=run(source,s,s.scope().contains("missing")?incomplete:base);
            var expected=s.scope().contains("missing")?Stop.PENDING_MISSING_DIRECTION:s.scope().contains("budget")?Stop.PENDING_BUDGET:Stop.RETAINED;
            if(!s.scope().equals("control-zero-dose"))ck(t.packets().stream().allMatch(p->p.trace().stop()==expected),"stationary/unknown/budget scope "+s.scope());
            if(s.dose()==0)ck(t.tagInput()==0&&t.retained()==0&&t.exported()==0&&t.pending()==0&&t.dryInput()>0,"zero tag not zero ambient or dry carrier");
            emit(t);
        }
        // A genuinely unavailable later parent stays pending at the last known face.
        var later=new ArrayList<>(good);later.removeIf(s->s.parent().equals(new K(84,-38)));
        var t=run(source,new Scenario("control-missing-later-direction",1,12,6000,8,1,MAX_HOPS),field(owner,rev,1,shortDom,later));
        ck(t.packets().stream().allMatch(p->p.trace().stop()==Stop.PENDING_MISSING_DIRECTION&&p.trace().faces().size()==1),"missing later parent remains internal pending");
        emit(t);
        bad(()->source(root,rev,analyze(rev,grid,beds,outside,Optional.empty(),289),source.columns()),"source not proven positive");
        bad(()->source(root,rev,analyze(rev,grid,beds,outside,Optional.of(root),128),source.columns()),"incomplete qualified patch");
        var dup=new ArrayList<>(source.columns());dup.set(0,dup.get(1));
        bad(()->source(root,rev,proof,dup),"exact unique registered unit columns");
        var wrong=new ArrayList<>(source.columns());wrong.set(0,root.key().column());
        bad(()->source(root,rev,proof,wrong),"exact unique registered unit columns");
        var otherProfile=new VerticalProfile(new WorldKey(w.identity(),42,w.dimension(),w.rules()),rev.profile().version(),
                rev.profile().minBlockY(),rev.profile().maxBlockYExclusive(),rev.profile().seaSurfaceY());
        var foreign=new CandidateRevision(otherProfile,rev.producerVersion(),rev.epoch());
        var laterRev=new CandidateRevision(rev.profile(),rev.producerVersion(),1);
        bad(()->source(root,foreign,proof,source.columns()),"model root/proof revision identity");
        bad(()->source(root,laterRev,proof,source.columns()),"model root/proof revision identity");
        bad(()->field(owner,foreign,1,shortDom,good),"bound direction owner/revision/season/parent mismatch");
        bad(()->field(owner,laterRev,1,shortDom,good),"bound direction owner/revision/season/parent mismatch");
        var wrongRulesProfile=new VerticalProfile(new WorldKey(w.identity(),w.seed(),w.dimension(),"other-rules"),rev.profile().version(),
                rev.profile().minBlockY(),rev.profile().maxBlockYExclusive(),rev.profile().seaSurfaceY());
        var wrongDimensionProfile=new VerticalProfile(new WorldKey(w.identity(),w.seed(),"other-dimension",w.rules()),rev.profile().version(),
                rev.profile().minBlockY(),rev.profile().maxBlockYExclusive(),rev.profile().seaSurfaceY());
        var wrongDatumVersion=new VerticalProfile(w,"other-vertical-profile",rev.profile().minBlockY(),rev.profile().maxBlockYExclusive(),rev.profile().seaSurfaceY());
        for(var p:List.of(wrongRulesProfile,wrongDimensionProfile,wrongDatumVersion))
            bad(()->field(owner,new CandidateRevision(p,rev.producerVersion(),rev.epoch()),1,shortDom,good),
                    "bound direction owner/revision/season/parent mismatch");
        bad(()->field(owner,new CandidateRevision(rev.profile(),"other-producer-version",rev.epoch()),1,shortDom,good),
                "bound direction owner/revision/season/parent mismatch");
        bad(()->owner.evaluate(laterRev,samples,reverse),"foreign H0 owner/revision/coordinate/stage");
        bad(()->field(owner,rev,-1,shortDom,good),"bound direction owner/revision/season/parent mismatch");
        var opposite=field(owner,rev,-1,shortDom,slots(winds,shortDom,-1,reverse));
        bad(()->run(source,new Scenario("short5",1,12,600,8,1,MAX_HOPS),opposite),"trial source/direction revision or season mismatch");
        bad(()->run(source,new Scenario("expanded33",1,12,600,8,1,MAX_HOPS),base),"trial scope differs from bound direction domain");
        var emptyForeign=field(owner,foreign,1,shortDom,List.of());
        bad(()->run(source,new Scenario("short5",1,12,600,8,1,MAX_HOPS),emptyForeign),"trial source/direction revision or season mismatch");
        var first=good.getFirst();var wrongParent=new ArrayList<>(good);
        wrongParent.set(0,new Slot(good.get(1).parent(),first.evidence()));
        bad(()->field(owner,rev,1,shortDom,wrongParent),"bound direction owner/revision/season/parent mismatch");
        bad(()->field(owner,foreign,-1,shortDom,wrongParent),"bound direction owner/revision/season/parent mismatch");
        var duplicate=new ArrayList<>(good);duplicate.set(0,duplicate.get(1));
        bad(()->field(owner,rev,1,shortDom,duplicate),"duplicate direction parent");
        var otherOwner=new LabelScope(out);bad(()->field(otherOwner,rev,1,shortDom,good),"bound direction owner/revision/season/parent mismatch");
        var outsideDomain=new HashSet<>(shortDom);outsideDomain.add(new K(78,-34));
        bad(()->field(owner,rev,1,outsideDomain,good),"fixed direction domain/season");
        var missingLeaf=new HashMap<>(samples);missingLeaf.remove(owner.columns().iterator().next());
        bad(()->owner.evaluate(rev,missingLeaf,reverse),"missing actual planned H0 leaf");
        bad(()->new Scenario("bad",1,12,600,8,1,34),"invalid finite assumed scenario");
        bad(()->new Scenario("bad",1,12,600,8,-1,33),"invalid finite assumed scenario");
        bad(()->new Scenario("bad",1,12,600,9,1,33),"invalid finite assumed scenario");
        bad(()->new Scenario("bad",0,12,600,8,1,33),"invalid finite assumed scenario");
        pressureDiagnostic(rev,winds);
        syntheticRoutes();
        if(capacityStudy){out.printf("PASS_S2B3B_ASSUMED_CAPACITY_WITH_REAL_FINITE_TAG\tchecks=%d\trejected=%d\t2_PARTITION_TRIALS\t44_PATH_PRESSURE_EMPTY\tNO_ACTUAL_HUMIDITY_OR_RAIN%n",checks,rejected);return;}
        out.printf("PASS_S2B3A_FINITE_TAG_RESEARCH_ONLY\tchecks=%d\trejected=%d\t657_ACTUAL_H0\t5_RAW\t289_ROOT\t66_DIRECTION\t72_SOURCE\t32_ASSUMED_TRIALS\t7_CONTROLS\tNO_ACTUAL_EVAPORATION_WIND_SPEED_HUMIDITY_RAIN_WATER%n",checks,rejected);
    }
}
