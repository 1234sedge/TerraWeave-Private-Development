package tw.geo;

import java.util.*;
import java.util.function.Supplier;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** One identical regression gate for the original and repaired A2c overlay.
 * Tests a specific package-private contract; it is not a world-corruption demo. */
public final class MacroOwnerActualGate {
    private static final long SEED=6542668978087074185L;
    private static final WorldKey OWNER=new WorldKey("A",SEED,"overworld","rules-a");
    private static final WorldKey EQUAL=new WorldKey("A",SEED,"overworld","rules-a");
    private static final WorldKey ID=new WorldKey("B",SEED,"overworld","rules-a");
    private static final WorldKey DIM=new WorldKey("A",SEED,"other","rules-a");
    private static final WorldKey RULE=new WorldKey("A",SEED,"overworld","rules-b");
    private static final WorldKey SEED_BAD=new WorldKey("A",SEED+1,"overworld","rules-a");
    private static int checks,violations,acceptedWarm;
    private static void ck(boolean condition,String description){
        if(!condition)throw new AssertionError(description);
        checks++;
    }
    private static void bit(OptionalDouble a,OptionalDouble b,String label){
        ck(a.isPresent()&&b.isPresent()&&Double.doubleToRawLongBits(a.getAsDouble())==Double.doubleToRawLongBits(b.getAsDouble()),label);
    }
    // Actual shared centre: model 512,512 in both 1024-lattice and planetary parent(1,1),corner0.
    private static OptionalDouble climate(WorldKey w,Scratch s){return MacroGrid4.climateNode(w,0,0,1024,s);}
    private static OptionalDouble planetary(WorldKey w,Scratch s){return MacroGrid4.planetaryNode(w,1,1,0,0,0,s);}
    private static OptionalDouble aligned(WorldKey w,Scratch s){return MacroGrid4.sample(w,new Point(256,256),512,512,s).heightY();}
    private static OptionalDouble fractional(WorldKey w,Scratch s){return MacroGrid4.sample(w,new Point(256.125,256.125),512.25,512.25,s).heightY();}
    private static OptionalDouble unaligned(WorldKey w,Scratch s){return MacroGrid4.sample(w,new Point(256.5,256.5),513,513,s).heightY();}

    private static final class State {
        final MacroGrid4.Memo memo;
        final int hits,misses,tileHits,tileMisses;
        final long[] keys,tileKeys;
        final long[] heights;
        final boolean[] valid;
        final byte[] tiles;
        final int fine,continent,motion;
        final long planBuilds,planHits;
        final VolcanicMemo v;
        final long earlyHits,earlyMisses,arcHits,arcMisses,guardHits,guardMisses;
        State(Scratch s){
            memo=s.macroGrid;
            hits=memo==null?0:memo.nodeHits;misses=memo==null?0:memo.nodeMisses;
            tileHits=memo==null?0:memo.tileHits;tileMisses=memo==null?0:memo.tileMisses;
            keys=memo==null?null:memo.keys.clone();tileKeys=memo==null?null:memo.tileKeys.clone();
            heights=memo==null?null:Arrays.stream(memo.heights).mapToLong(Double::doubleToRawLongBits).toArray();
            valid=memo==null?null:memo.valid.clone();tiles=memo==null?null:memo.tiles.clone();
            fine=s.fine.size();continent=s.continent.size();motion=s.motions.size();
            planBuilds=s.continentalPlanBuilds;planHits=s.continentalPlanHits;
            v=s.volcanicMemo;earlyHits=v==null?0:v.earlyHits;earlyMisses=v==null?0:v.earlyMisses;
            arcHits=v==null?0:v.arcHits;arcMisses=v==null?0:v.arcMisses;
            guardHits=v==null?0:v.guardedHits;guardMisses=v==null?0:v.guardedMisses;
        }
        boolean same(State b){
            return memo==b.memo&&hits==b.hits&&misses==b.misses&&tileHits==b.tileHits&&tileMisses==b.tileMisses
                &&Arrays.equals(keys,b.keys)&&Arrays.equals(tileKeys,b.tileKeys)&&Arrays.equals(heights,b.heights)
                &&Arrays.equals(valid,b.valid)&&Arrays.equals(tiles,b.tiles)
                &&fine==b.fine&&continent==b.continent&&motion==b.motion&&planBuilds==b.planBuilds&&planHits==b.planHits
                &&v==b.v&&earlyHits==b.earlyHits&&earlyMisses==b.earlyMisses&&arcHits==b.arcHits&&arcMisses==b.arcMisses
                &&guardHits==b.guardHits&&guardMisses==b.guardMisses;
        }
    }
    private static void rejected(String scenario,Scratch s,Supplier<OptionalDouble> action,boolean warm,OptionalDouble reference){
        var before=new State(s);
        boolean accepted=false;OptionalDouble value=OptionalDouble.empty();
        try{value=action.get();accepted=true;}catch(IllegalArgumentException expected){/* desired */}
        var after=new State(s);
        boolean unchanged=before.same(after);
        boolean sameValue=reference.isPresent()&&value.isPresent()
            &&Double.doubleToRawLongBits(reference.getAsDouble())==Double.doubleToRawLongBits(value.getAsDouble());
        System.out.printf(Locale.ROOT,"%s %s unchanged=%s nodeHitDelta=%d nodeMissDelta=%d tileHitDelta=%d tileMissDelta=%d sameWarmScalar=%s%n",
            scenario,accepted?"ACCEPTED":"REJECTED",unchanged,after.hits-before.hits,after.misses-before.misses,
            after.tileHits-before.tileHits,after.tileMisses-before.tileMisses,sameValue);
        if(accepted||!unchanged){violations++;if(accepted&&warm)acceptedWarm++;}
        else checks+=2;
    }
    public static void main(String[] args){
        var warm=new Scratch(SEED);
        var reference=climate(OWNER,warm);
        bit(reference,planetary(EQUAL,warm),"equal value WorldKey, shared centre");
        bit(reference,aligned(EQUAL,warm),"public grid shared centre");
        ck(warm.macroGrid.nodeHits==2,"established exact cache hits");
        var fract=fractional(OWNER,warm);
        var off=unaligned(OWNER,warm);
        ck(fract.isPresent()&&off.isPresent(),"real fractional/nonaligned control");
        // Verify no ownership mutation or memo/counter change upon wrong key.
        for(var other:List.of(ID,DIM,RULE,SEED_BAD)){
            String label=other.toString();
            bit(reference,climate(OWNER,warm),"owner remains valid before wrong-world");
            rejected(label+" climate-warm",warm,()->climate(other,warm),true,reference);
            rejected(label+" planetary-warm",warm,()->planetary(other,warm),true,reference);
            rejected(label+" grid-aligned-warm",warm,()->aligned(other,warm),true,reference);
            rejected(label+" grid-fractional-warm",warm,()->fractional(other,warm),true,fract);
            rejected(label+" grid-nonaligned-warm",warm,()->unaligned(other,warm),true,off);
            bit(reference,climate(OWNER,warm),"owner remains valid after wrong-world");
        }
        // Valid different world on fresh Scratch: keep seed-only geometry unchanged, not one global owner.
        for(var other:List.of(ID,DIM,RULE)){
            var cold=new Scratch(SEED);
            bit(reference,climate(other,cold),"same seed distinct cold world");
            bit(reference,planetary(other,cold),"same seed distinct warm owner");
            ck(cold.macroGrid!=warm.macroGrid,"no global memo");
        }
        // Fractional-only public path must bind owner without allocating the macro cache;
        // otherwise a subsequent typed climate request could claim the same Scratch.
        var rawOnly=new Scratch(SEED);
        bit(fract,fractional(OWNER,rawOnly),"fractional first");
        ck(rawOnly.macroGrid==null,"fractional-first keeps original lazy allocation");
        rejected("fractional-first then wrong-world climate",rawOnly,()->climate(RULE,rawOnly),false,OptionalDouble.empty());
        bit(reference,climate(OWNER,rawOnly),"fractional owner can enter climate");

        // No invalid cold request claims a Scratch (follow with a different valid world).
        var coldSeed=new Scratch(SEED);
        rejected("cold wrong seed",coldSeed,()->climate(SEED_BAD,coldSeed),false,OptionalDouble.empty());
        bit(reference,climate(ID,coldSeed),"invalid seed did not claim owner");
        var coldStride=new Scratch(SEED);
        rejected("cold invalid stride",coldStride,()->MacroGrid4.climateNode(OWNER,0,0,4,coldStride),false,OptionalDouble.empty());
        bit(reference,climate(DIM,coldStride),"invalid stride did not claim owner");
        var coldParent=new Scratch(SEED);
        rejected("cold invalid parent",coldParent,()->MacroGrid4.planetaryNode(OWNER,117188,0,0,0,0,coldParent),false,OptionalDouble.empty());
        bit(reference,climate(RULE,coldParent),"invalid parent did not claim owner");
        var coldSample=new Scratch(SEED);
        rejected("cold invalid point/model",coldSample,()->MacroGrid4.sample(OWNER,new Point(256,256),516,512,coldSample).heightY(),false,OptionalDouble.empty());
        bit(reference,climate(ID,coldSample),"invalid coordinates did not claim owner");

        var edge=new Scratch(SEED);
        var west=MacroGrid4.planetaryNode(OWNER,-117188,-117188,0,-2,-1,edge);
        ck(west.isPresent(),"actual exterior negative corner");
        rejected("negative exterior wrong-world warm",edge,()->MacroGrid4.planetaryNode(ID,-117188,-117188,0,-2,-1,edge),true,west);
        bit(west,MacroGrid4.planetaryNode(EQUAL,-117188,-117188,0,-2,-1,edge),"same owner exterior warm");
        System.out.printf(Locale.ROOT,"OWNER_GATE checks=%d violations=%d acceptedWarm=%d%n",checks,violations,acceptedWarm);
        if(violations!=0)throw new AssertionError("owner contract reproduced: "+violations+" violations");
    }
}
