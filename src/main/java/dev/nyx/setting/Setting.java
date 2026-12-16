package dev.nyx.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

/** Base class for all module settings. */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    protected T value;
    private BooleanSupplier visibility = () -> true;

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.value = defaultValue;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public T get() { return value; }
    public void set(T value) { this.value = value; }

    /** Hide this setting in the GUI unless the condition is true (e.g. only for a certain mode). */
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibleWhen(BooleanSupplier condition) {
        this.visibility = condition;
        return (S) this;
    }

    public boolean isVisible() { return visibility.getAsBoolean(); }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement element);
}
