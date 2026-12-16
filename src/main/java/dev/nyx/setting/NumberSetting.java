package dev.nyx.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    private final double min, max, step;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public double getMin() { return min; }
    public double getMax() { return max; }
    public double getStep() { return step; }
    public int getInt() { return (int) Math.round(value); }
    public float getFloat() { return value.floatValue(); }

    @Override
    public void set(Double v) {
        double clamped = Math.max(min, Math.min(max, v));
        // snap to step, avoid floating point noise like 0.30000000004
        double snapped = Math.round((clamped - min) / step) * step + min;
        this.value = Math.round(snapped * 1000.0) / 1000.0;
    }

    /** 0..1 position of the value on the slider. */
    public double getPercent() { return (value - min) / (max - min); }

    public String display() {
        return step >= 1 ? String.valueOf(getInt()) : String.format("%.2f", value);
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }
    @Override public void fromJson(JsonElement e) { if (e.isJsonPrimitive()) set(e.getAsDouble()); }
}
