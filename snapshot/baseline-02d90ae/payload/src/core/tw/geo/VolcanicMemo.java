package tw.geo;

import java.util.Optional;
import java.util.OptionalDouble;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;

/** One owner-confined bounded volcanic source memo. Shared early and arc
 * center evaluation uses one lazy nested Scratch, distinct guarded center
 * geometry another. No arbitrary final query Y. Unknown never retained.
 * Fixed capacities preserve source-specific locality without storing
 * arbitrary query outputs. */
final class VolcanicMemo {
    static final int EARLY_CAP=8, ARC_CAP=8, GUARDED_CAP=4;
    final WorldKey world;
    private Scratch earlyWork,guardedWork;
    private final Slots<PairCrust.CenterEarly> early=new Slots<>(EARLY_CAP);
    private final Slots<VolcanicSources.ArcStation> arc=new Slots<>(ARC_CAP);
    private final Slots<Double> guarded=new Slots<>(GUARDED_CAP);
    long earlyHits,earlyMisses,arcHits,arcMisses,guardedHits,guardedMisses;
    private VolcanicMemo(WorldKey world){this.world=world;}
    private static VolcanicMemo owner(WorldKey world,Scratch w){
        if(world.seed()!=w.seed)throw new IllegalArgumentException("volcanic source wrong owner seed");
        if(w.volcanicMemo==null||!w.volcanicMemo.world.equals(world))w.volcanicMemo=new VolcanicMemo(world);
        return w.volcanicMemo;
    }
    private Scratch earlyWork(){if(earlyWork==null)earlyWork=new Scratch(world.seed());return earlyWork;}
    private Scratch guardedWork(){if(guardedWork==null)guardedWork=new Scratch(world.seed());return guardedWork;}
    static Optional<PairCrust.CenterEarly> early(WorldKey world,Scratch w,double x,double z){
        PairCrust.requireInternalModel(world,x,z,w);var m=owner(world,w);
        long a=Double.doubleToRawLongBits(x),b=Double.doubleToRawLongBits(z);
        var cached=m.early.get(a,b);if(cached!=null){m.earlyHits++;return Optional.of(cached);}
        m.earlyMisses++;var v=PairCrust.earlyAtModel(world,x,z,m.earlyWork());
        if(v.isPresent())m.early.put(a,b,v.orElseThrow());
        return v;
    }
    static Optional<VolcanicSources.CenterGeo> geo(WorldKey world,Scratch w,double x,double z){
        return early(world,w,x,z).map(e->VolcanicSources.centerGeo(world,e));
    }
    static VolcanicSources.ArcStation arc(WorldKey world,Scratch w,long gx,long gz){
        VolcanicSources.checkedArcKey(world,gx,gz,w);
        var m=owner(world,w);
        var cached=m.arc.get(gx,gz);if(cached!=null){m.arcHits++;return cached;}
        m.arcMisses++;var v=VolcanicSources.arcStation(world,gx,gz,m.earlyWork());
        if(v.status()!=VolcanicSources.Status.UNRESOLVED)m.arc.put(gx,gz,v);
        return v;
    }
    static OptionalDouble guarded(WorldKey world,Scratch w,double x,double z){
        PairCrust.requireInternalModel(world,x,z,w);var m=owner(world,w);
        long a=Double.doubleToRawLongBits(x),b=Double.doubleToRawLongBits(z);
        var cached=m.guarded.get(a,b);if(cached!=null){m.guardedHits++;return OptionalDouble.of(cached);}
        m.guardedMisses++;var v=NonVolcanicMacro.guardedCenterModel(world,x,z,m.guardedWork());
        if(v.isPresent())m.guarded.put(a,b,v.getAsDouble());return v;
    }
    int earlyEntries(){return early.n;}
    int arcEntries(){return arc.n;}
    int guardedEntries(){return guarded.n;}
    /** Tiny fixed exact-key LRU, no map, hash collisions or eviction ghosts. */
    private static final class Slots<T>{
        final long[] a,b;final Object[] values;int n;
        Slots(int capacity){a=new long[capacity];b=new long[capacity];values=new Object[capacity];}
        @SuppressWarnings("unchecked") T get(long x,long z){
            for(int i=0;i<n;i++)if(a[i]==x&&b[i]==z){
                T v=(T)values[i];if(i>0){System.arraycopy(a,0,a,1,i);System.arraycopy(b,0,b,1,i);System.arraycopy(values,0,values,1,i);a[0]=x;b[0]=z;values[0]=v;}return v;
            }return null;
        }
        void put(long x,long z,T v){
            if(get(x,z)!=null){values[0]=v;return;}
            int move=Math.min(n,values.length-1);
            System.arraycopy(a,0,a,1,move);System.arraycopy(b,0,b,1,move);System.arraycopy(values,0,values,1,move);
            a[0]=x;b[0]=z;values[0]=v;if(n<values.length)n++;
        }
    }
}
