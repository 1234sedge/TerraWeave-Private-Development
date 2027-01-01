package tw.land;

import java.math.BigDecimal;
import java.util.*;
import tw.core.WorldKey;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

/** Independent synthetic test-only overlay on the frozen Java LAND authority.
 * Volumes are world-block^3. Nothing here declares actual material, water,
 * geomorphic rates, or a production mass inventory.
 */
public final class MobileLandAuthorityGate {
  private static final WorldKey W = new WorldKey("mobile009-B",6542668978087074185L,"overworld","S2b3c1");
  private static final double ALPHA=.125, REF=1;
  private static int checks, rejects;
  private record Fixture(Snapshot state, Face ab, Face ac, Face bc, TopologyInput graph) {}
  private static void ck(boolean yes,String msg){checks++;if(!yes)throw new AssertionError(msg);}
  private static BigDecimal d(String s){return new BigDecimal(s);}
  private static void eq(BigDecimal a,BigDecimal b,String msg){ck(a.compareTo(b)==0,msg+": "+a+" != "+b);}
  private static void reject(Runnable r,String msg){
    try{r.run();}catch(IllegalArgumentException|ArithmeticException ex){rejects++;return;}
    throw new AssertionError("expected rejection: "+msg);
  }
  private static void invalid(Settlement s,Status expected,String msg){
    ck(s.status()==expected&&s.next()==null&&s.regions().isEmpty()&&s.transfers().isEmpty()&&s.evidence()==null,msg);
    rejects++;
  }
  private static void invalid(Result r,String msg){
    ck(r.status()==Status.FAILED_NO_PUBLISH&&r.next()==null&&r.outputs().isEmpty()
      &&r.transfers().isEmpty()&&r.receipts().isEmpty(),msg);rejects++;
  }
  private static Cell cell(CellKey k,long owner,double y){
    return new Cell(W,k,owner,-9,y,k.area(),Domain.LAND,Stock.KNOWN,1);
  }
  private static Fixture fixture(long x,long z){
    // Literal T junction: A area 8; B and C area 4. Independent expected lengths/volumes.
    Cell a=cell(new CellKey(x,z,x+2,z+4),-7,84);
    Cell b=cell(new CellKey(x+2,z,x+4,z+2),-3,80);
    Cell c=cell(new CellKey(x+2,z+2,x+4,z+4),2,81);
    Snapshot s=new Snapshot(W,"H0_SYNTHETIC_LAND","v009",7,true,List.of(a,b,c));
    Face ab=new Face(W,a.key(),b.key(),Axis.X,x+2,z,z+2,1,true);
    Face ac=new Face(W,a.key(),c.key(),Axis.X,x+2,z+2,z+4,1,true);
    // Zero movement is still a mandatory physical interior obligation.
    Face bc=new Face(W,b.key(),c.key(),Axis.Z,z+2,x+2,x+4,0,true);
    return new Fixture(s,ab,ac,bc,SealedSyntheticFixture.graph(s,List.of(ab,ac,bc)));
  }
  private static TopologyInput graph(Snapshot s,List<Face> faces,List<Boundary> exterior){
    return new TopologyInput(s.world(),s.sourceStage(),s.sourceVersion(),faces,exterior);
  }
  private static Face piece(Face f,long l,long r){
    return new Face(f.world(),f.a(),f.b(),f.axis(),f.coordinate(),l,r,f.mobility(),f.verified());
  }
  private static TopologyInput split(Fixture f){
    long q=f.ab.begin()+1;
    return graph(f.state,List.of(f.bc,f.ac,piece(f.ab,q,f.ab.end()),piece(f.ab,f.ab.begin(),q)),f.graph.boundaries().reversed());
  }
  private static Map<CellKey,Owner> owners(Snapshot s,int pattern){
    var m=new TreeMap<CellKey,Owner>();
    for(int i=0;i<s.cells().size();i++){
      Cell c=s.cells().get(i);
      m.put(c.key(), switch(pattern){
        case 0 -> new Owner(c.ownerX(),c.ownerZ());
        case 1 -> new Owner(0,0); // a single owner
        case 2 -> new Owner(i==1?4:-2,7); // A and C grouped
        case 3 -> new Owner(i==0?-6:5,-4); // B and C grouped
        default -> throw new IllegalArgumentException("pattern");
      });
    }
    return m;
  }
  private static Manifest manifest(Snapshot s,TopologyInput t,int pattern){
    return new Manifest(s,owners(s,pattern),t,ALPHA,REF);
  }
  // Assemble only explicit owner claims; the frozen production solver audits them.
  private static List<RegionPacket> packets(Manifest m,boolean reverse){
    Snapshot s=m.expected();
    var groups=new TreeMap<Owner,List<Cell>>();
    for(Cell c:s.cells()){
      Owner o=m.owners().get(c.key());
      groups.computeIfAbsent(o,k->new ArrayList<>()).add(c.withOwner(o.x(),o.z()));
    }
    var out=new ArrayList<RegionPacket>();
    for(var entry:groups.entrySet()){
      Owner o=entry.getKey();List<Cell> cells=entry.getValue();
      List<Face> fs=m.topology().faces().stream()
        .filter(f->o.equals(m.owners().get(f.a()))||o.equals(m.owners().get(f.b()))).toList();
      List<Boundary> bs=m.topology().boundaries().stream().filter(b->o.equals(m.owners().get(b.cell()))).toList();
      out.add(new RegionPacket(o,s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),
        reverse?cells.reversed():cells,reverse?fs.reversed():fs,reverse?bs.reversed():bs));
    }
    return reverse?out.reversed():out;
  }
  private static Snapshot reversed(Snapshot s){
    return new Snapshot(s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),s.declaredClosed(),s.cells().reversed());
  }
  private static BigDecimal stock(Snapshot s){
    return s.cells().stream().map(Cell::exactMobileVolume).reduce(BigDecimal.ZERO,BigDecimal::add);
  }
  private static void auditGeometry(Fixture f){
    var keys=f.state.cells().stream().map(Cell::key).toList();
    for(TopologyInput t:List.of(f.graph,split(f))) {
      var ev=FaceTopology.audit(keys,t.faces(),t.boundaries());
      ck(ev.expectedInteriorSegments()==3&&ev.interiorLength()==6&&ev.expectedExteriorSegments()==7
        &&ev.sealedLength()==16&&ev.openLength()==0&&ev.unknownLength()==0&&ev.missingLength()==0,"literal T-junction exact topology");
    }
  }
  private static void expectedTransfers(Fixture f,List<Transfer> ts){
    ck(ts.size()==2,"mandatory zero face creates no transfer");
    var by = new HashMap<Face,Transfer>();
    for(var t:ts) ck(by.put(t.face(),t)==null,"one canonical transfer per face");
    Transfer ab=by.get(f.ab),ac=by.get(f.ac);
    ck(ab!=null&&ac!=null,"two exact physical recipients");
    ck(ab.donor().equals(f.ab.a())&&ab.receiver().equals(f.ab.b())
      &&ac.donor().equals(f.ac.a())&&ac.receiver().equals(f.ac.b()),"frozen descending direction");
    eq(new BigDecimal(ab.acceptedVolume()),d(".5"),"AB volume / world-block^3");
    eq(new BigDecimal(ac.acceptedVolume()),d(".375"),"AC volume / world-block^3");
  }
  private static void exactStock(Fixture f,Snapshot next,List<Output> out){
    ck(next.iteration()==8&&next.world().equals(W)&&next.sourceStage().equals(f.state.sourceStage())
      &&next.sourceVersion().equals(f.state.sourceVersion()),"epoch and source lineage retained");
    eq(stock(f.state),d("16"),"literal opening stock");
    eq(stock(next),d("16"),"exact global stock");
    var delta=List.of(d("-.875"),d(".5"),d(".375"));
    var remaining=List.of(d("7.125"),d("4.5"),d("4.375"));
    var by=new HashMap<CellKey,Output>();
    for(Output o:out)ck(by.put(o.next().key(),o)==null,"one output each");
    for(int i=0;i<3;i++){
      Cell old=f.state.cells().get(i);Output o=by.get(old.key());Cell n=o.next();
      ck(next.cells().contains(n)&&old.exactBedrockVolume().equals(n.exactBedrockVolume()),"fixed exact bedrock");
      eq(o.exactSignedVolume(),delta.get(i),"literal signed volume");
      eq(n.exactMobileVolume(),remaining.get(i),"literal closing stock");
      eq(n.exactMobileVolume().subtract(old.exactMobileVolume()),o.exactSignedVolume(),"independent stock change");
    }
  }
  private static void auditReceipts(Manifest m,Settlement r){
    var by=new HashMap<Face,List<Receipt>>();
    for(RegionOutput o:r.regions()){
      BigDecimal delta=o.cells().stream().map(Output::exactSignedVolume).reduce(BigDecimal.ZERO,BigDecimal::add);
      BigDecimal receiptSum=BigDecimal.ZERO;
      for(Receipt rec:o.receipts()){
        Transfer t=r.transfers().stream().filter(v->v.face().equals(rec.face())).findFirst().orElseThrow();
        Owner donor=m.owners().get(t.donor()), receiver=m.owners().get(t.receiver());
        boolean debit=rec.signedVolume().signum()<0;
        ck(rec.world().equals(m.expected().world())&&rec.sourceStage().equals(m.expected().sourceStage())
          &&rec.sourceVersion().equals(m.expected().sourceVersion())&&rec.iteration()==m.expected().iteration(),
          "receipt bound to frozen world/stage/version/epoch");
        ck(rec.donor().equals(t.donor())&&rec.receiver().equals(t.receiver())&&!donor.equals(receiver)
          &&o.owner().equals(debit?donor:receiver)&&rec.counterparty().equals(debit?receiver:donor),"actual endpoints and owner/counterparty");
        eq(rec.signedVolume().abs(),new BigDecimal(t.acceptedVolume()),"each receipt proves the actual one transfer");
        receiptSum=receiptSum.add(rec.signedVolume());by.computeIfAbsent(rec.face(),k->new ArrayList<>()).add(rec);
      }
      eq(delta,receiptSum,"owner net volume reconciles");
    }
    for(Transfer t:r.transfers()){
      List<Receipt> pair=by.getOrDefault(t.face(),List.of());
      if(m.owners().get(t.donor()).equals(m.owners().get(t.receiver())))ck(pair.isEmpty(),"internal move has no owner receipt");
      else {
        ck(pair.size()==2,"one debit plus one credit");
        eq(pair.get(0).signedVolume().add(pair.get(1).signedVolume()),BigDecimal.ZERO,"opposite signed pair");
      }
    }
  }
  // External synthetic material oracle, never passed to production LandResidual.
  private static void syntheticMass(Fixture f,Settlement r){
    // Assumed one bulk world-block^3 = one bulk m^3. Hypothetical solid densities
    // 2400 and 3000 kg/solid m^3; respective porosities 1/4, 1/2.
    BigDecimal rho1=d("2400").multiply(BigDecimal.ONE.subtract(d(".25")));
    BigDecimal rho2=d("3000").multiply(BigDecimal.ONE.subtract(d(".5")));
    eq(rho1,d("1800"),"lithology 1 effective kg/bulk m^3");
    eq(rho2,d("1500"),"lithology 2 effective kg/bulk m^3");
    var v1=new HashMap<CellKey,BigDecimal>();var v2=new HashMap<CellKey,BigDecimal>();
    var a=f.state.cells().get(0).key();var b=f.state.cells().get(1).key();var c=f.state.cells().get(2).key();
    // A 50/50 bulk mix. B pure type1, C pure type2. Real opening stock from fixture.
    v1.put(a,d("4"));v2.put(a,d("4"));v1.put(b,d("4"));v2.put(b,BigDecimal.ZERO);
    v1.put(c,BigDecimal.ZERO);v2.put(c,d("4"));
    BigDecimal movedKg=BigDecimal.ZERO;
    for(Transfer t:r.transfers()){
      ck(t.donor().equals(a),"oracle assumes only A donates");
      BigDecimal half=new BigDecimal(t.acceptedVolume()).divide(d("2"));
      for(var m:List.of(v1,v2)){m.merge(t.donor(),half.negate(),BigDecimal::add);m.merge(t.receiver(),half,BigDecimal::add);}
      BigDecimal kg=half.multiply(rho1).add(half.multiply(rho2));movedKg=movedKg.add(kg);
      eq(kg,t.receiver().equals(b)?d("825"):d("618.75"),"literal mass conversion per actual volume transfer");
    }
    BigDecimal totalKg=BigDecimal.ZERO,species1=BigDecimal.ZERO,species2=BigDecimal.ZERO;
    for(Cell n:r.next().cells()){
      BigDecimal u=v1.get(n.key()),v=v2.get(n.key());
      ck(u.signum()>=0&&v.signum()>=0,"nonnegative synthetic constituent stock");
      eq(u.add(v),n.exactMobileVolume(),"external bulk substock matches real closing volume");
      species1=species1.add(u);species2=species2.add(v);totalKg=totalKg.add(u.multiply(rho1)).add(v.multiply(rho2));
    }
    eq(species1,d("8"),"synthetic type1 bulk conserved");eq(species2,d("8"),"synthetic type2 bulk conserved");
    eq(totalKg,d("26400"),"synthetic mass conserved");eq(movedKg,d("1443.75"),"synthetic paired moved mass total");
  }
  private static void physical(Snapshot a,Snapshot b){
    ck(a.iteration()==b.iteration()&&a.cells().size()==b.cells().size(),"physical extent");
    for(int i=0;i<a.cells().size();i++)ck(a.cells().get(i).withOwner(0,0).equals(b.cells().get(i).withOwner(0,0)),
      "partition independent physical authority");
  }
  private static void replay(Fixture f)throws Exception{
    auditGeometry(f);
    Result direct=step(f.state,f.graph,ALPHA,REF);
    ck(direct.status()==Status.VALIDATED_CLOSED,"frozen direct Java kernel");
    expectedTransfers(f,direct.transfers());exactStock(f,direct.next(),direct.outputs());
    ck(direct.equals(step(reversed(f.state),split(f),ALPHA,REF)),"exact split/reverse kernel");
    for(int pattern=0;pattern<4;pattern++){
      Manifest m=manifest(f.state,f.graph,pattern),n=manifest(f.state,split(f),pattern);
      Settlement r=prepare(f.state,m,packets(m,false)),q=prepare(reversed(f.state),n,packets(n,true));
      ck(r.status()==Status.VALIDATED_CLOSED&&r.equals(q),"exact order and submitted sub-face invariant");
      physical(direct.next(),r.next());expectedTransfers(f,r.transfers());auditReceipts(m,r);
      exactStock(f,r.next(),r.regions().stream().flatMap(x->x.cells().stream()).toList());
      syntheticMass(f,r);
      byte[] encoded=CheckpointCodec.encode(r.next());
      ck(CheckpointCodec.decode(encoded).equals(r.next())&&Arrays.equals(encoded,CheckpointCodec.encode(reversed(r.next()))),
        "real exact canonical checkpoint, order invariant");
    }
  }
  private static RegionPacket changed(RegionPacket p,WorldKey w,String stage,String version,long epoch,List<Cell> cells,List<Face> faces){
    return new RegionPacket(p.owner(),w,stage,version,epoch,cells,faces,p.boundaries());
  }
  private static void gates(Fixture f){
    Snapshot s=f.state;
    var bs=f.graph.boundaries();var ab=f.ab;var ac=f.ac;var bc=f.bc;
    // Same geometry with swapped endpoints is canonical, not a new transaction identity.
    Face alias=new Face(W,ab.b(),ab.a(),ab.axis(),ab.coordinate(),ab.begin(),ab.end(),ab.mobility(),ab.verified());
    ck(alias.equals(ab),"alias canonicalized");
    invalid(step(s,graph(s,List.of(ab,alias,ac,bc),bs),ALPHA,REF),"duplicate physical alias");
    invalid(step(s,graph(s,List.of(ab,ac),bs),ALPHA,REF),"missing zero-mobility BC");
    invalid(step(s,graph(s,List.of(piece(ab,ab.begin(),ab.begin()+1),ac,bc),bs),ALPHA,REF),"half AB gap");
    invalid(step(s,graph(s,List.of(ab,piece(ab,ab.begin(),ab.begin()+1),ac,bc),bs),ALPHA,REF),"subface overlap");
    reject(()->new Face(W,ab.a(),ab.b(),ab.axis(),ab.coordinate()+1,ab.begin(),ab.end(),1,true),"phantom face line");
    WorldKey foreign=new WorldKey(W.identity(),42L,W.dimension(),W.rules());
    invalid(step(s,graph(s,List.of(new Face(foreign,ab.a(),ab.b(),ab.axis(),ab.coordinate(),ab.begin(),ab.end(),1,true),ac,bc),bs),ALPHA,REF),"foreign face");
    for(BoundaryPolicy policy:List.of(BoundaryPolicy.OPEN,BoundaryPolicy.UNKNOWN)){
      var exterior=new ArrayList<>(bs);Boundary b=exterior.getFirst();
      exterior.set(0,new Boundary(W,b.cell(),b.axis(),b.coordinate(),b.begin(),b.end(),policy));
      Manifest m=manifest(s,graph(s,f.graph.faces(),exterior),0);
      invalid(prepare(s,m,packets(m,false)),Status.INCOMPLETE_DOMAIN_NO_PUBLISH,"conditional "+policy+" cannot commit");
    }
    Manifest missing=manifest(s,graph(s,f.graph.faces(),bs.subList(1,bs.size())),0);
    invalid(prepare(s,missing,packets(missing,false)),Status.INCOMPLETE_DOMAIN_NO_PUBLISH,"missing exterior declaration");
    Manifest m=manifest(s,f.graph,0);List<RegionPacket> ps=packets(m,false);RegionPacket p=ps.getFirst();
    var mutations=List.of(
      changed(p,foreign,p.sourceStage(),p.sourceVersion(),p.iteration(),p.cells(),p.incidentFaces()),
      changed(p,new WorldKey(W.identity(),W.seed(),W.dimension(),"foreign-rules"),p.sourceStage(),p.sourceVersion(),p.iteration(),p.cells(),p.incidentFaces()),
      changed(p,W,"other-stage",p.sourceVersion(),p.iteration(),p.cells(),p.incidentFaces()),
      changed(p,W,p.sourceStage(),"foreign-version",p.iteration(),p.cells(),p.incidentFaces()),
      changed(p,W,p.sourceStage(),p.sourceVersion(),p.iteration()-1,p.cells(),p.incidentFaces()),
      changed(p,W,p.sourceStage(),p.sourceVersion(),p.iteration(),p.cells(),List.of())
    );
    for(RegionPacket mut:mutations){
      var supplied=new ArrayList<>(ps);supplied.set(0,mut);
      invalid(prepare(s,m,supplied),Status.FAILED_NO_PUBLISH,"wrong packet authority or incomplete incidence");
    }
    var r=prepare(s,m,ps);
    invalid(prepare(r.next(),m,ps),Status.FAILED_NO_PUBLISH,"stale manifest");
    invalid(prepare(r.next(),manifest(r.next(),f.graph,0),ps),Status.FAILED_NO_PUBLISH,"old packets new epoch");
    Cell old=s.cells().getFirst();Cell altered=new Cell(W,old.key(),old.ownerX(),old.ownerZ(),old.worldZ(),old.area(),Domain.LAND,Stock.KNOWN,.5);
    var changed=new Snapshot(W,s.sourceStage(),s.sourceVersion(),s.iteration(),true,List.of(altered,s.cells().get(1),s.cells().get(2)));
    invalid(prepare(changed,m,ps),Status.FAILED_NO_PUBLISH,"same-epoch inventory changed");
  }
  public static void main(String[] args)throws Exception{
    // Translation including crossing zero and distant negative coordinates, no fixed world data.
    long[][] shifts={{-4,-4},{-2,-2},{0,0},{-1025,127},{30001,-30004},{-29999996L,-29999996L}};
    for(long[] shift:shifts)replay(fixture(shift[0],shift[1]));
    gates(fixture(-4,-4));
    System.out.printf("MOBILE_LAND_AUTHORITY_PASS checks=%d rejects=%d layouts=%d ownerPatterns=4 split/reverse=true stock=16 moved=0.875%n",
      checks,rejects,shifts.length);
    System.out.println("MASS_EXTERNAL_SYNTHETIC bulk_m3_per_world_block3=1 solid_densities=2400,3000 porosities=.25,.5 initial_final_kg=26400 paired_moved_kg=1443.75");
    System.out.println("NOT_MODELED real_lithology_mass/soil/water/time/sediment_physics/receipt_submission_API; Receipt reporting only; no MC or new persistent transaction.");
  }
}
