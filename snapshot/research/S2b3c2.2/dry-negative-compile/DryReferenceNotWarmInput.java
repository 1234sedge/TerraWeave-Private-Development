package tw.climate;
import tw.core.WarmSaturationCapacity;
import tw.geo.AirReferenceScope;
public class DryReferenceNotWarmInput {
    Object invalid(AirReferenceScope.Reference r){return WarmSaturationCapacity.assess(r);}
}
