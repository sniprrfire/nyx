package dev.nyx.particle;

/** Nyx's own particle shapes (pixel art on a 16×16 grid, drawn by {@link ParticleRenderer}). */
public enum Shape {
    DOT("Dot"), STAR("Star"), SPARK("Spark"), HEART("Heart"), SNOWFLAKE("Snowflake"),
    RING("Ring"), DIAMOND("Diamond"), CROSS("Cross"), MOON("Moon");

    public final String display;

    Shape(String display) { this.display = display; }

    public static String[] names() {
        Shape[] v = values();
        String[] out = new String[v.length];
        for (int i = 0; i < v.length; i++) out[i] = v[i].display;
        return out;
    }

    public static Shape of(String name) {
        for (Shape s : values()) if (s.display.equalsIgnoreCase(name)) return s;
        return DOT;
    }
}
