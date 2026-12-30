package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

/** Test-only bridge to the restricted private-vision diagnostic admission. */
public final class CoopVisionFixture {
    private CoopVisionFixture() {}
    public static CoopGeneratedRun start(long seed, HeroClass first, HeroClass second, boolean privateVision) {
        return privateVision ? CoopGeneratedRun.startVisionDiagnostic(seed, first, second)
                : CoopGeneratedRun.start(seed, first, second);
    }
}
