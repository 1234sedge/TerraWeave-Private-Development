package tw.surface;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import tw.core.WorldKey;
import tw.geo.MacroGrid4;
import tw.geo.TectonicContext;

/**
 * S1a research-only world-block vertical and surface candidate contract.
 * No actual terrain producer, hydrology, bedrock, Minecraft API or final
 * placement. Old macroY is a separately typed prior, not a solid surface.
 */
public final class SurfaceContract {
    private SurfaceContract() {}
    private static void require(boolean valid, String reason) {
        if (!valid) throw new IllegalArgumentException(reason);
    }

    /** A full immutable test datum, not a verified Minecraft dimensions
     * registry entry. All Y values use absolute world-block boundaries,
     * positive upward. The sea reference is a plane, not a water decision. */
    public record VerticalProfile(WorldKey world, String version, int minBlockY,
                                  int maxBlockYExclusive, int seaSurfaceY) {
        public VerticalProfile {
            require(world != null && version != null && !version.isBlank(), "profile identity/version");
            long span = (long) maxBlockYExclusive - minBlockY;
            require(span > 0 && span <= Integer.MAX_VALUE, "invalid vertical span");
            require(seaSurfaceY >= minBlockY && seaSurfaceY <= maxBlockYExclusive, "sea plane outside datum");
        }
        public String evidenceStatus() { return "TEST_PROFILE_UNVERIFIED_RUNTIME"; }
        private void requireBoundary(double y) {
            require(Double.isFinite(y) && y >= minBlockY && y <= maxBlockYExclusive,
                    "continuous boundary outside datum");
        }
        private int upwardBoundary(double y) {
            requireBoundary(y);
            return (int) Math.ceil(y);
        }
    }

    /** Absolute integer sample anchors in the existing bounded public
     * research domain, not a claim of legal Minecraft world-border cells or
     * a new half-cell sample convention. TectonicContext alone maps X/Z. */
    public record Column(int x, int z) {
        public Column {
            require(Math.abs((long)x) <= TectonicContext.MAX_ABSOLUTE_WORLD_COORDINATE
                    && Math.abs((long)z) <= TectonicContext.MAX_ABSOLUTE_WORLD_COORDINATE,
                    "column outside original public research coordinates");
        }
        public TectonicContext.Point point() { return new TectonicContext.Point(x, z); }
    }

    /** Incoming actual public macro sample; it already carries the source
     * stage, version, point, mode and optional number. Do not re-compute it,
     * apply a vertical profile cap to it, or reinterpret it as a candidate. */
    public record MacroPrior(VerticalProfile profile, Column column, MacroGrid4.Sample source) {
        public MacroPrior {
            require(profile != null && column != null && source != null, "missing prior source or datum");
            require(profile.world().equals(source.world()), "prior from different full WorldKey");
            require(source.position().worldX() == column.x() && source.position().worldZ() == column.z(),
                    "prior from different absolute column");
            require(MacroGrid4.STAGE.equals(source.sourceStage()) && MacroGrid4.VERSION.equals(source.sourceVersion()),
                    "unsupported macro source stage/version");
            require(source.heightY().isEmpty() || Double.isFinite(source.heightY().getAsDouble()),
                    "nonfinite present macro prior");
        }
        public OptionalDouble macroY() { return source.heightY(); }
        /** Nominal original horizontal lattice. Exact volcanic/fractional
         * sampling modes are not interpolation over this grid. */
        public double nominalGridSpacingWorldBlocks() {
            return 4.0 * TectonicContext.WORLD_BLOCKS_PER_MODEL_UNIT;
        }
    }

    /** Reuse the old bounded batch entry point, preserving sample order,
     * world identity and its native immutable receipts. No new owner/cache. */
    public static List<MacroPrior> samplePriors(VerticalProfile profile, List<Column> columns) {
        require(profile != null && columns != null, "missing prior query");
        require(columns.size() <= TectonicContext.MAX_BATCH, "prior batch exceeds existing budget");
        List<Column> frozen;
        try { frozen = List.copyOf(columns); }
        catch (NullPointerException missing) { throw new IllegalArgumentException("missing column", missing); }
        require(frozen.size() <= TectonicContext.MAX_BATCH, "prior batch exceeds existing budget");
        var points = frozen.stream().map(Column::point).toList();
        var nativeSamples = new TectonicContext(profile.world()).macroHeightAll(points);
        var result = new ArrayList<MacroPrior>(frozen.size());
        for (int i = 0; i < frozen.size(); i++) result.add(new MacroPrior(profile, frozen.get(i), nativeSamples.get(i)));
        return List.copyOf(result);
    }

    /** A candidate producer's model-version and iteration identity, not a
     * certificate of physical accuracy or a final publication permit. All
     * participating fields carry and compare the complete datum. */
    public record CandidateRevision(VerticalProfile profile, String producerVersion, long epoch) {
        public CandidateRevision {
            require(profile != null && producerVersion != null && !producerVersion.isBlank() && epoch >= 0,
                    "invalid surface candidate lineage");
        }
        public String stage() { return "RESEARCH_SURFACE_CANDIDATE"; }
    }

    /** Continuous natural solid top in world Y, excluding fluid, trees,
     * buildings, decorative snow/vegetation (not structural bed ice). Empty optional means unknown,
     * whereas a top equal to the min boundary means an empty solid column. */
    public record BedCandidate(CandidateRevision revision, Column column, OptionalDouble solidTopY) {
        public BedCandidate {
            require(revision != null && column != null && solidTopY != null, "missing bed candidate input");
            if (solidTopY.isPresent()) revision.profile().requireBoundary(solidTopY.getAsDouble());
        }
    }

    public enum WaterState { UNKNOWN, DRY, WET }

    /** Independent continuous water evidence. Dry is explicit; no head
     * supplied and UNKNOWN is not dry. Even WET says nothing about actual
     * hydraulics in S1a: the caller must supply a lawful candidate water head. */
    public record WaterCandidate(CandidateRevision revision, Column column, WaterState state,
                                 OptionalDouble waterHeadY) {
        public WaterCandidate {
            require(revision != null && column != null && state != null && waterHeadY != null, "missing water candidate input");
            require((state == WaterState.WET) == waterHeadY.isPresent(), "water state/head mismatch");
            if (waterHeadY.isPresent()) revision.profile().requireBoundary(waterHeadY.getAsDouble());
        }
    }

    /** Whole-block representation of a known candidate, NOT a Minecraft
     * column. The first free solid index can contain water and may be the
     * exclusive upper bound, not a real air block. One calculation per
     * column; geometry cannot be independently supplied by a caller. */
    public static final class WholeBlocks {
        private final BedCandidate bed;
        private final WaterCandidate water;
        private final int firstAirAboveSolid;
        private final OptionalInt quantizedWaterBoundaryY;
        private WholeBlocks(BedCandidate bed, WaterCandidate water) {
            this.bed = bed;
            this.water = water;
            var profile = bed.revision().profile();
            firstAirAboveSolid = profile.upwardBoundary(bed.solidTopY().orElseThrow());
            quantizedWaterBoundaryY = water.state() == WaterState.WET
                    ? OptionalInt.of(profile.upwardBoundary(water.waterHeadY().orElseThrow())) : OptionalInt.empty();
        }
        public BedCandidate bed() { return bed; }
        public WaterCandidate water() { return water; }
        public int firstAirAboveSolidY() { return firstAirAboveSolid; }
        public OptionalInt highestSolidBlockY() {
            return firstAirAboveSolid == bed.revision().profile().minBlockY()
                    ? OptionalInt.empty() : OptionalInt.of(firstAirAboveSolid - 1);
        }
        public OptionalInt quantizedWaterBoundaryY() { return quantizedWaterBoundaryY; }
        /** Unknown water evidence has no numeric depth, not a zero count. */
        public OptionalInt waterBlockCount() {
            return switch (water.state()) {
                case UNKNOWN -> OptionalInt.empty();
                case DRY -> OptionalInt.of(0);
                case WET -> OptionalInt.of(quantizedWaterBoundaryY.orElseThrow() - firstAirAboveSolid);
            };
        }
        public OptionalDouble continuousWaterDepth() {
            return switch (water.state()) {
                case UNKNOWN -> OptionalDouble.empty();
                case DRY -> OptionalDouble.of(0.0);
                case WET -> OptionalDouble.of(water.waterHeadY().orElseThrow() - bed.solidTopY().orElseThrow());
            };
        }
        public OptionalInt highestWaterBlockY() {
            var count = waterBlockCount();
            return count.isPresent() && count.getAsInt() > 0
                    ? OptionalInt.of(quantizedWaterBoundaryY.orElseThrow() - 1) : OptionalInt.empty();
        }
        /** A legitimate positive continuous depth may disappear after
         * quantization. Report it; never manufacture a water block. */
        public boolean wetLostInWholeBlocks() {
            return water.state() == WaterState.WET && waterBlockCount().orElseThrow() == 0;
        }
    }

    /** One whole-block translation of separate candidate bed and water
     * evidence. Conflicting world/column/datum/model/epoch fails before
     * examining values. Unknown bed has no block result at all. */
    public static Optional<WholeBlocks> discretize(CandidateRevision expected, Column column,
                                                   BedCandidate bed, WaterCandidate water) {
        require(expected != null && column != null && bed != null && water != null, "missing candidate scope/fields");
        require(expected.equals(bed.revision()) && expected.equals(water.revision()), "different candidate revision/datum");
        require(column.equals(bed.column()) && column.equals(water.column()), "different absolute candidate column");
        if (bed.solidTopY().isEmpty()) return Optional.empty();
        if (water.state() == WaterState.WET)
            require(water.waterHeadY().orElseThrow() > bed.solidTopY().orElseThrow(), "wet head not above known bed");
        return Optional.of(new WholeBlocks(bed, water));
    }
}
