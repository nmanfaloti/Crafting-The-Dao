package net.ctd.ctdmod.formation.teleportation;

/** What a rift looks like. The client draws each one with a {@code RiftLook}. */
public enum RiftStyle {
    /** Torn between two Teleportation formations. */
    TORN,
    /** The round gate of a secret room, with the side of the Storage formation on its left. */
    GATE,
    /** The same with this side on its right. */
    GATE_MIRRORED;

    public static RiftStyle gate(boolean isMirrored) {
        return isMirrored ? GATE_MIRRORED : GATE;
    }
}
