package tw.geo;
import java.util.*;
import tw.core.WorldKey;
/** Test-only pure original land/elevation/depth planetary blend.
 * No macro height calls, no terrain cache, no water/climate feedback. */
final class PlanetaryBlend {
 private PlanetaryBlend(){}
 record Triple(double land,double elevation,double depth){
  Triple{if(!Double.isFinite(land)||land<0||land>1||!Double.isFinite(elevation)||elevation<0||!Double.isFinite(depth)||depth<0)throw new IllegalArgumentException("bad settled triple");}
 }
 record Corner(WorldKey world,int ix,int iz,Optional<Triple> source){
  Corner{Objects.requireNonNull(world);Objects.requireNonNull(source);}
 }
 record Footprint(int ix,int iz,double tx,double tz){}
 static Footprint footprint(int ox,int oz){
  double x=ox*512.0+256.0,z=oz*512.0+256.0;
  if(Math.abs(x)>60_000_000||Math.abs(z)>60_000_000)throw new IllegalArgumentException("parent not legal first A2 public support");
  double fx=(double)ox*.5-.25,fz=(double)oz*.5-.25;
  int ix=(int)Math.floor(fx),iz=(int)Math.floor(fz);
  return new Footprint(ix,iz,fx-ix,fz-iz);
 }
 static Optional<Triple> blend(WorldKey world,int ox,int oz,List<Corner> in){
  var f=footprint(ox,oz);Objects.requireNonNull(world);var c=List.copyOf(in);
  if(c.size()!=4)throw new IllegalArgumentException("four exact corner receipts required");
  int[] dx={0,1,0,1},dz={0,0,1,1};
  for(int i=0;i<4;i++){var p=c.get(i);if(!p.world.equals(world)||p.ix!=f.ix+dx[i]||p.iz!=f.iz+dz[i])throw new IllegalArgumentException("foreign or misordered corner identity");}
  for(var p:c)if(p.source.isEmpty())return Optional.empty();
  var a=c.get(0).source.orElseThrow();var b=c.get(1).source.orElseThrow();var cc=c.get(2).source.orElseThrow();var d=c.get(3).source.orElseThrow();
  return Optional.of(new Triple(interp(a.land,b.land,cc.land,d.land,f.tx,f.tz),
     interp(a.elevation,b.elevation,cc.elevation,d.elevation,f.tx,f.tz),
     interp(a.depth,b.depth,cc.depth,d.depth,f.tx,f.tz)));
 }
 static double interp(double v00,double v10,double v01,double v11,double tx,double tz){double a=v00+(v10-v00)*tx,b=v01+(v11-v01)*tx;return a+(b-a)*tz;}
}
