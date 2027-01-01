package tw.geo;
final class FakeAirMarineEvidence {
  Object bad(AirReferenceScope s, MarinePotential.ModelRoot root, MarinePotential.Result result){
    return new AirReferenceScope.MarineEvidence(s,root,result,java.util.Set.of());
  }
}
