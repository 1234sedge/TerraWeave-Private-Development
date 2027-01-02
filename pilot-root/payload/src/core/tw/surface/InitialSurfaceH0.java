package tw.surface;

import java.util.OptionalDouble;
import tw.geo.MacroGrid4;
import tw.geo.IsostaticBase;
import static tw.surface.SurfaceContract.*;

/**
 * S1b1: a reversible C1 sea-anchored INITIAL surface candidate from the
 * existing true macro prior, not final terrain, actual sea/water, erosion
 * or a second geological authority. No Minecraft or cache dependencies.
 */
public final class InitialSurfaceH0 {
    private InitialSurfaceH0() {}
    public static final String STAGE = "RESEARCH_INITIAL_SURFACE_H0";
    public static final String VERSION = "s1b1-c1-sea-anchored-h0-v1";
    // Accepted numeric input contract of the locked macro source version.
    // Its old model sea datum is not the target profile's actual sea plane.
    // These are consumer limits, never another macro cap or global settings.
    public static final double MACRO_MIN_Y = -56.0;
    public static final double MACRO_MAX_Y = 444.0;
    public static final double MACRO_SEA_ANCHOR_Y = IsostaticBase.NATIVE_SEA_DATUM_Y;
    private static final double MAX_RELATIVE = MACRO_MAX_Y - MACRO_SEA_ANCHOR_Y;

    private static void require(boolean valid, String reason) {
        if (!valid) throw new IllegalArgumentException(reason);
    }

    /** Explicit research parameters (not user/world hard terrain limits).
     * One immutable mapping per requested complete profile and revision.
     * The revision identifies the exact policy, never merely the epoch. */
    public static final class Mapping {
        private final CandidateRevision revision;
        private final double identityThroughMacroY, transitionWidthY, upperCandidateY, t0, q;
        public Mapping(VerticalProfile profile, long epoch, double identityThroughMacroY,
                       double transitionWidthY, double upperCandidateY) {
            require(profile != null && epoch >= 0, "missing H0 profile or invalid revision");
            require(Double.isFinite(identityThroughMacroY) && Double.isFinite(transitionWidthY)
                    && Double.isFinite(upperCandidateY), "nonfinite H0 configuration");
            // Low-land transfer must include the sea reference, and the full
            // C1 transition must finish within the accepted macro domain.
            require(identityThroughMacroY >= MACRO_SEA_ANCHOR_Y && transitionWidthY > 0.0
                    && identityThroughMacroY + transitionWidthY > identityThroughMacroY
                    && identityThroughMacroY + transitionWidthY <= MACRO_MAX_Y,
                    "H0 transition outside macro domain");
            require(upperCandidateY <= profile.maxBlockYExclusive(), "H0 target upper outside profile");
            this.identityThroughMacroY = identityThroughMacroY;
            this.transitionWidthY = transitionWidthY;
            this.upperCandidateY = upperCandidateY;
            t0 = identityThroughMacroY - MACRO_SEA_ANCHOR_Y;
            double half = .5 * transitionWidthY, limit = upperCandidateY - profile.seaSurfaceY();
            require(t0 + half > t0 && t0 + transitionWidthY <= MAX_RELATIVE, "unrepresentable relative transition");
            q = (limit - t0 - half) / (MAX_RELATIVE - t0 - half);
            require(q > 0.0 && q <= 1.0, "H0 terminal slope must be positive and non-amplifying");
            // No output clamp even for a poorly representable configuration.
            // Reject a profile/policy whose double-precision end is infeasible.
            double mappedMax = highBranch(t0, transitionWidthY, q, MAX_RELATIVE) + profile.seaSurfaceY();
            require(Double.isFinite(mappedMax) && mappedMax <= upperCandidateY
                    && upperCandidateY - mappedMax <= 2.0 * Math.ulp(upperCandidateY),
                    "H0 upper endpoint not representable within configured bound");
            revision = new CandidateRevision(profile,
                    VERSION + "|" + MacroGrid4.VERSION + "|identity=" + Double.toHexString(identityThroughMacroY)
                    + "|width=" + Double.toHexString(transitionWidthY)
                    + "|upper=" + Double.toHexString(upperCandidateY), epoch);
        }
        public CandidateRevision revision() { return revision; }
        public double identityThroughMacroY() { return identityThroughMacroY; }
        public double transitionWidthY() { return transitionWidthY; }
        public double upperCandidateY() { return upperCandidateY; }
        public double terminalSlope() { return q; }
    }

    private static double highBranch(double t0, double w, double q, double u) {
        return t0 + .5 * w + q * (u - t0 - .5 * w);
    }

    public enum Status { RESOLVED_H0, UNKNOWN_PRIOR, UNREPRESENTABLE_DATUM }

    /** Internal scalar operation for the actual generator and mathematical
     * tests. An arbitrary number tested here never becomes an actual prior
     * or an authoritative initial-surface sample. */
    record Mapped(Status status, OptionalDouble topY) {}
    static Mapped mapPrior(Mapping mapping, OptionalDouble macroY) {
        require(mapping != null && macroY != null, "missing H0 mapping/prior optional");
        if (macroY.isEmpty()) return new Mapped(Status.UNKNOWN_PRIOR, OptionalDouble.empty());
        double h = macroY.getAsDouble();
        require(Double.isFinite(h) && h >= MACRO_MIN_Y && h <= MACRO_MAX_Y, "numeric input outside accepted macro domain");
        var p = mapping.revision().profile();
        double y;
        if (h <= mapping.identityThroughMacroY) {
            // Default datum identity is BITWISE; a different target sea datum
            // is only a relative coordinate shift, not another land rule.
            y = p.seaSurfaceY() == MACRO_SEA_ANCHOR_Y ? h : h + (p.seaSurfaceY() - MACRO_SEA_ANCHOR_Y);
        } else {
            double u = h - MACRO_SEA_ANCHOR_Y, t0 = mapping.t0, w = mapping.transitionWidthY, q = mapping.q;
            double g;
            if (u < t0 + w) {
                double t = (u - t0) / w;
                // The independently diagnosed C1 equation and original
                // multiplication order are preserved; no fitted clipping.
                g = t0 + w * (t - (1.0 - q) * t * t * t * (1.0 - .5 * t));
            } else g = highBranch(t0, w, q, u);
            y = p.seaSurfaceY() + g;
        }
        // At a shifted sea datum, an old one-ULP elevation/depth may round
        // exactly onto the new sea plane. That coordinate is not faithfully
        // representable; do not silently invent a sea-side classification.
        if (!Double.isFinite(y) || y < p.minBlockY() || y > p.maxBlockYExclusive()
                || y > mapping.upperCandidateY()
                || (h > MACRO_SEA_ANCHOR_Y) != (y > p.seaSurfaceY())
                || (h < MACRO_SEA_ANCHOR_Y) != (y < p.seaSurfaceY()))
            return new Mapped(Status.UNREPRESENTABLE_DATUM, OptionalDouble.empty());
        return new Mapped(Status.RESOLVED_H0, OptionalDouble.of(y));
    }

    /** Actual S1b1 initial-surface candidate, retaining the authentic source
     * and separate unsettled water evidence. Only the generator constructs it. */
    public static final class Sample {
        private final MacroPrior prior;
        private final BedCandidate bed;
        private final WaterCandidate water;
        private final Status status;
        private Sample(MacroPrior prior, CandidateRevision revision, Mapped mapped) {
            this.prior = prior;
            bed = new BedCandidate(revision, prior.column(), mapped.topY());
            // Even below the sea anchor, actual flooding has not been solved.
            water = new WaterCandidate(revision, prior.column(), WaterState.UNKNOWN, OptionalDouble.empty());
            status = mapped.status();
        }
        public String stage() { return STAGE; }
        public MacroPrior prior() { return prior; }
        public BedCandidate bed() { return bed; }
        public WaterCandidate water() { return water; }
        public Status status() { return status; }
    }

    /** Public generation accepts only the real S1a macro prior, with the
     * explicitly requested revision and absolute world anchor. A previous
     * bed/sample cannot be input again: no feedback or double projection. */
    public static Sample generate(Mapping mapping, CandidateRevision expected, Column column, MacroPrior prior) {
        require(mapping != null && expected != null && column != null && prior != null, "missing H0 generation scope");
        require(mapping.revision().equals(expected), "H0 policy or revision mismatch");
        require(expected.profile().equals(prior.profile()), "H0 prior datum/WorldKey mismatch");
        require(column.equals(prior.column()), "H0 prior absolute coordinate mismatch");
        return new Sample(prior, expected, mapPrior(mapping, prior.macroY()));
    }
}
