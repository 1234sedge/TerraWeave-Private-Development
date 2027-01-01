package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import tw.hydro.SurfaceDrainage.Grid;
import tw.hydro.SurfaceDrainage.Face;
import tw.hydro.SurfaceDrainage.Boundary;
import tw.hydro.SurfaceDrainage.BoundaryKind;

/** Exact original geographical evidence; independent native-datum translation
 * experiment. No manual construction of actual H0 or raw geology witnesses. */
public final class MarineDatumTranslationGate {
    private static final WorldKey GOLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final WorldKey OTHER=new WorldKey("09-public-macro-map",42L,"overworld","reference");
    private static final RootKey GOLD_ROOT=new RootKey(GOLD,42,-19),OTHER_ROOT=new RootKey(OTHER,-18,-13);
    // Independent regression oracle: historical native source plane is 63.
    // Whole-profile translations deliberately include the two reported failures.
    private static final int[] SHIFTS={0,-103,-104,-128,128};
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static int checks,rejected;
    private static void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void bit(double a,double b,String why){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),why);}
    private static void near(double a,double b,String why){ck(Math.abs(a-b)<=2*Math.max(Math.ulp(a),Math.ulp(b)),why+" "+a+" vs "+b);}
    private static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException ex){checks++;rejected++;return;}throw new AssertionError("unexpectedly legal input");}
    private static String hx(double v){return Double.toHexString(v);}
    private static List<Column> sorted(Collection<Column> in,boolean reverse){
        var c=new ArrayList<>(in);c.sort(ORDER);if(reverse)Collections.reverse(c);return c;
    }
    private static InitialSurfaceH0.Mapping mapping(WorldKey w,int s){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(w,"datum-translation-experiment-v1:"+s,-64+s,320+s,63+s),0,160,64,304+s);
    }
    private record Native(Map<Column,MacroGrid4.Sample> priors,List<MacroHeight.Sample> raw){}
    private static Native fresh(RootKey k,boolean reverse){
        var cols=new HashSet<>(wideColumns(k));cols.addAll(patchColumns(k));
        ck(cols.size()==337&&geologyColumns(k).size()==5,"exact native breadth");
        var order=sorted(cols,reverse);var result=samplePriors(mapping(k.world(),0).revision().profile(),order);
        var priors=new HashMap<Column,MacroGrid4.Sample>();var geos=new ArrayList<MacroHeight.Sample>();
        for(int i=0;i<order.size();i++){
            var p=result.get(i);
            ck(p.column().equals(order.get(i))&&p.macroY().isPresent()&&p.source().world().equals(k.world()),"authentic prior position");
            ck(priors.put(p.column(),p.source())==null,"one native source");
        }
        try(var q=new TectonicContext(k.world()).openSession()){
            for(var c:sorted(geologyColumns(k),reverse))geos.add(q.rawMacro(c.point()));
        }
        for(var raw:geos){
            var c=new Column((int)raw.position().worldX(),(int)raw.position().worldZ());
            ck(raw.world().equals(k.world())&&raw.status()==MacroHeight.Status.RESOLVED&&priors.get(c).mode()==MacroGrid4.Mode.ALIGNED_EXACT,"actual raw aligned source");
            bit(raw.values().orElseThrow().macroY(),priors.get(c).heightY().orElseThrow(),"raw/prior native bits");
        }
        return new Native(Map.copyOf(priors),List.copyOf(geos));
    }
    private static Map<Column,InitialSurfaceH0.Sample> remap(Native n,InitialSurfaceH0.Mapping m,boolean reverse){
        var result=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(var c:sorted(n.priors.keySet(),reverse)){
            var prior=new MacroPrior(m.revision().profile(),c,n.priors.get(c));
            var h=InitialSurfaceH0.generate(m,m.revision(),c,prior);
            ck(h.prior().source()==n.priors.get(c)&&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"unaltered authentic prior; no water");
            result.put(c,h);
        }
        return Map.copyOf(result);
    }
    private static List<InitialSurfaceH0.Sample> subset(Map<Column,InitialSurfaceH0.Sample> map,Collection<Column> coords,boolean reverse){
        return sorted(coords,reverse).stream().map(map::get).toList();
    }
    private static Assessment qualify(RootKey k,Native n,InitialSurfaceH0.Mapping m,Map<Column,InitialSurfaceH0.Sample> x,boolean reverse){
        return qualifyRoot(k,m.revision(),subset(x,wideColumns(k),reverse),subset(x,patchColumns(k),reverse),n.raw);
    }
    private static Grid patchGrid(RootKey k){return new Grid(k.column().x()-8,k.column().z()-8,17,17,1);}
    private static List<Boundary> outer(CandidateRevision r,Grid g,boolean reverse){
        var b=new ArrayList<Boundary>();
        for(int i=0;i<g.size();i++){
            int x=i%g.width(),z=i/g.width();
            for(var f:Face.values()){
                boolean edge=switch(f){case NORTH->z==0;case EAST->x==g.width()-1;case SOUTH->z==g.height()-1;case WEST->x==0;};
                if(edge)b.add(new Boundary(r,g.column(i),1,f,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            }
        }
        ck(b.size()==g.boundaryFaces(),"explicit open boundary");
        if(reverse)Collections.reverse(b);return b;
    }
    private static Map<Column,Cell> cells(Result r){
        var map=new HashMap<Column,Cell>();for(var c:r.cells())ck(map.put(c.column(),c)==null,"unique output");return Map.copyOf(map);
    }
    private static void paths(int shift,Grid grid,Result r,Optional<Result> baseline,int budget){
        var by=cells(r);var old=baseline.map(MarineDatumTranslationGate::cells);
        ck(r.visited()==Math.min(budget,289)&&r.cells().size()==289,"actual traversal extent budget");
        int known=0;
        for(int i=0;i<grid.size();i++){
            var c=by.get(grid.column(i));
            if(c.state()==State.SEA_CONNECTED_POTENTIAL)known++;
            if(old.isPresent()){
                var b=old.orElseThrow().get(c.column());
                ck(c.state()==b.state()&&c.extent()==b.extent()&&c.root().equals(b.root())&&c.towardRoot().equals(b.towardRoot())&&
                     c.predecessorFaceWholeDepth().equals(b.predecessorFaceWholeDepth()),"translated discrete path exactly invariant");
                ck(c.predecessorFaceContinuousDepth().isPresent()==b.predecessorFaceContinuousDepth().isPresent(),"translated continuous face presence");
                if(c.predecessorFaceContinuousDepth().isPresent())near(c.predecessorFaceContinuousDepth().orElseThrow(),b.predecessorFaceContinuousDepth().orElseThrow(),"translated continuous predecessor face");
            }
            if(c.state()==State.SEA_CONNECTED_POTENTIAL)
                ck(c.extent()==(budget==289?Extent.OPEN_UNKNOWN:Extent.OPEN_UNKNOWN_BUDGET)&&c.root().orElseThrow().equals(GOLD_ROOT),"same model root, extent open");
            else ck(c.state()==State.OPEN_UNKNOWN_BUDGET&&c.root().isEmpty()&&c.towardRoot().isEmpty(),"unknown cannot receive model root");
            System.out.printf("PATH\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",shift,budget,c.column().x(),c.column().z(),c.state(),c.extent(),
                c.towardRoot().map(p->p.x()+":"+p.z()).orElse("NA"),c.predecessorFaceContinuousDepth().isPresent()?hx(c.predecessorFaceContinuousDepth().orElseThrow()):"NA",
                c.predecessorFaceWholeDepth().isPresent()?Integer.toString(c.predecessorFaceWholeDepth().orElseThrow()):"NA");
        }
        ck(known==budget,"actual proven local reach");
    }
    private static void negativeMargin(Native n,boolean reverse){
        // A real alternative datum without below-sea solid range remains
        // unrepresentable. A canonical base datum fix cannot create a bed.
        var m=new InitialSurfaceH0.Mapping(new VerticalProfile(GOLD,"datum-no-subsea",63,320,63),0,160,64,304);
        var x=remap(n,m,reverse);ck(qualify(GOLD_ROOT,n,m,x,reverse).status()==RootStatus.UNRESOLVED_GEOMETRY,"no subsea candidate root");
        var g=patchGrid(GOLD_ROOT);var r=analyze(m.revision(),g,subset(x,patchColumns(GOLD_ROOT),reverse),outer(m.revision(),g,reverse),Optional.empty(),289);
        ck(r.cells().stream().allMatch(c->c.state()==State.UNKNOWN_BED),"no invented bed from unknown depth");
        var c=new Column(-9280,-6174);var bank=new Column(-9266,-6168);var nei=new Column(c.x(),c.z()+1);
        var orig=samplePriors(mapping(OTHER,0).revision().profile(),List.of(c,nei,bank));
        var src=new HashMap<Column,MacroGrid4.Sample>();for(var p:orig)src.put(p.column(),p.source());
        for(int s:SHIFTS){
            var map=mapping(OTHER,s);var v=remap(new Native(Map.copyOf(src),List.of()),map,reverse);var rev=map.revision();
            ck(positiveFace(rev,v.get(c),v.get(nei)).isEmpty(),"thin real opening remains not whole-positive");
            for(var p:List.of(c,bank)){
                var a=new Grid(p.x(),p.z(),1,1,1);
                var state=analyze(rev,a,List.of(v.get(p)),outer(rev,a,reverse),Optional.empty(),1).cells().getFirst().state();
                ck(state==(p.equals(c)?State.THIN_UNRESOLVED:State.NOT_BELOW_DATUM),"actual margin invariant");
                System.out.printf("MARGIN\t%d\t%d\t%d\t%s%n",s,p.x(),p.z(),state);
            }
        }
        bad(()->new VerticalProfile(GOLD,"invalid",-64,320,321));
        bad(()->new VerticalProfile(GOLD,"invalid",320,-64,63));
        System.out.println("NO_SUBSEA\tUNRESOLVED_GEOMETRY\t289\tUNKNOWN_BED");
    }
    private static void sourceThreshold(){
        // Independent formula thresholds; never fabricate a MacroHeight.Sample.
        bit(IsostaticBase.NATIVE_SEA_DATUM_Y,63.0,"native producer reference");
        bit(InitialSurfaceH0.MACRO_SEA_ANCHOR_Y,63.0,"public H0 compatibility reference");
        bit(BudgetA2Consumer.RESEARCH_SEA_REFERENCE_Y,63.0,"original macro support reference");
        ck(IsostaticBase.belowNativeSea(Math.nextDown(63.0)),"native nextDown is below sea");
        ck(!IsostaticBase.belowNativeSea(63.0),"native exact reference is not below sea");
        ck(!IsostaticBase.belowNativeSea(Math.nextUp(63.0)),"native nextUp not below sea");
        ck(!IsostaticBase.belowNativeSea(64.0),"a higher target sea cannot make source base64 below native63");
        System.out.println("SOURCE_DATUM_THRESHOLD\t63\tNEXT_DOWN_TRUE\tEXACT_FALSE\tNEXT_UP_FALSE\tSOURCE64_FALSE");
    }
    private static void splitScope(InitialSurfaceH0.Mapping map,Map<Column,InitialSurfaceH0.Sample> h,ModelRoot root,boolean reverse){
        // A geometric witness for 17 actual shared unit faces, not a new
        // cross-region receipt. The split lacking a root stays OPEN_UNKNOWN.
        var rev=map.revision();var c=GOLD_ROOT.column();
        var left=new Grid(c.x()-8,c.z()-8,9,17,1);var right=new Grid(c.x()+1,c.z()-8,8,17,1);
        var leftCols=new ArrayList<Column>();var rightCols=new ArrayList<Column>();
        for(int i=0;i<left.size();i++)leftCols.add(left.column(i));
        for(int i=0;i<right.size();i++)rightCols.add(right.column(i));
        var lb=outer(rev,left,reverse);var rb=outer(rev,right,reverse);var ls=subset(h,leftCols,reverse);var rs=subset(h,rightCols,reverse);
        var l=analyze(rev,left,ls,lb,Optional.of(root),left.size());
        var r=analyze(rev,right,rs,rb,Optional.empty(),right.size());
        ck(l.cells().stream().allMatch(x->x.state()==State.SEA_CONNECTED_POTENTIAL&&x.extent()==Extent.OPEN_UNKNOWN),"root-containing actual subdomain");
        ck(r.cells().stream().allMatch(x->x.state()==State.OPEN_UNKNOWN&&x.root().isEmpty()),"unsettled cross-domain reach remains unknown");
        ck(l.visited()==153&&r.visited()==136,"all actual beds covered by split");
        for(int z=-8;z<=8;z++){
            var a=new Column(c.x(),c.z()+z);var b=new Column(c.x()+1,c.z()+z);
            var f=positiveFace(rev,h.get(a),h.get(b)).orElseThrow();
            ck(f.widthWorldBlocks()==1&&f.wholeDepth()>0&&f.continuousDepth()>0,"actual cross-partition geometry");
        }
        bad(()->analyze(rev,right,rs,rb,Optional.of(root),right.size()));
        System.out.println("SPLIT_SCOPE\t153\t136\t17_POSITIVE_FACES\tLEFT_MODEL_CONNECTED\tRIGHT_OPEN_UNKNOWN\tNO_CROSS_DOMAIN_AUTHORITY");
    }
    public static void main(String[] args){
        if(args.length!=2||(!args[0].equals("old")&&!args[0].equals("fixed"))||(!args[1].equals("forward")&&!args[1].equals("reverse")))throw new IllegalArgumentException("old|fixed forward|reverse");
        boolean legacy=args[0].equals("old"),reverse=args[1].equals("reverse");
        Native n=fresh(GOLD_ROOT,reverse),other=fresh(OTHER_ROOT,reverse);
        var m0=mapping(GOLD,0);var h0=remap(n,m0,reverse);
        for(var c:sorted(geologyColumns(GOLD_ROOT),false)){
            var raw=n.raw.stream().filter(q->q.position().equals(c.point())).findFirst().orElseThrow();
            double base=raw.geometry().sediment().base().values().orElseThrow().preSedimentBaseY();
            ck(base<63,"native raw is physically below its own reference");
            System.out.printf("NATIVE_GEO\t%d\t%d\t%s\t63%n",c.x(),c.z(),hx(base));
        }
        var g=patchGrid(GOLD_ROOT);var baseRoot=qualify(GOLD_ROOT,n,m0,h0,reverse).root().orElseThrow();
        var baseFull=analyze(m0.revision(),g,subset(h0,patchColumns(GOLD_ROOT),reverse),outer(m0.revision(),g,reverse),Optional.of(baseRoot),289);
        var baseLimited=analyze(m0.revision(),g,subset(h0,patchColumns(GOLD_ROOT),reverse),outer(m0.revision(),g,reverse),Optional.of(baseRoot),128);
        for(int shift:SHIFTS){
            var m=mapping(GOLD,shift);var h=remap(n,m,reverse);var rev=m.revision();
            var a=qualify(GOLD_ROOT,n,m,h,reverse);
            double min=Double.POSITIVE_INFINITY;
            int resolved=0,faces=0;
            for(var c:sorted(h.keySet(),false)){
                var q=h.get(c);var o=h0.get(c);
                ck(q.status()==InitialSurfaceH0.Status.RESOLVED_H0,"all authentic shifted source points remain resolved");resolved++;
                bit(q.prior().macroY().orElseThrow(),o.prior().macroY().orElseThrow(),"native datum remains unchanged");
                double d=rev.profile().seaSurfaceY()-q.bed().solidTopY().orElseThrow();
                near(d,63-o.bed().solidTopY().orElseThrow(),"relative real continuous depth remains");
                int whole=discretize(rev,c,q.bed(),q.water()).orElseThrow().firstAirAboveSolidY()-shift;
                ck(whole==discretize(m0.revision(),c,o.bed(),o.water()).orElseThrow().firstAirAboveSolidY(),"actual whole bed exact translation");
                if(wideColumns(GOLD_ROOT).contains(c))min=Math.min(min,d);
                System.out.printf("BED\t%d\t%d\t%d\t%s\t%s\t%d\tUNKNOWN_WATER%n",shift,c.x(),c.z(),hx(q.prior().macroY().orElseThrow()),hx(d),whole);
            }
            for(var c:sorted(patchColumns(GOLD_ROOT),false))for(var d:List.of(new Column(c.x()+1,c.z()),new Column(c.x(),c.z()+1))){
                if(!patchColumns(GOLD_ROOT).contains(d))continue;
                var f=positiveFace(rev,h.get(c),h.get(d)).orElseThrow();var b=positiveFace(m0.revision(),h0.get(c),h0.get(d)).orElseThrow();
                ck(f.wholeDepth()==b.wholeDepth(),"whole positive face invariant");near(f.continuousDepth(),b.continuousDepth(),"native sea-relative face invariant");faces++;
            }
            ck(resolved==337&&faces==544,"complete real bed/face coverage");near(min,baseRoot.minWideDepth(),"true unchanged wide minimum depth");
            var expected=legacy&&(shift==-104||shift==-128)?RootStatus.CORE_NOT_ESTABLISHED:RootStatus.QUALIFIED_MODEL_ROOT;
            ck(a.status()==expected&&a.root().isPresent()==(expected==RootStatus.QUALIFIED_MODEL_ROOT),"exact reported legacy or fixed outcome shift="+shift);
            var om=mapping(OTHER,shift);var oh=remap(other,om,reverse);
            ck(qualify(OTHER_ROOT,other,om,oh,reverse).status()==RootStatus.CORE_NOT_ESTABLISHED,"independent actual low noncore remains negative");
            System.out.printf("SHIFT\t%d\t%d\t%d\t%d\t%s\t%s\tOTHER_NONCORE%n",shift,rev.profile().seaSurfaceY(),resolved,faces,hx(min),a.status());
            if(a.root().isPresent()){
                var root=a.root().orElseThrow();
                ck(root.key().equals(baseRoot.key())&&root.revision().equals(rev)&&root.headY()==63+shift&&root.minWholeFaceDepth()==baseRoot.minWholeFaceDepth(),"root lineage and candidate plane");
                near(root.minWideDepth(),baseRoot.minWideDepth(),"root broad depth invariant");near(root.minFaceDepth(),baseRoot.minFaceDepth(),"root face-depth invariant");
                if(shift!=0)bad(()->analyze(rev,g,subset(h,patchColumns(GOLD_ROOT),reverse),outer(rev,g,reverse),Optional.of(baseRoot),289));
                for(int budget:new int[]{289,128}){
                    var result=analyze(rev,g,subset(h,patchColumns(GOLD_ROOT),reverse),outer(rev,g,reverse),Optional.of(root),budget);
                    paths(shift,g,result,Optional.of(budget==289?baseFull:baseLimited),budget);
                }
            }
        }
        negativeMargin(n,reverse);
        if(!legacy){sourceThreshold();splitScope(m0,h0,baseRoot,reverse);}
        System.out.printf("PASS_NATIVE_DATUM_TRANSLATION\t%s\tchecks=%d\trejected=%d\t5\t337\t544\tNO_ACTUAL_WATER%n",args[0],checks,rejected);
    }
}
