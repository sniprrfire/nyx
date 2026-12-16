package dev.nyx.cosmetics;

import dev.nyx.Nyx;
import net.minecraft.util.Identifier;

import java.lang.reflect.RecordComponent;

/**
 * Puts the Nyx cape into a player's skin-textures record without depending on its exact shape:
 * the record changed between 1.21 versions (Identifier fields vs. texture-asset records), so we
 * find the texture components by type: [body, cape, elytra] are the first three of the same type.
 */
public final class SkinPatcher {
    private static boolean failed;
    private static Object lastIn, lastOut;
    private static Identifier lastCape;
    private static boolean lastElytra;

    private SkinPatcher() {}

    public static Object withCape(Object skin, Identifier cape, boolean elytra) {
        if (skin == null || cape == null || failed || !skin.getClass().isRecord()) return skin;
        if (skin == lastIn && cape.equals(lastCape) && elytra == lastElytra) return lastOut;
        try {
            Class<?> rc = skin.getClass();
            RecordComponent[] comps = rc.getRecordComponents();
            Object[] vals = new Object[comps.length];
            Class<?>[] types = new Class<?>[comps.length];
            for (int i = 0; i < comps.length; i++) {
                types[i] = comps[i].getType();
                vals[i] = comps[i].getAccessor().invoke(skin);
            }
            Class<?> texType = types[0];
            int seen = 0;
            for (int i = 0; i < comps.length; i++) {
                if (types[i] != texType) continue;
                seen++;
                if (seen == 2 || (seen == 3 && elytra)) vals[i] = asTexture(texType, vals[0], cape);
            }
            if (seen < 2) return skin;
            Object out = rc.getDeclaredConstructor(types).newInstance(vals);
            lastIn = skin; lastOut = out; lastCape = cape; lastElytra = elytra;
            return out;
        } catch (Throwable t) {
            failed = true; // don't spam: disable capes for this session
            Nyx.LOGGER.warn("Nyx capes: could not patch skin record, capes disabled", t);
            return skin;
        }
    }

    /** Value of the texture type pointing at our texture: Identifier directly, or a copy of the body asset record. */
    private static Object asTexture(Class<?> type, Object body, Identifier id) throws Exception {
        if (type == Identifier.class) return id;
        if (body == null || !body.getClass().isRecord()) throw new IllegalStateException("unknown texture type " + type);
        RecordComponent[] comps = body.getClass().getRecordComponents();
        Object[] vals = new Object[comps.length];
        Class<?>[] types = new Class<?>[comps.length];
        for (int i = 0; i < comps.length; i++) {
            types[i] = comps[i].getType();
            vals[i] = types[i] == Identifier.class ? id : comps[i].getAccessor().invoke(body);
        }
        return body.getClass().getDeclaredConstructor(types).newInstance(vals);
    }
}
