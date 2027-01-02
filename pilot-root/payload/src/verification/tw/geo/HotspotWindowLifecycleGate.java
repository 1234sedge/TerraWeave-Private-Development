package tw.geo;

import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.Scratch;

/** Fixed real mother cells and independent original origin fixture.
 * Existing native tests verify actual transport/head and missing-motion recovery.
 * This gate exercises normal cache lifecycle and actual four consumer entrypoints
 * with explicit scalar probe inputs; no fabricated station or shared state. */
public final class HotspotWindowLifecycleGate {
    private static int checks;
    private static void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void bit(double a,double b,String why){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),why);}
    private static String hex(double a){return Double.toHexString(a);}
    private static String hex(OptionalDouble a){return a.isPresent()?hex(a.getAsDouble()):"UNKNOWN";}
    private static String sha(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
    private record Mother(long seed,long gx,long gz){}
    private record Origin(long gx,long gz,double x,double z){}
    private static void immutable(List<?> l){
        try{l.clear();throw new AssertionError("mutable shared window");}
        catch(UnsupportedOperationException expected){checks++;}
    }
    private static String counts(Scratch w){
        var m=w.volcanicMemo;
        return w.fine.size()+","+w.motions.size()+","+w.continent.size()+","+w.continentalPlanBuilds+","+w.continentalPlanHits+"|"+
            (m==null?"none":m.earlyHits+","+m.earlyMisses+","+m.arcHits+","+m.arcMisses+","+m.guardedHits+","+m.guardedMisses+","+m.earlyEntries()+","+m.arcEntries()+","+m.guardedEntries());
    }
    private static void verifyWindow(Mother key,List<Origin> expected){
        var w=new Scratch(key.seed);
        var lean=HotspotSource.window(w,key.gx,key.gz);
        ck(lean.seed()==key.seed&&lean.gx()==key.gx&&lean.gz()==key.gz&&lean.reachableActive().isEmpty()&&lean.unknown().isEmpty(),"lean known data");
        ck(w.hotspotWindow==lean&&HotspotSource.window(w,key.gx,key.gz,false)==lean,"lean reused");
        immutable(lean.heads());immutable(lean.ice());immutable(lean.unknown());
        var full=HotspotSource.window(w,key.gx,key.gz,true);
        ck(full!=lean&&w.hotspotWindow==full,"legal one-slot upgrade");
        ck(full.heads().equals(lean.heads())&&full.ice().equals(lean.ice())&&full.unknown().equals(lean.unknown()),"upgrade preserves projections");
        ck(full.reachableActive().isPresent()&&full.reachableActive().orElseThrow().size()==expected.size(),"exact active size");
        var active=full.reachableActive().orElseThrow();
        var oracle=new Scratch(key.seed);
        for(int i=0;i<expected.size();i++){
            var e=expected.get(i);var a=active.get(i);
            ck(a.seed()==key.seed&&a.gx()==e.gx&&a.gz()==e.gz&&a.status()==HotspotSource.Status.RESOLVED,"row-major source identity");
            bit(a.x(),e.x,"native origin x");bit(a.z(),e.z,"native origin z");
            ck(a.equals(HotspotSource.station(oracle,e.gx,e.gz)),"independent actual station and chain");
        }
        immutable(active);immutable(full.heads());immutable(full.ice());immutable(full.unknown());
        ck(HotspotSource.window(w,key.gx,key.gz,false)==full&&HotspotSource.window(w,key.gx,key.gz)==full&&HotspotSource.window(w,key.gx,key.gz,true)==full,"full serves both modes");
        var other=new Scratch(key.seed);var own=HotspotSource.window(other,key.gx,key.gz,true);
        ck(own!=full&&own.equals(full)&&other.hotspotWindow==own,"same-seed owners independent");
        var neighbor=HotspotSource.window(w,key.gx+1,key.gz,true);
        ck(neighbor!=full&&w.hotspotWindow==neighbor&&other.hotspotWindow==own,"only own slot replaces");
        var back=HotspotSource.window(w,key.gx,key.gz,true);
        ck(back!=full&&back.equals(full)&&w.hotspotWindow==back,"A-B-A exact content/new object");
        System.out.println("WINDOW "+key.seed+" "+key.gx+" "+key.gz+" active="+active.size()+" heads="+full.heads().size()+" ridge="+full.ice().size()+" counters="+counts(w));
    }
    private static void consumers(long seed,double x,double z){
        var world=new WorldKey("V5-window-consumers",seed,"overworld","reference");
        var w=new Scratch(seed);
        var lip=OceanLip.evaluate(w,x,z,0.0,PairCrust.OceanSupport.ZERO).orElseThrow();
        var lean=w.hotspotWindow;
        ck(lean!=null&&lean.reachableActive().isEmpty(),"LIP normal lean first");
        var relief=VolcanicRelief.hotspots(world,w,x,z);var full=w.hotspotWindow;
        ck(full!=lean&&full.reachableActive().isPresent(),"visible consumer upgrades same slot");
        ck(full.heads().equals(lean.heads())&&full.ice().equals(lean.ice()),"consumer upgrade preserves old LIP projections");
        var thermal=HotspotThermal.evaluate(world,w,x,z,0.0);
        ck(w.hotspotWindow==full,"thermal reuses same window");
        var bound=VolcanoBounds.overlaps(world,w,x,x,z,z);
        ck(w.hotspotWindow==full,"bounds reuse same window");
        var core=VolcanicCore.correction(world,w,x,z,63.0);
        ck(w.hotspotWindow==full,"core reuses same window");
        ck(lip.equals(OceanLip.evaluate(w,x,z,0.0,PairCrust.OceanSupport.ZERO).orElseThrow())&&w.hotspotWindow==full,"LIP reuse after readers");
        String forward=counts(w);
        var reverse=new Scratch(seed);
        ck(VolcanicCore.correction(world,reverse,x,z,63.0).equals(core),"core cold exact");
        var revFull=reverse.hotspotWindow;ck(revFull!=null&&revFull.reachableActive().isPresent()&&revFull.equals(full)&&revFull!=full,"reverse owner full independent");
        ck(VolcanoBounds.overlaps(world,reverse,x,x,z,z).equals(bound)&&HotspotThermal.evaluate(world,reverse,x,z,0.0).equals(thermal)&&VolcanicRelief.hotspots(world,reverse,x,z).equals(relief),"reverse non-LIP values exact");
        ck(OceanLip.evaluate(reverse,x,z,0.0,PairCrust.OceanSupport.ZERO).orElseThrow().equals(lip)&&reverse.hotspotWindow==revFull,"reverse LIP reuses full");
        var skip=new Scratch(seed);ck(HotspotThermal.evaluate(world,skip,x,z,.35).equals(OptionalDouble.of(0.0))&&skip.hotspotWindow==null,"old thermal early zero/no window");
        var closed=new Scratch(seed);
        ck(OceanLip.evaluate(closed,x,z,1.0,PairCrust.OceanSupport.ZERO).orElseThrow().equals(OceanLip.Result.ZERO)&&closed.hotspotWindow==null,"old closed LIP no window");
        System.out.println("CONSUMERS "+seed+" "+hex(x)+" "+hex(z)+" lip="+lip+" thermal="+hex(thermal)+" relief="+hex(relief)+" aabb="+bound+" core="+hex(core)+" forward="+forward+" reverse="+counts(reverse));
    }
    public static void main(String[] args)throws Exception{
        var file=Path.of(args[0]);ck(sha(Files.readAllBytes(file)).equals("9b9495c7bd44f9e0de51bc6b48a7b4a8440c2e09aecdaba6b09d9220eb621998"),"static origin witness SHA");
        var mother=new LinkedHashMap<Mother,List<Origin>>();
        var totals=new LinkedHashMap<Mother,Integer>();
        int present=0,retained=0;
        for(String l:Files.readAllLines(file)){
            var t=l.split("\t");
            if(t[0].equals("ORIGIN")&&!t[1].equals("seed")){
                present++;
                var k=new Mother(Long.parseLong(t[1]),Long.parseLong(t[2]),Long.parseLong(t[3]));
                var a=mother.computeIfAbsent(k,ignored->new ArrayList<>());
                if(t[10].equals("1")){a.add(new Origin(Long.parseLong(t[4]),Long.parseLong(t[5]),Double.parseDouble(t[6]),Double.parseDouble(t[7])));retained++;}
            }else if(t[0].equals("WINDOW")){
                var k=new Mother(Long.parseLong(t[1]),Long.parseLong(t[2]),Long.parseLong(t[3]));
                totals.put(k,Integer.parseInt(t[4]));
                mother.computeIfAbsent(k,ignored->new ArrayList<>());
            }
        }
        ck(mother.size()==45&&totals.size()==45&&present==446&&retained==137,"independent source counts");
        for(var e:mother.entrySet()){ck(e.getValue().size()==totals.get(e.getKey()),"independent static retained list");verifyWindow(e.getKey(),e.getValue());}
        // Normal actual origin/chain calculations for three sites selected
        // before implementation: known LIP region, real young island/land cone.
        consumers(42,30720,-18432);
        consumers(6542668978087074185L,-0x1.eabaafda648f3p+14,-0x1.cafb59004a91ep+14);
        consumers(42,-0x1.ac964c2402980p+13,-0x1.ef3fab68a81bep+14);
        // Find naturally empty lean projections using the same fixed actual
        // source region. This is not a fabricated missing-motion state.
        var empty=new Scratch(42);int found=0;
        for(int z=-5;z<=5&&found==0;z++)for(int x=-5;x<=5&&found==0;x++){
            var a=HotspotSource.window(empty,x,z,false);
            if(a.heads().isEmpty()&&a.ice().isEmpty()&&a.unknown().isEmpty()){
                ck(a.reachableActive().isEmpty()&&empty.hotspotWindow==a&&HotspotSource.window(empty,x,z)==a,"empty lean correct retention");
                var b=HotspotSource.window(empty,x,z,true);ck(b!=a&&b.heads().isEmpty()&&b.ice().isEmpty()&&b.unknown().isEmpty()&&b.reachableActive().isPresent(),"empty projection full upgrade");
                System.out.println("EMPTY_PROJECTIONS 42 "+x+" "+z+" active="+b.reachableActive().orElseThrow().size()+" counters="+counts(empty));found++;
            }
        }
        ck(found==1,"real empty projection witness");
        // Separate genuinely empty full window (as opposed to a lean window
        // with no LIP projections but reachable source stations).
        var noActive=new Scratch(42);int completeEmpty=0;
        for(int z=-10;z<=10&&completeEmpty==0;z++)for(int x=-10;x<=10&&completeEmpty==0;x++){
            var full=HotspotSource.window(noActive,x,z,true);
            if(full.reachableActive().orElseThrow().isEmpty()&&full.unknown().isEmpty()){
                ck(full.heads().isEmpty()&&full.ice().isEmpty(),"no active means no projections");
                ck(noActive.hotspotWindow==full&&HotspotSource.window(noActive,x,z)==full&&HotspotSource.window(noActive,x,z,true)==full,"actual fully empty known window retained");
                var fresh=new Scratch(42);var lean=HotspotSource.window(fresh,x,z);
                ck(lean.reachableActive().isEmpty()&&lean.heads().isEmpty()&&lean.ice().isEmpty(),"actual empty lean");
                var upgrade=HotspotSource.window(fresh,x,z,true);
                ck(upgrade!=lean&&upgrade!=full&&upgrade.equals(full)&&fresh.hotspotWindow==upgrade,"empty full upgrade distinct and exact");
                System.out.println("EMPTY_FULL 42 "+x+" "+z+" active=0 counters="+counts(noActive));completeEmpty++;
            }
        }
        ck(completeEmpty==1,"real fully empty source-window witness");
        System.out.println("HOTSPOT_WINDOW_LIFECYCLE_PASS mothers=45 originSlots=1125 present=446 retained=137 consumers=3 empty=1 fullEmpty=1 checks="+checks);
    }
}
