package tw.land;

import java.util.*;
import static tw.land.LandResidual.*;

/** Exact finite rectangular topology audit. Geometry derives obligations,
 * not synthetic face transfers. O((cells+submitted segments) log n) sweep,
 * no all-pairs rectangle scan, no rasterization or coordinate-sized arrays. */
final class FaceTopology {
    private FaceTopology() {}

    private record Events(List<CellKey> starts,List<CellKey> ends) {
        Events(){this(new ArrayList<>(),new ArrayList<>());}
    }
    private record Line(Axis axis,long coordinate) implements Comparable<Line> {
        @Override public int compareTo(Line l){int c=axis.compareTo(l.axis);return c!=0?c:Long.compare(coordinate,l.coordinate);}
    }
    private record Side(CellKey cell,long begin,long end) {}
    private record Sides(List<Side> negative,List<Side> positive) {
        Sides(){this(new ArrayList<>(),new ArrayList<>());}
    }
    private record Submitted(long begin,long end,CellKey a,CellKey b,BoundaryPolicy exteriorPolicy) {}
    private static ArithmeticException fail(String reason){return new ArithmeticException("topology: "+reason);}

    /** Called only AFTER validating all submitted segments. Normalize
     * adjacent equal physical pieces to a single actual transfer; do not
     * erase gaps, overlaps, distinct cell pairs, or distinct coefficients. */
    static List<Face> canonicalPhysicalFaces(List<Face> ordered) {
        ArrayList<Face> out=new ArrayList<>();
        for(Face f:ordered) {
            if(!out.isEmpty()) {
                Face prev=out.getLast();
                if(prev.world().equals(f.world())&&prev.a().equals(f.a())&&prev.b().equals(f.b())
                        &&prev.axis()==f.axis()&&prev.coordinate()==f.coordinate()
                        &&prev.end()==f.begin()&&prev.verified()==f.verified()
                        &&Double.doubleToRawLongBits(prev.mobility())==Double.doubleToRawLongBits(f.mobility())) {
                    out.set(out.size()-1,new Face(prev.world(),prev.a(),prev.b(),prev.axis(),prev.coordinate(),
                            prev.begin(),f.end(),prev.mobility(),prev.verified()));
                    continue;
                }
            }
            out.add(f);
        }
        return List.copyOf(out);
    }

    // Sweep starts/ends in X; at equal X remove ending half-open cells first.
    // Active Z intervals are disjoint, so two neighbor queries suffice.
    static void rejectOverlappingCells(Collection<CellKey> cells){
        TreeMap<Long,Events> events=new TreeMap<>();
        for(CellKey k:cells){
            events.computeIfAbsent(k.x0(),x->new Events()).starts.add(k);
            events.computeIfAbsent(k.x1(),x->new Events()).ends.add(k);
        }
        TreeMap<Long,CellKey> active=new TreeMap<>();
        for(Events e:events.values()){
            for(CellKey k:e.ends)if(!active.remove(k.z0(),k))throw fail("invalid active cell");
            for(CellKey k:e.starts){
                var lo=active.floorEntry(k.z0());
                if(lo!=null&&lo.getValue().z1()>k.z0())throw fail("overlapping cell owners");
                var hi=active.ceilingEntry(k.z0());
                if(hi!=null&&hi.getKey()<k.z1())throw fail("overlapping cell owners");
                if(active.putIfAbsent(k.z0(),k)!=null)throw fail("overlapping cell owners");
            }
        }
        if(!active.isEmpty())throw fail("unclosed cell sweep");
    }

    private static void side(Map<Line,Sides> by, Axis axis,long coord,CellKey cell,long begin,long end,boolean negative){
        Sides s=by.computeIfAbsent(new Line(axis,coord),x->new Sides());
        (negative?s.negative:s.positive).add(new Side(cell,begin,end));
    }
    static TopologyEvidence audit(Collection<CellKey> cells,List<Face> faces,Collection<Boundary> borders){
        rejectOverlappingCells(cells);
        TreeMap<Line,Sides> lines=new TreeMap<>();
        for(CellKey k:cells){
            side(lines,Axis.X,k.x0(),k,k.z0(),k.z1(),false);
            side(lines,Axis.X,k.x1(),k,k.z0(),k.z1(),true);
            side(lines,Axis.Z,k.z0(),k,k.x0(),k.x1(),false);
            side(lines,Axis.Z,k.z1(),k,k.x0(),k.x1(),true);
        }
        TreeMap<Line,List<Submitted>> submitted=new TreeMap<>();
        for(Face f:faces)submitted.computeIfAbsent(new Line(f.axis(),f.coordinate()),x->new ArrayList<>())
                .add(new Submitted(f.begin(),f.end(),f.a(),f.b(),null));
        for(Boundary f:borders)submitted.computeIfAbsent(new Line(f.axis(),f.coordinate()),x->new ArrayList<>())
                .add(new Submitted(f.begin(),f.end(),f.cell(),null,f.policy()));
        int interior=0,exterior=0;
        long interiorLength=0,sealed=0,open=0,unknown=0,missing=0;
        for(var line:lines.entrySet()){
            List<Side> neg=line.getValue().negative,pos=line.getValue().positive;
            Comparator<Side> byBegin=Comparator.comparingLong(Side::begin);
            neg.sort(byBegin);pos.sort(byBegin);
            TreeSet<Long> ends=new TreeSet<>();
            for(Side s:neg){ends.add(s.begin);ends.add(s.end);}
            for(Side s:pos){ends.add(s.begin);ends.add(s.end);}
            // Every consecutive positive-length interval is either an obligation
            // between precisely two cells or an exterior interval of one. A
            // corner-only contact has no nonzero-length interval.
            List<Submitted> given=submitted.remove(line.getKey());
            if(given==null)given=List.of();else given.sort(Comparator.comparingLong(Submitted::begin).thenComparingLong(Submitted::end));
            int ni=0,pi=0,gi=0;
            Long previous=null;
            for(long end:ends){
                if(previous==null){previous=end;continue;}
                long begin=previous;previous=end;
                while(ni<neg.size()&&neg.get(ni).end<=begin)ni++;
                while(pi<pos.size()&&pos.get(pi).end<=begin)pi++;
                Side n=ni<neg.size()&&neg.get(ni).begin<=begin?neg.get(ni):null;
                Side p=pi<pos.size()&&pos.get(pi).begin<=begin?pos.get(pi):null;
                if(n==null&&p==null){
                    if(gi<given.size()&&given.get(gi).begin<end)throw fail("extraneous segment in empty interval");
                    continue;
                }
                boolean inner=n!=null&&p!=null;
                CellKey a=n!=null?n.cell:p.cell,b=inner?p.cell:null;
                if(inner&&a.compareTo(b)>0){CellKey t=a;a=b;b=t;}
                long length=Math.subtractExact(end,begin);
                if(inner){interior++;interiorLength=Math.addExact(interiorLength,length);}
                else exterior++;
                long cursor=begin;
                while(gi<given.size()&&given.get(gi).begin<end){
                    Submitted s=given.get(gi++);
                    if(s.begin<cursor||s.end>end)throw fail("overlapping, duplicate or wrong endpoint segment");
                    if(!s.a.equals(a)||!Objects.equals(s.b,b))throw fail("interior/exterior owner mismatch");
                    if(inner&&s.exteriorPolicy!=null||!inner&&s.exteriorPolicy==null)throw fail("wrong boundary policy kind");
                    if(s.begin>cursor){
                        if(inner)throw fail("missing interior shared-face coverage");
                        missing=Math.addExact(missing,s.begin-cursor);
                    }
                    long l=s.end-s.begin;
                    if(!inner)switch(s.exteriorPolicy){
                        case SEALED_NO_FLUX->sealed=Math.addExact(sealed,l);
                        case OPEN->open=Math.addExact(open,l);
                        case UNKNOWN->unknown=Math.addExact(unknown,l);
                    }
                    cursor=s.end;
                }
                if(cursor<end){
                    if(inner)throw fail("missing interior shared-face coverage");
                    missing=Math.addExact(missing,end-cursor);
                }
            }
            if(gi!=given.size())throw fail("extraneous segment outside cell sides");
        }
        if(!submitted.isEmpty())throw fail("extraneous segment line");
        return new TopologyEvidence(interior,exterior,interiorLength,sealed,open,unknown,missing);
    }
}
