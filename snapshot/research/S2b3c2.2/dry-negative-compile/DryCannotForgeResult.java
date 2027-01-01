package tw.climate;
import java.util.OptionalDouble;
public class DryCannotForgeResult {
    Object invalid(){return new ConditionalDryReferenceAtmosphere.Result(null,null,OptionalDouble.empty(),OptionalDouble.empty(),OptionalDouble.empty());}
}
