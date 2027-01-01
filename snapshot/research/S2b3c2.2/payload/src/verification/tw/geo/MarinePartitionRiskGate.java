package tw.geo;

import java.nio.file.*;
import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import tw.hydro.SurfaceDrainage.Grid;
import tw.hydro.SurfaceDrainage.Face;
import tw.hydro.SurfaceDrainage.Boundary;
import tw.hydro.SurfaceDrainage.BoundaryKind;

/** An actual finite-window reassembly acceptance test. No cross-domain
 * authority or production merger: only re-solve the bounded original data. */
public final class MarinePartitionRiskGate {
    private static final WorldKey GOLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final WorldKey OTHER=new WorldKey("09-public-macro-map",42L,"overworld","reference");
    private static final RootKey ROOT=new RootKey(GOLD,42,-19);
    private static final Grid FULL=new Grid(21752,-9480,17,17,1);
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static final int[] DX={0,1,0,-1},DZ={-1,0,1,0};
    private static int checks,rejections;
    private static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    private static void bits(double actual,double expected,String msg){ck(Double.doubleToRawLongBits(actual)==Double.doubleToRawLongBits(expected),msg);}
    private static void bad(Runnable f,String msg){
        try{f.run();}catch(IllegalArgumentException expected){checks++;rejections++;return;}
        throw new AssertionError("accepted "+msg);
    }
    private static String hx(double a){return Double.toHexString(a);}
    private static InitialSurfaceH0.Mapping mapping(WorldKey w,long epoch){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    private static List<Column> order(Collection<Column> c,boolean reverse){
        var a=new ArrayList<>(c);a.sort(ORDER);if(reverse)Collections.reverse(a);return a;
    }
    private static List<Column> columns(Grid g){
        var a=new ArrayList<Column>();for(int i=0;i<g.size();i++)a.add(g.column(i));return a;
    }
    private static Map<Column,InitialSurfaceH0.Sample> sample(InitialSurfaceH0.Mapping m,Collection<Column> set,boolean reverse){
        var cs=order(set,reverse);var prior=samplePriors(m.revision().profile(),cs);
        var a=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(int i=0;i<cs.size();i++){
            var c=cs.get(i);var p=prior.get(i);
            ck(p.column().equals(c)&&p.macroY().isPresent(),"authentic real prior");
            var h=InitialSurfaceH0.generate(m,m.revision(),c,p);
            ck(h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"real H0, unknown actual water");
            ck(a.put(c,h)==null,"one true source per coordinate");
        }
        return Map.copyOf(a);
    }
    private static List<InitialSurfaceH0.Sample> subset(Map<Column,InitialSurfaceH0.Sample> a,Collection<Column> cols,boolean reverse){
        return order(cols,reverse).stream().map(a::get).toList();
    }
    private static Column next(Column c,Face f){return new Column(c.x()+DX[f.ordinal()],c.z()+DZ[f.ordinal()]);}
    private static boolean inside(Grid g,Column c){
        return c.x()>=g.x0()&&c.z()>=g.z0()&&c.x()<g.x0()+g.width()&&c.z()<g.z0()+g.height();
    }
    private record PhysicalFace(Column first,Column second){
        static PhysicalFace of(Column a,Column b){return ORDER.compare(a,b)<0?new PhysicalFace(a,b):new PhysicalFace(b,a);}
    }
    private record DirectedFace(Column c,Face f){}
    private static List<Boundary> outer(CandidateRevision r,Grid g,BoundaryKind kind,boolean reverse){
        var list=new ArrayList<Boundary>();
        for(var c:columns(g))for(var f:Face.values())if(!inside(g,next(c,f)))
            list.add(new Boundary(r,c,1,f,kind,kind==BoundaryKind.DECLARED_OUTLET?OptionalDouble.of(r.profile().seaSurfaceY()):OptionalDouble.empty()));
        ck(list.size()==g.boundaryFaces(),"every exterior unit face declared");
        if(reverse)Collections.reverse(list);return list;
    }
    private record OldFace(double depth,int layers){}
    private record Ledger(Map<Column,String[]> beds,Map<PhysicalFace,OldFace> faces,Map<Integer,Map<Column,String[]>> result){}
    private static Ledger oldRoot(Path path)throws Exception{
        var beds=new HashMap<Column,String[]>();var faces=new HashMap<PhysicalFace,OldFace>();var result=new HashMap<Integer,Map<Column,String[]>>();
        for(var line:Files.readAllLines(path)){
            var q=line.split("\t");
            switch(q[0]){
                case "PATCH_H0" -> ck(beds.put(new Column(Integer.parseInt(q[1]),Integer.parseInt(q[2])),q)==null,"unique original patch");
                case "PATCH_FACE" -> ck(faces.put(PhysicalFace.of(new Column(Integer.parseInt(q[1]),Integer.parseInt(q[2])),new Column(Integer.parseInt(q[3]),Integer.parseInt(q[4]))),
                        new OldFace(Double.valueOf(q[5]),Integer.parseInt(q[6])))==null,"unique original physical face");
                case "POTENTIAL" -> {
                    int budget=q[1].equals("actual-root-open")?289:q[1].equals("root-budget-128")?128:-1;
                    if(budget>0)ck(result.computeIfAbsent(budget,u->new HashMap<>()).put(new Column(Integer.parseInt(q[2]),Integer.parseInt(q[3])),q)==null,"unique original result");
                }
                default -> {}
            }
        }
        ck(beds.size()==289&&faces.size()==544&&result.size()==2&&result.values().stream().allMatch(m->m.size()==289),"complete old real evidence");
        return new Ledger(beds,faces,result);
    }
    private static void geometry(Map<Column,InitialSurfaceH0.Sample> a,CandidateRevision rev,Ledger expected){
        for(var c:columns(FULL)){
            var h=a.get(c);var o=expected.beds.get(c);
            ck(h.prior().source().mode().toString().equals(o[3])&&h.status().toString().equals(o[5])&&h.water().state().toString().equals(o[7]),"old real bed states");
            bits(h.prior().macroY().orElseThrow(),Double.valueOf(o[4]),"old raw macro");
            bits(h.bed().solidTopY().orElseThrow(),Double.valueOf(o[6]),"old H0");
        }
        int total=0;
        for(var c:columns(FULL))for(var direction:List.of(Face.EAST,Face.SOUTH)){
            var n=next(c,direction);if(!inside(FULL,n))continue;
            var old=expected.faces.get(PhysicalFace.of(c,n));var actual=positiveFace(rev,a.get(c),a.get(n)).orElseThrow();
            bits(actual.continuousDepth(),old.depth,"all actual original cardinal faces");
            ck(actual.wholeDepth()==old.layers&&actual.widthWorldBlocks()==1,"old whole opening");total++;
        }
        ck(total==544,"exact physical face inventory");
    }
    private static void checkOld(Result r,Map<Column,String[]> previous){
        ck(r.cells().size()==289&&previous.size()==289,"old actual complete result");
        for(var c:r.cells()){
            var o=previous.get(c.column());
            ck(c.state().toString().equals(o[4])&&c.extent().toString().equals(o[5])&&
                 c.root().map(k->k.ix()+":"+k.iz()).orElse("NA").equals(o[6])&&
                 c.towardRoot().map(k->k.x()+":"+k.z()).orElse("NA").equals(o[7]),"frozen state/extent/identity/predecessor");
            ck(c.predecessorFaceContinuousDepth().isPresent()==!o[8].equals("NA"),"frozen continuous presence");
            if(!o[8].equals("NA"))bits(c.predecessorFaceContinuousDepth().orElseThrow(),Double.valueOf(o[8]),"frozen predecessor geometry");
            ck((c.predecessorFaceWholeDepth().isPresent()?Integer.toString(c.predecessorFaceWholeDepth().orElseThrow()):"NA").equals(o[9]),"frozen discrete face");
        }
    }
    private static void emit(String label,int cut,int budget,Result r){
        var counts=new TreeMap<State,Integer>();for(var c:r.cells()){
            counts.merge(c.state(),1,Integer::sum);
            System.out.printf("CELL\t%s\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\n",label,cut,budget,c.column().x(),c.column().z(),
                c.state(),c.extent(),c.root().map(x->x.ix()+":"+x.iz()).orElse("NA"),
                c.towardRoot().map(x->x.x()+":"+x.z()).orElse("NA"),
                c.predecessorFaceContinuousDepth().isPresent()?hx(c.predecessorFaceContinuousDepth().orElseThrow()):"NA",
                c.predecessorFaceWholeDepth().isPresent()?Integer.toString(c.predecessorFaceWholeDepth().orElseThrow()):"NA");
        }
        System.out.printf("CASE\t%s\t%d\t%d\t%d\t%d\t%s\n",label,cut,budget,r.grid().size(),r.visited(),counts);
    }
    private static void stateAll(Result r,State s,Extent e){
        ck(r.cells().stream().allMatch(c->c.state()==s&&c.extent()==e),"expected finite domain state "+s+"/"+e);
    }
    private static void equalResult(Result a,Result b){
        ck(a.revision().equals(b.revision())&&a.grid().equals(b.grid())&&a.visited()==b.visited()&&a.policy().equals(b.policy()),"same actual scope and traversal");
        ck(a.cells().equals(b.cells()),"same actual complete result, all fields including face/predecessor");
    }
    private static int internal(Grid q){return (q.width()-1)*q.height()+q.width()*(q.height()-1);}
    private static void split(int cut,InitialSurfaceH0.Mapping m,Map<Column,InitialSurfaceH0.Sample> samples,ModelRoot root,
                              Ledger old,Map<Integer,Result> baseline,boolean reverse){
        var rev=m.revision();var left=new Grid(FULL.x0(),FULL.z0(),cut-FULL.x0(),FULL.height(),1);
        var right=new Grid(cut,FULL.z0(),FULL.width()-left.width(),FULL.height(),1);
        var ls=subset(samples,columns(left),reverse);var rs=subset(samples,columns(right),reverse);
        var lb=outer(rev,left,BoundaryKind.OPEN_UNKNOWN,reverse);var rb=outer(rev,right,BoundaryKind.OPEN_UNKNOWN,reverse);
        boolean leftRoot=inside(left,ROOT.column());ck(leftRoot!=inside(right,ROOT.column()),"root belongs exactly one partition");
        var l=analyze(rev,left,ls,lb,leftRoot?Optional.of(root):Optional.empty(),left.size());
        var r=analyze(rev,right,rs,rb,leftRoot?Optional.empty():Optional.of(root),right.size());
        stateAll(l,leftRoot?State.SEA_CONNECTED_POTENTIAL:State.OPEN_UNKNOWN,Extent.OPEN_UNKNOWN);
        stateAll(r,leftRoot?State.OPEN_UNKNOWN:State.SEA_CONNECTED_POTENTIAL,Extent.OPEN_UNKNOWN);
        ck(l.visited()==left.size()&&r.visited()==right.size(),"both true split domains fully examined");
        emit("LEFT",cut,left.size(),l);emit("RIGHT",cut,right.size(),r);
        bad(()->analyze(rev,leftRoot?right:left,leftRoot?rs:ls,leftRoot?rb:lb,Optional.of(root),153),"foreign root from other finite scope");
        // Verification-only join of original source sets; do not import
        // local Result/RootKey/predecessor as a transferable certificate.
        var merged=new ArrayList<InitialSurfaceH0.Sample>();merged.addAll(reverse?rs:ls);merged.addAll(reverse?ls:rs);
        ck(merged.size()==289&&merged.stream().map(h->h.bed().column()).distinct().count()==289,"source complete disjoint union");
        var boundaryRecords=new ArrayList<Boundary>();boundaryRecords.addAll(reverse?rb:lb);boundaryRecords.addAll(reverse?lb:rb);
        var exterior=new ArrayList<Boundary>();var seams=new HashMap<PhysicalFace,Set<DirectedFace>>();
        for(var face:boundaryRecords){
            ck(face.revision().equals(rev)&&face.pitch()==1&&face.kind()==BoundaryKind.OPEN_UNKNOWN,"same revision actual declared face");
            var n=next(face.column(),face.face());
            if(!inside(FULL,n))exterior.add(face);
            else {
                var key=PhysicalFace.of(face.column(),n);var both=seams.computeIfAbsent(key,k->new HashSet<>());
                ck(both.add(new DirectedFace(face.column(),face.face())),"unique physical seam side");
            }
        }
        ck(seams.size()==17&&seams.values().stream().allMatch(v->v.size()==2),"17 physical seams, exactly 34 opposite directional descriptions");
        ck(exterior.size()==68&&new HashSet<>(exterior).equals(new HashSet<>(outer(rev,FULL,BoundaryKind.OPEN_UNKNOWN,reverse))),"only 34 cut records removed, retain exact external68");
        ck(internal(left)+internal(right)+seams.size()==544,"physical face accounting");
        for(int z=FULL.z0();z<FULL.z0()+FULL.height();z++){
            var a=new Column(cut-1,z);var b=new Column(cut,z);
            var key=PhysicalFace.of(a,b);ck(seams.get(key).equals(Set.of(new DirectedFace(a,Face.EAST),new DirectedFace(b,Face.WEST))),"matched actual opposite endpoints");
            var f=positiveFace(rev,samples.get(a),samples.get(b)).orElseThrow();var prev=old.faces.get(key);
            bits(f.continuousDepth(),prev.depth,"actual seam independent prior depth");
            ck(f.wholeDepth()==prev.layers,"actual seam prior discrete depth");
            System.out.printf("SHARED\t%d\t%d\t%d\t%d\t%d\t%s\t%d\n",cut,a.x(),a.z(),b.x(),b.z(),hx(f.continuousDepth()),f.wholeDepth());
        }
        System.out.printf("BOUNDARY\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\n",cut,left.size(),right.size(),internal(left),internal(right),lb.size(),rb.size(),exterior.size());
        for(int budget:new int[]{1,128,289}){
            var actual=analyze(rev,FULL,merged,exterior,Optional.of(root),budget);
            equalResult(actual,baseline.get(budget));emit("UNION",cut,budget,actual);
        }
        var noRoot=analyze(rev,FULL,merged,exterior,Optional.empty(),289);
        stateAll(noRoot,State.OPEN_UNKNOWN,Extent.OPEN_UNKNOWN);emit("NO_ROOT_UNION",cut,289,noRoot);
        // Red controls remain local contract tests, not a proof of future
        // cross-region caches/transactions; those do not exist here.
        bad(()->analyze(rev,FULL,merged.subList(0,288),exterior,Optional.of(root),289),"omitted merged source");
        bad(()->analyze(rev,FULL,merged,exterior.subList(0,67),Optional.of(root),289),"omitted merged external boundary");
        var duplicate=new ArrayList<>(merged);duplicate.set(0,duplicate.get(1));
        bad(()->analyze(rev,FULL,duplicate,exterior,Optional.of(root),289),"duplicate merged source");
        var incorrect=new ArrayList<>(exterior);incorrect.set(0,new Boundary(rev,new Column(cut-1,FULL.z0()),1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
        bad(()->analyze(rev,FULL,merged,incorrect,Optional.of(root),289),"internal cut inserted as external");
        var dd=new ArrayList<>(exterior);dd.set(0,dd.get(1));
        bad(()->analyze(rev,FULL,merged,dd,Optional.of(root),289),"duplicate exterior");
        var stale=mapping(GOLD,1);var marked=new ArrayList<>(merged);var h=merged.getFirst();
        marked.set(0,InitialSurfaceH0.generate(stale,stale.revision(),h.prior().column(),h.prior()));
        bad(()->analyze(rev,FULL,marked,exterior,Optional.of(root),289),"mixed candidate epoch");
        var oldBoundary=new ArrayList<>(exterior);var f=oldBoundary.getFirst();
        oldBoundary.set(0,new Boundary(stale.revision(),f.column(),1,f.face(),f.kind(),f.outsideBarrierY()));
        bad(()->analyze(rev,FULL,merged,oldBoundary,Optional.of(root),289),"mixed boundary epoch");
        var allStale=new ArrayList<InitialSurfaceH0.Sample>();
        for(var q:merged)allStale.add(InitialSurfaceH0.generate(stale,stale.revision(),q.prior().column(),q.prior()));
        bad(()->analyze(stale.revision(),FULL,allStale,outer(stale.revision(),FULL,BoundaryKind.OPEN_UNKNOWN,reverse),Optional.of(root),289),"stale root on same positions");
    }
    private static void margin(Path previous,ModelRoot root,boolean reverse)throws Exception{
        var positive=new Column(-9280,-6175);var thin=new Column(-9280,-6174);var above=new Column(-9280,-6173);
        var coords=Set.of(positive,thin,above);var m=mapping(OTHER,0);var rev=m.revision();var x=sample(m,coords,reverse);
        var old=new HashMap<Column,String[]>();
        try(var src=Files.newBufferedReader(previous)){
            String ln;var head=src.readLine().split("\t");var idx=new HashMap<String,Integer>();for(int i=0;i<head.length;i++)idx.put(head[i],i);
            while((ln=src.readLine())!=null){
                var q=ln.split("\t");
                if(!q[idx.get("seed")].equals("42"))continue;
                var c=new Column(Integer.parseInt(q[idx.get("x")]),Integer.parseInt(q[idx.get("z")]));
                if(coords.contains(c)){
                    ck(q[idx.get("profileVersion")].equals(rev.profile().version())&&q[idx.get("producerVersion")].equals(rev.producerVersion())&&q[idx.get("waterState")].equals("UNKNOWN"),"old real margin identity");
                    var t=new String[]{q[idx.get("macroY")],q[idx.get("h0Y")],q[idx.get("firstAirAboveSolidY")]};
                    var p=old.put(c,t);ck(p==null||Arrays.equals(p,t),"historic repeated same margin");
                }
            }
        }
        ck(old.keySet().equals(coords),"all three historic true margin points");
        for(var c:order(coords,false)){
            var q=x.get(c);var o=old.get(c);var y=q.bed().solidTopY().orElseThrow();var w=discretize(rev,c,q.bed(),q.water()).orElseThrow();
            bits(q.prior().macroY().orElseThrow(),Double.valueOf(o[0]),"historic real raw margin");
            bits(y,Double.valueOf(o[1]),"historic real margin H0");
            ck(w.firstAirAboveSolidY()==Integer.parseInt(o[2]),"historic real margin discrete");
            System.out.printf("MARGIN\t%d\t%d\t%s\t%s\t%d\tUNKNOWN_WATER\n",c.x(),c.z(),hx(q.prior().macroY().orElseThrow()),hx(y),w.firstAirAboveSolidY());
        }
        double a=x.get(positive).bed().solidTopY().orElseThrow(),b=x.get(thin).bed().solidTopY().orElseThrow(),c=x.get(above).bed().solidTopY().orElseThrow();
        double depth=63-Math.max(a,b);int whole=63-(int)Math.max(Math.ceil(a),Math.ceil(b));
        ck(a<62&&b>62&&b<63&&c>63&&depth>0&&whole==0,"real thin vs positive continuous but no whole opening");
        ck(positiveFace(rev,x.get(positive),x.get(thin)).isEmpty()&&positiveFace(rev,x.get(thin),x.get(above)).isEmpty(),"thin cannot transmit model marine potential");
        System.out.printf("MARGIN_FACE\t%d\t%d\t%d\t%d\t%s\t%d\tNO_POSITIVE_UNIT_FACE\n",positive.x(),positive.z(),thin.x(),thin.z(),hx(depth),whole);
        var g=new Grid(positive.x(),positive.z(),1,3,1);
        for(var kind:List.of(BoundaryKind.OPEN_UNKNOWN,BoundaryKind.DECLARED_CLOSED,BoundaryKind.DECLARED_OUTLET)){
            var r=analyze(rev,g,subset(x,coords,reverse),outer(rev,g,kind,reverse),Optional.empty(),3);
            ck(r.cells().get(0).state()==State.OPEN_UNKNOWN&&r.cells().get(1).state()==State.THIN_UNRESOLVED&&r.cells().get(2).state()==State.NOT_BELOW_DATUM,
                    "thin is not a closed wall or positive route even with exterior declarations");
            ck(r.cells().stream().allMatch(q->q.root().isEmpty()),"no false model root");
            emit("MARGIN_"+kind,0,3,r);
        }
        bad(()->analyze(rev,g,subset(x,coords,reverse),outer(rev,g,BoundaryKind.OPEN_UNKNOWN,reverse),Optional.of(root),3),"foreign world root");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||(!args[2].equals("forward")&&!args[2].equals("reverse")))throw new IllegalArgumentException("old root ledger, historic H0 ledger, forward|reverse");
        boolean reverse=args[2].equals("reverse");var m=mapping(GOLD,0);var rev=m.revision();
        var scope=new HashSet<>(wideColumns(ROOT));scope.addAll(patchColumns(ROOT));
        ck(scope.size()==337,"same registered true 337 native source columns");
        var a=sample(m,scope,reverse);var raw=new ArrayList<MacroHeight.Sample>();
        try(var owner=new TectonicContext(GOLD).openSession()){
            for(var c:order(geologyColumns(ROOT),reverse))raw.add(owner.rawMacro(c.point()));
        }
        ck(raw.size()==5,"same five original native anchors");
        var model=qualifyRoot(ROOT,rev,subset(a,wideColumns(ROOT),reverse),subset(a,patchColumns(ROOT),reverse),raw).root().orElseThrow();
        ck(model.revision().equals(rev)&&model.key().equals(ROOT)&&model.headY()==63,"same qualified actual root");
        var old=oldRoot(Path.of(args[0]));geometry(a,rev,old);
        var all=subset(a,columns(FULL),reverse);var outer=outer(rev,FULL,BoundaryKind.OPEN_UNKNOWN,reverse);
        var baseline=new HashMap<Integer,Result>();
        for(int budget:new int[]{1,128,289}){
            var result=analyze(rev,FULL,all,outer,Optional.of(model),budget);baseline.put(budget,result);
            ck(result.visited()==budget&&result.cells().stream().filter(c->c.state()==State.SEA_CONNECTED_POTENTIAL).count()==budget,
                    "independent visited budget / connected count");
            if(budget!=1)checkOld(result,old.result.get(budget));
            emit("BASE",0,budget,result);
        }
        for(int cut:new int[]{21760,21761})split(cut,m,a,model,old,baseline,reverse);
        // Declarations are caller assumptions and cannot mint a root.
        var closed=analyze(rev,FULL,all,outer(rev,FULL,BoundaryKind.DECLARED_CLOSED,reverse),Optional.empty(),289);
        stateAll(closed,State.ENCLOSED_UNDER_DECLARATIONS,Extent.DECLARED_CLOSED);
        var outlet=analyze(rev,FULL,all,outer(rev,FULL,BoundaryKind.DECLARED_OUTLET,reverse),Optional.empty(),289);
        stateAll(outlet,State.OPEN_UNKNOWN,Extent.OPEN_UNKNOWN);
        emit("NO_ROOT_DECLARED_CLOSED",0,289,closed);emit("NO_ROOT_DECLARED_OUTLET",0,289,outlet);
        bad(()->analyze(rev,new Grid(FULL.x0(),FULL.z0(),17,17,2),all,outer,Optional.of(model),289),"coarse grid not physical unit faces");
        bad(()->positiveFace(rev,a.get(new Column(21760,-9472)),a.get(new Column(21792,-9472))),"32-world-block coarse anchors are not a face");
        bad(()->analyze(rev,FULL,all,outer,Optional.of(model),0),"budget zero");
        bad(()->analyze(rev,FULL,all,outer,Optional.of(model),16385),"budget over domain limit");
        margin(Path.of(args[1]),model,reverse);
        System.out.printf("PASS_FINITE_MARINE_PARTITION_RISK\tchecks=%d\trejected=%d\t2_CUTS\t34_SHARED\t289_ACTUAL_PATCH\t3_ACTUAL_MARGIN\tNO_CROSS_DOMAIN_AUTHORITY\tACTUAL_WATER_UNKNOWN\n",checks,rejections);
    }
}
