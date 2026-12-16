package dev.nyx.util;

import dev.nyx.Nyx;
import dev.nyx.module.combat.KillAura;
import dev.nyx.module.render.Freelook;

/** Single place that says "the camera has its own rotation right now" (Freelook first, then KillAura's free camera). */
public final class CameraOverride {
    private CameraOverride() {}

    private static Freelook fl() { return Nyx.modules() == null ? null : Nyx.modules().get(Freelook.class); }
    private static KillAura ka() { return Nyx.modules() == null ? null : Nyx.modules().get(KillAura.class); }

    public static boolean active() {
        Freelook f = fl();
        if (f != null && f.isEnabled()) return true;
        KillAura k = ka();
        return k != null && k.cameraDetached();
    }

    public static float yaw() {
        Freelook f = fl();
        return f != null && f.isEnabled() ? f.camYaw : ka().camYaw;
    }

    public static float pitch() {
        Freelook f = fl();
        return f != null && f.isEnabled() ? f.camPitch : ka().camPitch;
    }

    public static void look(double dx, double dy) {
        Freelook f = fl();
        if (f != null && f.isEnabled()) f.look(dx, dy); else ka().look(dx, dy);
    }
}
