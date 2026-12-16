package dev.nyx.module.combat;

import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.TargetUtil;
import net.minecraft.entity.Entity;

/**
 * Makes targets easier to hit by growing the margin the client adds around entity boxes
 * when picking what's under the crosshair (see EntityMixin#getTargetingMargin).
 */
public class Hitbox extends Module {
    private final NumberSetting expand = add(new NumberSetting("Expand", "Extra margin in blocks", 0.15, 0.0, 1.0, 0.01));
    private final BooleanSetting players = add(new BooleanSetting("Players", "", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "", false));
    private final BooleanSetting passives = add(new BooleanSetting("Passives", "", false));

    public Hitbox() {
        super("Hitbox", "Easier-to-hit entity hitboxes", Category.COMBAT);
    }

    @Override
    public String getSuffix() { return expand.display(); }

    /** Only client-world entities: in singleplayer the integrated server shares the Entity class. */
    public boolean applies(Entity e) {
        if (mc.world == null || mc.world.getEntityById(e.getId()) != e) return false;
        return TargetUtil.isTarget(e, players.isOn(), hostiles.isOn(), passives.isOn());
    }

    public float margin() { return expand.getFloat(); }
}
