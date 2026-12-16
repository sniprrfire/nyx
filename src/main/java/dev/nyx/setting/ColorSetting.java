package dev.nyx.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.nyx.util.ColorUtil;

/** ARGB color stored as int. Edited in the GUI through a hue slider. */
public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int argb) {
        super(name, description, argb);
    }

    public float getHue() { return ColorUtil.hue(value); }
    public void setHue(float hue) { value = ColorUtil.hsb(hue, 0.7f, 1f, 255); }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }
    @Override public void fromJson(JsonElement e) { if (e.isJsonPrimitive()) value = e.getAsInt(); }
}
