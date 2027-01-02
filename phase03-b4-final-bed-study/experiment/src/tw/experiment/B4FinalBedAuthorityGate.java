package tw.experiment;

import java.util.*;
import java.nio.file.*;
import java.math.BigDecimal;
import java.security.MessageDigest;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.land.LandResidual;
import tw.land.EpochSettlement;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/** Research evidence only. No final-bed producer, material assumption,
 * persistent publication, Minecraft adapter or new authority API. */
public final class B4FinalBedAuthorityGate {
    static final long GOLD=6542668978087074185L;
    static final String SHA="bcc83d84fd2b7b802979b96364ff6cda09e34d0edabe8f2a16e4614700312c9c";
    static final String HEADER="seed\tx\tz\tidentity\trules\tproducerVersion\tmacroMode\tmacroYHex\tH0Status\tH0Hex\tcontinuousMetricStatus\tfirstFreeSolidBoundary\twholeMetricStatus\tactualWater\tactualMaterial\tstatus";
    static int checks,rejects;
    record Site(long seed,int x,int z){}
    record Key(long seed,Column c){}
    static final List<Site> SITES=List.of(new Site(GOLD,20480,9216),new Site(42,-9264,-6176));
    static List<Column> cols(Site s){return List.of(new Column(s.x,s.z),new Column(s.x+1,s.z),new Column(s.x,s.z+1),new Column(s.x+1,s.z+1));}
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){rejects++;return;}throw new AssertionError("expected rejection");}
    static InitialSurfaceH0.Mapping mapping(long seed){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
    static String hx(double y){return Double.toHexString(y);}
    static String join(Object... f){return String.join("\t",Arrays.stream(f).map(Object::toString).toList());}
    static Map<Key,String[]> baseline(Path p)throws Exception{
        ck(SHA.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)))),"B3 frozen table");
        var wanted=new HashSet<Key>();for(var s:SITES)for(var c:cols(s))wanted.add(new Key(s.seed,c));
        var out=new HashMap<Key,String[]>();
        try(var in=Files.newBufferedReader(p)){
            ck(HEADER.equals(in.readLine()),"B3 schema");String line;
            while((line=in.readLine())!=null){var f=line.split("\t",-1);if(f.length!=16)throw new IllegalArgumentException("B3 row extent");
                var k=new Key(Long.parseLong(f[0]),new Column(Integer.parseInt(f[1]),Integer.parseInt(f[2])));
                if(wanted.contains(k))ck(out.putIfAbsent(k,f)==null,"duplicate B3 target");
            }
        }
        ck(out.keySet().equals(wanted),"all eight fixed B3 targets");return out;
    }
    static String witness(AirReferenceScope owner,Column c,String[] old){
        var rev=owner.revision();var p=rev.profile();var w=p.world();var h=owner.sampleAt(c);
        ck(h==owner.sampleAt(c),"actual owner object");
        ck(h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&h.stage().equals(InitialSurfaceH0.STAGE),"initial stage only");
        ck(h.bed().revision().equals(rev)&&h.water().revision().equals(rev)&&h.bed().column().equals(c)&&h.water().column().equals(c)
            &&h.prior().column().equals(c)&&h.prior().profile().equals(p)&&h.prior().source().world().equals(w),"full source identity");
        ck(h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"water absent");
        var b=discretize(rev,c,h.bed(),h.water()).orElseThrow();double y=h.bed().solidTopY().orElseThrow();
        ck(b.bed()==h.bed()&&b.water()==h.water(),"same actual source object");
        ck(b.waterBlockCount().isEmpty()&&b.highestWaterBlockY().isEmpty()&&b.continuousWaterDepth().isEmpty(),"no numeric water");
        ck(y>p.minBlockY()&&b.firstAirAboveSolidY()<p.maxBlockYExclusive()&&b.firstAirAboveSolidY()==(int)Math.ceil(y)&&b.highestSolidBlockY().orElseThrow()==b.firstAirAboveSolidY()-1,"original candidate quantization");
        ck(old[3].equals(w.identity())&&old[4].equals(w.rules())&&old[5].equals(rev.producerVersion())
            &&old[6].equals(h.prior().source().mode().name())&&old[7].equals(hx(h.prior().macroY().orElseThrow()))
            &&old[8].equals(h.status().name())&&old[9].equals(hx(y))&&old[10].equals("VALID")&&old[11].equals(Integer.toString(b.firstAirAboveSolidY()))
            &&old[12].equals("VALID")&&old[13].equals("UNKNOWN")&&old[14].equals("UNKNOWN")&&old[15].equals("FINITE_GEOMETRY_ONLY"),"B3 exact bits and scope");
        // Existing actual-air surface values must also remain empty.
        var air=owner.reference(rev,c,Optional.empty(),new AirReferenceScope.Scenario("b4-source-only-control",1,1));
        ck(air.source()==h&&air.actualWaterState()==WaterState.UNKNOWN&&air.actualWaterHeadY().isEmpty()&&air.actualAirSurfaceY().isEmpty()&&air.actualAirSampleY().isEmpty(),"same source and unresolved air");
        return join(w.seed(),c.x(),c.z(),w.identity(),w.dimension(),w.rules(),p.version(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY(),
                rev.producerVersion(),rev.epoch(),h.prior().source().sourceStage(),h.prior().source().sourceVersion(),h.prior().source().mode(),hx(h.prior().macroY().orElseThrow()),
                h.stage(),h.status(),hx(y),b.firstAirAboveSolidY(),b.highestSolidBlockY().orElseThrow(),h.water().state(),"NA","NA","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN","UNKNOWN",
                "NA","HOLD_NO_HN_PRODUCER_OR_SOURCE_STOCK");
    }
    static String bedControls(AirReferenceScope owner,Column c){
        var rev=owner.revision();var h=owner.sampleAt(c);double y=h.bed().solidTopY().orElseThrow();
        var same=new BedCandidate(rev,c,OptionalDouble.of(y));var diff=new BedCandidate(rev,c,OptionalDouble.of(y+1));
        var sb=discretize(rev,c,same,h.water()).orElseThrow();var db=discretize(rev,c,diff,h.water()).orElseThrow();
        ck(same.equals(h.bed())&&same!=h.bed()&&sb.bed()==same,"value-equal record not owned H0");
        ck(db.bed()==diff&&db.firstAirAboveSolidY()>sb.firstAirAboveSolidY(),"same revision arbitrary legal candidate");
        var label=new CandidateRevision(rev.profile(),"CONTROL_ONLY_UNVERIFIED_Hn_LABEL",rev.epoch()+1);
        var lb=new BedCandidate(label,c,OptionalDouble.of(y+1));var lw=new WaterCandidate(label,c,WaterState.UNKNOWN,OptionalDouble.empty());
        var renamed=discretize(label,c,lb,lw).orElseThrow();
        ck(renamed.bed()==lb&&renamed.firstAirAboveSolidY()==db.firstAirAboveSolidY(),"label not physical provenance");
        bad(()->discretize(rev,c,lb,h.water()));
        bad(()->discretize(label,c,h.bed(),lw));
        bad(()->discretize(rev,new Column(c.x()+1,c.z()),h.bed(),h.water()));
        bad(()->discretize(mapping(rev.profile().world().seed()==42?GOLD:42).revision(),c,h.bed(),h.water()));
        bad(()->owner.sampleAt(new Column(c.x()-1,c.z())));
        ck(discretize(rev,c,new BedCandidate(rev,c,OptionalDouble.empty()),h.water()).isEmpty(),"unknown bed stays unknown");
        ck(owner.sampleAt(c)==h&&h.bed().solidTopY().orElseThrow()==y,"control no mutation");
        return join(rev.profile().world().seed(),c.x(),c.z(),hx(y),hx(y+1),sb.firstAirAboveSolidY(),db.firstAirAboveSolidY(),renamed.firstAirAboveSolidY(),"NUMERIC_CONVERSION_ACCEPTED_NO_AUTHORITY","HOLD","NO_HN_SOURCE");
    }
    // One controlled arithmetic cell. Never assert real soil or persist.
    static List<String> stockControls(AirReferenceScope owner,Column c){
        var w=owner.revision().profile().world();double y=owner.sampleAt(c).bed().solidTopY().orElseThrow();
        var k=new LandResidual.CellKey(c.x(),c.z(),(long)c.x()+1,(long)c.z()+1);
        int ox=Math.floorDiv(c.x(),16),oz=Math.floorDiv(c.z(),16);var o=new EpochSettlement.Owner(ox,oz);var out=new ArrayList<String>();
        for(var stock:List.of(LandResidual.Stock.KNOWN,LandResidual.Stock.MODEL_ASSUMED,LandResidual.Stock.UNKNOWN_STOCK)){
            boolean unknown=stock==LandResidual.Stock.UNKNOWN_STOCK;
            var cell=new LandResidual.Cell(w,k,ox,oz,y,1,unknown?LandResidual.Domain.UNKNOWN_DOMAIN:LandResidual.Domain.LAND,stock,unknown?Double.NaN:1);
            if(unknown)ck(cell.exactMobileVolume()==null&&cell.exactBedrockVolume()==null,"unknown not zero");
            else ck(cell.exactMobileVolume().compareTo(BigDecimal.ONE)==0&&cell.surfaceVolumeNumerator().compareTo(new BigDecimal(y))==0,"caller numeric stock exact");
            String st="CONTROL_ONLY_NO_PHYSICAL_SOURCE",v="b4-single-cell-numeric-stock-control";
            var old=new LandResidual.Snapshot(w,st,v,0,true,List.of(cell));
            var bounds=List.of(new LandResidual.Boundary(w,k,LandResidual.Axis.X,c.x(),c.z(),(long)c.z()+1,LandResidual.BoundaryPolicy.SEALED_NO_FLUX),
                new LandResidual.Boundary(w,k,LandResidual.Axis.X,(long)c.x()+1,c.z(),(long)c.z()+1,LandResidual.BoundaryPolicy.SEALED_NO_FLUX),
                new LandResidual.Boundary(w,k,LandResidual.Axis.Z,c.z(),c.x(),(long)c.x()+1,LandResidual.BoundaryPolicy.SEALED_NO_FLUX),
                new LandResidual.Boundary(w,k,LandResidual.Axis.Z,(long)c.z()+1,c.x(),(long)c.x()+1,LandResidual.BoundaryPolicy.SEALED_NO_FLUX));
            var top=new LandResidual.TopologyInput(w,st,v,List.of(),bounds);
            var manifest=new EpochSettlement.Manifest(old,Map.of(k,o),top,0,1);
            var packet=new EpochSettlement.RegionPacket(o,w,st,v,0,List.of(cell),List.of(),bounds);
            var r=EpochSettlement.prepare(old,manifest,List.of(packet));
            if(stock==LandResidual.Stock.KNOWN){
                ck(r.status()==LandResidual.Status.VALIDATED_CLOSED&&r.next()!=null&&r.next().iteration()==1&&r.transfers().isEmpty()
                    &&r.next().cells().size()==1&&r.next().cells().getFirst().exactMobileVolume().compareTo(BigDecimal.ONE)==0,"arithmetic validated on caller KNOWN only");
                ck(r.next().cells().getFirst().worldZ()==y,"zero motion");
            }else ck(r.status()==(unknown?LandResidual.Status.UNKNOWN_NO_PUBLISH:LandResidual.Status.PROVISIONAL_NO_PUBLISH)
                &&r.next()==null&&r.regions().isEmpty()&&r.transfers().isEmpty()&&r.evidence()==null,"unknown and assumed not published");
            out.add(join(w.seed(),c.x(),c.z(),stock,unknown?"NA":"1",r.status(),r.next()==null?"NA":"1","CONTROLLED_CALLER_INPUT_ONLY","UNKNOWN","HOLD"));
        }
        return out;
    }
    public static void main(String[] a)throws Exception{
        if(a.length!=3||!(a[0].equals("forward")||a[0].equals("reverse")))throw new IllegalArgumentException("forward|reverse B3-actual-H0.tsv output");
        var base=baseline(Path.of(a[1]));var dir=Path.of(a[2]);Files.createDirectory(dir);
        boolean reverse=a[0].equals("reverse");var sites=new ArrayList<>(SITES);if(reverse)Collections.reverse(sites);
        var actual=new TreeMap<String,String>();var beds=new TreeMap<Long,String>();var stocks=new TreeMap<Long,List<String>>();
        for(var site:sites){
            var cc=new ArrayList<>(cols(site));if(reverse)Collections.reverse(cc);
            var m=mapping(site.seed);var scope=AirReferenceScope.sample(m,cc);
            ck(scope.revision().equals(m.revision())&&scope.columns().equals(new HashSet<>(cc)),"exact actual owner scope");
            for(var c:cc)ck(actual.put(site.seed+"/"+c.x()+"/"+c.z(),witness(scope,c,base.get(new Key(site.seed,c))))==null,"unique witness");
            var c=new Column(site.x,site.z);beds.put(site.seed,bedControls(scope,c));stocks.put(site.seed,stockControls(scope,c));
        }
        ck(actual.size()==8&&beds.size()==2&&stocks.size()==2,"exact fixed receipt counts");
        Files.writeString(dir.resolve("actual.tsv"),"seed\tx\tz\tidentity\tdimension\trules\tprofile\tminY\tmaxYExclusive\tseaReferenceY\tproducerVersion\tepoch\tmacroStage\tmacroVersion\tmacroMode\tmacroYHex\tH0Stage\tH0Status\tH0Hex\tfirstFreeSolidBoundary\thighestSolidBlock\tactualWater\tactualWaterHead\tactualAirSurface\tactualRock\tactualSoil\tactualActiveStock\tactualNaturalErosionEpoch\tactualMaterial\tHnHex\tHnEligibility\n"+String.join("\n",actual.values())+"\n");
        Files.writeString(dir.resolve("bed-numeric-controls.tsv"),"seed\tx\tz\tgenuineH0Hex\tcallerDifferentHex\tgenuineFirstFree\tsameRevisionDifferentFirstFree\tcallerHnLabelFirstFree\toriginalNumericResult\tqualification\tphysicalSource\n"+String.join("\n",beds.values())+"\n");
        Files.writeString(dir.resolve("stock-numeric-controls.tsv"),"seed\tx\tz\tcallerStock\tcallerThickness\toriginalEpochStatus\tnextIteration\tinputKind\tactualPhysicalStock\tHnEligibility\n"+String.join("\n",stocks.values().stream().flatMap(List::stream).toList())+"\n");
        System.out.println("B4_SOURCE_GATE_PASS genuineH0="+actual.size()+" bedControls="+beds.size()+" stockControls=6 checks="+checks+" rejects="+rejects+" HnProduced=0 HOLD_NO_HN_PRODUCER_OR_SOURCE_STOCK; no actual material or water, no persistent writes");
    }
}
