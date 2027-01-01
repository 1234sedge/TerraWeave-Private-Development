package tw.geo;
final class RawBedNotActualAir {
  Object bad(tw.surface.InitialSurfaceH0.Mapping mapping,tw.surface.SurfaceContract.BedCandidate bed){
    return AirReferenceScope.sample(mapping,java.util.List.of(bed));
  }
}
