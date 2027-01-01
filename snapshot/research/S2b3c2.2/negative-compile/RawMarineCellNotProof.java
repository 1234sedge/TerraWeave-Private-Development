package tw.geo;
final class RawMarineCellNotProof {
  Object bad(AirReferenceScope scope,tw.surface.SurfaceContract.CandidateRevision r,
      tw.surface.SurfaceContract.Column col,MarinePotential.Cell cell,AirReferenceScope.Scenario scene){
    return scope.reference(r,col,java.util.Optional.of(cell),scene);
  }
}
