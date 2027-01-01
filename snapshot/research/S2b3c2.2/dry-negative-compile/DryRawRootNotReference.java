package tw.geo;
import tw.climate.ConditionalDryReferenceAtmosphere;
import static tw.surface.SurfaceContract.*;
public class DryRawRootNotReference {
    void invalid(AirReferenceScope a,CandidateRevision r,Column c,AirReferenceScope.Scenario s,MarinePotential.ModelRoot root){
        ConditionalDryReferenceAtmosphere.evaluate(a,r,c,s,root);
    }
}
