package tw.experiment;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.experiment.H6TileJoin.*;
import static tw.experiment.H6Original.*;
import java.util.*;
import java.nio.file.*;
public final class H6Independent{
 static int rejects;
 static void bad(Runnable r){try{r.run();throw new AssertionError("negative accepted "+rejects);}catch(IllegalArgumentException e){rejects++;}}
 static <T> List<T> replace(List<T> l,int i,T x){var m=new ArrayList<>(l);m.set(i,x);return m;}
 static void test(long seed,Grid full,boolean reverse,List<String> rows){
  var m=mapping(seed);var rev=m.revision();var whole=AirReferenceScope.sample(m,cols(full,reverse));var reference=analyze(whole,full,reverse);
  var four=bind(m,rev,full,Layout.FOUR_CHUNKS);var two=bind(m,rev,full,Layout.TWO_STRIPS);
  var wrongSeed=mapping(seed==GOLD?42:GOLD);
  bad(()->bind(m,wrongSeed.revision(),full,Layout.FOUR_CHUNKS));
  bad(()->bind(m,new CandidateRevision(rev.profile(),rev.producerVersion(),rev.epoch()+1),full,Layout.FOUR_CHUNKS));
  bad(()->bind(m,rev,new Grid(full.x0()+1,full.z0(),32,32,1),Layout.FOUR_CHUNKS));
  bad(()->bind(m,rev,new Grid(full.x0(),full.z0(),32,32,2),Layout.FOUR_CHUNKS));
  bad(()->bind(m,rev,new Grid(full.x0(),full.z0(),16,32,1),Layout.FOUR_CHUNKS));
  bad(()->bind(m,rev,full,null));bad(()->bind(null,rev,full,Layout.FOUR_CHUNKS));bad(()->bind(m,null,full,Layout.FOUR_CHUNKS));bad(()->bind(m,rev,null,Layout.FOUR_CHUNKS));
  var other=bind(m,rev,full,Layout.FOUR_CHUNKS);
  var foreign=bind(wrongSeed,wrongSeed.revision(),full,Layout.FOUR_CHUNKS);
  var foreignTile=foreign.issue(foreign.tiles().get(0));var sameRevTile=other.issue(other.tiles().get(0));
  var across=two.issue(two.tiles().get(0));
  for(var scope:List.of(four,two)){
   int layout=scope.layout()==Layout.FOUR_CHUNKS?4:2;var expected=new HashSet<>(layouts(full,layout));ck(new HashSet<>(scope.tiles()).equals(expected),"planned geometry");ck(scope.revision().equals(rev)&&scope.full().equals(full),"owner info");
   var tiles=new ArrayList<Tile>();var plans=new ArrayList<>(scope.tiles());if(reverse)Collections.reverse(plans);
   for(var t:plans)tiles.add(scope.issue(t));
   var actual=scope.join(tiles);
   var reverseTiles=new ArrayList<>(tiles);Collections.reverse(reverseTiles);var replay=scope.join(reverseTiles);
   ck(actual.revision().equals(rev)&&actual.grid().equals(full)&&actual.sourceVersion().equals(SurfaceDrainage.VERSION),"returned original solver");
   ck(actual.boundaries().equals(reference.boundaries())&&actual.boundaries().equals(replay.boundaries()),"complete exact original faces");
   var owners=new HashMap<Column,Tile>();for(var t:tiles)for(var c:cols(t.grid(),false))ck(owners.putIfAbsent(c,t)==null,"one real sample per coordinate");
   ck(owners.size()==1024,"exact coverage");
   for(var c:cols(full,false)){
    var n=actual.node(c);var s=owners.get(c).sampleAt(c);var oracle=whole.sampleAt(c);
    ck(n.equals(reference.node(c))&&n.equals(replay.node(c)),"exact true native full/replay node");
    ck(n.bed()==s.bed(),"same actual issued reference no regeneration");
    ck(s.bed().equals(oracle.bed())&&s.prior().equals(oracle.prior())&&s.status()==oracle.status()&&s.water().equals(oracle.water()),"independently sampled complete prior+surface exact");
    ck(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty()&&n.declaredEscapeY().isEmpty(),"no water/outlet authority");
    rows.add(seed+"\t"+layout+"\t"+c.x()+"\t"+c.z()+"\t"+row(n)+"\t"+s.water().state());
   }
   var t=tiles.get(0);bad(()->scope.issue(null));bad(()->scope.issue(full));bad(()->scope.issue(new Grid(t.grid().x0()+1,t.grid().z0(),t.grid().width(),t.grid().height(),1)));bad(()->scope.issue(new Grid(t.grid().x0(),t.grid().z0(),t.grid().width(),t.grid().height(),2)));bad(()->scope.issue(new Grid(full.x0()-16,full.z0(),16,t.grid().height(),1)));bad(()->t.sampleAt(new Column(full.x0()-1,full.z0())));
   bad(()->scope.join(null));bad(()->scope.join(List.of()));bad(()->scope.join(tiles.subList(1,tiles.size())));bad(()->scope.join(replace(tiles,0,null)));bad(()->scope.join(replace(tiles,0,tiles.get(1))));bad(()->scope.join(replace(tiles,0,foreignTile)));bad(()->scope.join(replace(tiles,0,sameRevTile)));bad(()->scope.join(replace(tiles,0,layout==4?across:sameRevTile)));
   var freshDuplicate=scope.issue(tiles.get(1).grid());bad(()->scope.join(replace(tiles,0,freshDuplicate)));
   // Failed duplicates do not use up a genuine pure handle.
   ck(scope.join(tiles).nodes().equals(actual.nodes()),"retry is pure geometry");
   // Immutability; no publication/consumption API.
   try{scope.tiles().clear();throw new AssertionError("mutable plan");}catch(UnsupportedOperationException e){checks++;}
   try{actual.nodes().clear();throw new AssertionError("mutable nodes");}catch(UnsupportedOperationException e){checks++;}
  }
 }
 public static void main(String[] args)throws Exception{
  boolean rev=Boolean.parseBoolean(args[0]);var rows=new ArrayList<String>();rows.add("seed\tlayout\tx\tz\tbed\troute\trx\trz\trank\tE8\tdeclared\twater");
  test(GOLD,new Grid(20848,-9616,32,32,1),rev,rows);test(42,new Grid(-9312,-6128,32,32,1),rev,rows);
  Files.write(Path.of(args[1]),rows);System.out.printf("H6_INDEPENDENT checks=%d rejects=%d rows=%d%n",checks,rejects,rows.size()-1);
 }
}
