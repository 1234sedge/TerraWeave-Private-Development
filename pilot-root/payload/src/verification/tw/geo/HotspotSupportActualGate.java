package tw.geo;

import tw.core.WorldKey;
import static tw.geo.PlateGeometry.Scratch;
import static tw.geo.TectonicContext.Point;
import java.nio.file.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Runs unchanged on V3 and V4. Actual native source fixture plus finite real
 * public model queries. The full log, including memo counts, is locked from V3. */
public final class HotspotSupportActualGate {
    private static final long GOLD=6542668978087074185L;
    private static int checks;
    private static void ck(boolean ok,String what){if(!ok)throw new AssertionError(what);checks++;}
    private static String sha(byte[] data)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));}
    private static String d(double value){return Double.toHexString(value);}
    private static String d(OptionalDouble value){return value.isPresent()?d(value.getAsDouble()):"UNKNOWN";}
    private static WorldKey key(long seed){return new WorldKey("V4-real-hotspot-support",seed,"overworld","reference");}
    private static String counts(Scratch w){
        var m=w.volcanicMemo;var g=w.macroGrid;
        return (m==null?"none":m.earlyHits+","+m.earlyMisses+","+m.arcHits+","+m.arcMisses+","+m.guardedHits+","+m.guardedMisses+","+m.earlyEntries()+","+m.arcEntries()+","+m.guardedEntries())
            +"|"+(g==null?"none":g.nodeHits+","+g.nodeMisses+","+g.tileHits+","+g.tileMisses)
            +"|"+w.continentalPlanBuilds+","+w.continentalPlanHits;
    }
    private record Query(String label,long seed,double x,double z){}
    private static String observe(Query q,Scratch w){
        var k=key(q.seed);double x=q.x,z=q.z;
        var p=new Point(x*.5,z*.5);
        double tx=Math.floor(x/64)*64,tz=Math.floor(z/64)*64;
        var box=VolcanoBounds.overlaps(k,w,x,x,z,z);
        var tile=VolcanoBounds.overlaps(k,w,tx,tx+64,tz,tz+64);
        var hs=VolcanicRelief.hotspots(k,w,x,z);
        var r=MacroHeight.sample(k,p,x,z,w);var a=MacroGrid4.sample(k,p,x,z,w);
        String raw=r.values().map(v->String.join(",",d(v.hotspotRelief()),d(v.arcReliefRaw()),d(v.arcRelief()),
            d(v.coreBaseDelta()),d(v.base()),d(v.tect()),d(v.detail()),d(v.queryWithoutVisibleVolcanoY()),d(v.uncappedY()),d(v.macroY()))).orElse("UNKNOWN");
        return String.join("\t",q.label,Long.toString(q.seed),d(x),d(z),box.toString(),tile.toString(),
            d(hs),r.status().name(),raw,a.mode().name(),d(a.heightY()));
    }
    private static void add(List<Query> q,String id,long seed,double x,double z,double radius){
        q.add(new Query(id+"/center",seed,x,z));
        q.add(new Query(id+"/half",seed,x+radius*.5,z));
        for(double limit:new double[]{radius,radius+8.0}){
            double edge=x+limit;
            q.add(new Query(id+"/"+d(limit)+"/inside-ulp",seed,Math.nextDown(edge),z));
            q.add(new Query(id+"/"+d(limit)+"/edge",seed,edge,z));
            q.add(new Query(id+"/"+d(limit)+"/outside-ulp",seed,Math.nextUp(edge),z));
            double ix=Math.floor(edge);
            if(ix%4==0)ix+=1;
            double iz=Math.floor(z);
            if(iz%4==0)iz+=1;
            q.add(new Query(id+"/"+d(limit)+"/integer-1",seed,ix-1,iz));
            q.add(new Query(id+"/"+d(limit)+"/integer+1",seed,ix+1,iz));
        }
        q.add(new Query(id+"/outer",seed,x+radius+32,z));
        q.add(new Query(id+"/west",seed,x-radius,z));
    }
    public static void main(String[] args)throws Exception{
        byte[] fixture=Files.readAllBytes(Path.of(args[0]));
        ck(sha(fixture).equals("39b607574403aad3b48dc66dd0b03ea351b245d4ed824dd4725a7733a9c99d41"),"frozen map hash");
        var rows=Files.readAllLines(Path.of(args[0]));ck(rows.size()==4226,"exact map coverage");
        var m=new Scratch(42);var k=key(42);var map=new StringBuilder();
        double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;int maps=0;
        for(String line:rows.subList(1,rows.size())){
            var t=line.split("\t");double wx=Double.parseDouble(t[2]),wz=Double.parseDouble(t[3]);
            var s=MacroGrid4.sample(k,new Point(wx,wz),TectonicContext.modelCoordinate(wx),TectonicContext.modelCoordinate(wz),m);
            ck(s.mode().name().equals(t[4])&&s.heightY().isPresent()&&t[5].equals("RESOLVED"),"frozen map mode");
            double actual=s.heightY().getAsDouble();
            ck(Double.doubleToRawLongBits(actual)==Double.doubleToRawLongBits(Double.parseDouble(t[6])),"frozen map height");
            map.append(d(wx)).append('\t').append(d(wz)).append('\t').append(d(actual)).append('\n');
            min=Math.min(min,actual);max=Math.max(max,actual);maps++;
        }
        System.out.println("MAP 42-volcano aligned="+maps+" min="+d(min)+" max="+d(max)+" digest="+sha(map.toString().getBytes(StandardCharsets.UTF_8))+" counters="+counts(m));
        var q=new ArrayList<Query>();
        // Exact V3 native descriptors, branch coverage chosen by independent
        // frozen geo audit. Distances here are actual *visible* supports,
        // not descriptor radii. All six rows retain original binary literals.
        add(q,"young-island",GOLD,-0x1.eabaafda648f3p+14,-0x1.cafb59004a91ep+14,0x1.05e055e4226bfp+10);
        add(q,"old-ocean-cone",GOLD,-0x1.f9a8b74228482p+14,-0x1.e665515c0727bp+14,0x1.78c53288ee4b8p+8);
        add(q,"caldera-0",GOLD,0x1.c59645cdb9614p+13,-0x1.99aa3d0fe8e7bp+14,0x1.f38ef7c4d1a45p+8);
        add(q,"caldera-1",GOLD,0x1.d9618b4b07f05p+14,-0x1.f25f5fb9b0622p+14,0x1.c87c0cbf02302p+8);
        add(q,"caldera-2",GOLD,0x1.c639c7ba2d6e0p+14,-0x1.d01ddf5d2cde9p+14,0x1.6b093a6030e57p+9);
        add(q,"land-cone",42,-0x1.ac964c2402980p+13,-0x1.ef3fab68a81bep+14,0x1.aa733507953dbp+8);
        q.add(new Query("map-off-grid-1",42,-18847.0,-12487.0));
        q.add(new Query("map-off-grid-2",42,-18591.0,-12231.0));
        q.add(new Query("map-off-grid-3",42,-18335.0,-11977.0));
        q.add(new Query("public-edge-gold",GOLD,59999999.0,-59999999.0));
        q.add(new Query("public-edge-42",42,-59999999.0,59999999.0));
        var expected=new LinkedHashMap<Query,String>();
        for(var a:q){var w=new Scratch(a.seed);var v=observe(a,w);expected.put(a,v);System.out.println("COLD\t"+v+"\t"+counts(w));}
        var owners=new LinkedHashMap<Long,Scratch>();
        for(var a:q){
            var w=owners.computeIfAbsent(a.seed,Scratch::new);
            var v=observe(a,w);ck(v.equals(expected.get(a)),"warm forward "+a);
        }
        for(var e:owners.entrySet())System.out.println("FORWARD "+e.getKey()+" "+counts(e.getValue()));
        Collections.reverse(q);
        for(var a:q){var w=owners.get(a.seed);ck(observe(a,w).equals(expected.get(a)),"warm reverse "+a);}
        for(var e:owners.entrySet())System.out.println("REVERSE "+e.getKey()+" "+counts(e.getValue()));
        ck(expected.size()==q.size(),"unique fixed cases");
        System.out.println("HOTSPOT_ACTUAL_PASS map="+maps+" actualQueries="+q.size()+" checks="+checks+" cold/warm/reverse; no synthesized source rows");
    }
}
