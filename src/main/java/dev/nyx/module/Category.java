package dev.nyx.module;

public enum Category {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    RENDER("Render"),
    BASE("Base Finder"),
    PLAYER("Player"),
    WORLD("World"),
    CLIENT("Client");

    public final String display;

    Category(String display) { this.display = display; }
}
