package tw.geo;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.security.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Freeze actual independent original-JAR direct-helper oracles; no golden
 * substitution, selected signs or inferred raw values. */
public final class LateCrustGate {
    static int checks,rows,lipPositive,microPositive,icePositive,changed,both,suppressed,backHigh,ridgeHigh;
    static void ck(boolean x,String m){if(!x)throw new AssertionError(m);checks++;}
    static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" got="+Double.toHexString(a)+" old="+Double.toHexString(b));}
    static double d(String[] t,int i){return Double.parseDouble(t[i]);}
    static String digest(Path p)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));}
    record Expected(Point position,LateCrust.Sample sample){}
    static void row(String[] t,WorldKey k,Scratch w,Map<Long,List<Expected>> cases){
        ck(t.length==58,"old data schema");
        Point p=new Point(d(t,2),d(t,3));double x=TectonicContext.modelCoordinate(p.worldX()),z=TectonicContext.modelCoordinate(p.worldZ());
        var a=LateCrust.sample(k,p,x,z,w);ck(a.status()==LateCrust.Status.RESOLVED,"actual known late");
        ck(a.world().equals(k)&&a.position().equals(p)&&a.sourceStage().equals(LateCrust.STAGE),"lineage");
        var v=a.values().orElseThrow();var o=a.oceanSupport().orElseThrow();
        bit(a.pair().correctedCrustProxy().orElseThrow(),d(t,9),"early");
        if(a.pair().status()!=PairCrust.Status.NOT_APPLIED_SINGLE_PLATE)bit(a.pair().rawCorrectionProxy().orElseThrow(),d(t,20),"pair raw");
        bit(a.pair().background().values().orElseThrow().submergedMicroProxy(),d(t,11),"drift micro");
        bit(o.ridge(),d(t,12),"ridge");bit(o.trench(),d(t,13),"trench");bit(o.backArcW(),d(t,15),"backArc");
        bit(o.axisC(),d(t,17),"axisC");bit(o.axisS(),d(t,18),"axisS");bit(o.axisN(),d(t,19),"axisN");
        bit(v.oceanLipRawProxy(),d(t,31),"direct original LIP raw");
        bit(v.oceanLipWeight(),d(t,33),"direct original LIP weight");
        bit(v.ridgeCoupledLipWeight(),d(t,37),"direct original ridge-coupled plume weight");
        bit(v.passiveMicroRawProxy(),d(t,40),"direct original M2 raw");
        bit(v.passiveMicroShelfWeight(),d(t,43),"direct original M2 shelf");
        bit(v.passiveMicroSpineWeight(),d(t,48),"direct original M2 spine");
        bit(v.combinedRawProxy(),d(t,49),"direct original combined raw");
        bit(v.crustProxy(),d(t,10),"old full G6");
        if(v.oceanLipRawProxy()>0)lipPositive++;if(v.passiveMicroRawProxy()>0)microPositive++;
        if(v.ridgeCoupledLipWeight()>0)icePositive++;if(v.oceanLipRawProxy()>0&&v.passiveMicroRawProxy()>0)both++;
        if(d(t,9)!=d(t,10))changed++;if(t[0].equals("SUPPRESSED")){suppressed++;ck(v.passiveMicroRawProxy()==0,"old suppressed micro");}
        if(o.backArcW()>.12)backHigh++;if(o.ridge()>=24)ridgeHigh++;
        var old=PairCrust.sample(k,p,x,z,w);ck(old.equals(a.pair())&&old.hashCode()==a.pair().hashCode()&&Arrays.stream(old.getClass().getDeclaredFields()).noneMatch(f->f.getName().equals("oceanSupport")),"old public pair same absent lazy extension");
        ck(a.equals(LateCrust.sample(k,p,x,z,w)),"same owner repeated exact");
        cases.computeIfAbsent(k.seed(),q->new ArrayList<>()).add(new Expected(p,a));rows++;
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("usage native217.tsv nativeExtra27.tsv");
        var f1=Path.of(args[0]);var f2=Path.of(args[1]);
        ck(digest(f1).equals("3bd4b53812badfa6cdcb22b80677cfa6959e2acdd63e43716ab841292543cda5"),"frozen native217");
        ck(digest(f2).equals("f6217a3ad6db50a7ad962ae1d27e5134aa3538d18133fc66b7e2bac3f23aa7e3"),"frozen nativeExtra27");
        var cases=new LinkedHashMap<Long,List<Expected>>();var owners=new HashMap<Long,Scratch>();var worlds=new HashMap<Long,WorldKey>();
        for(Path f:new Path[]{f1,f2}){
            var lines=Files.readAllLines(f);ck(lines.size()==(f==f1?218:28),"fixed original point count");
            for(int i=1;i<lines.size();i++){
                String[] t=lines.get(i).split("\t",-1);long seed=Long.parseLong(t[1]);
                row(t,worlds.computeIfAbsent(seed,s->new WorldKey("08C-native",s,"overworld","reference")),owners.computeIfAbsent(seed,Scratch::new),cases);
            }
        }
        ck(rows==244&&cases.size()==3&&lipPositive==9&&microPositive==62&&both==0&&suppressed==104&&backHigh>=9&&ridgeHigh>=4,"actual rare controls");
        for(var entry:cases.entrySet()){
            long seed=entry.getKey();var list=entry.getValue();var context=new TectonicContext(worlds.get(seed));
            var reversed=new ArrayList<>(list);Collections.reverse(reversed);
            var points=reversed.stream().map(Expected::position).toList();var batch=context.lateCrustAll(points);
            for(int i=0;i<batch.size();i++)ck(batch.get(i).equals(reversed.get(i).sample),"reverse batch exact");
            try(var session=context.openSession()){
                for(var e:reversed){ck(session.lateCrust(e.position).equals(e.sample),"reverse session exact");ck(session.pairCrust(e.position).equals(e.sample.pair()),"mixed old pair exact");}
            }
        }
        // Synthetic numeric composition only: no natural both-positive
        // event claimed since fixed actual corpus found none.
        var combined=LateCrust.compose(.9,new OceanLip.Result(.25,.5,.1),new LateCrust.Micro(.125,.25,.1));
        bit(combined.combinedRawProxy(),.375,"synthetic both add not max");bit(combined.crustProxy(),1,"synthetic final clamp");
        var no=LateCrust.compose(0,OceanLip.Result.ZERO,LateCrust.Micro.ZERO);bit(no.crustProxy(),0,"zero source unchanged");
        // Actual stationary query window reuse, old-only lazy and synthetic
        // motion evidence negative, with known original geography.
        Scratch w=new Scratch(42);var k=worlds.get(42L);Point p=new Point(-18027,-13824);
        PairCrust.sample(k,p,TectonicContext.modelCoordinate(p.worldX()),TectonicContext.modelCoordinate(p.worldZ()),w);
        ck(w.hotspotWindow==null,"pair-only no hotspot window");
        var win=HotspotSource.window(w,0,0);ck(win==HotspotSource.window(w,0,0),"actual window reuse");
        ck(win.heads().size()<=25&&win.ice().size()<=25&&win.unknown().isEmpty(),"known bounded window");
        try{win.heads().clear();throw new AssertionError("window mutable");}catch(UnsupportedOperationException expected){checks++;}
        var other=HotspotSource.window(w,5,5);ck(other!=win&&w.hotspotWindow==other,"switch releases old owner ref");
        var returned=HotspotSource.window(w,0,0);ck(returned!=win&&returned.equals(win),"return exact rebuilt");
        // Inject required motion unknown at an actual nearby station. This
        // is a simulated missing source, NOT a naturally observed unknown.
        var fresh=new Scratch(42);HotspotSource.Station chosen=null;
        outer:for(int gz=-2;gz<=2;gz++)for(int gx=-2;gx<=2;gx++){
            var s=HotspotSource.station(fresh,gx,gz);
            if(s.status()==HotspotSource.Status.RESOLVED&&Math.hypot(s.x(),s.z())<10300){chosen=s;break outer;}
        }
        ck(chosen!=null,"actual nearby station for synthetic negative");
        var base=hardAt(fresh,chosen.x(),chosen.z()).winner().plate();
        fresh.motions.put(base,new PlateMotion.Record(base,false,false,Double.NaN,Double.NaN,Double.NaN));
        ck(OceanLip.evaluate(fresh,chosen.x(),chosen.z(),0,PairCrust.OceanSupport.ZERO).isEmpty(),"unknown relevant station must withhold");
        ck(fresh.hotspotWindow==null,"unknown window not retained");
        fresh.motions.remove(base);
        var recovered=OceanLip.evaluate(fresh,chosen.x(),chosen.z(),0,PairCrust.OceanSupport.ZERO);
        ck(recovered.isPresent()&&recovered.equals(OceanLip.evaluate(new Scratch(42),chosen.x(),chosen.z(),0,PairCrust.OceanSupport.ZERO)),"known recovery exact");
        // Actual session ownership and mixed worlds are checked without
        // inventing cross-thread use. Each concurrent task owns its scope.
        var pool=Executors.newFixedThreadPool(3);
        try{
            var result=new ArrayList<Future<Boolean>>();
            for(var e:cases.entrySet())result.add(pool.submit(()->{
                var context=new TectonicContext(worlds.get(e.getKey()));
                try(var session=context.openSession()){
                    for(var c:e.getValue())if(!session.lateCrust(c.position).equals(c.sample))return false;
                }return true;
            }));
            for(var f:result)ck(f.get(120,TimeUnit.SECONDS),"simultaneous owner exact");
        }finally{pool.shutdownNow();ck(pool.awaitTermination(10,TimeUnit.SECONDS),"worker termination");}
        System.out.printf(Locale.ROOT,"PASS late crust rows=%d checks=%d lipPositive=%d microPositive=%d icePositive=%d combinedChanged=%d both=%d suppressed=%d highBackArc=%d highRidge=%d%n",
                rows,checks,lipPositive,microPositive,icePositive,changed,both,suppressed,backHigh,ridgeHigh);
    }
}
