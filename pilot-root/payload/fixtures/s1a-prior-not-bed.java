package tw.surface;
final class PriorIsNotBed {
    static void wrong(SurfaceContract.CandidateRevision revision, SurfaceContract.Column column,
                      SurfaceContract.MacroPrior prior, SurfaceContract.WaterCandidate water) {
        // This ordinary unit-selection error MUST fail compilation.
        SurfaceContract.discretize(revision,column,prior,water);
    }
}
