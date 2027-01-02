Rejected revision 255eee1ff9cf16a41e0489dc3fb6ba962b7c5b38e477823e23ca8270e43dda82.
Original production experiment source, original author gate, original classes
and manifests, original compile and four replay logs all preserved from this
version. Its original smoke tests passed. Independent small-positive sweep
found a genuine relative-precision defect despite absolute conservation and
nonzero represented changes. See independent-tiny.run.stdout and the exact
Decimal witness JSON. This revision is not accepted.
Regression negative control: compile the NEW strengthened gate alone into
regression-gate-only, execute that new gate with this rejected OLD implementation
classes ahead of the parent classes. Actual compile exit0; test exit1 at first
independent-Q10-tiny-relative-error as expected. No old tests have been removed.
