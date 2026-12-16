package dev.nyx.util;

import dev.nyx.setting.ModeSetting;

/** Shared helper for "where do tracers start". */
public final class RenderOrigin {
    private RenderOrigin() {}

    public static double y(ModeSetting origin, int sh) {
        return origin.is("Bottom") ? sh : origin.is("Top") ? 0 : sh / 2.0;
    }
}
