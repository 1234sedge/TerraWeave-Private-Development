package tw.surface;
final class H0IsNotPrior {
    static void wrong(InitialSurfaceH0.Mapping mapping, SurfaceContract.CandidateRevision revision,
                      SurfaceContract.Column column, InitialSurfaceH0.Sample previous) {
        // An H0 bed is not a macro prior; repeat projection is a type error.
        InitialSurfaceH0.generate(mapping,revision,column,previous.bed());
    }
}
