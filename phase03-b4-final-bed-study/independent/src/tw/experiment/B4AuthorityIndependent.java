package tw.experiment;
import java.util.*;
import java.nio.file.*;
import java.math.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage.Grid;
import tw.land.EpochSettlement;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;
public final class B4AuthorityIndependent{
 static final long GOLD=6542668978087074185L;
 static int checks,rejects;
 static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("unexpected accepted");}catch(IllegalArgumentException e){rejects++;}}
 static String h(double d){return Double.toHexString(d);}
 static InitialSurfaceH0.Mapping mapping(long seed){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
 static void run(long seed,int x0,int z0,List<String> raw,List<String> controls){
  var m=mapping(seed);var r=m.revision();var grid=new Grid(x0,z0,2,2,1);var cols=new ArrayList<Column>();for(int i=0;i<grid.size();i++)cols.add(grid.column(i));var h0=AirReferenceScope.sample(m,cols);
  var old=mapping(seed==GOLD?42:GOLD).revision();var fakeRev=new CandidateRevision(r.profile(),"CONTROLLED_NOT_REAL_Hn",r.epoch()+1);
  for(var c:cols){
   var s=h0.sampleAt(c);double top=s.bed().solidTopY().orElseThrow();var wb=discretize(r,c,s.bed(),s.water()).orElseThrow();
   ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.bed().revision().equals(r)&&s.prior().profile().equals(r.profile())&&s.prior().column().equals(c),"real H0");
   ck(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty()&&wb.waterBlockCount().isEmpty(),"unknown water");
   ck(wb.firstAirAboveSolidY()==new BigDecimal(top).setScale(0,RoundingMode.CEILING).intValueExact(),"original whole");
   var fakeBed=new BedCandidate(fakeRev,c,OptionalDouble.of(top+0.25));var fakeWater=new WaterCandidate(fakeRev,c,WaterState.UNKNOWN,OptionalDouble.empty());
   var accepted=discretize(fakeRev,c,fakeBed,fakeWater).orElseThrow();ck(accepted.bed()==fakeBed&&accepted.water()==fakeWater,"caller value only");
   bad(()->discretize(r,c,fakeBed,fakeWater));bad(()->discretize(old,c,s.bed(),s.water()));bad(()->discretize(r,new Column(c.x()+32,c.z()),s.bed(),s.water()));
   bad(()->InitialSurfaceH0.generate(m,fakeRev,c,s.prior()));bad(()->InitialSurfaceH0.generate(m,r,new Column(c.x()+32,c.z()),s.prior()));
   ck(h0.sampleAt(c)==s&&s.bed().solidTopY().orElseThrow()==top,"original unchanged");
   raw.add(seed+"\t"+c.x()+"\t"+c.z()+"\t"+h(s.prior().macroY().orElseThrow())+"\t"+s.prior().source().mode()+"\t"+h(top)+"\t"+wb.firstAirAboveSolidY()+"\tUNKNOWN\tUNKNOWN\tUNKNOWN\tNA");
   controls.add(seed+"\t"+c.x()+"\t"+c.z()+"\tPUBLIC_FAKE_REVISION\t"+h(top+0.25)+"\t"+accepted.firstAirAboveSolidY()+"\tNO_ACTUAL_Hn_AUTHORITY");
  }
  var e=E1AssumedSlopeTransport.bind(h0,r,grid);
  var u=e.run(new E1AssumedSlopeTransport.Scenario("B4-INDEPENDENT-UNKNOWN",r,grid,OptionalDouble.empty(),1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  ck(u.status()==E1AssumedSlopeTransport.StudyStatus.UNKNOWN_STOCK,"unknown stock");var ud=u.diagnostic().orElseThrow();
  ck(ud.opening().cells().stream().allMatch(c->c.stock()==Stock.UNKNOWN_STOCK&&c.exactMobileVolume()==null&&c.exactBedrockVolume()==null),"no numeric stock");
  ck(ud.publicationCheck().status()!=Status.VALIDATED_CLOSED&&ud.publicationCheck().next()==null,"unknown reject");
  var st=e.run(new E1AssumedSlopeTransport.Scenario("B4-INDEPENDENT-ASSUMED",r,grid,OptionalDouble.of(1),1,.125,BoundaryPolicy.SEALED_NO_FLUX));
  ck(st.status()==E1AssumedSlopeTransport.StudyStatus.MODEL_ASSUMED_PROVISIONAL,"assumed");
  var d=st.diagnostic().orElseThrow();ck(d.residual().status()==Status.PROVISIONAL_NO_PUBLISH&&d.publicationCheck().status()==Status.PROVISIONAL_NO_PUBLISH&&d.publicationCheck().next()==null,"no publish");
  ck(d.opening().cells().stream().allMatch(c->c.stock()==Stock.MODEL_ASSUMED&&c.exactMobileVolume().compareTo(BigDecimal.ONE)==0&&c.area()==1),"assumed units");
  ck(d.packets().size()==1,"single owner");
  // Deliberately mislabeled caller MODEL_ASSUMED numeric inputs, controlled only.
  var known=new ArrayList<Cell>();
  for(var c:d.opening().cells())known.add(new Cell(c.world(),c.key(),c.ownerX(),c.ownerZ(),c.worldZ(),c.area(),Domain.LAND,Stock.KNOWN,c.thickness()));
  var s0=d.opening();var cs=new Snapshot(s0.world(),s0.sourceStage(),s0.sourceVersion(),s0.iteration(),s0.declaredClosed(),known);
  var man=new EpochSettlement.Manifest(cs,d.manifest().owners(),d.topology(),d.manifest().alpha(),d.manifest().referenceLength());
  var oldP=d.packets().getFirst();var pk=new EpochSettlement.RegionPacket(oldP.owner(),cs.world(),cs.sourceStage(),cs.sourceVersion(),cs.iteration(),known,oldP.incidentFaces(),oldP.boundaries());
  var accepted=EpochSettlement.prepare(cs,man,List.of(pk));ck(accepted.status()==Status.VALIDATED_CLOSED&&accepted.next()!=null,"caller known numerical acceptance");
  ck(accepted.next().iteration()==1&&accepted.next().sourceVersion().equals(s0.sourceVersion()),"caller unchanged lineage label");
  ck(accepted.next().cells().stream().map(Cell::exactMobileVolume).reduce(BigDecimal.ZERO,BigDecimal::add).compareTo(BigDecimal.valueOf(4))==0,"exact closure");
  ck(accepted.next().cells().stream().anyMatch(c->c.exactMobileVolume().compareTo(BigDecimal.ONE)!=0),"controlled nonzero transfer");
  var mismatch=EpochSettlement.prepare(cs,man,d.packets());ck(mismatch.status()==Status.FAILED_NO_PUBLISH&&mismatch.next()==null,"mixed packet refused");
  var stale=EpochSettlement.prepare(accepted.next(),man,List.of(pk));ck(stale.status()==Status.FAILED_NO_PUBLISH&&stale.next()==null,"stale refused");
  var base=known.getFirst();var wide=new Cell(base.world(),new CellKey(x0,z0,x0+2,z0+2),base.ownerX(),base.ownerZ(),base.worldZ(),4,Domain.LAND,Stock.KNOWN,1);
  ck(wide.exactMobileVolume().compareTo(BigDecimal.valueOf(4))==0,"area times thickness");
  ck(wide.surfaceVolumeNumerator().divide(BigDecimal.valueOf(4)).compareTo(new BigDecimal(base.worldZ()))==0&&wide.surfaceVolumeNumerator().compareTo(new BigDecimal(base.worldZ()))!=0,"area4 volume not Y");
  controls.add(seed+"\t"+x0+"\t"+z0+"\tMODEL_ASSUMED_CLOSED\t"+u.status()+"\t"+st.status()+"\t"+d.publicationCheck().status());
  controls.add(seed+"\t"+x0+"\t"+z0+"\tCALLER_KNOWN_SAME_NUMBERS\t"+accepted.status()+"\t"+accepted.next().iteration()+"\tNO_ACTUAL_Hn_AUTHORITY");
  controls.add(seed+"\t"+x0+"\t"+z0+"\tAREA4_NUMERATOR\t"+wide.surfaceVolumeNumerator().toPlainString()+"\t"+new BigDecimal(base.worldZ()).toPlainString()+"\tNO_ACTUAL_Hn_AUTHORITY");
 }
 public static void main(String[]args)throws Exception{
  var raw=new ArrayList<String>();raw.add("seed\tx\tz\tmacroHex\tmacroMode\tH0Hex\tfirstFree\tactualWater\tactualMaterial\tHnStatus\tHnHex");
  var controls=new ArrayList<String>();controls.add("seed\tx\tz\tcontrol\tresultA\tresultB\trestriction");
  run(GOLD,20480,9216,raw,controls);run(42,-9264,-6176,raw,controls);
  Files.write(Path.of(args[0]),raw);Files.write(Path.of(args[1]),controls);System.out.printf("B4_AUTHORITY_INDEPENDENT checks=%d rejects=%d actual=%d controls=%d Hn=UNKNOWN%n",checks,rejects,raw.size()-1,controls.size()-1);
 }
}
