package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.Frame;

/** Projection receiver used by local tests, later by the actual client's render adapter.
 * No action effects are executed here; presentation consumes the accepted event once. */
public final class CoopViewReplica {
    public enum Apply { ACCEPTED, DUPLICATE, GAP, WRONG_STREAM }
    private final int slot;
    private Frame frame;
    public CoopViewReplica(int slot) {
        if (slot < 0 || slot > 1) throw new IllegalArgumentException("slot");
        this.slot = slot;
    }
    public Frame frame() { return frame; }
    public void reset(Frame fullSnapshot) {
        if (fullSnapshot == null || fullSnapshot.slot != slot) throw new IllegalArgumentException("slot");
        if (frame != null && fullSnapshot.floorGeneration < frame.floorGeneration)
            throw new IllegalArgumentException("Stale floor snapshot");
        if (frame != null && frame.stream.equals(fullSnapshot.stream)
                && (fullSnapshot.revision < frame.revision
                || fullSnapshot.revision == frame.revision && fullSnapshot.inputEpoch < frame.inputEpoch))
            throw new IllegalArgumentException("Stale full snapshot");
        frame = fullSnapshot;
    }
    public Apply accept(Frame next) {
        if (next == null || next.slot != slot || frame == null || !frame.stream.equals(next.stream))
            return Apply.WRONG_STREAM;
        if (next.revision <= frame.revision) return Apply.DUPLICATE;
        if (next.revision != frame.revision + 1) return Apply.GAP;
        frame = next;
        return Apply.ACCEPTED;
    }
}
