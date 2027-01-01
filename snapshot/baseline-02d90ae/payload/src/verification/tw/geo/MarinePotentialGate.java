package tw.geo;

import java.nio.file.*;
import java.util.*;
import tw.core.WorldKey;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import tw.hydro.SurfaceDrainage.Grid;
import tw.hydro.SurfaceDrainage.Boundary;
import tw.hydro.SurfaceDrainage.BoundaryKind;
import tw.hydro.SurfaceDrainage.Face;
import static tw.hydro.SurfaceDrainage.MAX_COLUMNS;
import static tw.geo.MarinePotential.*;

/** Actual typed-source model root and finite face acceptance, no actual water. */
public final class MarinePotentialGate {
    private static final WorldKey GOLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final WorldKey OTHER=new WorldKey("09-public-macro-map",42L,"overworld","reference");
    private static final RootKey ROOT=new RootKey(GOLD,42,-19),REJECT_ROOT=new RootKey(OTHER,-18,-13);
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static final int[] DX={0,1,0,-1},DZ={-1,0,1,0};
    private static int checks,rejected;
    private static void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void bit(double x,double y,String why){ck(Double.doubleToRawLongBits(x)==Double.doubleToRawLongBits(y),why);}
    private static void bad(Runnable r,String why){
        try{r.run();}catch(IllegalArgumentException ok){checks++;rejected++;return;}
        throw new AssertionError("accepted "+why);
    }
    private static String hx(double x){return Double.toHexString(x);}
    private static String hx(OptionalDouble x){return x.isPresent()?hx(x.getAsDouble()):"NA";}
    private static InitialSurfaceH0.Mapping mapping(WorldKey key){return new InitialSurfaceH0.Mapping(new VerticalProfile(key,"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
    private record Inputs(CandidateRevision revision,Map<Column,InitialSurfaceH0.Sample> all,Map<Column,MacroHeight.Sample> geology,
                          List<InitialSurfaceH0.Sample> wide,List<InitialSurfaceH0.Sample> patch,List<MacroHeight.Sample> raw){}
    private static List<Column> order(Collection<Column> cols,boolean reverse){
        var a=new ArrayList<>(cols);a.sort(ORDER);if(reverse)Collections.reverse(a);return a;
    }
    private static Inputs fresh(RootKey key,boolean reverse){
        var m=mapping(key.world());var wide=wideColumns(key);var patch=patchColumns(key);var ga=geologyColumns(key);
        var both=new HashSet<>(wide);both.addAll(patch);ck(both.size()==337&&ga.size()==5,"fixed source footprints");
        var coords=order(both,reverse);var prior=samplePriors(m.revision().profile(),coords);
        var data=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(int i=0;i<coords.size();i++){
            Column c=coords.get(i);ck(prior.get(i).column().equals(c),"fresh actual sample coordinates");
            var s=InitialSurfaceH0.generate(m,m.revision(),c,prior.get(i));
            ck(data.put(c,s)==null&&s.water().state()==WaterState.UNKNOWN,"actual H0 sample, unknown water");
        }
        var raw=new HashMap<Column,MacroHeight.Sample>();
        try(var read=new TectonicContext(key.world()).openSession()){
            for(Column c:order(ga,reverse)){var q=read.rawMacro(c.point());ck(raw.put(c,q)==null,"actual independent raw query");}
        }
        return new Inputs(m.revision(),Map.copyOf(data),Map.copyOf(raw),order(wide,reverse).stream().map(data::get).toList(),
                order(patch,reverse).stream().map(data::get).toList(),order(ga,reverse).stream().map(raw::get).toList());
    }
    private static Assessment qualify(RootKey k,Inputs s){return qualifyRoot(k,s.revision,s.wide,s.patch,s.raw);}
    private static Grid grid(RootKey k,int size){
        Column c=k.column();int r=size/2;return new Grid(c.x()-r,c.z()-r,size,size,1);
    }
    private static Grid patchGrid(RootKey k){return grid(k,17);}
    private static List<Boundary> outer(CandidateRevision rev,Grid g,BoundaryKind k){
        var out=new ArrayList<Boundary>();
        for(int i=0;i<g.size();i++){
            int x=i%g.width(),z=i/g.width();
            for(int d=0;d<4;d++)if(x+DX[d]<0||z+DZ[d]<0||x+DX[d]>=g.width()||z+DZ[d]>=g.height())
                out.add(new Boundary(rev,g.column(i),g.pitch(),Face.values()[d],k,
                        k==BoundaryKind.DECLARED_OUTLET?OptionalDouble.of(0):OptionalDouble.empty()));
        }
        ck(out.size()==g.boundaryFaces(),"complete explicit exterior cardinal faces");return out;
    }
    private static List<InitialSurfaceH0.Sample> samples(Grid g,Map<Column,InitialSurfaceH0.Sample> map,boolean reverse){
        var out=new ArrayList<InitialSurfaceH0.Sample>();
        for(int i=0;i<g.size();i++)out.add(map.get(g.column(i)));
        if(reverse)Collections.reverse(out);return out;
    }
    private static Map<Column,Cell> lookup(Result r){
        var map=new HashMap<Column,Cell>();
        for(var c:r.cells())ck(map.put(c.column(),c)==null,"one result per absolute column");
        return map;
    }
    private static long count(Result r,State k){return r.cells().stream().filter(c->c.state()==k).count();}
    private static void verifyPaths(Result r,ModelRoot root,Map<Column,InitialSurfaceH0.Sample> h,Extent expected,long size){
        var by=lookup(r);ck(count(r,State.SEA_CONNECTED_POTENTIAL)==size,"exact known root-connected size");
        long paths=0;
        for(var cell:r.cells()){
            if(cell.state()!=State.SEA_CONNECTED_POTENTIAL){
                ck(cell.root().isEmpty()&&cell.towardRoot().isEmpty()&&cell.predecessorFaceContinuousDepth().isEmpty()&&cell.predecessorFaceWholeDepth().isEmpty(),"unresolved cell has no root/path");
                continue;
            }
            ck(cell.root().orElseThrow().equals(root.key())&&cell.extent()==expected,"root identity and extent separate");
            if(cell.column().equals(root.key().column())){
                ck(cell.towardRoot().isEmpty()&&cell.predecessorFaceContinuousDepth().isEmpty()&&cell.predecessorFaceWholeDepth().isEmpty(),"root has no artificial predecessor");continue;
            }
            paths++;
            var p=cell.towardRoot().orElseThrow();
            var face=positiveFace(r.revision(),h.get(cell.column()),h.get(p)).orElseThrow();
            bit(face.continuousDepth(),cell.predecessorFaceContinuousDepth().orElseThrow(),"actual path face depth");
            ck(face.wholeDepth()==cell.predecessorFaceWholeDepth().orElseThrow()&&face.widthWorldBlocks()==1,"actual unit path face whole depth");
            // Every parent edge reaches the same root in a finite tree.
            var c=cell;int steps=0;
            while(!c.column().equals(root.key().column())){
                c=by.get(c.towardRoot().orElseThrow());
                ck(c!=null&&c.state()==State.SEA_CONNECTED_POTENTIAL&&++steps<=size,"finite proved positive path to root");
            }
        }
        ck(paths==size-1,"one edge per connected nonroot");
    }
    private static void emitResult(String label,Result r){
        var c=new TreeMap<State,Long>();for(var cell:r.cells())c.merge(cell.state(),1L,Long::sum);
        System.out.printf("CASE\t%s\t%d\t%s\n",label,r.visited(),c);
        if(label.equals("actual-root-open")||label.equals("root-budget-128"))for(var q:r.cells())
            System.out.printf("POTENTIAL\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\tNO_WATER\n",
                    label,q.column().x(),q.column().z(),q.state(),q.extent(),q.root().map(x->x.ix()+":"+x.iz()).orElse("NA"),
                    q.towardRoot().map(x->x.x()+":"+x.z()).orElse("NA"),hx(q.predecessorFaceContinuousDepth()),
                    q.predecessorFaceWholeDepth().isPresent()?Integer.toString(q.predecessorFaceWholeDepth().getAsInt()):"NA");
    }
    private record Pair(Column a,Column b){}
    private record RealFace(double depth,int whole){}
    private record Witness(Map<Column,String[]> patch,Map<Pair,RealFace> faces,Map<Column,Map<String,String>> geology){}
    private static Witness original(Path p)throws Exception{
        var patch=new HashMap<Column,String[]>();var faces=new HashMap<Pair,RealFace>();var geology=new HashMap<Column,Map<String,String>>();
        for(var line:Files.readAllLines(p)){
            String[] t=line.split("\t");
            if(t[0].equals("PATCH_H0"))ck(patch.put(new Column(Integer.parseInt(t[1]),Integer.parseInt(t[2])),t)==null,"independent original patch unique");
            if(t[0].equals("PATCH_FACE"))ck(faces.put(new Pair(new Column(Integer.parseInt(t[1]),Integer.parseInt(t[2])),
                    new Column(Integer.parseInt(t[3]),Integer.parseInt(t[4]))),new RealFace(Double.valueOf(t[5]),Integer.parseInt(t[6])))==null,"independent original positive face unique");
            if(t[0].equals("FIELD"))geology.computeIfAbsent(new Column(Integer.parseInt(t[2]),Integer.parseInt(t[3])),x->new HashMap<>()).put(t[4]+":"+t[5],t[6]);
        }
        ck(patch.size()==289&&faces.size()==544&&geology.size()==5,"fixed independent actual ledger scope");
        return new Witness(Map.copyOf(patch),Map.copyOf(faces),Map.copyOf(geology));
    }
    /** Only old actual H0 broad sample table for the preregistered 49 points.
     * All coordinates selected before comparing actual generated values. */
    private static Map<Column,String[]> oldWide(Path p,CandidateRevision rev)throws Exception{
        var result=new HashMap<Column,String[]>();var expected=wideColumns(ROOT);
        try(var reader=Files.newBufferedReader(p)){
            String[] fields=reader.readLine().split("\t");var col=new HashMap<String,Integer>();
            for(int i=0;i<fields.length;i++)col.put(fields[i],i);
            String ln;while((ln=reader.readLine())!=null){
                String[] row=ln.split("\t",-1);
                if(!row[col.get("seed")].equals(Long.toString(GOLD.seed())))continue;
                var c=new Column(Integer.parseInt(row[col.get("x")]),Integer.parseInt(row[col.get("z")]));
                if(!expected.contains(c))continue;
                ck(row[col.get("identity")].equals(GOLD.identity())&&row[col.get("dimension")].equals(GOLD.dimension())&&
                  row[col.get("rules")].equals(GOLD.rules())&&row[col.get("profileVersion")].equals(rev.profile().version())&&
                  row[col.get("producerVersion")].equals(rev.producerVersion())&&row[col.get("epoch")].equals(Long.toString(rev.epoch()))&&
                  row[col.get("waterState")].equals("UNKNOWN"),"historic H0 exact world/epoch");
                String[] vals={row[col.get("macroY")],row[col.get("h0Y")]};
                var prior=result.put(c,vals);ck(prior==null||Arrays.equals(prior,vals),"repeat old broad source agrees");
            }
        }
        ck(result.keySet().equals(expected),"all 49 historical wide H0 coordinates");return result;
    }
    private static void actualLedger(Inputs a,ModelRoot root,Witness w,Map<Column,String[]> old){
        double minBroad=Double.POSITIVE_INFINITY,minFace=Double.POSITIVE_INFINITY;int minWhole=Integer.MAX_VALUE;
        for(var c:order(wideColumns(ROOT),false)){
            var s=a.all.get(c);String[] o=old.get(c);
            bit(s.prior().macroY().orElseThrow(),Double.valueOf(o[0]),"actual macro matches historic broad");
            double h=s.bed().solidTopY().orElseThrow();bit(h,Double.valueOf(o[1]),"actual H0 matches historic broad");
            minBroad=Math.min(minBroad,root.headY()-h);
            System.out.printf("WIDE_H0\t%d\t%d\t%s\t%s\tUNKNOWN_WATER\n",c.x(),c.z(),o[0],o[1]);
        }
        bit(root.minWideDepth(),minBroad,"root broad geometry diagnostic");
        for(var c:order(patchColumns(ROOT),false)){
            var s=a.all.get(c);String[] o=w.patch.get(c);
            ck(s.prior().source().mode().toString().equals(o[3])&&s.status().toString().equals(o[5])&&s.water().state().toString().equals(o[7]),"actual original patch status");
            bit(s.prior().macroY().orElseThrow(),Double.valueOf(o[4]),"original actual patch prior");
            bit(s.bed().solidTopY().orElseThrow(),Double.valueOf(o[6]),"original actual patch H0");
            System.out.printf("PATCH_H0\t%d\t%d\t%s\t%s\t%s\t%s\t%s\n",c.x(),c.z(),o[3],o[4],o[5],o[6],o[7]);
            for(int d:new int[]{1,2}){
                var n=new Column(c.x()+DX[d],c.z()+DZ[d]);var expected=w.faces.get(new Pair(c,n));
                if(expected==null)continue;
                var f=positiveFace(a.revision,s,a.all.get(n)).orElseThrow();
                bit(expected.depth,f.continuousDepth(),"actual independent original continuous positive face");
                ck(expected.whole==f.wholeDepth(),"actual independent original whole patch opening");
                minFace=Math.min(minFace,f.continuousDepth());minWhole=Math.min(minWhole,f.wholeDepth());
                System.out.printf("PATCH_FACE\t%d\t%d\t%d\t%d\t%s\t%d\tUNIT_GEOMETRY_ONLY\n",
                        c.x(),c.z(),n.x(),n.z(),hx(f.continuousDepth()),f.wholeDepth());
            }
        }
        bit(root.minFaceDepth(),minFace,"root minimum face depth");ck(root.minWholeFaceDepth()==minWhole,"root minimum whole face");
        for(var c:order(geologyColumns(ROOT),false)){
            var q=a.geology.get(c);var base=q.geometry().sediment().base().values().orElseThrow();
            var oldGeo=w.geology.get(c);
            double[] v={base.prepairCrustProxy(),base.nominalBaseThicknessKmProxy(),base.oceanThermalMaskProxy(),base.shelfGate()};
            String[] k={"prepairCrustProxy","nominalBaseThicknessKmProxy","oceanThermalMaskProxy","shelfGate"};
            for(int i=0;i<v.length;i++)bit(v[i],Double.valueOf(oldGeo.get("BASE_ISOSTASY:"+k[i])),"actual original geology source");
            System.out.printf("ROOT_GEOLOGY\t%d\t%d\t%s\t%s\t%s\t%s\n",c.x(),c.z(),hx(v[0]),hx(v[1]),hx(v[2]),hx(v[3]));
        }
        System.out.printf("MODEL_ROOT\t%s\t%d\t%s\t%s\t%d\t%d\t%s\t%d\t%d\t%s\t%s\t%d\t%s\t%s\t%s\n",
                root.key().world().identity(),root.key().world().seed(),root.key().world().dimension(),root.key().world().rules(),
                root.key().ix(),root.key().iz(),root.revision().producerVersion(),root.revision().epoch(),root.headY(),
                hx(root.minWideDepth()),hx(root.minFaceDepth()),root.minWholeFaceDepth(),root.policy(),root.boundaryModel(),MarinePotential.GEOLOGY);
    }
    private static List<InitialSurfaceH0.Sample> rescope(List<InitialSurfaceH0.Sample> source,VerticalProfile profile,long epoch){
        var map=new InitialSurfaceH0.Mapping(profile,epoch,160,64,304);var out=new ArrayList<InitialSurfaceH0.Sample>();
        for(var sample:source){
            var c=sample.prior().column();var prior=new MacroPrior(profile,c,sample.prior().source());
            out.add(InitialSurfaceH0.generate(map,map.revision(),c,prior));
        }
        return out;
    }
    public static void main(String[] args)throws Exception{
        if(args.length<2||args.length>3||args.length==3&&!args[2].equals("reverse"))throw new IllegalArgumentException("[Astra original ledger] [old H0 additions] [reverse]");
        boolean reverse=args.length==3;
        var a=fresh(ROOT,reverse);var root=qualify(ROOT,a).root().orElseThrow();
        ck(root.key().equals(ROOT)&&root.revision().equals(a.revision)&&root.headY()==a.revision.profile().seaSurfaceY()&&
                root.policy().equals(POLICY),"first actual root policy and complete identity");
        ck(root.equals(qualify(ROOT,a).root().orElseThrow()),"same proof gives same root, not new reservoir");
        var witness=original(Path.of(args[0]));actualLedger(a,root,witness,oldWide(Path.of(args[1]),a.revision));
        Grid g=patchGrid(ROOT);var patch=samples(g,a.all,reverse);var opens=outer(a.revision,g,BoundaryKind.OPEN_UNKNOWN);
        if(reverse)Collections.reverse(opens);
        var real=analyze(a.revision,g,patch,opens,Optional.of(root),289);
        verifyPaths(real,root,a.all,Extent.OPEN_UNKNOWN,289);
        ck(real.visited()==289,"complete local proof, exterior remains open");emitResult("actual-root-open",real);
        var limited=analyze(a.revision,g,patch,opens,Optional.of(root),128);
        verifyPaths(limited,root,a.all,Extent.OPEN_UNKNOWN_BUDGET,128);
        ck(limited.visited()==128&&count(limited,State.OPEN_UNKNOWN_BUDGET)==161,"budget only leaves unproven remainder unknown");emitResult("root-budget-128",limited);
        var noroot=analyze(a.revision,g,patch,opens,Optional.empty(),289);
        ck(count(noroot,State.OPEN_UNKNOWN)==289,"deep complete geometry without real root not sea");emitResult("no-root-open",noroot);
        var unknownBudget=analyze(a.revision,g,patch,opens,Optional.empty(),128);
        ck(count(unknownBudget,State.OPEN_UNKNOWN_BUDGET)==289&&unknownBudget.visited()==128,"128-cell budget cannot create a sea or prove closure");emitResult("no-root-budget-128",unknownBudget);
        var walls=outer(a.revision,g,BoundaryKind.DECLARED_CLOSED);if(reverse)Collections.reverse(walls);
        var closed=analyze(a.revision,g,patch,walls,Optional.empty(),289);
        ck(count(closed,State.ENCLOSED_UNDER_DECLARATIONS)==289,"declared closure only conditional");emitResult("no-root-declared-closed",closed);
        var rootClosed=analyze(a.revision,g,patch,walls,Optional.of(root),289);
        verifyPaths(rootClosed,root,a.all,Extent.DECLARED_CLOSED,289);emitResult("root-declared-closed",rootClosed);
        var outlet=outer(a.revision,g,BoundaryKind.DECLARED_OUTLET);
        var noOutletRoot=analyze(a.revision,g,patch,outlet,Optional.empty(),289);
        ck(count(noOutletRoot,State.OPEN_UNKNOWN)==289,"D8 declared outlet does not establish model sea");emitResult("declared-outlet-no-root",noOutletRoot);
        // Existing true seed42 low coarse geological candidate, now fixed
        // same-shaped authentic root qualification negative. No altered value.
        var o=fresh(REJECT_ROOT,reverse);var refusal=qualify(REJECT_ROOT,o);
        ck(refusal.status()==RootStatus.CORE_NOT_ESTABLISHED&&refusal.root().isEmpty(),"actual low candidate geology does not pass core policy");
        var s=o.all.get(REJECT_ROOT.column());
        ck(s.bed().solidTopY().orElseThrow()<o.revision.profile().seaSurfaceY(),"real below-datum negative");
        System.out.printf("LOW_NONCORE\t%d\t%d\t%d\t%s\t%s\tUNKNOWN_WATER\n",OTHER.seed(),REJECT_ROOT.column().x(),REJECT_ROOT.column().z(),
                hx(s.bed().solidTopY()),refusal.status());
        // Retain the whole fixed non-core negative input inventory. These
        // are additional real samples, not modified beds or asserted sea.
        for(var c:order(o.all.keySet(),false)){
            var h=o.all.get(c);
            System.out.printf("NONCORE_H0\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",c.x(),c.z(),
                h.prior().source().mode(),hx(h.prior().macroY()),h.status(),hx(h.bed().solidTopY()),h.water().state());
        }
        for(var c:order(o.geology.keySet(),false)){
            var q=o.geology.get(c);var v=q.geometry().sediment().base().values().orElseThrow();
            System.out.printf("NONCORE_GEOLOGY\t%d\t%d\t%s\t%s\t%s\t%s%n",c.x(),c.z(),
                hx(v.prepairCrustProxy()),hx(v.nominalBaseThicknessKmProxy()),hx(v.oceanThermalMaskProxy()),hx(v.shelfGate()));
        }
        // Real alternate datum cannot represent actual subsea prior: no zero
        // depth, no inferred wall, no minted root. Same authentic macro leaf.
        var shortDatum=new VerticalProfile(GOLD,"negative-no-subsea",63,320,63);
        var missing=rescope(patch,shortDatum,0);
        var missRev=missing.getFirst().bed().revision();
        var missingResult=analyze(missRev,g,missing,outer(missRev,g,BoundaryKind.OPEN_UNKNOWN),Optional.empty(),289);
        ck(count(missingResult,State.UNKNOWN_BED)==289,"real unrepresentable H0 unknown bed");emitResult("actual-unrepresentable-datum",missingResult);
        // Real independent near-datum sample from a previously observed bank.
        var thinC=new Column(-9280,-6174);var tm=mapping(OTHER);
        var adjacent=new Column(thinC.x(),thinC.z()+1);var highC=new Column(-9266,-6168);
        var thinPriors=samplePriors(tm.revision().profile(),List.of(thinC,adjacent,highC));
        var thin=InitialSurfaceH0.generate(tm,tm.revision(),thinC,thinPriors.get(0));
        var neighbor=InitialSurfaceH0.generate(tm,tm.revision(),adjacent,thinPriors.get(1));
        var bank=InitialSurfaceH0.generate(tm,tm.revision(),highC,thinPriors.get(2));
        ck(positiveFace(tm.revision(),thin,neighbor).isEmpty(),"thin actual opening not a positive whole face");
        ck(thin.bed().solidTopY().orElseThrow()<63&&discretize(tm.revision(),thinC,thin.bed(),thin.water()).orElseThrow().firstAirAboveSolidY()==63,"real thin continuous opening has no whole block");
        var tg=new Grid(thinC.x(),thinC.z(),1,1,1);
        var tr=analyze(tm.revision(),tg,List.of(thin),outer(tm.revision(),tg,BoundaryKind.DECLARED_CLOSED),Optional.empty(),1);
        ck(count(tr,State.THIN_UNRESOLVED)==1,"thin positive continuous cannot become closed or game water");emitResult("actual-thin-face",tr);
        var hg=new Grid(highC.x(),highC.z(),1,1,1);
        var high=analyze(tm.revision(),hg,List.of(bank),outer(tm.revision(),hg,BoundaryKind.OPEN_UNKNOWN),Optional.empty(),1);
        ck(count(high,State.NOT_BELOW_DATUM)==1,"actual above-datum solid column not marine");emitResult("actual-above-datum-bank",high);
        for(var h:List.of(thin,neighbor,bank))
            System.out.printf("ACTUAL_MARGIN_H0\t%d\t%d\t%s\t%s\t%s%n",h.bed().column().x(),h.bed().column().z(),
                hx(h.prior().macroY()),hx(h.bed().solidTopY()),h.water().state());
        // Complete identity and topology failures, never silently interpreted
        // as missing numeric value or alternate source.
        var dupWide=new ArrayList<>(a.wide);dupWide.set(0,dupWide.get(1));
        bad(()->qualifyRoot(ROOT,a.revision,dupWide,a.patch,a.raw),"repeated/missing coarse source coordinate");
        bad(()->qualifyRoot(ROOT,a.revision,a.wide,a.patch.subList(0,288),a.raw),"missing patch column");
        var dupRaw=new ArrayList<>(a.raw);dupRaw.set(0,dupRaw.get(1));
        bad(()->qualifyRoot(ROOT,a.revision,a.wide,a.patch,dupRaw),"repeated geo location in another role");
        bad(()->qualifyRoot(ROOT,a.revision,a.wide,a.patch,o.raw),"foreign real raw geology");
        bad(()->qualifyRoot(REJECT_ROOT,a.revision,a.wide,a.patch,a.raw),"wrong complete root WorldKey");
        bad(()->qualifyRoot(new RootKey(new WorldKey(GOLD.identity(),GOLD.seed(),GOLD.dimension(),"foreign-rule"),ROOT.ix(),ROOT.iz()),a.revision,a.wide,a.patch,a.raw),"same seed foreign rules");
        bad(()->qualifyRoot(new RootKey(new WorldKey(GOLD.identity(),GOLD.seed(),"foreign-dimension",GOLD.rules()),ROOT.ix(),ROOT.iz()),a.revision,a.wide,a.patch,a.raw),"same seed foreign dimension");
        bad(()->qualifyRoot(new RootKey(GOLD,ROOT.ix()+1,ROOT.iz()),a.revision,a.wide,a.patch,a.raw),"right identity wrong canonical location");
        bad(()->analyze(a.revision,g,patch,opens.subList(0,67),Optional.of(root),289),"omitted exterior face");
        var duplicate=new ArrayList<>(opens);duplicate.set(0,duplicate.get(1));
        bad(()->analyze(a.revision,g,patch,duplicate,Optional.of(root),289),"duplicate exterior face");
        var internal=new ArrayList<>(opens);internal.set(0,new Boundary(a.revision,ROOT.column(),1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
        bad(()->analyze(a.revision,g,patch,internal,Optional.of(root),289),"not exterior face");
        var offPitch=new ArrayList<>(opens);var f=offPitch.getFirst();offPitch.set(0,new Boundary(a.revision,f.column(),2,f.face(),f.kind(),f.outsideBarrierY()));
        bad(()->analyze(a.revision,g,patch,offPitch,Optional.of(root),289),"incorrect exterior pitch");
        bad(()->analyze(a.revision,g,patch,opens,Optional.of(root),0),"invalid traversal budget");
        bad(()->analyze(a.revision,g,patch,opens,Optional.of(root),MAX_COLUMNS+1),"resource bound");
        var dupBed=new ArrayList<>(patch);dupBed.set(0,dupBed.get(1));
        bad(()->analyze(a.revision,g,dupBed,opens,Optional.of(root),289),"duplicate actual bed");
        var p1=ROOT.column();var p2=new Column(p1.x()+1,p1.z()+1);
        bad(()->positiveFace(a.revision,a.all.get(p1),a.all.get(p2)),"diagonal not cardinal unit face");
        bad(()->positiveFace(a.revision,a.all.get(p1),a.all.get(p1)),"self face");
        bad(()->positiveFace(a.revision,a.all.get(p1),s),"foreign actual face source");
        var alt=rescope(patch,a.revision.profile(),1);var altRev=alt.getFirst().bed().revision();
        bad(()->analyze(altRev,g,alt,outer(altRev,g,BoundaryKind.OPEN_UNKNOWN),Optional.of(root),289),"same-world changed epoch cannot use root");
        bad(()->analyze(a.revision,g,alt,opens,Optional.of(root),289),"foreign H0 epoch");
        var shiftedDatum=new VerticalProfile(GOLD,"other-head",-64,320,64);var shifted=rescope(patch,shiftedDatum,0);var shiftRev=shifted.getFirst().bed().revision();
        bad(()->analyze(shiftRev,g,shifted,outer(shiftRev,g,BoundaryKind.OPEN_UNKNOWN),Optional.of(root),289),"different head/profile cannot use model root");
        var bwrong=new ArrayList<>(opens);bwrong.set(0,new Boundary(altRev,f.column(),1,f.face(),f.kind(),f.outsideBarrierY()));
        bad(()->analyze(a.revision,g,patch,bwrong,Optional.of(root),289),"foreign boundary revision");
        var off=g.column(0);var tiny=new Grid(off.x(),off.z(),1,1,1);
        bad(()->analyze(a.revision,tiny,List.of(a.all.get(off)),outer(a.revision,tiny,BoundaryKind.OPEN_UNKNOWN),Optional.of(root),1),"orphan root outside query");
        // Identity roots are not issued authority. No-sample object may not
        // turn key alone into water. Positively observed walls enclosing a
        // real no-root basin are not witnessed by these sampled actual bounds.
        System.out.printf("PASS_MARINE_MODEL_ROOT_RESEARCH_ONLY\t%d\t%d\t1\t289\t544\t68\t128\tCORE_NEGATIVE_REAL\tOBSERVED_CLOSED_NOT_WITNESSED\tNO_ACTUAL_WATER\n",checks,rejected);
    }
}
