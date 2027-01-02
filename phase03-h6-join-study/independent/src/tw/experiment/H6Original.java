package tw.experiment;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
import java.nio.file.*;
import java.util.*;
public final class H6Original {
 static final long GOLD=6542668978087074185L;
 static int checks;
 static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static List<Column> cols(Grid g,boolean reverse){var a=new ArrayList<Column>();for(int z=g.z0();z<g.z0()+g.height();z++)for(int x=g.x0();x<g.x0()+g.width();x++)a.add(new Column(x,z));if(reverse)Collections.reverse(a);return a;}
 static InitialSurfaceH0.Mapping mapping(long seed){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
 static List<Boundary> borders(CandidateRevision r,Grid g){var b=new ArrayList<Boundary>();for(var c:cols(g,false)){if(c.x()==g.x0())b.add(new Boundary(r,c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));if(c.x()==g.x0()+g.width()-1)b.add(new Boundary(r,c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));if(c.z()==g.z0())b.add(new Boundary(r,c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));if(c.z()==g.z0()+g.height()-1)b.add(new Boundary(r,c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));}return b;}
 static Result analyze(AirReferenceScope h,Grid g,boolean rev){var b=cols(g,rev).stream().map(c->h.sampleAt(c).bed()).toList();var f=borders(h.revision(),g);if(rev)Collections.reverse(f);return SurfaceDrainage.analyze(h.revision(),g,b,f);}
 static String d(OptionalDouble x){return x.isEmpty()?"NA":Double.toHexString(x.getAsDouble());}
 static String rank(OptionalInt x){return x.isEmpty()?"NA":Integer.toString(x.getAsInt());}
 static String rc(Optional<Column> x){return x.isEmpty()?"NA\tNA":x.get().x()+"\t"+x.get().z();}
 static String row(Node n){return d(n.bed().solidTopY())+"\t"+n.route()+"\t"+rc(n.receiver())+"\t"+rank(n.plateauRank())+"\t"+d(n.hypotheticalEscapeY())+"\t"+d(n.declaredEscapeY());}
 static List<Grid> layouts(Grid g,int layout){int x=g.x0(),z=g.z0();return layout==4?List.of(new Grid(x,z,16,16,1),new Grid(x+16,z,16,16,1),new Grid(x,z+16,16,16,1),new Grid(x+16,z+16,16,16,1)):List.of(new Grid(x,z,16,32,1),new Grid(x+16,z,16,32,1));}
 static void run(long seed,Grid g,boolean rev,List<String> rows,List<String> seam,List<String> faces){
  var m=mapping(seed);var original=AirReferenceScope.sample(m,cols(g,rev));var f=analyze(original,g,rev);
  ck(f.boundaries().size()==128,"outer face");for(var b:f.boundaries())faces.add(seed+"\t"+b.column().x()+"\t"+b.column().z()+"\t"+b.face()+"\t"+b.kind()+"\t"+d(b.outsideBarrierY()));
  for(var c:cols(g,false)){var s=original.sampleAt(c);ck(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty()&&f.node(c).bed()==s.bed()&&f.node(c).declaredEscapeY().isEmpty(),"authority");rows.add(seed+"\t"+c.x()+"\t"+c.z()+"\t"+row(f.node(c))+"\t"+s.water().state());}
  for(int form:new int[]{4,2}){var tiles=layouts(g,form);var owner=new HashMap<Column,Integer>();var local=new HashMap<Column,Node>();
   for(int i=0;i<tiles.size();i++){var t=tiles.get(i);var h=AirReferenceScope.sample(m,cols(t,!rev));var r=analyze(h,t,!rev);for(var c:cols(t,false)){ck(owner.putIfAbsent(c,i)==null,"overlap");var a=h.sampleAt(c);var b=original.sampleAt(c);ck(a.bed().equals(b.bed())&&a.water().equals(b.water())&&a.status()==b.status()&&a.prior().equals(b.prior()),"true sample match");local.put(c,r.node(c));}}
   ck(owner.size()==1024,"complete");int inner=0,outer=0,cross=0,diag=0,open=0,threshold=0;
   for(var c:cols(g,false)){for(int[] q:new int[][]{{1,0},{0,1},{-1,0},{0,-1}}){var n=new Column(c.x()+q[0],c.z()+q[1]);if(!owner.containsKey(n))outer++;else if((q[0]+q[1])>0&&!owner.get(c).equals(owner.get(n)))inner++;}
    var a=local.get(c);var b=f.node(c);if(a.route()==Route.OPEN_BOUNDARY&&b.route()!=Route.OPEN_BOUNDARY)open++;if(!a.hypotheticalEscapeY().equals(b.hypotheticalEscapeY()))threshold++;if(b.receiver().isPresent()&&!owner.get(c).equals(owner.get(b.receiver().get()))){cross++;if(c.x()!=b.receiver().get().x()&&c.z()!=b.receiver().get().z())diag++;}
    seam.add(seed+"\t"+form+"\t"+c.x()+"\t"+c.z()+"\t"+owner.get(c)+"\t"+a.route()+"\t"+rc(a.receiver())+"\t"+d(a.hypotheticalEscapeY())+"\t"+b.route()+"\t"+rc(b.receiver())+"\t"+d(b.hypotheticalEscapeY()));
   }
   ck(inner==(form==4?64:32)&&outer==128&&open>0&&cross>0,"seam evidence");
   System.out.printf("seed=%d layout=%d shared=%d exterior=%d spuriousTileOpen=%d crossReceiver=%d diagonal=%d thresholdChanges=%d%n",seed,form,inner,outer,open,cross,diag,threshold);
  }
 }
 public static void main(String[] args)throws Exception{boolean rev=Boolean.parseBoolean(args[0]);var out=new ArrayList<String>();var seam=new ArrayList<String>();var faces=new ArrayList<String>();out.add("seed\tx\tz\tbed\troute\trx\trz\trank\tE8\tdeclared\twater");seam.add("seed\tlayout\tx\tz\ttile\tlocalRoute\tlocalRx\tlocalRz\tlocalE8\tfullRoute\tfullRx\tfullRz\tfullE8");faces.add("seed\tx\tz\tface\tkind\tbarrier");run(GOLD,new Grid(20848,-9616,32,32,1),rev,out,seam,faces);run(42,new Grid(-9312,-6128,32,32,1),rev,out,seam,faces);Path p=Path.of(args[1]);Files.createDirectories(p);Files.write(p.resolve("original.tsv"),out);Files.write(p.resolve("seams.tsv"),seam);Files.write(p.resolve("faces.tsv"),faces);System.out.println("H6_ORIGINAL checks="+checks+" original nodes="+(out.size()-1)+" tile comparisons="+(seam.size()-1));}
}
