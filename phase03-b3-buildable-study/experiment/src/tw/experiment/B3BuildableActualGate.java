package tw.experiment;

import java.util.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.math.BigDecimal;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.geo.TectonicContext;
import tw.geo.MacroGrid4;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.Grid;

/** Actual existing H0 sample and geometry survey only. No terrain shaping,
 * new generator, actual building/survival/land/water/biome assertions.
 * All sliding axis-aligned footprint placements within a fixed finite
 * complete p1 sample. No inference outside the two sampled domains. */
public final class B3BuildableActualGate {
    private static final long GOLD=6542668978087074185L;
    private static final int N=128;
    record Window(long seed,int x0,int z0,String fixture,String sha,Column oldAnchor,List<Column> extra){}
    static final List<Window> WINDOWS=List.of(
        new Window(GOLD,20416,9152,"s1a-lowland-32-v5.tsv","ce6c9568dddace70a0b76339b14ce60221b579c70f3bd5aa68cb6353e522bc2f",new Column(20480,9216),List.of()),
        new Window(42,-9328,-6240,"s1b1-42-crossing64-p1.tsv","ce92008aa2a6bb0609c3fef8983a53f1b67aa3d7fdc2c79d4a022248e4039e7d",new Column(-9266,-6168),List.of(new Column(-9297,-6114),new Column(-9216,-6144))));
    static final int[] SIZES={16,32,64,128},LIMIT={1,2,4,7};
    static int checks,invalid;
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){invalid++;return;}throw new AssertionError("expected reject");}
    static InitialSurfaceH0.Mapping mapping(long seed){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
    }
    static String y(OptionalDouble x){return x.isPresent()?Double.toHexString(x.getAsDouble()):"NA";}
    static String n(OptionalInt x){return x.isPresent()?Integer.toString(x.getAsInt()):"NA";}
    static String hx(double x){return Double.toHexString(x);}
    static double at(double[] a,int x,int z){return a[z*N+x];}
    static boolean inside(Window w,Column c){return c.x()>=w.x0&&c.x()<w.x0+N&&c.z()>=w.z0&&c.z()<w.z0+N;}
    record Geom(Double bed,Integer firstFree){}
    private static Geom geometry(CandidateRevision r,Column c,BedCandidate b,WaterCandidate w){
        var q=discretize(r,c,b,w); // original one and only WholeBlocks math
        if(w.state()!=WaterState.UNKNOWN||w.waterHeadY().isPresent())throw new IllegalArgumentException("B3 actual water remains unknown");
        if(q.isEmpty())return new Geom(null,null);
        var x=q.orElseThrow();
        if(x.highestSolidBlockY().isEmpty())return new Geom(null,null); // empty ground
        // Continuous top still known at max; no candidate free cell.
        return new Geom(b.solidTopY().orElseThrow(),x.firstAirAboveSolidY()==r.profile().maxBlockYExclusive()?null:x.firstAirAboveSolidY());
    }
    static void verifyFixture(Window w,AirReferenceScope scope,Path fixtures)throws Exception{
        var path=fixtures.resolve(w.fixture);
        ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))).equals(w.sha),"fixed old source fixture bytes");
        var rows=Files.readAllLines(path);var seen=new HashSet<Column>();
        for(var line:rows.subList(1,rows.size())){
            var f=line.split("\t",-1);double x=Double.parseDouble(f[2]),z=Double.parseDouble(f[3]);
            ck(x==(int)x&&z==(int)z&&Long.parseLong(f[1])==w.seed,"actual exact fixture coordinate");
            var c=new Column((int)x,(int)z);ck(inside(w,c)&&seen.add(c),"old fixed footprint contained and unique");
            var h=scope.sampleAt(c);
            ck(h.prior().source().mode().name().equals(f[4])&&f[5].equals("RESOLVED")&&h.prior().macroY().isPresent()
                    &&Double.doubleToRawLongBits(Double.parseDouble(f[6]))==Double.doubleToRawLongBits(h.prior().macroY().orElseThrow()),"actual original old macro raw bits");
        }
        ck(seen.size()==(w.seed==GOLD?1024:4096),"complete prior fixture");
        System.out.println("OLD_SOURCE_MATCH seed="+w.seed+" cells="+seen.size()+" exact native source mode+height");
    }
    static boolean pass(double lo,double hi,int limit){
        // Exact comparison of represented binary64 endpoints; no epsilon.
        return new BigDecimal(hi).subtract(new BigDecimal(lo)).compareTo(BigDecimal.valueOf(limit))<=0;
    }
    record Area(int cells,int largest,int components,Double largestRelief){}
    private static Area union(int[][] diff,double[] values){
        var mask=new boolean[N*N];int cells=0;
        // 2D difference rectangle updates -> exact footprint union.
        for(int z=0;z<N;z++)for(int x=0;x<N;x++){
            if(x>0)diff[z][x]+=diff[z][x-1];if(z>0)diff[z][x]+=diff[z-1][x];if(x>0&&z>0)diff[z][x]-=diff[z-1][x-1];
            ck(diff[z][x]>=0,"nonnegative union count");
            if(diff[z][x]>0){mask[z*N+x]=true;cells++;ck(Double.isFinite(values[z*N+x]),"valid union footprint cell");}
        }
        var seen=new boolean[N*N];int largest=0,components=0;Double relief=null;
        var q=new ArrayDeque<Integer>();
        for(int i=0;i<mask.length;i++)if(mask[i]&&!seen[i]){
            components++;seen[i]=true;q.add(i);int count=0;double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
            while(!q.isEmpty()){
                int v=q.remove();count++;min=Math.min(min,values[v]);max=Math.max(max,values[v]);int x=v%N,z=v/N;
                int[] nb={x>0?v-1:-1,x<N-1?v+1:-1,z>0?v-N:-1,z<N-1?v+N:-1};
                for(int j:nb)if(j>=0&&mask[j]&&!seen[j]){seen[j]=true;q.add(j);}
            }
            if(count>largest){largest=count;relief=max-min;}
        }
        ck(largest<=cells,"bounded union component");return new Area(cells,largest,components,relief);
    }
    static void add(int[][] d,int x,int z,int size){d[z][x]++;d[z+size][x]--;d[z][x+size]--;d[z+size][x+size]++;}
    static void analyze(Window w,double[] h,double[] b,StringBuilder anchors,StringBuilder metrics){
        for(int k=0;k<SIZES.length;k++){
            int size=SIZES[k],limit=LIMIT[k],count=N-size+1;
            int total=count*count,cValid=0,bValid=0,cPass=0,bPass=0,both=0,contOnly=0,wholeOnly=0;
            var dc=new int[N+1][N+1];var db=new int[N+1][N+1];
            for(int z=0;z<count;z++)for(int x=0;x<count;x++){
                boolean cv=true,bv=true;double cmin=Double.POSITIVE_INFINITY,cmax=Double.NEGATIVE_INFINITY,bmin=Double.POSITIVE_INFINITY,bmax=Double.NEGATIVE_INFINITY;
                for(int dz=z;dz<z+size;dz++)for(int dx=x;dx<x+size;dx++){
                    double y=at(h,dx,dz),f=at(b,dx,dz);
                    if(!Double.isFinite(y))cv=false;else{cmin=Math.min(cmin,y);cmax=Math.max(cmax,y);}
                    if(!Double.isFinite(f))bv=false;else{bmin=Math.min(bmin,f);bmax=Math.max(bmax,f);}
                }
                boolean cp=cv&&pass(cmin,cmax,limit),bp=bv&&(bmax-bmin)<=limit;
                ck(!(cp&&bv)||bp,"integer ceil must not reverse a continuous pass at integer threshold");
                if(cv)cValid++;if(bv)bValid++;
                if(cp){cPass++;add(dc,x,z,size);}if(bp){bPass++;add(db,x,z,size);}
                if(cp&&bp)both++;else if(cp&&bv)contOnly++;else if(bp&&cv)wholeOnly++;
                anchors.append(String.join("\t",Long.toString(w.seed),Integer.toString(size),Integer.toString(limit),
                    Integer.toString(w.x0+x),Integer.toString(w.z0+z),cv?hx(cmin):"NA",cv?hx(cmax):"NA",!cv?"UNKNOWN":cp?"PASS":"FAIL",
                    bv?Integer.toString((int)bmin):"NA",bv?Integer.toString((int)bmax):"NA",!bv?"UNKNOWN":bp?"PASS":"FAIL")).append('\n');
            }
            var u=union(dc,h);var v=union(db,b);
            ck(cPass<=cValid&&cValid<=total&&bPass<=bValid&&bValid<=total,"complete count conservation");
            ck((cPass>0)==(u.cells>0)&&(bPass>0)==(v.cells>0),"nonempty qualification iff nonempty union");
            metrics.append(String.join("\t",Long.toString(w.seed),Integer.toString(size),Integer.toString(limit),Integer.toString(total),
                Integer.toString(cValid),Integer.toString(total-cValid),Integer.toString(cPass),Integer.toString(u.cells),Integer.toString(u.largest),Integer.toString(u.components),u.largestRelief==null?"NA":hx(u.largestRelief),
                Integer.toString(bValid),Integer.toString(total-bValid),Integer.toString(bPass),Integer.toString(v.cells),Integer.toString(v.largest),Integer.toString(v.components),v.largestRelief==null?"NA":hx(v.largestRelief),
                Integer.toString(both),Integer.toString(contOnly),Integer.toString(wholeOnly),"FINITE_GEOMETRY_ONLY")).append('\n');
            System.out.printf(Locale.ROOT,"SQUARE seed=%d size=%d limit=%d totalAnchors=%d contPass=%d contUnknown=%d contUnion=%d contLargest=%d wholePass=%d wholeUnknown=%d wholeUnion=%d wholeLargest=%d both=%d contOnly=%d wholeOnly=%d%n",w.seed,size,limit,total,cPass,total-cValid,u.cells,u.largest,bPass,total-bValid,v.cells,v.largest,both,contOnly,wholeOnly);
        }
    }
    static double q(List<Double> a,double p){a.sort(Double::compare);return a.get((int)Math.ceil(a.size()*p)-1);}
    static void slopes(Window w,double[] h,double[] b,StringBuilder out){
        for(var mode:List.of("continuous","whole")){
            double[] values=mode.equals("continuous")?h:b;var dif=new ArrayList<Double>();int unknown=0;
            for(int z=0;z<N;z++)for(int x=0;x<N;x++){
                int[] nb={x<N-1?z*N+x+1:-1,z<N-1?(z+1)*N+x:-1};
                double a=at(values,x,z);for(int j:nb)if(j>=0){if(!Double.isFinite(a)||!Double.isFinite(values[j]))unknown++;else dif.add(Math.abs(values[j]-a));}
            }
            ck(dif.size()+unknown==2*N*(N-1),"every axis neighbor pair counted once");
            if(dif.isEmpty()){out.append(w.seed+"\t"+mode+"\t0\t"+unknown+"\tNA\tNA\tNA\tNA\tNA\tNA\n");continue;}
            double d50=q(dif,.5),d95=q(dif,.95),dmax=dif.getLast();
            out.append(String.join("\t",Long.toString(w.seed),mode,Integer.toString(dif.size()),Integer.toString(unknown),
                hx(d50),hx(d95),hx(dmax),Double.toString(Math.toDegrees(Math.atan(d50))),Double.toString(Math.toDegrees(Math.atan(d95))),Double.toString(Math.toDegrees(Math.atan(dmax))))).append('\n');
        }
    }
    static void geology(Window w,AirReferenceScope scope,StringBuilder out){
        var points=new LinkedHashSet<Column>();
        points.add(new Column(w.x0,w.z0));points.add(new Column(w.x0+127,w.z0));points.add(new Column(w.x0,w.z0+127));points.add(new Column(w.x0+127,w.z0+127));points.add(new Column(w.x0+64,w.z0+64));points.add(w.oldAnchor);points.addAll(w.extra);
        var context=new TectonicContext(scope.revision().profile().world());
        try(var session=context.openSession()){
            for(var c:points){
                ck(inside(w,c),"fixed geology anchor contained");var h=scope.sampleAt(c);var r=session.rawMacro(c.point());
                ck(r.world().equals(scope.revision().profile().world())&&r.position().equals(c.point()),"actual independent raw context identity");
                var gg=r.geometry();var sed=gg.sediment();var base=sed.base();
                ck(gg.world().equals(r.world())&&gg.position().equals(r.position())&&sed.world().equals(r.world())&&sed.position().equals(r.position()),"raw chain exact owner and coordinate");
                var v=gg.geometry();var sv=sed.values();var bv=base.values();var rv=r.values();
                out.append(String.join("\t",Long.toString(w.seed),Integer.toString(c.x()),Integer.toString(c.z()),h.prior().source().mode().name(),y(h.prior().macroY()),y(h.bed().solidTopY()),r.sourceStage(),r.sourceVersion(),r.status().name(),rv.map(x->hx(x.macroY())).orElse("NA"),sv.map(x->hx(x.land())).orElse("NA"),sv.flatMap(x->x.landSag()).map(x->hx(x.sed())).orElse("NA"),bv.map(x->hx(x.nominalDensityProxy())).orElse("NA"),v.map(x->hx(x.folds())).orElse("NA"),v.map(x->hx(x.hillRelief())).orElse("NA"),v.map(x->hx(x.mountainEnvelope())).orElse("NA"),rv.map(x->hx(x.hotspotRelief())).orElse("NA"),rv.map(x->hx(x.arcRelief())).orElse("NA"),rv.map(x->hx(x.coreBaseDelta())).orElse("NA"),"SHAPE_PROXY_ONLY","UNKNOWN","UNKNOWN")).append('\n');
            }
        }
    }
    static void window(Window w,Path fixtures,StringBuilder raw,StringBuilder anchors,StringBuilder metrics,StringBuilder slope,StringBuilder geo,StringBuilder profiles)throws Exception{
        var m=mapping(w.seed);var g=new Grid(w.x0,w.z0,N,N,1);
        var cols=new ArrayList<Column>(g.size());for(int i=0;i<g.size();i++)cols.add(g.column(i));
        // Exactly one real complete p1 batch per frozen seed; the original
        // public macro's sampling modes are retained, not new interpolation.
        var scope=AirReferenceScope.sample(m,cols);
        ck(scope.columns().size()==N*N&&scope.revision().equals(m.revision()),"full registered real p1 domain");
        verifyFixture(w,scope,fixtures);
        double[] h=new double[N*N],b=new double[N*N];Arrays.fill(h,Double.NaN);Arrays.fill(b,Double.NaN);
        int known=0,whole=0,below=0,equal=0,above=0;double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
        for(int i=0;i<g.size();i++){
            var c=cols.get(i);var s=scope.sampleAt(c);ck(s.bed().revision().equals(m.revision())&&s.water().revision().equals(m.revision())&&s.bed().column().equals(c)&&s.water().column().equals(c)&&s.prior().column().equals(c)&&s.prior().profile().equals(m.revision().profile()),"real source full scope");
            var shape=geometry(m.revision(),c,s.bed(),s.water());
            if(shape.bed!=null){h[i]=shape.bed;known++;min=Math.min(min,h[i]);max=Math.max(max,h[i]);if(h[i]<m.revision().profile().seaSurfaceY())below++;else if(h[i]>m.revision().profile().seaSurfaceY())above++;else equal++;}
            if(shape.firstFree!=null){b[i]=shape.firstFree;whole++;}
            raw.append(String.join("\t",Long.toString(w.seed),Integer.toString(c.x()),Integer.toString(c.z()),s.bed().revision().profile().world().identity(),s.bed().revision().profile().world().rules(),s.bed().revision().producerVersion(),s.prior().source().mode().name(),y(s.prior().macroY()),s.status().name(),y(s.bed().solidTopY()),Double.isFinite(h[i])?"VALID":"UNKNOWN",Double.isFinite(b[i])?Integer.toString((int)b[i]):"NA",Double.isFinite(b[i])?"VALID":"UNKNOWN","UNKNOWN","UNKNOWN","FINITE_GEOMETRY_ONLY")).append('\n');
        }
        ck(below+equal+above==known,"sea reference comparison only, not land/water");
        System.out.printf(Locale.ROOT,"DOMAIN seed=%d origin=%d,%d columns=%d contKnown=%d wholeKnown=%d H0range=%s..%s aboveReference=%d atReference=%d belowReference=%d actualWater=UNKNOWN%n",w.seed,w.x0,w.z0,g.size(),known,whole,known==0?"NA":hx(min),known==0?"NA":hx(max),above,equal,below);
        analyze(w,h,b,anchors,metrics);slopes(w,h,b,slope);geology(w,scope,geo);
        for(int i=0;i<N;i++)for(var axis:List.of("X","Z")){
            int x=axis.equals("X")?i:64,z=axis.equals("Z")?i:64;
            profiles.append(String.join("\t",Long.toString(w.seed),axis,Integer.toString(i),Integer.toString(w.x0+x),Integer.toString(w.z0+z),Double.isFinite(at(h,x,z))?hx(at(h,x,z)):"NA",Double.isFinite(at(b,x,z))?Integer.toString((int)at(b,x,z)):"NA")).append('\n');
        }
        bad(()->scope.sampleAt(new Column(w.x0-1,w.z0)));
        var c=cols.getFirst();var sample=scope.sampleAt(c);var foreign=mapping(w.seed==GOLD?42:GOLD).revision();
        bad(()->geometry(foreign,c,sample.bed(),sample.water()));
    }
    static void controlled(){
        // Exact binary endpoints near a threshold, not a natural land claim.
        ck(pass(.25,1.25,1),"inclusive exact threshold");
        ck(!pass(.25,Math.nextUp(1.25),1)&&pass(.25,Math.nextDown(1.25),1),"one ULP boundary");
        ck(!pass(-Double.MIN_VALUE,1.0,1),"binary difference rounding cannot hide exact excess");
        ck(!pass(.1,1.2,1)&&Math.ceil(1.2)-Math.ceil(.1)==1,"rounded integer extra pass is not continuous flatness");
        var m=mapping(GOLD);var r=m.revision();var c=new Column(0,0);var w=new WaterCandidate(r,c,WaterState.UNKNOWN,OptionalDouble.empty());
        var a=geometry(r,c,new BedCandidate(r,c,OptionalDouble.empty()),w);ck(a.bed==null&&a.firstFree==null,"unknown bed stays unknown");
        var empty=geometry(r,c,new BedCandidate(r,c,OptionalDouble.of(-64)),w);ck(empty.bed==null&&empty.firstFree==null,"empty ground not buildable");
        var upper=geometry(r,c,new BedCandidate(r,c,OptionalDouble.of(319.75)),w);ck(upper.bed!=null&&upper.firstFree==null,"max free sentinel not actual free block");
        bad(()->geometry(r,c,new BedCandidate(r,c,OptionalDouble.of(100)),new WaterCandidate(r,c,WaterState.DRY,OptionalDouble.empty())));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("fixed fixtures directory and new output directory");
        Path fixtures=Path.of(args[0]),dir=Path.of(args[1]);Files.createDirectory(dir);
        var raw=new StringBuilder("seed\tx\tz\tidentity\trules\tproducerVersion\tmacroMode\tmacroYHex\tH0Status\tH0Hex\tcontinuousMetricStatus\tfirstFreeSolidBoundary\twholeMetricStatus\tactualWater\tactualMaterial\tstatus\n");
        var anchors=new StringBuilder("seed\tsize\treliefLimit\tx0\tz0\tcontMinHex\tcontMaxHex\tcontStatus\twholeMin\twholeMax\twholeStatus\n");
        var metrics=new StringBuilder("seed\tsize\treliefLimit\ttotalAnchors\tcontValid\tcontUnknown\tcontPass\tcontUnionCells\tcontLargestD4\tcontD4Components\tcontLargestComponentReliefHex\twholeValid\twholeUnknown\twholePass\twholeUnionCells\twholeLargestD4\twholeD4Components\twholeLargestComponentReliefHex\tbothPass\tcontOnlyKnown\twholeOnlyKnown\tstatus\n");
        var slope=new StringBuilder("seed\tbasis\tvalidEdges\tunknownEdges\tdeltaP50Hex\tdeltaP95Hex\tdeltaMaxHex\tangleP50Deg\tangleP95Deg\tangleMaxDeg\n");
        var geo=new StringBuilder("seed\tx\tz\tpublicMacroMode\tpublicMacroHex\tH0Hex\trawStage\trawVersion\trawStatus\trawMacroHex\tlandProxyHex\tsedimentShapeProxyHex\tnominalDensityProxyHex\tfoldsHex\thillReliefHex\tmountainEnvelopeHex\thotspotReliefHex\tarcReliefHex\tcoreDeltaHex\tcontext\tactualLithology\tactualLand\n");
        var profiles=new StringBuilder("seed\taxis\tindex\tx\tz\tH0Hex\tfirstFreeSolidBoundary\n");
        controlled();for(var w:WINDOWS)window(w,fixtures,raw,anchors,metrics,slope,geo,profiles);
        Files.writeString(dir.resolve("actual-H0.tsv"),raw);Files.writeString(dir.resolve("all-square-anchors.tsv"),anchors);Files.writeString(dir.resolve("metrics.tsv"),metrics);Files.writeString(dir.resolve("slopes.tsv"),slope);Files.writeString(dir.resolve("raw-geology-context.tsv"),geo);Files.writeString(dir.resolve("center-profiles.tsv"),profiles);
        System.out.println("PASS B3 actualUniqueColumns=32768 referenceOnly checks="+checks+" invalid="+invalid+" GEOMETRY_ONLY WATER_MATERIAL_UNKNOWN");
    }
}
