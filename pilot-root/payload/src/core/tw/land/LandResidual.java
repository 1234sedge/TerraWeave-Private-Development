package tw.land;
import tw.core.WorldKey;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.BigInteger;
import java.util.*;

/**
 * Closed-domain finite-volume LAND active-layer transfer. All geometry is in
 * world blocks, area in world-block^2, stock in world-block^3. Alpha is
 * dimensionless research intensity, not physical time. This class never
 * evolves hydraulic head, bedrock, climate, Minecraft state or world caches.
 */
public final class LandResidual {
    private LandResidual() {}
    // Explicit research scope bound, not a future server region size.
    public static final int MAX_CELLS = 16_384;
    public static final int MAX_FACES = 65_536;
    public static final int MAX_BOUNDARIES = 65_536;

    /** Immutable lineage: sourceStage/sourceVersion describe the upstream
     * authoritative input. Iteration tracks this bounded residual evolution.
     * Feedback is only through the next complete snapshot, never a callback. */
    public record Snapshot(WorldKey world, String sourceStage, String sourceVersion,
                           long iteration, boolean declaredClosed, List<Cell> cells) {
        public Snapshot {
            Objects.requireNonNull(world);
            if(sourceStage==null||sourceStage.isBlank()||sourceVersion==null||sourceVersion.isBlank()
                    ||iteration<0||cells.size()>MAX_CELLS)
                throw new IllegalArgumentException("snapshot lineage or work budget");
            cells=List.copyOf(cells);
        }
    }

    /** Absolute half-open horizontal cell, not a relative tile coordinate. */
    public record CellKey(long x0, long z0, long x1, long z1) implements Comparable<CellKey> {
        public CellKey {
            if (x0 >= x1 || z0 >= z1) throw new IllegalArgumentException("empty cell");
            // Exactly represent the integer spans and area in IEEE geometry.
            long w = Math.subtractExact(x1,x0), h = Math.subtractExact(z1,z0);
            if (w > (1L<<26) || h > (1L<<26)) throw new IllegalArgumentException("cell span too large");
        }
        double area() { return (double)(x1-x0)*(z1-z0); }
        @Override public int compareTo(CellKey o) {
            int c=Long.compare(x0,o.x0); if(c!=0)return c;
            c=Long.compare(z0,o.z0); if(c!=0)return c;
            c=Long.compare(x1,o.x1); return c!=0?c:Long.compare(z1,o.z1);
        }
    }
    public enum Domain { LAND, CHANNEL, LAKE, SEA, UNKNOWN_DOMAIN }
    /** KNOWN is caller-supplied numeric stock, not verified physical soil. MODEL_ASSUMED is research only; UNKNOWN and unsettled have no numerical H. */
    public enum Stock { KNOWN, KNOWN_ZERO, UNKNOWN_STOCK, MODEL_ASSUMED, PROVISIONAL_UNSETTLED }
    /**
     * Authoritative geometric state: immutable fixed bedrock-volume datum
     * and exact mobile volume, in world-block^3. WorldZ and H are read-only
     * binary projections, NOT integrator inputs on subsequent steps.
     * The public opening constructor accepts original worldZ/H exactly once.
     * Repartition a later state with withOwner(), never reopen from views.
     */
    public static final class Cell {
        private final WorldKey world;
        private final CellKey key;
        private final long ownerX,ownerZ;
        private final double worldZ,area,thickness;
        private final Domain domain;
        private final Stock stock;
        private final BigDecimal bedrockVolume,mobileVolume;
        public Cell(WorldKey world, CellKey key, long ownerX, long ownerZ,
                    double worldZ,double area,Domain domain,Stock stock,double thickness) {
            Objects.requireNonNull(world);Objects.requireNonNull(key);
            Objects.requireNonNull(domain);Objects.requireNonNull(stock);
            if(!Double.isFinite(worldZ)||!Double.isFinite(area)||area<=0||area!=key.area())
                throw new IllegalArgumentException("invalid absolute surface/area");
            boolean unknown=stock==Stock.UNKNOWN_STOCK||stock==Stock.PROVISIONAL_UNSETTLED;
            if(unknown) {
                if(!Double.isNaN(thickness))throw new IllegalArgumentException("unknown H must be NaN");
                bedrockVolume=mobileVolume=null;
            } else {
                if(domain!=Domain.LAND||!Double.isFinite(thickness)||thickness<0
                        ||!Double.isFinite(thickness*area)||(thickness>0&&thickness*area==0)
                        ||!Double.isFinite(worldZ-thickness))
                    throw new IllegalArgumentException("numeric stock requires LAND and finite nonnegative H");
                if(stock==Stock.KNOWN_ZERO&&thickness!=0.0||stock==Stock.KNOWN&&!(thickness>0.0))
                    throw new IllegalArgumentException("explicit zero stock status");
                mobileVolume=canonical(exact(thickness).multiply(exact(area)));
                bedrockVolume=canonical(exact(worldZ).multiply(exact(area)).subtract(mobileVolume));
            }
            this.world=world;this.key=key;this.ownerX=ownerX;this.ownerZ=ownerZ;
            this.worldZ=worldZ;this.area=area;this.domain=domain;this.stock=stock;this.thickness=thickness;
        }
        // Private transition preserves the opening datum. No caller can
        // inject independently inconsistent cached projections.
        private Cell(Cell prior, long ownerX,long ownerZ, Stock stock, BigDecimal mobile) {
            this.world=prior.world;this.key=prior.key;this.area=prior.area;this.domain=prior.domain;
            this.ownerX=ownerX;this.ownerZ=ownerZ;this.stock=stock;this.bedrockVolume=prior.bedrockVolume;
            this.mobileVolume=mobile==null?null:canonical(mobile);
            if(mobile==null||this.mobileVolume.equals(prior.mobileVolume)) {
                worldZ=prior.worldZ;thickness=prior.thickness;
            } else {
                if(mobile.signum()<0)throw new ArithmeticException("negative mobile volume");
                thickness=quotient(mobile,exact(area));
                worldZ=quotient(surfaceNumerator(),exact(area));
                if(mobile.signum()>0&&thickness==0)throw new ArithmeticException("unrepresentable projected thickness");
            }
        }
        /** Checkpoint decoder only. Exact B/V are the sole authority; projections
         * are independently verified, including opening signed zero. */
        static Cell restored(WorldKey world,CellKey key,long ownerX,long ownerZ,
                             Domain domain,Stock stock,double z,double h,
                             BigDecimal bedrock,BigDecimal mobile) {
            if(bedrock==null||mobile==null) {
                if(bedrock!=null||mobile!=null||stock!=Stock.UNKNOWN_STOCK&&stock!=Stock.PROVISIONAL_UNSETTLED)
                    throw new IllegalArgumentException("inconsistent unknown authority");
                return new Cell(world,key,ownerX,ownerZ,z,key.area(),domain,stock,h);
            }
            if(domain!=Domain.LAND||stock==Stock.UNKNOWN_STOCK||stock==Stock.PROVISIONAL_UNSETTLED
                    ||mobile.signum()<0||stock==Stock.KNOWN_ZERO&&mobile.signum()!=0
                    ||stock==Stock.KNOWN&&mobile.signum()<=0||!Double.isFinite(z)||!Double.isFinite(h)||h<0)
                throw new IllegalArgumentException("invalid numeric authority");
            BigDecimal area=exact(key.area()),surface=bedrock.add(mobile);
            double expectedZ=quotient(surface,area),expectedH=quotient(mobile,area);
            if(!Double.isFinite(bedrock.divide(area,MathContext.DECIMAL128).doubleValue())
                    ||!Double.isFinite(mobile.doubleValue())||mobile.signum()>0&&h==0
                    ||(z!=expectedZ&&exact(z).multiply(area).compareTo(surface)!=0)
                    ||(h!=expectedH&&exact(h).multiply(area).compareTo(mobile)!=0))
                throw new IllegalArgumentException("checkpoint projection disagrees with exact authority");
            return new Cell(world,key,ownerX,ownerZ,domain,stock,z,h,canonical(bedrock),canonical(mobile));
        }
        private Cell(WorldKey world,CellKey key,long ownerX,long ownerZ,Domain domain,Stock stock,
                     double z,double h,BigDecimal bedrock,BigDecimal mobile) {
            this.world=world;this.key=key;this.ownerX=ownerX;this.ownerZ=ownerZ;
            this.domain=domain;this.stock=stock;this.area=key.area();this.worldZ=z;this.thickness=h;
            this.bedrockVolume=bedrock;this.mobileVolume=mobile;
        }
        public WorldKey world(){return world;} public CellKey key(){return key;}
        public long ownerX(){return ownerX;} public long ownerZ(){return ownerZ;}
        /** Read-only displayed/world-coordinate projection. */
        public double worldZ(){return worldZ;} public double area(){return area;}
        public Domain domain(){return domain;} public Stock stock(){return stock;}
        public double thickness(){return thickness;}
        /** Null means no numeric stock; not equal to zero. */
        public BigDecimal exactMobileVolume(){return mobileVolume;}
        public BigDecimal exactBedrockVolume(){return bedrockVolume;}
        /** Divide by area for authoritative continuous elevation. */
        public BigDecimal surfaceVolumeNumerator(){return numericLand()?surfaceNumerator():null;}
        public Cell withOwner(long x,long z){return new Cell(this,x,z,stock,mobileVolume);}
        boolean numericLand(){return mobileVolume!=null;}
        double volume(){return mobileVolume.doubleValue();}
        private BigDecimal surfaceNumerator(){return bedrockVolume.add(mobileVolume);}
        @Override public boolean equals(Object other){
            if(!(other instanceof Cell c))return false;
            return ownerX==c.ownerX&&ownerZ==c.ownerZ&&world.equals(c.world)&&key.equals(c.key)
                    &&domain==c.domain&&stock==c.stock&&Double.doubleToLongBits(worldZ)==Double.doubleToLongBits(c.worldZ)
                    &&Double.doubleToLongBits(thickness)==Double.doubleToLongBits(c.thickness)
                    &&Objects.equals(bedrockVolume,c.bedrockVolume)&&Objects.equals(mobileVolume,c.mobileVolume);
        }
        @Override public int hashCode(){return Objects.hash(world,key,ownerX,ownerZ,worldZ,thickness,domain,stock,bedrockVolume,mobileVolume);}
    }

    public enum Axis { X, Z }
    /**
     * Canonical absolute shared face. X means x=coordinate, span is z; Z
     * means z=coordinate, span is x. End excluded. a/b are canonical by
     * cell geometry; no independently counted left/right faces.
     * mobility is explicit [0,1], not a material strength assertion.
     */
    public record Face(WorldKey world, CellKey a, CellKey b, Axis axis,
                       long coordinate, long begin, long end, double mobility,
                       boolean verified) implements Comparable<Face> {
        public Face {
            Objects.requireNonNull(world);Objects.requireNonNull(a);Objects.requireNonNull(b);Objects.requireNonNull(axis);
            if (a.compareTo(b)>0) { CellKey t=a;a=b;b=t; }
            if (a.equals(b)||begin>=end||!Double.isFinite(mobility)||mobility<0||mobility>1)
                throw new IllegalArgumentException("invalid face");
            boolean contact;
            long lo,hi;
            if (axis==Axis.X) {
                contact=(a.x1==coordinate && b.x0==coordinate)||(b.x1==coordinate && a.x0==coordinate);
                lo=Math.max(a.z0,b.z0);hi=Math.min(a.z1,b.z1);
            } else {
                contact=(a.z1==coordinate && b.z0==coordinate)||(b.z1==coordinate && a.z0==coordinate);
                lo=Math.max(a.x0,b.x0);hi=Math.min(a.x1,b.x1);
            }
            if(!contact||begin<lo||end>hi)throw new IllegalArgumentException("face outside shared physical boundary");
        }
        double length() { return (double)(end-begin); }
        /** Face-normal distance of cell centres; no tile-relative jitter. */
        double distance() { return axis==Axis.X
                ?0.5*((a.x1-a.x0)+(b.x1-b.x0)):0.5*((a.z1-a.z0)+(b.z1-b.z0)); }
        @Override public int compareTo(Face o) {
            int c=axis.compareTo(o.axis);if(c!=0)return c;
            c=Long.compare(coordinate,o.coordinate);if(c!=0)return c;
            c=Long.compare(begin,o.begin);if(c!=0)return c;
            c=Long.compare(end,o.end);if(c!=0)return c;
            c=a.compareTo(o.a);return c!=0?c:b.compareTo(o.b);
        }
    }
    /** Outside the supplied physical cell set. An omitted segment is
     * MISSING, never silently sealed. Interior barriers require explicit
     * verified zero-mobility Faces, not an exterior Boundary. */
    public enum BoundaryPolicy { SEALED_NO_FLUX, OPEN, UNKNOWN }
    public record Boundary(WorldKey world, CellKey cell, Axis axis, long coordinate,
                           long begin, long end, BoundaryPolicy policy) {
        public Boundary {
            Objects.requireNonNull(world);Objects.requireNonNull(cell);Objects.requireNonNull(axis);Objects.requireNonNull(policy);
            if(begin>=end)throw new IllegalArgumentException("empty boundary");
            boolean onSide=axis==Axis.X?(coordinate==cell.x0||coordinate==cell.x1)
                    :(coordinate==cell.z0||coordinate==cell.z1);
            long lo=axis==Axis.X?cell.z0:cell.x0,hi=axis==Axis.X?cell.z1:cell.x1;
            if(!onSide||begin<lo||end>hi)throw new IllegalArgumentException("boundary outside cell side");
        }
    }
    /** Frozen topology submission lineage. Same source stage/version may
     * reuse a graph across explicit substeps; no per-face strings or global
     * storage. Caller still must prove the external physical boundary. */
    public record TopologyInput(WorldKey world, String sourceStage, String sourceVersion,
                                List<Face> faces, List<Boundary> boundaries) {
        public TopologyInput {
            Objects.requireNonNull(world);
            if(sourceStage==null||sourceStage.isBlank()||sourceVersion==null||sourceVersion.isBlank()
                    ||faces.size()>MAX_FACES||boundaries.size()>MAX_BOUNDARIES)
                throw new IllegalArgumentException("topology lineage or work budget");
            faces=List.copyOf(faces);boundaries=List.copyOf(boundaries);
        }
    }
    public record TopologyEvidence(int expectedInteriorSegments, int expectedExteriorSegments,
                                   long interiorLength, long sealedLength, long openLength,
                                   long unknownLength, long missingLength) {
        boolean completeClosedExterior(){return openLength==0&&unknownLength==0&&missingLength==0;}
    }
    public enum Status { VALIDATED_CLOSED, PROVISIONAL_NO_PUBLISH, INCOMPLETE_DOMAIN_NO_PUBLISH,
                         UNKNOWN_NO_PUBLISH, FAILED_NO_PUBLISH }
    public enum BlockReason { UNVERIFIED_FACE, UNKNOWN_DOMAIN, UNKNOWN_STOCK, PROVISIONAL_UNSETTLED, NONLAND }
    public record Blocked(Face face, BlockReason reason) {}
    public record Transfer(Face face, CellKey donor, CellKey receiver, double acceptedVolume) {}
    /** Reporting only: the same Transfer is already posted to both cells; never a second transfer or Q input. */
    public record BoundaryReceipt(long fromX,long fromZ,long toX,long toZ, Transfer transfer) {}
    /** Exact signed active-volume change is authoritative. The doubles
     * are derived world-height/volume reporting projections. */
    public record Output(Cell next, double signedResidual, double signedVolume, BigDecimal exactSignedVolume) {}
    public record Evidence(double maxCfl, double maxDmpError, double maxConvexError,
                           double maxStockRoundtripError, double maxRepresentedSurfaceResidualError, double maxRepresentedThicknessResidualError, double varianceBefore,
                           double varianceAfter, double frozenDissipation, double netVolume, double movedVolume,
                           double stockBefore, double stockAfter, double internalStockAfter, int finalOrientationFlips) {}
    public record Result(Status status, Snapshot next, List<Output> outputs, List<Transfer> transfers,
                         List<BoundaryReceipt> receipts, List<Blocked> blocked,
                         Evidence evidence, TopologyEvidence topology, String failure) {
        public Result {
            outputs=List.copyOf(outputs);transfers=List.copyOf(transfers);
            receipts=List.copyOf(receipts);blocked=List.copyOf(blocked);
        }
        static Result failed(String reason) {
            return new Result(Status.FAILED_NO_PUBLISH,null,List.of(),List.of(),List.of(),List.of(),null,null,reason);
        }
    }

    /** Deterministic compensated summation for ordinary ledger quantities. */
    private static final class Sum {
        double value, correction;
        void add(double x) {
            double t=value+x;
            if(Math.abs(value)>=Math.abs(x))correction+=(value-t)+x;
            else correction+=(x-t)+value;
            value=t;
        }
        double total() {
            double s=value+correction;
            if(!Double.isFinite(s))throw new ArithmeticException("nonfinite sum");
            return s;
        }
    }
    private record Relative(BigDecimal numerator,BigDecimal denominator,double value) {
        Relative opposite(){return new Relative(numerator.negate(),denominator,-value);}
    }
    private record Request(Face face, Cell donor, Cell receiver, double amount, Relative dh) {}
    private record Ratio(double volume,Relative dh,double area) {}
    private static final class Balance {
        final Sum net=new Sum(), cfl=new Sum(), weightedNeighbors=new Sum();
        double lo,hi;
        boolean receivesProvisional;
        final ArrayList<Double> incoming=new ArrayList<>();
        final ArrayList<Ratio> ratios=new ArrayList<>();
        BigDecimal remaining;
        Balance(Cell c) { lo=hi=0;remaining=c.mobileVolume; }
    }

    /** Exact rational sum of positive binary inputs for ambiguous near-CFL
     * cases. Summing separately rounded divisions would reject some exact
     * equalities. Compute fractions only on the near-boundary branch; bound
     * the worst-case denominator growth rather than allocate unbounded work. */
    private static double exactHalfBound(List<Ratio> ratios) {
        BigInteger n=BigInteger.ZERO,d=BigInteger.ONE;
        for(Ratio r:ratios) {
            BigDecimal numerator=exact(r.volume).multiply(r.dh.denominator);
            BigDecimal denominator=r.dh.numerator.multiply(exact(r.area));
            BigInteger nn=numerator.unscaledValue(),dd=denominator.unscaledValue();
            int scale=denominator.scale()-numerator.scale();
            if(scale>=0)nn=nn.multiply(BigInteger.TEN.pow(scale));else dd=dd.multiply(BigInteger.TEN.pow(-scale));
            BigInteger g=nn.gcd(dd);nn=nn.divide(g);dd=dd.divide(g);
            BigInteger shared=d.gcd(dd);
            BigInteger left=dd.divide(shared),right=d.divide(shared);
            if(d.bitLength()+left.bitLength()>262_145)
                throw new ArithmeticException("exact CFL precision budget");
            n=n.multiply(left).add(nn.multiply(right));d=d.multiply(left);
            g=n.gcd(d);n=n.divide(g);d=d.divide(g);
            if(n.shiftLeft(1).compareTo(d)>0)
                throw new ArithmeticException("exact CFL exceeds stable half bound");
        }
        return new BigDecimal(n).divide(new BigDecimal(d),MathContext.DECIMAL128).doubleValue();
    }

    private static BigDecimal exact(double x) { return new BigDecimal(x); }
    private static BigDecimal canonical(BigDecimal x){return x.signum()==0?BigDecimal.ZERO:x.stripTrailingZeros();}
    private static double quotient(BigDecimal numerator,BigDecimal denominator) {
        double d=numerator.divide(denominator,MathContext.DECIMAL128).doubleValue();
        if(!Double.isFinite(d)||numerator.signum()!=0&&d==0)throw new ArithmeticException("unrepresentable exact projection");
        return d;
    }
    /** Exact relative height numerator/denominator; no cancellation of
     * rounded absolute level projections, including mixed cell areas. */
    private static Relative difference(Cell a,Cell b) {
        BigDecimal aa=exact(a.area),bb=exact(b.area);
        BigDecimal numerator=a.surfaceNumerator().multiply(bb).subtract(b.surfaceNumerator().multiply(aa));
        BigDecimal denominator=aa.multiply(bb);
        return new Relative(numerator,denominator,quotient(numerator,denominator));
    }

    /** Clamp neither stock nor final height. Only deterministic last accepted
     * outgoing edge(s) may be reduced before both debit and credit are posted. */
    private static double[] allocate(List<Request> requests, BigDecimal stock) {
        Sum total=new Sum();for(Request r:requests)total.add(r.amount);
        double requested=total.total(), ratio=requested==0?0:Math.min(1,stock.doubleValue()/requested);
        if(stock.signum()>0&&requested>0&&ratio==0)throw new ArithmeticException("unrepresentable donor ratio");
        double[] amounts=new double[requests.size()];
        BigDecimal remaining=stock;
        for(int i=0;i<amounts.length;i++){
            amounts[i]=requests.get(i).amount*ratio;
            if(!Double.isFinite(amounts[i])||amounts[i]<0)throw new ArithmeticException("invalid donor amount");
            remaining=remaining.subtract(exact(amounts[i]));
        }
        // Binary exact sum resolves even sub-ulp overspends; round downward
        // only the edge allocation. If still over after one correction,
        // reduce the previous nonzero edge, preserving paired accounting.
        for(int i=amounts.length-1;remaining.signum()<0&&i>=0;i--){
            double old=amounts[i];if(old==0)continue;
            BigDecimal target=exact(old).add(remaining);
            double v=target.signum()<=0?0:target.doubleValue();
            if(exact(v).compareTo(target)>0 && v>0)v=Math.nextDown(v);
            amounts[i]=Math.max(0,v);
            remaining=remaining.add(exact(old)).subtract(exact(amounts[i]));
        }
        if(remaining.signum()<0)throw new ArithmeticException("negative donor remainder");
        return amounts;
    }

    /** Stage-less closed domain. Unknown cells are retained, not inferred as
     * zero. A provisional input or unresolved verified LAND face cannot be
     * a production result; outputs remain available for research inspection.
     */
    /** Legacy research shorthand has no independently submitted topology
     * lineage and no exterior declarations; never proves a closed domain. */
    public static Result step(Snapshot input, Collection<Face> faces,
                              double alpha, double referenceLength) {
        Objects.requireNonNull(input);Objects.requireNonNull(faces);
        if(faces.size()>MAX_FACES)return Result.failed("face work budget");
        TopologyInput shorthand=new TopologyInput(input.world,input.sourceStage,input.sourceVersion,
                List.copyOf(faces),List.of());
        return stepVerified(input,shorthand,alpha,referenceLength,false);
    }

    /** The explicit graph carries one matching world/stage/version token. */
    public static Result step(Snapshot input, TopologyInput topology,
                              double alpha, double referenceLength) {
        Objects.requireNonNull(input);Objects.requireNonNull(topology);
        if(!input.world.equals(topology.world)||!input.sourceStage.equals(topology.sourceStage)
                ||!input.sourceVersion.equals(topology.sourceVersion))
            return Result.failed("topology lineage mismatch");
        return stepVerified(input,topology,alpha,referenceLength,true);
    }

    private static Result stepVerified(Snapshot input,TopologyInput graph,
                                       double alpha,double referenceLength,boolean versioned) {
        WorldKey world=input.world;
        if(input.iteration==Long.MAX_VALUE)return Result.failed("iteration overflow");
        if(!Double.isFinite(alpha)||alpha<0||!Double.isFinite(referenceLength)||referenceLength<=0)
            return Result.failed("invalid intensity/length");
        TreeMap<CellKey,Cell> by=new TreeMap<>();
        for(Cell c:input.cells) {
            if(!world.equals(c.world)||by.putIfAbsent(c.key,c)!=null)
                return Result.failed("mixed world or duplicate cell");
        }
        ArrayList<Face> ordered=new ArrayList<>(graph.faces);ordered.sort(Comparator.naturalOrder());
        for(Face f:ordered)if(!world.equals(f.world)||!by.containsKey(f.a)||!by.containsKey(f.b))
            return Result.failed("mixed world or missing cell");
        for(Boundary edge:graph.boundaries)if(!world.equals(edge.world)||!by.containsKey(edge.cell))
            return Result.failed("mixed world or missing boundary cell");
        try {
            TopologyEvidence topology=FaceTopology.audit(by.keySet(),ordered,graph.boundaries);
            return solve(input,by,FaceTopology.canonicalPhysicalFaces(ordered),alpha,referenceLength,
                    versioned&&input.declaredClosed&&topology.completeClosedExterior(),topology);
        } catch(ArithmeticException|IllegalArgumentException e){return Result.failed(e.getMessage());}
    }

    private static Result solve(Snapshot input, TreeMap<CellKey,Cell> by, List<Face> faces,
                                double alpha,double ref,boolean closed,TopologyEvidence topology) {
        double strength=(alpha*ref)*ref;
        if(!Double.isFinite(strength)||alpha>0&&strength==0)throw new ArithmeticException("unrepresentable process intensity");
        TreeMap<CellKey,Balance> balances=new TreeMap<>();
        boolean incomplete=!closed, provisional=false;
        for(Cell c:by.values()){
            if(c.numericLand())balances.put(c.key,new Balance(c));
            if(c.stock==Stock.MODEL_ASSUMED||c.stock==Stock.PROVISIONAL_UNSETTLED)provisional=true;
            if(c.domain==Domain.UNKNOWN_DOMAIN||c.domain==Domain.LAND&&!c.numericLand())incomplete=true;
        }
        ArrayList<Blocked> blocked=new ArrayList<>();
        TreeMap<CellKey,List<Request>> donorRequests=new TreeMap<>();
        for(Face f:faces){
            Cell a=by.get(f.a),b=by.get(f.b);
            BlockReason why=!f.verified?BlockReason.UNVERIFIED_FACE
                    :a.domain==Domain.UNKNOWN_DOMAIN||b.domain==Domain.UNKNOWN_DOMAIN?BlockReason.UNKNOWN_DOMAIN
                    :a.domain!=Domain.LAND||b.domain!=Domain.LAND?BlockReason.NONLAND
                    :a.stock==Stock.PROVISIONAL_UNSETTLED||b.stock==Stock.PROVISIONAL_UNSETTLED?BlockReason.PROVISIONAL_UNSETTLED
                    :!a.numericLand()||!b.numericLand()?BlockReason.UNKNOWN_STOCK:null;
            if(why!=null){blocked.add(new Blocked(f,why));if(why!=BlockReason.NONLAND)incomplete=true;continue;}
            if(strength==0||f.mobility==0)continue;
            Relative dh=difference(a,b);
            if(dh.value==0)continue;
            if(dh.value<0){Cell t=a;a=b;b=t;dh=dh.opposite();}
            double requested=strength*f.length()*(dh.value/f.distance())*f.mobility;
            if(!Double.isFinite(requested)||requested<=0)throw new ArithmeticException("unrepresentable positive request");
            if(requested>0)donorRequests.computeIfAbsent(a.key,k->new ArrayList<>()).add(new Request(f,a,b,requested,dh));
        }
        ArrayList<Transfer> transfers=new ArrayList<>();ArrayList<BoundaryReceipt> receipts=new ArrayList<>();
        Sum moved=new Sum(), dissipation=new Sum();
        for(var e:donorRequests.entrySet()){
            Cell a=by.get(e.getKey());Balance ba=balances.get(a.key);
            // Already canonical absolute face order. The owner partition never
            // affects physical request ordering or arithmetic.
            List<Request> requests=e.getValue();double[] amounts=allocate(requests,a.mobileVolume);
            for(int i=0;i<amounts.length;i++){
                Request rq=requests.get(i);double v=amounts[i];
                if(v==0)continue;
                Cell b=rq.receiver;Balance bb=balances.get(b.key);
                ba.remaining=ba.remaining.subtract(exact(v));
                if(ba.remaining.signum()<0)throw new ArithmeticException("donor allocation exceeded stock");
                bb.incoming.add(v);ba.net.add(-v);bb.net.add(v);
                if(a.stock==Stock.MODEL_ASSUMED)bb.receivesProvisional=true;
                // One accepted physical shared face supplies the SAME symmetric
                // conductance to both endpoints (even after donor limiting).
                double conductance=v/rq.dh.value;
                double ca=conductance/a.area, cb=conductance/b.area;
                ba.cfl.add(ca);bb.cfl.add(cb);
                ba.ratios.add(new Ratio(v,rq.dh,a.area));bb.ratios.add(new Ratio(v,rq.dh,b.area));
                dissipation.add(v*rq.dh.value);
                // Work in each cell's relative frame; absolute projections
                // may be identical while the exact authoritative slope is not.
                ba.weightedNeighbors.add(-ca*rq.dh.value);bb.weightedNeighbors.add(cb*rq.dh.value);
                ba.lo=Math.min(ba.lo,-rq.dh.value);ba.hi=Math.max(ba.hi,-rq.dh.value);
                bb.lo=Math.min(bb.lo,rq.dh.value);bb.hi=Math.max(bb.hi,rq.dh.value);
                Transfer tr=new Transfer(rq.face,a.key,b.key,v);transfers.add(tr);moved.add(v);
                if(a.ownerX!=b.ownerX||a.ownerZ!=b.ownerZ)
                    receipts.add(new BoundaryReceipt(a.ownerX,a.ownerZ,b.ownerX,b.ownerZ,tr));
            }
        }
        ArrayList<Output> outputs=new ArrayList<>();
        BigDecimal totalArea=BigDecimal.ZERO, weightedBefore=BigDecimal.ZERO,weightedAfter=BigDecimal.ZERO;
        BigDecimal exactStockBefore=BigDecimal.ZERO,exactStockAfter=BigDecimal.ZERO;
        Sum net=new Sum(),stockBefore=new Sum(),stockAfter=new Sum(),internalStockAfter=new Sum();
        double maxCfl=0,maxDmp=0,maxConvex=0,maxRoundtrip=0,maxZResidual=0,maxHResidual=0;
        for(Cell c:by.values()){
            Balance b=balances.get(c.key);
            if(b==null){outputs.add(new Output(c,0,0,BigDecimal.ZERO));continue;}
            double cfl=b.cfl.total();
            // A self-weight >= 1/2 gives the symmetric area-weighted
            // frozen transition nonnegative spectrum. Unlike CFL<=1,
            // this prevents the isolated two-cell exchange/period-two mode.
            // No implicit substepping or numerical parameter adjustment.
            // Subnormal projection can have substantial *relative* error,
            // so route it to the exact authority comparison BEFORE any
            // approximate high-CFL rejection. Normal projected ratios far
            // from the limit retain the conservative rounding margin.
            boolean subnormal=b.ratios.stream().anyMatch(r->r.dh.value<Double.MIN_NORMAL);
            if(cfl<0)throw new ArithmeticException("negative CFL");
            if(subnormal||cfl>=0.5-1e-12&&cfl<=0.5+1e-12)cfl=exactHalfBound(b.ratios);
            else if(cfl>0.5+1e-12)throw new ArithmeticException("local CFL exceeds stable half bound");
            maxCfl=Math.max(maxCfl,cfl);
            // Use exact binary volume ledger for residual; not the difference of
            // separately rounded large heights and never final stock clipping.
            BigDecimal finalStock=b.remaining;
            for(double v:b.incoming)finalStock=finalStock.add(exact(v));
            if(finalStock.signum()<0)throw new ArithmeticException("negative resulting stock");
            double fv=finalStock.doubleValue();
            BigDecimal netExact=finalStock.subtract(c.mobileVolume);
            double dv=quotient(netExact,BigDecimal.ONE);
            double delta=quotient(netExact,exact(c.area));
            if(!near(dv,b.net.total(),tol(Math.abs(dv),0)))throw new ArithmeticException("paired volume mismatch");
            Stock st=(c.stock==Stock.MODEL_ASSUMED||b.receivesProvisional)?Stock.MODEL_ASSUMED
                    :(finalStock.signum()==0?Stock.KNOWN_ZERO:Stock.KNOWN);
            Cell next=netExact.signum()==0&&st==c.stock?c:new Cell(c,c.ownerX,c.ownerZ,st,finalStock);
            if(!c.bedrockVolume.equals(next.bedrockVolume))throw new ArithmeticException("fixed bedrock authority");
            double z=next.worldZ,h=next.thickness;
            // The display projections may legitimately be unchanged at
            // sub-ulp scale, but the exact authoritative surface/stock has
            // already moved. Report both projection discrepancies; never
            // use the rounded projection as the next driving height.
            double dz=z-c.worldZ,dh=h-c.thickness;
            double zError=Math.abs(dz-delta),hError=Math.abs(dh-delta);
            maxZResidual=Math.max(maxZResidual,zError);maxHResidual=Math.max(maxHResidual,hError);
            double zBound=2*Math.ulp(Math.max(Math.abs(z),Math.abs(c.worldZ)))+2*Math.ulp(Math.abs(delta));
            double hBound=2*Math.ulp(Math.max(Math.abs(h),Math.abs(c.thickness)))+2*Math.ulp(Math.abs(delta));
            if(zError>zBound||hError>hBound)throw new ArithmeticException("coupled projection residual mismatch");
            double representedVolume=h*c.area,roundtrip=Math.abs(representedVolume-fv);
            maxRoundtrip=Math.max(maxRoundtrip,roundtrip);
            if(!near(representedVolume,fv,0))throw new ArithmeticException("stock projection roundtrip");
            if(!Double.isFinite(z)||!Double.isFinite(h)||h<0)throw new ArithmeticException("nonfinite output");
            // The relative authoritative result (not a rounded view) must
            // remain within all frozen shared-face neighbors.
            double err=Math.max(0,Math.max(b.lo-delta,delta-b.hi));maxDmp=Math.max(maxDmp,err);
            double relativeTolerance=tol(Math.max(Math.abs(b.lo),Math.abs(b.hi)),0);
            if(err>relativeTolerance)throw new ArithmeticException("local DMP");
            double expected=b.weightedNeighbors.total(),convexError=Math.abs(delta-expected);
            maxConvex=Math.max(maxConvex,convexError);
            if(convexError>relativeTolerance)throw new ArithmeticException("shared-face relative convex combination");
            outputs.add(new Output(next,delta,dv,canonical(netExact)));
            totalArea=totalArea.add(exact(c.area));
            weightedBefore=weightedBefore.add(c.surfaceNumerator());weightedAfter=weightedAfter.add(next.surfaceNumerator());
            exactStockBefore=exactStockBefore.add(c.mobileVolume);exactStockAfter=exactStockAfter.add(next.mobileVolume);
            net.add(dv);stockBefore.add(c.volume());internalStockAfter.add(fv);stockAfter.add(representedVolume);
        }
        double netTolerance=tol(moved.total(),1e-10);
        if(weightedBefore.compareTo(weightedAfter)!=0||exactStockBefore.compareTo(exactStockAfter)!=0
                ||Math.abs(net.total())>netTolerance||!near(stockBefore.total(),stockAfter.total(),1e-9)
                ||!near(stockBefore.total(),internalStockAfter.total(),1e-9))
            throw new ArithmeticException("closed exact volume/weighted mean");
        Sum v0=new Sum(),v1=new Sum();
        for(Output o:outputs)if(o.next.numericLand()){
            Cell c=by.get(o.next.key);BigDecimal aa=exact(c.area),den=aa.multiply(totalArea);
            // Stable relative height about the exact area-weighted mean.
            // Works even when every absolute projected worldY bit is equal.
            double u=quotient(c.surfaceNumerator().multiply(totalArea).subtract(weightedBefore.multiply(aa)),den);
            double v=quotient(o.next.surfaceNumerator().multiply(totalArea).subtract(weightedBefore.multiply(aa)),den);
            v0.add(c.area*u*u);v1.add(c.area*v*v);
        }
        double e0=v0.total(),e1=v1.total();
        double D=dissipation.total();
        // Frozen symmetric conductance with lambda<=1/2 implies
        // E_after-E_before <= -sum_faces C*(deltaZ)^2 = -D.
        // Allow only propagated floating-point height/energy roundoff;
        // no scalar damping or stock adjustment to make a gate pass.
        double energyTolerance=tol(Math.max(Math.max(e0,e1),D),0);
        if(e1>e0+energyTolerance||e1-e0+D>energyTolerance)
            throw new ArithmeticException("area energy dissipation bound");
        Status status=provisional?Status.PROVISIONAL_NO_PUBLISH:balances.isEmpty()?Status.UNKNOWN_NO_PUBLISH
                :incomplete?Status.INCOMPLETE_DOMAIN_NO_PUBLISH:Status.VALIDATED_CLOSED;
        // Receipts are the identical consumed pair. Independently compare
        // each owner's net volume to its incoming minus outgoing receipts.
        record Owner(long x,long z) {}
        Map<Owner,BigDecimal> ownerDelta=new LinkedHashMap<>(),ownerReceipts=new LinkedHashMap<>();
        Map<CellKey,Cell> finalCells=new TreeMap<>();
        for(Output o:outputs){
            Cell c=o.next;finalCells.put(c.key,c);
            ownerDelta.merge(new Owner(c.ownerX,c.ownerZ),o.exactSignedVolume,BigDecimal::add);
        }
        for(BoundaryReceipt r:receipts){
            BigDecimal v=exact(r.transfer.acceptedVolume);
            ownerReceipts.merge(new Owner(r.fromX,r.fromZ),v.negate(),BigDecimal::add);
            ownerReceipts.merge(new Owner(r.toX,r.toZ),v,BigDecimal::add);
        }
        for(var e:ownerDelta.entrySet()){
            BigDecimal rs=ownerReceipts.getOrDefault(e.getKey(),BigDecimal.ZERO);
            if(e.getValue().compareTo(rs)!=0)
                throw new ArithmeticException("boundary receipt ownership mismatch");
        }
        // Near-equal orientation reversals after simultaneous neighbor updates
        // are reported, never hidden by modifying physical shared faces.
        int flips=0;for(Transfer tr:transfers)if(difference(finalCells.get(tr.donor),finalCells.get(tr.receiver)).numerator.signum()<0)flips++;
        Snapshot next=new Snapshot(input.world,input.sourceStage,input.sourceVersion,
                input.iteration+1,input.declaredClosed&&!incomplete,outputs.stream().map(Output::next).toList());
        return new Result(status,next,outputs,transfers,receipts,blocked,
                new Evidence(maxCfl,maxDmp,maxConvex,maxRoundtrip,maxZResidual,maxHResidual,e0,e1,D,net.total(),moved.total(),stockBefore.total(),stockAfter.total(),internalStockAfter.total(),flips),topology,null);
    }

    private static double tol(double x,double absolute){return Math.max(absolute,32*Math.ulp(Math.abs(x)));}
    private static boolean near(double a,double b,double absolute){
        return Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)<=tol(Math.max(Math.abs(a),Math.abs(b)),absolute);
    }
}
