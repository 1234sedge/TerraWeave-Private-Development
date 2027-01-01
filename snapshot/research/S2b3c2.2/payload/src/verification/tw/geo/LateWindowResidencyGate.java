package tw.geo;
import java.util.*;
import java.util.concurrent.*;
import java.lang.reflect.*;
import tw.core.WorldKey;
import static tw.geo.TectonicContext.Point;
import static tw.geo.PlateGeometry.*;
/** Observed retained logical station references, not full heap bytes. No
 * measurement of the separate phase benchmark inside this diagnostic. */
public final class LateWindowResidencyGate {
    static int checks;
    static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    static void run(long seed,double x0,double z0,boolean scatter){
        var k=new WorldKey("08-residency",seed,"overworld","fixed");Scratch w=new Scratch(seed);
        var random=new Random(820031);HotspotSource.Window prior=null;
        int query=0,construct=0,reuse=0,absent=0,known=0,peakStations=0,peakRefs=0,peakCenters=0,peakFine=0,peakMotion=0,peakCont=0;
        for(int i=0;i<256;i++){
            Point p=scatter?new Point(random.nextInt(60_000_001)-30_000_000,random.nextInt(60_000_001)-30_000_000):new Point(x0+(i%16-8)*8,z0+(i/16-8)*8);
            var s=LateCrust.sample(k,p,TectonicContext.modelCoordinate(p.worldX()),TectonicContext.modelCoordinate(p.worldZ()),w);
            query++;if(s.values().isPresent())known++;
            HotspotSource.Window a=w.hotspotWindow;
            if(a==null){absent++;continue;}
            if(a==prior)reuse++;else construct++;
            var unique=new HashSet<HotspotSource.Station>();unique.addAll(a.heads());unique.addAll(a.ice());unique.addAll(a.unknown());
            ck(unique.size()<=25&&a.unknown().isEmpty()&&a.seed()==seed,"resolved retained window bounded");
            int centers=0;for(var item:unique){ck(item.seed()==seed&&item.status()==HotspotSource.Status.RESOLVED,"station seed/status");centers+=item.chain().size();}
            int refs=a.heads().size()+a.ice().size();ck(refs<=50&&centers<=150,"retained references/centers bounded");
            ck(w.fine.size()<=1024&&w.motions.size()<=1024&&w.continent.size()<=1024,"existing bounded maps");
            peakStations=Math.max(peakStations,unique.size());peakRefs=Math.max(peakRefs,refs);peakCenters=Math.max(peakCenters,centers);
            peakFine=Math.max(peakFine,w.fine.size());peakMotion=Math.max(peakMotion,w.motions.size());peakCont=Math.max(peakCont,w.continent.size());prior=a;
        }
        ck(query==256&&known==256,"actual known diagnostic scope");
        System.out.printf(Locale.ROOT,"seed=%d workload=%s n=%d observedWindowChanges=%d sameWindowAtBoundary=%d noWindow=%d peakUniqueStations=%d peakListRefs=%d peakChainCenters=%d peakFine=%d peakMotion=%d peakContinental=%d%n",
            seed,scatter?"scatter":"active",query,construct,reuse,absent,peakStations,peakRefs,peakCenters,peakFine,peakMotion,peakCont);
    }
    public static void main(String[] args)throws Exception{
        for(long seed:new long[]{6542668978087074185L,42,-6139345139156314073L}){
            run(seed,seed==42?15360:seed<0?-16896:20480,seed==42?-9216:seed<0?-19968:-24576,false);run(seed,0,0,true);
        }
        var c=new TectonicContext(new WorldKey("08-owner",42,"overworld","fixed"));
        var s=c.openSession();var result=s.lateCrust(new Point(15360,-9216));
        var field=s.getClass().getDeclaredField("scratch");field.setAccessible(true);
        ck(((Scratch)field.get(s)).hotspotWindow!=null,"actual cached window before close");
        var pool=Executors.newSingleThreadExecutor();
        try{ck(pool.submit(()->{try{s.lateCrust(new Point(15360,-9216));return false;}catch(IllegalStateException e){return true;}}).get(10,TimeUnit.SECONDS),"foreign thread refused");}
        finally{pool.shutdownNow();ck(pool.awaitTermination(10,TimeUnit.SECONDS),"worker terminated");}
        ck(result.equals(s.lateCrust(new Point(15360,-9216))),"owner intact");
        s.close();ck(field.get(s)==null,"close releases full Scratch");
        try{s.lateCrust(new Point(15360,-9216));throw new AssertionError("closed accepted");}catch(IllegalStateException expected){checks++;}
        System.out.println("PASS late window owner/residency checks="+checks+"; counts do not measure full retained heap");
    }
}
