package tw.experiment;
import tw.core.*;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import java.util.*;
public class I2CandidateIndependent{
 static int checks,rejects;
 static void ck(boolean b){if(!b)throw new AssertionError("check "+checks);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("accepted bad");}catch(IllegalArgumentException e){rejects++;}}
 public static void main(String[] args){
  var coords=new int[]{-30000000,-29999999,-33,-32,-31,-17,-16,-15,-1,0,1,15,16,17,31,32,33,29999984,29999999,30000000};
  for(int a:coords)for(int b:coords){
   int cx=I2Oracle.chunk(a),cz=I2Oracle.chunk(b),lx=I2Oracle.local(a),lz=I2Oracle.local(b);
   var c=new I2ChunkBoundaryActualGate.Chunk(cx,cz);
   if(a==30000000||b==30000000)bad(()->I2ChunkBoundaryActualGate.absolute(c,lx,lz));
   else{ck(I2ChunkBoundaryActualGate.absolute(c,lx,lz).equals(new Column(a,b)));var all=I2ChunkBoundaryActualGate.columns(c);ck(all.size()==256&&new HashSet<>(all).size()==256&&all.get(lz*16+lx).equals(new Column(a,b)));}
  }
  for(int q:new int[]{Integer.MIN_VALUE,-1875001,1875000,1875001,Integer.MAX_VALUE}){
   bad(()->I2ChunkBoundaryActualGate.absolute(new I2ChunkBoundaryActualGate.Chunk(q,0),0,0));
   bad(()->I2ChunkBoundaryActualGate.absolute(new I2ChunkBoundaryActualGate.Chunk(0,q),0,0));
  }
  var origin=new I2ChunkBoundaryActualGate.Chunk(0,0);
  for(int q:new int[]{Integer.MIN_VALUE,-1,16,Integer.MAX_VALUE}){
   bad(()->I2ChunkBoundaryActualGate.absolute(origin,q,0));bad(()->I2ChunkBoundaryActualGate.absolute(origin,0,q));
  }
  bad(()->I2ChunkBoundaryActualGate.absolute(null,0,0));bad(()->I2ChunkBoundaryActualGate.columns(null));
  var anchor=new Column(-23040,-10752);var m=I2Oracle.mapping(42,false,-64,0);var actual=AirReferenceScope.sample(m,List.of(anchor)).sampleAt(anchor);var r=m.revision();var p=r.profile();
  for(var k:List.of(new WorldKey("another",42,"overworld","reference"),new WorldKey(p.world().identity(),42,"another-dim","reference"),I2Oracle.world(I2Oracle.GOLD,false),I2Oracle.world(42,true))){
   var alt=new InitialSurfaceH0.Mapping(new VerticalProfile(k,p.version(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY()),0,160,64,304);
   var b=AirReferenceScope.sample(alt,List.of(anchor)).sampleAt(anchor);
   bad(()->discretize(r,anchor,b.bed(),actual.water()));bad(()->discretize(r,anchor,actual.bed(),b.water()));
   bad(()->InitialSurfaceH0.generate(alt,alt.revision(),anchor,actual.prior()));
  }
  // Controlled public arithmetic may accept fabricated same-revision candidate,
  // not grant provenance; gate does not accept any such input.
  var h=actual.bed().solidTopY().orElseThrow();
  var fakeWet=new WaterCandidate(r,anchor,WaterState.WET,OptionalDouble.of(h+2));
  var q=discretize(r,anchor,actual.bed(),fakeWet).orElseThrow();
  ck(q.waterBlockCount().orElseThrow()==2&&actual.water().state()==WaterState.UNKNOWN);
  ck(discretize(r,anchor,actual.bed(),actual.water()).orElseThrow().waterBlockCount().isEmpty());
  System.out.printf("I2_CANDIDATE_INDEPENDENT checks=%d rejected=%d controlled_fabrication_not_authority%n",checks,rejects);
 }
}
