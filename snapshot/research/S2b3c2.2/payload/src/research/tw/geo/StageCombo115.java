package tw.geo;
import java.util.*;import java.nio.file.*;import java.security.*;import java.lang.management.*;import com.sun.management.ThreadMXBean;
import tw.core.WorldKey;import tw.climate.RossbyBackground;import tw.climate.SeasonalWind;
import static tw.geo.ChunkSupportBudget.*;
public final class StageCombo115{
 static final ThreadMXBean MX=(ThreadMXBean)ManagementFactory.getThreadMXBean();
 static final long[] SEEDS={6542668978087074185L,42,-6139345139156314073L};
 record Mark(long cpu,long wall,long alloc){}
 static Mark now(){return new Mark(MX.getCurrentThreadCpuTime(),System.nanoTime(),MX.getCurrentThreadAllocatedBytes());}
 static Mark delta(Mark a){var b=now();return new Mark(b.cpu-a.cpu,b.wall-a.wall,b.alloc-a.alloc);}
 static void metric(long seed,String stage,Mark m,Owner a){
  var mem=a.cacheStats();
  System.out.printf("M\t%d\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d%n",seed,stage,m.cpu,m.wall,m.alloc,mem.hits(),mem.misses(),a.raw256.size(),a.raw1024.size(),a.corners.size(),a.planetary.size(),a.rossby.size(),a.rossLand,a.rossElev,a.windLand,a.windRossby,a.blocked);
 }
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" actual="+Double.toHexString(a)+" old="+Double.toHexString(b));}
 static K k(int x,int z){return new K(x,z);}
 static final class Owner implements AutoCloseable{
  final WorldKey world;final Set<K> targets,raw256Allowed;final Chunk plannedChunk;
  final Set<K> rossAllowed,planetAllowed;
  private final PlanetaryScope authority;
  private boolean verifying;
  private final Map<K,Double> rossbyCache=new LinkedHashMap<>();
  final Map<K,Double> raw256,raw1024,rossby=Collections.unmodifiableMap(rossbyCache);
  final Map<K,PlanetaryBlend.Triple> corners;
  final Map<K,SettledPlanet> planetary;
  long rossLand,rossElev,windLand,windRossby,blocked;
  Owner(WorldKey world,Set<K> targets){this(world,targets,null);}
  Owner(WorldKey world,Footprint f){this(world,f.parents,f);}
  private Owner(WorldKey world,Set<K> targets,Footprint plan){
   this.world=world;this.targets=Set.copyOf(targets);
   this.raw256Allowed=plan==null?Set.of():plan.cells;this.plannedChunk=plan==null?null:plan.chunk;
   var ross=new HashSet<K>();
   for(K t:targets){ross.add(t);for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}})ross.add(k(t.x()+d[0],t.z()+d[1]));}
   rossAllowed=Set.copyOf(ross);var planets=new HashSet<>(rossAllowed);
   for(K t:rossAllowed){for(int d:new int[]{2,5,9,14})for(int z:new int[]{-2,0,2}){planets.add(k(t.x()-d,t.z()+z));planets.add(k(t.x()+d,t.z()+z));}
    for(int n=0;n<10;n++)for(int z=-1;z<=1;z++)planets.add(k(t.x()-n,t.z()+z));}
   planetAllowed=Set.copyOf(planets);
   authority=new PlanetaryScope(world,plan==null?List.of():List.of(plan),planetAllowed);
   raw256=authority.cellsView();raw1024=authority.nodesView();corners=authority.cornersView();planetary=authority.settledView();
  }
  private void requireActive(){
   authority.requireActive();
   if(verifying)throw new IllegalStateException("reentrant stage verification");
  }
  CacheStats cacheStats(){return authority.cacheStats();}
  boolean legal(K p){return p.x()>=-117188&&p.x()<=117187&&p.z()>=-117188&&p.z()<=117187;}
  OptionalDouble node256(K k){requireActive();return authority.cell(k);}
  private Optional<SettledPlanet> settle(K p){
   requireActive();ck(planetAllowed.contains(p),"outside proven role footprint");
   if(!legal(p)){blocked++;return Optional.empty();}
   return authority.planet(p);
  }
  Optional<PlanetaryBlend.Triple> planet(K p){return settle(p).map(v->authority.read(p,v));}
  Receipt publish(Chunk ch){
   requireActive();
   if(!ch.equals(plannedChunk))throw new IllegalArgumentException("outside planned receipt chunk");
   var p=new LinkedHashMap<K,SettledPlanet>();
   for(K k:authority.planParents(ch))p.put(k,settle(k).orElseThrow());
   return authority.publish(ch,p);
  }
  OptionalDouble ross(K p){
   requireActive();
   ck(rossAllowed.contains(p),"outside actual wind Rossby footprint");
   if(!legal(p)){blocked++;return OptionalDouble.empty();}
   Double old=rossbyCache.get(p);if(old!=null)return OptionalDouble.of(old);
   var n=RossbyBackground.evaluate(world,p.x(),p.z(),q->{
    ck(q.world().equals(world),"B1 owner");K x=k(q.x(),q.z());int dx=x.x()-p.x(),dz=x.z()-p.z();
    if(q.role()==RossbyBackground.Role.LAND){rossLand++;ck((dx==0&&dz==0)||(Set.of(2,5,9,14).contains(Math.abs(dx))&&Set.of(-2,0,2).contains(dz)),"B1 land role coordinate");}
    else{rossElev++;ck(dx<=0&&dx>=-9&&Math.abs(dz)<=1,"B1 elev role coordinate");}
    return planet(x).map(v->new RossbyBackground.Receipt(q,q.role()==RossbyBackground.Role.LAND?v.land():v.elevation()));
   });if(n.isPresent())rossbyCache.put(p,n.getAsDouble());return n;
  }
  Optional<SeasonalWind.Directions> wind(K p,int season,java.util.function.BiConsumer<SeasonalWind.Request,Double> verify){
   requireActive();
   ck(targets.contains(p),"target outside scope");
   return SeasonalWind.evaluate(world,p.x(),p.z(),season,q->{
    requireActive();
    ck(q.world().equals(world),"B2 owner");K x=k(q.x(),q.z());int d=Math.abs(x.x()-p.x())+Math.abs(x.z()-p.z());
    OptionalDouble value;if(q.role()==SeasonalWind.Role.LAND){windLand++;ck(d==1,"B2 land neighbor");var v=planet(x);value=v.isPresent()?OptionalDouble.of(v.orElseThrow().land()):OptionalDouble.empty();}
    else{windRossby++;ck(d<=1,"B2 Rossby neighbor");value=ross(x);}
    if(value.isEmpty())return Optional.empty();
    verifying=true;
    try{verify.accept(q,value.getAsDouble());}finally{verifying=false;}
    requireActive(); // A verifier can close, but cannot run a nested stage.
    return Optional.of(new SeasonalWind.Receipt(q,value.getAsDouble()));
   });
  }
  void cap(){
   requireActive();
   ck(raw256Allowed.containsAll(raw256.keySet())&&planetAllowed.containsAll(planetary.keySet())&&rossAllowed.containsAll(rossby.keySet()),"scope parent/raw256");
   ck(planetary.size()<=planetAllowed.size()&&corners.size()<=planetAllowed.size()*4&&raw1024.size()<=planetAllowed.size()*84,"bounded stage maps");
  }
  public void close(){authority.close();rossbyCache.clear();}
 }
 record Expect(String role,K coord,double value){}
 record NativeKey(long seed,K target,int season){}
 record WindExpected(List<Expect> receipts,double g,double pole,double[] direction){}
 static Map<NativeKey,WindExpected> load(Path p)throws Exception{
  var out=new LinkedHashMap<NativeKey,WindExpected>();var req=new HashMap<NativeKey,List<Expect>>();
  for(String line:Files.readAllLines(p)){String[] a=line.split("\t");var key=new NativeKey(Long.parseLong(a[1]),k(Integer.parseInt(a[2]),Integer.parseInt(a[3])),Integer.parseInt(a[4]));
   if(a[0].equals("RECEIPT")){var r=req.computeIfAbsent(key,m->new ArrayList<>());ck(r.size()==Integer.parseInt(a[5]),"original order");r.add(new Expect(a[6],k(Integer.parseInt(a[7]),Integer.parseInt(a[8])),Double.parseDouble(a[9])));}
   else if(a[0].equals("PARENT")){double[] v=new double[6];for(int i=0;i<6;i++)v[i]=Double.parseDouble(a[7+i]);var old=out.put(key,new WindExpected(List.copyOf(req.remove(key)),Double.parseDouble(a[5]),Double.parseDouble(a[6]),v));ck(old==null,"duplicate");}
   else throw new AssertionError("native row");
  }ck(out.size()==24&&req.isEmpty(),"original count");return out;
 }
 static void feed(MessageDigest m,Object x){m.update(String.valueOf(x).getBytes(java.nio.charset.StandardCharsets.UTF_8));m.update((byte)0);}
 static String macro(Owner a,Chunk ch)throws Exception{
  a.requireActive();if(!ch.equals(a.plannedChunk))throw new IllegalArgumentException("outside planned macro chunk");
  var md=MessageDigest.getInstance("SHA-256");int volcano=0;
  for(int z=ch.wz();z<ch.wz()+16;z++)for(int x=ch.wx();x<ch.wx()+16;x++){
   var row=a.authority.macro(ch,x,z);
   ck(row.heightY().isPresent(),"macro unknown");if(row.mode()==MacroGrid4.Mode.VOLCANO_EXACT)volcano++;
   feed(md,row.mode());feed(md,row.position());feed(md,Long.toHexString(Double.doubleToRawLongBits(row.heightY().getAsDouble())));
  }String d=HexFormat.of().formatHex(md.digest());System.out.printf("H\t%d\t%s\t%d%n",a.world.seed(),d,volcano);return d;
 }
 record Seasonal(SeasonalWind.Directions summer,SeasonalWind.Directions winter){}
 public static void main(String[]args)throws Exception{
  MX.setThreadCpuTimeEnabled(true);MX.setThreadAllocatedMemoryEnabled(true);var old=load(Path.of(args[0]));
  Chunk ch=new Chunk(-18000,-13824);Footprint f=new Footprint(ch);int checks=0;
  for(long seed:SEEDS){var world=new WorldKey("combo115",seed,"overworld","A2c+B1+B2");Mark t=now();var a=new Owner(world,f);metric(seed,"scope-setup",delta(t),a);
   Receipt receipt;Map<K,Seasonal> seasons;
   try(a){
    t=now();String macro=macro(a,ch);var mt=delta(t);metric(seed,"macro256",mt,a);
    // Actual previous 09.13 public shape. Independent native wind probe
    // validates all source roles; the macro height stays a separate authority.
    for(K k:f.cells)ck(k!=null,"footprint");
    t=now();for(K k:f.cells)ck(a.node256(k).isPresent(),"actual local 256 missing");
    receipt=a.publish(ch);metric(seed,"local-A2c",delta(t),a);
    t=now();var windMap=new LinkedHashMap<K,Seasonal>();
    for(K p:f.parents){var v=new ArrayList<SeasonalWind.Directions>();
     for(int season:new int[]{1,-1}){NativeKey key=new NativeKey(seed,p,season);WindExpected e=old.get(key);ck(e!=null,"original parent");
      var lat=tw.core.ZonalForcing.backgroundAtModelZ(seed,p.z()*512.0+256.0);bit(lat.geographicLatitudeFraction(),e.g,"latitude");bit(lat.polewardSign(),e.pole,"pole");checks+=2;
      int[] i={0};
      var d=a.wind(p,season,(req,h)->{Expect q=e.receipts.get(i[0]++);ck(q.role.equals(req.role().name())&&q.coord.equals(k(req.x(),req.z())),"exact old B2 role/order");bit(h,q.value,"actual composed source value");});
      ck(i[0]==9&&d.isPresent(),"actual wind output");checks+=18;
      var b=d.orElseThrow();double[] fields={b.surfaceUpwindX(),b.surfaceUpwindZ(),b.surfaceDownwindX(),b.surfaceDownwindZ(),b.upperUpwindX(),b.upperUpwindZ()};
      for(int j=0;j<6;j++){bit(fields[j],e.direction[j],"actual original pressure wind");checks++;}
      v.add(b);System.out.printf("W\t%d\t%d\t%d\t%d\t%s%n",seed,p.x(),p.z(),season,b);
     }
     windMap.put(p,new Seasonal(v.get(0),v.get(1)));
    }
    seasons=Map.copyOf(windMap);a.cap();metric(seed,"B1B2-low-frequency",delta(t),a);
    // Never fake a coast14 or interpolate B2 into unimplemented weather.
    t=now();var rows=BudgetExperiment114.consume(world,ch,receipt);var md=MessageDigest.getInstance("SHA-256");int column=0;
    for(int z=ch.wz();z<ch.wz()+16;z++)for(int x=ch.wx();x<ch.wx()+16;x++){var r=rows.get(column++);feed(md,r);for(K p:bilinear(x*2.0,z*2.0,512))feed(md,seasons.get(p));}
    metric(seed,"column-geographic+wind-receipt-read-only",delta(t),a);System.out.printf("D\t%d\t%s\t%d%n",seed,HexFormat.of().formatHex(md.digest()),column);
   }
   ck(!a.cacheStats().active()&&a.raw1024.isEmpty(),"scope close");ck(BudgetExperiment114.consume(world,ch,receipt).size()==256&&seasons.size()==4,"immutable receipt after close");
   // Legitimate edge target, but B1/B2 remote role must remain blocked by
   // current A2c parent scope. No expanded raw query dispatched.
   var edge=k(117187,117187);try(var b=new Owner(world,Set.of(edge))){var u=b.wind(edge,1,(q,v)->{});ck(u.isEmpty()&&b.blocked>0,"actual remote edge blocked");System.out.printf("EDGE\t%d\t%d\t%d\t%d%n",seed,b.blocked,b.raw1024.size(),b.planetary.size());}
  }
  ck(checks==624,"actual old assertion count "+checks);System.err.printf("PASS actual stage combination 12 parents/24 seasonal/216 real native role receipts/624 checks; 768 columns macro+local geo; 3 remote edge blocked, no ocean/P/hRaw%n");
 }
}
