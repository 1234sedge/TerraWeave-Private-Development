package com.terraweave.aprime.q1;

import net.neoforged.fml.common.Mod;
import tw.core.WorldKey;
import tw.surface.SurfaceContract;

/** Pure compile/optional future loader witness. No world, terrain, registry, or save access. */
@Mod(DiagnosticMod.ID)
public final class DiagnosticMod {
    public static final String ID = "terraweave_aprime_q1";
    public DiagnosticMod() {
        System.getLogger(ID).log(System.Logger.Level.INFO,
            "A-prime S2-47 Q1 DIAGNOSTIC ONLY; " + WorldKey.class.getName()
            + ", " + SurfaceContract.class.getName() + "; no world generation, no terrain or water claims.");
    }
}
