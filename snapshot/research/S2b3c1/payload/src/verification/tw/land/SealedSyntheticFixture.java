package tw.land;
import java.util.*;
import static tw.land.LandResidual.*;

/** Test-only explicit fixture declaration: the artificial outer perimeter is
 * intentionally sealed. Never called by production. Does not fill internal
 * faces: any missing interior test segment still fails. */
final class SealedSyntheticFixture {
 static TopologyInput graph(Snapshot snapshot,List<Face> faces) {
   return new TopologyInput(snapshot.world(),snapshot.sourceStage(),snapshot.sourceVersion(),
      faces,perimeter(snapshot.cells()));
 }
 static List<Boundary> perimeter(List<Cell> cs){
  var out=new ArrayList<Boundary>();
  for(Cell c:cs)for(Axis axis:Axis.values())for(boolean high:new boolean[]{false,true}){
   CellKey k=c.key();
   long coord=axis==Axis.X?(high?k.x1():k.x0()):(high?k.z1():k.z0());
   long begin=axis==Axis.X?k.z0():k.x0(),end=axis==Axis.X?k.z1():k.x1();
   var contacts=new ArrayList<long[]>();
   for(Cell d:cs)if(!d.key().equals(k)){
    CellKey j=d.key();
    long opposite=axis==Axis.X?(high?j.x0():j.x1()):(high?j.z0():j.z1());
    if(coord!=opposite)continue;
    long a=Math.max(begin,axis==Axis.X?j.z0():j.x0()),b=Math.min(end,axis==Axis.X?j.z1():j.x1());
    if(a<b)contacts.add(new long[]{a,b});
   }
   contacts.sort(Comparator.comparingLong(a->a[0]));
   long cursor=begin;
   for(long[] q:contacts){
    if(q[0]>cursor)out.add(new Boundary(c.world(),k,axis,coord,cursor,q[0],BoundaryPolicy.SEALED_NO_FLUX));
    cursor=Math.max(cursor,q[1]);
   }
   if(cursor<end)out.add(new Boundary(c.world(),k,axis,coord,cursor,end,BoundaryPolicy.SEALED_NO_FLUX));
  }
  return out;
 }
}
