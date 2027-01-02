package tw.core;

/** Immutable shared world identity. No dependency on any geography or land solver. */
public record WorldKey(String identity, long seed, String dimension, String rules) {
    public WorldKey {
        if (identity == null || identity.isBlank() || dimension == null || dimension.isBlank()
                || rules == null || rules.isBlank()) throw new IllegalArgumentException("world identity");
        HillResearchRule.validate(rules);
    }
}
