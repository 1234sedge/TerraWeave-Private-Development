package tw.geo;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.Scratch;
/** Test-only finite footprint and receipt; no production weather or public halo expansion.
 * Coordinate-derived exact requested sources, not new authoritative heights. */
final class ChunkSupportBudget{
 record K(int x,int z){}
 record Chunk(int wx,int wz){
  Chunk{if(wx%16!=0||wz%16!=0||wx< -30000000||wz< -30000000||wx>29999985||wz>29999985)throw new IllegalArgumentException("complete legal chunk");}
 }
 record Permit(K parent,int corner,int dx,int dz){}
 record CornerPermit(K parent,int corner){}
 static List<K> bilinear(double x,double z,int stride){
  double fx=x/stride-.5,fz=z/stride-.5;int a=(int)Math.floor(fx),b=(int)Math.floor(fz);double tx=fx-a,tz=fz-b;
  var k=new ArrayList<K>(4);k.add(new K(a,b));if(tx!=0)k.add(new K(a+1,b));if(tz!=0)k.add(new K(a,b+1));if(tx!=0&&tz!=0)k.add(new K(a+1,b+1));return k;
 }
 static List<K> smooth(double x,double z){
  double fx0=x/256.0-1,fx1=x/256.0,fz0=z/256.0-1,fz1=z/256.0;
  int a=(int)Math.floor(fx0),b=(int)Math.floor(fx1),c=(int)Math.floor(fz0),d=(int)Math.floor(fz1);
  var keys=new ArrayList<K>();
  if(b==a+1&&d==c+1){
   if(fx0-a==0&&fx1-b==0&&fz0-c==0&&fz1-d==0)return List.of(new K(a,c),new K(a+1,c),new K(a,c+1),new K(a+1,c+1));
   for(int dz=0;dz<3;dz++)for(int dx=0;dx<3;dx++)keys.add(new K(a+dx,c+dz));
  }else for(int ax=0;ax<2;ax++)for(int bz=0;bz<2;bz++)keys.addAll(bilinear(x+(ax-.5)*256,z+(bz-.5)*256,256));
  return keys;
 }
 static K corner(K p,int c){var f=PlanetaryBlend.footprint(p.x,p.z);return new K(f.ix()+(c&1),f.iz()+(c>>1));}
 static List<K> land(K p){return List.of(new K(2*p.x,2*p.z),new K(2*p.x+1,2*p.z),new K(2*p.x,2*p.z+1),new K(2*p.x+1,2*p.z+1));}
 static final class Footprint{
  final Chunk chunk;final Set<K> cells,parents;final Map<K,CornerPermit> corners;final Map<K,Permit> nodes;
  final int hReads,smoothReads,parentReads;
  Footprint(Chunk ch){
   chunk=ch;var t=new LinkedHashSet<K>();var p=new LinkedHashSet<K>();int hr=0,sr=0,pr=0;
   for(int z=ch.wz;z<ch.wz+16;z++)for(int x=ch.wx;x<ch.wx+16;x++){
    double mx=2.0*x,mz=2.0*z;var h=bilinear(mx,mz,256);var s=smooth(mx,mz);var a=bilinear(mx,mz,512);hr+=h.size();sr+=s.size();pr+=a.size();t.addAll(h);t.addAll(s);p.addAll(a);
   }
   var c=new LinkedHashMap<K,CornerPermit>();var n=new LinkedHashMap<K,Permit>();
   for(K key:p){
    t.addAll(land(key));
    for(int i=0;i<4;i++){K co=corner(key,i);c.putIfAbsent(co,new CornerPermit(key,i));
     for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++)if(dx*dx+dz*dz<=5)n.putIfAbsent(new K(co.x+dx,co.z+dz),new Permit(key,i,dx,dz));
    }
   }
   cells=Collections.unmodifiableSet(t);parents=Collections.unmodifiableSet(p);corners=Collections.unmodifiableMap(c);nodes=Collections.unmodifiableMap(n);
   hReads=hr;smoothReads=sr;parentReads=pr;
  }
 }
 // Existing planetary reference Y and cap authority. Values describe
 // this A2c planetary support, never final Minecraft terrain/water.
 private static final double ELEVATION_LIMIT=NonVolcanicMacro.CAPPED_MAX-BudgetA2Consumer.RESEARCH_SEA_REFERENCE_Y;
 private static final double DEPTH_LIMIT=BudgetA2Consumer.RESEARCH_SEA_REFERENCE_Y-NonVolcanicMacro.CAPPED_MIN;
 // 21 positive weighted terms, their denominator, division and two
 // convex lerp stages: <64 ULP of the respective maximum. Joint bounds
 // involve another independently rounded field, so use twice the absolute
 // allowance, never ULP of a near-zero result. See physical-domain report.
 private static final double ELEVATION_EPS=64*Math.ulp(ELEVATION_LIMIT);
 private static final double DEPTH_EPS=64*Math.ulp(DEPTH_LIMIT);
 private static boolean plausiblePlanetary(PlanetaryBlend.Triple v){
  double l=v.land(),e=v.elevation(),d=v.depth();
  return e<=ELEVATION_LIMIT+ELEVATION_EPS&&d<=DEPTH_LIMIT+DEPTH_EPS
      &&e<=ELEVATION_LIMIT*l+2*ELEVATION_EPS&&d<=DEPTH_LIMIT*(1-l)+2*DEPTH_EPS
      // Same coastal law as the leaf data; no second shift/width/slope.
      &&e+2*ELEVATION_EPS>=BudgetA2Consumer.elevationLowerBound(l)
      &&d+2*DEPTH_EPS>=BudgetA2Consumer.depthLowerBound(l);
 }
 @FunctionalInterface interface PlanetNodeReader{OptionalDouble read(Permit q);}
 static Optional<PlanetaryBlend.Triple> gaussian(K p,int c,PlanetNodeReader read){
  double sl=0,se=0,sd=0,sw=0;
  for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){int r2=dx*dx+dz*dz;if(r2>5)continue;
   var v=read.read(new Permit(p,c,dx,dz));if(v.isEmpty())return Optional.empty();double h=v.getAsDouble(),w=Math.exp((double)(-r2)/1.875);
   sl+=w*BudgetA2Consumer.land(h);se+=w*BudgetA2Consumer.elevation(h);sd+=w*BudgetA2Consumer.depth(h);sw+=w;
  }return Optional.of(new PlanetaryBlend.Triple(sl/sw,se/sw,sd/sw));
 }
 record ParentSupport(double landFrac,PlanetaryBlend.Triple planetary){
  ParentSupport{
   if(!Double.isFinite(landFrac)||landFrac<0||landFrac>1||planetary==null)
    throw new IllegalArgumentException("invalid parent support");
   if(!plausiblePlanetary(planetary))throw new IllegalArgumentException("outside physical planetary support domain");
  }
 }
 static Optional<ParentSupport> parent(WorldKey w,K p,OptionalDouble land,java.util.function.IntFunction<Optional<PlanetaryBlend.Triple>> get){
  if(land.isEmpty())return Optional.empty();var a=new ArrayList<PlanetaryBlend.Corner>(4);
  for(int c=0;c<4;c++){K k=corner(p,c);a.add(new PlanetaryBlend.Corner(w,k.x,k.z,get.apply(c)));}
  return PlanetaryBlend.blend(w,p.x,p.z,a).map(v->new ParentSupport(land.getAsDouble(),v));
 }
 static final String STAGE="A2c-geographic-support";

 /**
  * Internal publication identity. Identity comparison distinguishes two jobs
  * with equal WorldKey values and no job object is retained in the receipt.
  */
 private record ScopeStamp(WorldKey world,String stage){}

 /**
  * Result minted only where the canonical macro source was read, not from a
  * caller-supplied Triple. The payload is immutable and cannot be re-labelled.
  */
 static final class SettledPlanet {
  private final ScopeStamp stamp;
  private final K parent;
  private final PlanetaryBlend.Triple value;
  private SettledPlanet(ScopeStamp stamp,K parent,PlanetaryBlend.Triple value){
   if(!plausiblePlanetary(value))throw new IllegalArgumentException("outside physical planetary support domain");
   this.stamp=stamp;this.parent=parent;this.value=value;
  }
  private PlanetaryBlend.Triple at(ScopeStamp issuer,K requested){
   if(stamp!=issuer||!parent.equals(requested))throw new IllegalArgumentException("foreign planetary snapshot or parent coordinate");
   return value;
  }
 }

 /**
  * A successful, immutable per-chunk settlement. No Scratch and no public
  * numeric-map constructor. A detached receipt may be read after its issuer
  * closes, but other jobs cannot use its input evidence to publish anew.
  */
 static final class Receipt {
  private final ScopeStamp stamp;
  private final Chunk chunk;
  private final Map<K,Double> cells;
  private final Map<K,ParentSupport> parents;
  private Receipt(ScopeStamp stamp,Footprint plan,Map<K,Double> cells,Map<K,ParentSupport> parents){
   this.stamp=stamp;this.chunk=plan.chunk;this.cells=Map.copyOf(cells);this.parents=Map.copyOf(parents);
   validateNumbers(plan,this.cells,this.parents);
  }
  WorldKey world(){return stamp.world;}
  String stage(){return stamp.stage;}
  Chunk chunk(){return chunk;}
  Map<K,Double> cells(){return cells;}
  Map<K,ParentSupport> parents(){return parents;}
  void check(WorldKey w,Chunk ch){if(!stamp.world.equals(w)||!chunk.equals(ch))throw new IllegalArgumentException("foreign receipt");}
  OptionalDouble cell(int x,int z){Double h=cells.get(new K(x,z));if(h==null)throw new IllegalStateException("unplanned cell");return OptionalDouble.of(h);}
  ParentSupport parent(K p){var h=parents.get(p);if(h==null)throw new IllegalStateException("unplanned parent");return h;}
 }
 /** Pure numeric validator for differential oracles; returns no settlement. */
 static void validateNumericReceipt(WorldKey world,String stage,Chunk chunk,Map<K,Double> cells,Map<K,ParentSupport> parents){
  if(world==null||chunk==null||!STAGE.equals(stage))throw new IllegalArgumentException("receipt identity/stage");
  validateNumbers(new Footprint(chunk),cells,parents);
 }
 private static void validateNumbers(Footprint f,Map<K,Double> cells,Map<K,ParentSupport> parents){
  if(!cells.keySet().equals(f.cells)||!parents.keySet().equals(f.parents))
   throw new IllegalArgumentException("incomplete or extra receipt footprint");
  for(double h:cells.values())if(!NonVolcanicMacro.isCappedHeight(h))throw new IllegalArgumentException("outside capped macro receipt height domain");
  var reader=new BudgetA2Consumer((x,z)->{var h=cells.get(new K(x,z));return h==null?OptionalDouble.empty():OptionalDouble.of(h);});
  for(var e:parents.entrySet()){
   K p=e.getKey();var expected=reader.landFrac512(p.x(),p.z());
   if(expected.isEmpty()||Double.doubleToRawLongBits(expected.getAsDouble())!=Double.doubleToRawLongBits(e.getValue().landFrac()))
    throw new IllegalArgumentException("local land fraction disagrees with settled cells");
  }
 }

 /** Read-only owner-thread counters; no return path to mutable cache storage. */
 record CacheStats(boolean active,boolean macroAllocated,int hits,int misses,int tileHits,int tileMisses,
                   int fine,int continent,int motions,long planBuilds,long planHits){}
 /** Owns both real sources and the only mint for settled supports. */
 static final class PlanetaryScope implements AutoCloseable {
  private final ScopeStamp stamp;
  private final Thread owner=Thread.currentThread();
  private final Map<Chunk,Footprint> plans;
  private final Set<K> allowedCells,allowedParents;
  private Scratch scratch;
  private final Map<K,Double> cells=new LinkedHashMap<>(),nodes=new LinkedHashMap<>();
  private final Map<K,PlanetaryBlend.Triple> corners=new LinkedHashMap<>();
  private final Map<K,SettledPlanet> settled=new LinkedHashMap<>();
  private long source256,source1024;

  PlanetaryScope(WorldKey world,List<Footprint> plannedChunks,Set<K> allowedParents){
   stamp=new ScopeStamp(Objects.requireNonNull(world),STAGE);
   this.allowedParents=Set.copyOf(allowedParents);
   var keys=new HashSet<K>();var p=new LinkedHashMap<Chunk,Footprint>();
   if(plannedChunks.size()>4)throw new IllegalArgumentException("finite chunk scope");
   for(Footprint f:plannedChunks){
    if(p.putIfAbsent(f.chunk,f)!=null||!this.allowedParents.containsAll(f.parents))
     throw new IllegalArgumentException("duplicate chunk or incomplete local parent scope");
    keys.addAll(f.cells);
   }
   plans=Map.copyOf(p);allowedCells=Set.copyOf(keys);scratch=new Scratch(world.seed());
  }
  private Footprint plan(Chunk ch){
   var f=plans.get(ch);if(f==null)throw new IllegalArgumentException("outside planned chunk");
   return f;
  }
  Set<K> planParents(Chunk ch){requireActive();return plan(ch).parents;}
  private void requireOwner(){if(Thread.currentThread()!=owner)throw new IllegalStateException("foreign planetary owner thread");}
  void requireActive(){requireOwner();if(scratch==null)throw new IllegalStateException("closed planetary scope");}
  CacheStats cacheStats(){
   requireOwner();var w=scratch;var m=w==null?null:w.macroGrid;
   return new CacheStats(w!=null,m!=null,m==null?0:m.nodeHits,m==null?0:m.nodeMisses,
     m==null?0:m.tileHits,m==null?0:m.tileMisses,w==null?0:w.fine.size(),w==null?0:w.continent.size(),
     w==null?0:w.motions.size(),w==null?0:w.continentalPlanBuilds,w==null?0:w.continentalPlanHits);
  }
  MacroGrid4.Sample macro(Chunk ch,int wx,int wz){
   requireActive();plan(ch);
   if(wx<ch.wx||wx>=ch.wx+16||wz<ch.wz||wz>=ch.wz+16)throw new IllegalArgumentException("outside planned macro column");
   return MacroGrid4.sample(stamp.world,new TectonicContext.Point(wx,wz),wx*2.0,wz*2.0,scratch);
  }
  // Owner-thread diagnostics only; a view cannot replace, import or clear a source entry.
  Map<K,Double> cellsView(){return Collections.unmodifiableMap(cells);}
  Map<K,Double> nodesView(){return Collections.unmodifiableMap(nodes);}
  Map<K,PlanetaryBlend.Triple> cornersView(){return Collections.unmodifiableMap(corners);}
  Map<K,SettledPlanet> settledView(){return Collections.unmodifiableMap(settled);}
  long source256(){return source256;}
  long source1024(){return source1024;}

  OptionalDouble cell(K key){
   requireActive();
   if(!allowedCells.contains(key))throw new IllegalArgumentException("outside planned raw256 footprint");
   Double cached=cells.get(key);if(cached!=null)return OptionalDouble.of(cached);
   source256++;var h=MacroGrid4.climateNode(stamp.world,key.x,key.z,256,scratch);
   if(h.isPresent())cells.put(key,h.getAsDouble());
   return h;
  }
  private void requireParent(K p){
   if(!allowedParents.contains(p))throw new IllegalArgumentException("outside planned planetary parent footprint");
  }
  private OptionalDouble node(Permit q){
   requireParent(q.parent);K co=corner(q.parent,q.corner);
   K key=new K(co.x+q.dx,co.z+q.dz);Double cached=nodes.get(key);
   if(cached!=null)return OptionalDouble.of(cached);
   source1024++;var h=MacroGrid4.planetaryNode(stamp.world,q.parent.x,q.parent.z,q.corner,q.dx,q.dz,scratch);
   if(h.isPresent())nodes.put(key,h.getAsDouble());
   return h;
  }
  private Optional<PlanetaryBlend.Triple> cornerValue(K p,int c){
   requireParent(p);K key=corner(p,c);var cached=corners.get(key);
   if(cached!=null)return Optional.of(cached);
   var n=gaussian(p,c,this::node);n.ifPresent(v->corners.put(key,v));return n;
  }
  Optional<SettledPlanet> planet(K p){
   requireActive();requireParent(p);
   var cached=settled.get(p);if(cached!=null)return Optional.of(cached);
   var a=new ArrayList<PlanetaryBlend.Corner>(4);
   for(int c=0;c<4;c++){
    var value=cornerValue(p,c);if(value.isEmpty())return Optional.empty();
    K k=corner(p,c);a.add(new PlanetaryBlend.Corner(stamp.world,k.x,k.z,value));
   }
   var n=PlanetaryBlend.blend(stamp.world,p.x,p.z,a).map(v->new SettledPlanet(stamp,p,v));
   n.ifPresent(v->settled.put(p,v));return n;
  }
  PlanetaryBlend.Triple read(K p,SettledPlanet value){
   requireActive();requireParent(p);return value.at(stamp,p);
  }
  private boolean prefill(Chunk ch,K diagnosticMissing){
   requireActive();var f=plan(ch);
   for(K k:f.cells){
    if(k.equals(diagnosticMissing)&&!cells.containsKey(k)){source256++;return false;}
    if(cell(k).isEmpty())return false;
   }
   for(Permit q:f.nodes.values())if(node(q).isEmpty())return false;
   for(CornerPermit q:f.corners.values())if(cornerValue(q.parent,q.corner).isEmpty())return false;
   return true;
  }
  Receipt publish(Chunk ch,Map<K,SettledPlanet> parentEvidence){
   requireActive();
   var f=plan(ch);var evidence=Map.copyOf(parentEvidence);
   if(!evidence.keySet().equals(f.parents))throw new IllegalArgumentException("incomplete or extra parent evidence");
   // Check identity before deriving any output and never request more upstream data here.
   var checked=new LinkedHashMap<K,PlanetaryBlend.Triple>();
   for(K p:f.parents)checked.put(p,read(p,evidence.get(p)));
   var selected=new LinkedHashMap<K,Double>();
   for(K k:f.cells){
    Double h=cells.get(k);if(h==null)throw new IllegalStateException("unsettled chunk source");
    selected.put(k,h);
   }
   var reader=new BudgetA2Consumer((x,z)->{var h=selected.get(new K(x,z));return h==null?OptionalDouble.empty():OptionalDouble.of(h);});
   var out=new LinkedHashMap<K,ParentSupport>();
   for(var e:checked.entrySet()){
    K p=e.getKey();
    out.put(p,new ParentSupport(reader.landFrac512(p.x,p.z).orElseThrow(),e.getValue()));
   }
   return new Receipt(stamp,f,selected,out);
  }
  @Override public void close(){requireOwner();scratch=null;cells.clear();nodes.clear();corners.clear();settled.clear();}
 }

 static final class Producer implements AutoCloseable {
  final Set<Chunk> scope;
  private final PlanetaryScope authority;
  final Map<K,Double> cells,nodes;
  final Map<K,PlanetaryBlend.Triple> corners;
  final Map<K,SettledPlanet> parents;
  final Set<K> allowedCells,allowedNodes,allowedParents,allowedCorners;
  Producer(WorldKey w,List<Chunk> chunks){
   if(chunks.isEmpty()||chunks.size()>4)throw new IllegalArgumentException("finite experiment scope");
   scope=Set.copyOf(chunks);
   var p=new HashSet<K>();var n=new HashSet<K>();var c=new HashSet<K>();var r=new HashSet<K>();
   var plans=new ArrayList<Footprint>();
   for(Chunk ch:scope){var f=new Footprint(ch);plans.add(f);r.addAll(f.cells);n.addAll(f.nodes.keySet());p.addAll(f.parents);c.addAll(f.corners.keySet());}
   allowedCells=Set.copyOf(r);allowedNodes=Set.copyOf(n);allowedParents=Set.copyOf(p);allowedCorners=Set.copyOf(c);
   authority=new PlanetaryScope(w,plans,allowedParents);
   cells=authority.cellsView();nodes=authority.nodesView();corners=authority.cornersView();parents=authority.settledView();
  }
  CacheStats cacheStats(){return authority.cacheStats();}
  long source256(){return authority.source256();}
  long source1024(){return authority.source1024();}
  // Test-only injection of absence cannot insert or relabel any source.
  K syntheticMissing;
  Optional<Receipt> build(Chunk ch){
   authority.requireOwner();
   if(authority.scratch==null||!scope.contains(ch))throw new IllegalArgumentException("closed/outside receipt scope");
   if(!authority.prefill(ch,syntheticMissing)){close();return Optional.empty();}
   var p=new LinkedHashMap<K,SettledPlanet>();
   for(K key:authority.plan(ch).parents){
    var v=authority.planet(key);if(v.isEmpty()){close();return Optional.empty();}p.put(key,v.orElseThrow());
   }
   if(!allowedCells.containsAll(cells.keySet())||!allowedNodes.containsAll(nodes.keySet())||!allowedCorners.containsAll(corners.keySet())||!allowedParents.containsAll(parents.keySet()))throw new AssertionError("scope exceeded");
   return Optional.of(authority.publish(ch,p));
  }
  @Override public void close(){authority.close();}
 }
}
