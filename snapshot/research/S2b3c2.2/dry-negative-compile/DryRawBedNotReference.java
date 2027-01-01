package tw.geo;
import tw.climate.ConditionalDryReferenceAtmosphere;
import static tw.surface.SurfaceContract.*;
public class DryRawBedNotReference {
    void invalid(AirReferenceScope a,CandidateRevision r,Column c,AirReferenceScope.Scenario s,BedCandidate bed){
        ConditionalDryReferenceAtmosphere.evaluate(a,r,c,s,bed);
    }
}
