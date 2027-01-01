package tw.geo;
import java.util.OptionalDouble;
public class DryCannotForgeReference {
    Object invalid(){return new AirReferenceScope.Reference(null,null,null,OptionalDouble.empty());}
}
