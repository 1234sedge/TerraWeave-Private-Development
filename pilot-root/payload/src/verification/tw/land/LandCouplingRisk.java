package tw.land;

import tw.core.WorldKey;
import java.math.BigDecimal;
import java.util.*;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

/** Test-only probes. No real hydraulics or generated Minecraft terrain. */
public final class LandCouplingRisk {
    private static final WorldKey W=new WorldKey("land-coupling-risk",6542668978087074185L,"overworld","frozen097");
    private static final double ALPHA=.125,REF=1;
    private static int assertions;
    static void require(boolean valid,String why){assertions++;if(!valid)throw new AssertionError(why);}
    static Cell cell(long x,long z,double y,double h) {
        return new Cell(W,new CellKey(x,z,x+1,z+1),x,z,y,1,Domain.LAND,h==0?Stock.KNOWN_ZERO:Stock.KNOWN,h);
    }
    static Face face(Cell a,Cell b,Axis axis,long coordinate,long begin) {
        return new Face(W,a.key(),b.key(),axis,coordinate,begin,begin+1,1,true);
    }
    static Snapshot snapshot(List<Cell> cells,boolean declared) {
        return new Snapshot(W,"test-land","source-v1",0,declared,cells);
    }
    static TopologyInput graph(Snapshot s,List<Face> faces,List<Boundary> boundaries){
        return new TopologyInput(s.world(),s.sourceStage(),s.sourceVersion(),faces,boundaries);
    }
    static Result compareReplay(Snapshot s,TopologyInput t) {
        Result a=step(s,t,ALPHA,REF);
        Snapshot reversed=new Snapshot(s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),s.declaredClosed(),s.cells().reversed());
        Result b=step(reversed,graph(reversed,t.faces().reversed(),t.boundaries().reversed()),ALPHA,REF);
        require(a.equals(b),"complete result exact under reverse order");
        return a;
    }
    static Output output(Result r,Cell c){
        return r.outputs().stream().filter(o->o.next().key().equals(c.key())).findFirst().orElseThrow();
    }
    static BigDecimal inventory(Snapshot s){
        return s.cells().stream().map(Cell::exactMobileVolume).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);
    }
    static void conservation(Snapshot initial,Result r){
        require(r.next()!=null,"expected inspectable next state");
        require(inventory(initial).compareTo(inventory(r.next()))==0,"exact total stock conserved");
        require(r.outputs().stream().map(Output::exactSignedVolume).reduce(BigDecimal.ZERO,BigDecimal::add).signum()==0,
            "exact net volume zero");
        for(Cell c:initial.cells())
            require(c.exactBedrockVolume().equals(output(r,c).next().exactBedrockVolume()),"datum exact");
        require(r.next().iteration()==initial.iteration()+1,"one computational iteration");
        require(r.transfers().size()==r.receipts().size(),"all transfers cross owner in fixture");
        for(Transfer t:r.transfers())require(t.acceptedVolume()>0,"no false positive transfer record");
        BigDecimal moved=r.transfers().stream().map(t->new BigDecimal(t.acceptedVolume())).reduce(BigDecimal.ZERO,BigDecimal::add);
        require(Double.compare(moved.doubleValue(),r.evidence().movedVolume())==0,"reported movement agrees with actual accepted transfers");
    }
    static List<RegionPacket> packets(Manifest m){
        var ps=new ArrayList<RegionPacket>();
        for(Cell c:m.expected().cells()){
            Owner owner=m.owners().get(c.key());
            ps.add(new RegionPacket(owner,W,m.expected().sourceStage(),m.expected().sourceVersion(),m.expected().iteration(),
                List.of(c),m.topology().faces().stream().filter(f->f.a().equals(c.key())||f.b().equals(c.key())).toList(),
                m.topology().boundaries().stream().filter(b->b.cell().equals(c.key())).toList()));
        }
        return ps;
    }
    static Manifest manifest(Snapshot s,TopologyInput t){
        var owners=new HashMap<CellKey,Owner>();
        for(Cell c:s.cells())owners.put(c.key(),new Owner(c.ownerX(),c.ownerZ()));
        return new Manifest(s,owners,t,ALPHA,REF);
    }
    static void tinyAllocation()throws Exception{
        // Four equal requests and exact positive stock, but every ideal
        // individual binary64 allocation is below MIN_VALUE/2 or at its tie.
        // No resource may appear, and no accepted movement may be reported.
        final double u=Double.MIN_VALUE;
        for(int n:new int[]{1,2,8}){
            Cell donor=cell(0,0,81,n*u),left=cell(-1,0,80,1),right=cell(1,0,80,1),
                down=cell(0,-1,80,1),up=cell(0,1,80,1);
            Snapshot s=snapshot(List.of(donor,left,right,down,up),true);
            List<Face> faces=List.of(face(left,donor,Axis.X,0,0),face(donor,right,Axis.X,1,0),
                face(down,donor,Axis.Z,0,0),face(donor,up,Axis.Z,1,0));
            double eachRequest=ALPHA,ratio=(n*u)/(4*eachRequest),perFace=eachRequest*ratio;
            require(ratio>0,"ratio nonzero");
            require(perFace==(n<=2?0:n/4*u),"expected binary64 rounded allocation");
            Result r=compareReplay(s,SealedSyntheticFixture.graph(s,faces));
            System.out.printf(Locale.ROOT,"tiny n=%d stock=%a ratio=%a idealRoundedFace=%a result=%s transfers=%d nextEpoch=%s moved=%s reason=%s%n",
                n,n*u,ratio,perFace,r.status(),r.transfers().size(),r.next()==null?"none":r.next().iteration(),
                r.evidence()==null?"none":Double.toHexString(r.evidence().movedVolume()),r.failure());
            require(r.status()==Status.VALIDATED_CLOSED,"frozen small-quantity result status");
            conservation(s,r);
            if(n<=2){
                require(r.transfers().isEmpty()&&r.receipts().isEmpty()&&r.evidence().movedVolume()==0,
                    "unrepresentable split must not fabricate a transfer");
                for(Cell c:s.cells())require(output(r,c).next().equals(c)&&output(r,c).exactSignedVolume().signum()==0,
                    "retains exact stock and datum, truthful zero volume");
            }else{
                require(r.transfers().size()==4,"representable close control four transfers");
                for(Transfer tr:r.transfers())require(tr.acceptedVolume()==2*u,"exact accepted volume");
                require(output(r,donor).next().exactMobileVolume().signum()==0,"exactly exhausted donor inventory");
            }
            require(CheckpointCodec.decode(CheckpointCodec.encode(r.next())).equals(r.next()),"tiny next snapshot round-trip");
        }
        // Same MIN_VALUE stock with one face admits an exact nonzero move.
        Cell a=cell(0,0,81,u),b=cell(1,0,80,1);
        Snapshot single=snapshot(List.of(a,b),true);
        Result control=compareReplay(single,SealedSyntheticFixture.graph(single,List.of(face(a,b,Axis.X,1,0))));
        require(control.status()==Status.VALIDATED_CLOSED&&control.transfers().size()==1&&control.transfers().getFirst().acceptedVolume()==u,
            "one-face representable control");
        conservation(single,control);
        System.out.println("one-face min control accepted="+Double.toHexString(control.transfers().getFirst().acceptedVolume()));
    }
    static void donorHalo() {
        // A target's one-ring neighbor is donor to it AND another cell outside
        // that target's one-ring. The donor's shared inventory budget is joint.
        // Use exactly representable ordinary Minecraft-scale heights/volumes.
        Cell h0=cell(0,0,80,1),target=cell(1,0,80,1),
            donor=cell(2,0,81,.046875),outside=cell(3,0,79,1);
        List<Cell> all=List.of(h0,target,donor,outside);
        List<Face> fs=List.of(face(h0,target,Axis.X,1,0),face(target,donor,Axis.X,2,0),face(donor,outside,Axis.X,3,0));
        Snapshot full=snapshot(all,true);
        Result whole=compareReplay(full,SealedSyntheticFixture.graph(full,fs));
        require(whole.status()==Status.VALIDATED_CLOSED,"complete control");
        conservation(full,whole);
        BigDecimal received=output(whole,target).exactSignedVolume();
        require(received.compareTo(new BigDecimal(".015625"))==0,"full domain target allocation");
        Snapshot oneRing=snapshot(all.subList(0,3),true);
        List<Face> inner=fs.subList(0,2);
        for(String policy:List.of("OPEN","UNKNOWN","MISSING")){
            var exterior=new ArrayList<>(SealedSyntheticFixture.perimeter(oneRing.cells()));
            Boundary omitted=exterior.stream().filter(b->b.cell().equals(donor.key())&&b.axis()==Axis.X&&b.coordinate()==3).findFirst().orElseThrow();
            exterior.remove(omitted);
            if(!policy.equals("MISSING"))exterior.add(new Boundary(W,donor.key(),omitted.axis(),3,0,1,BoundaryPolicy.valueOf(policy)));
            var topology=graph(oneRing,inner,exterior);
            Result provisional=compareReplay(oneRing,topology);
            require(provisional.status()==Status.INCOMPLETE_DOMAIN_NO_PUBLISH,"crop stays incomplete: "+policy);
            conservation(oneRing,provisional);
            require(!provisional.next().declaredClosed(),"crop cannot turn closed by local computation");
            BigDecimal actual=output(provisional,target).exactSignedVolume();
            require(actual.compareTo(new BigDecimal(".046875"))==0&&actual.compareTo(received)!=0,
                "one-ring differs due to unseen donor demand");
            long unknownLength=provisional.topology().unknownLength(),openLength=provisional.topology().openLength(),missingLength=provisional.topology().missingLength();
            require(openLength==(policy.equals("OPEN")?1:0)&&unknownLength==(policy.equals("UNKNOWN")?1:0)&&missingLength==(policy.equals("MISSING")?1:0),
                "distinguish three incomplete boundary policies");
            Manifest m=manifest(oneRing,topology);
            Settlement settlement=prepare(oneRing,m,packets(m));
            require(settlement.status()==Status.INCOMPLETE_DOMAIN_NO_PUBLISH&&settlement.next()==null&&settlement.transfers().isEmpty()
                &&settlement.regions().isEmpty()&&settlement.evidence()==null,
                "epoch barrier refuses promotion of inspectable crop");
            System.out.printf("halo=%s complete-target=%s cropped-target=%s status=%s epoch barrier publishes=false%n",
                policy,received,actual,provisional.status());
        }
        var m=manifest(full,SealedSyntheticFixture.graph(full,fs));
        Settlement integrated=prepare(full,m,packets(m));
        require(integrated.status()==Status.VALIDATED_CLOSED&&integrated.next().equals(whole.next()),
            "complete epoch barrier exact same result");
        require(integrated.equals(prepare(full,m,packets(m).reversed())),"whole epoch reverse identical");
    }
    public static void main(String[] args)throws Exception{
        tinyAllocation();
        donorHalo();
        System.out.println("PASS land-coupling research probes assertions="+assertions);
    }
}
