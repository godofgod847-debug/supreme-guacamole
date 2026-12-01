package com.example.csknives;

public enum KnifeStyle {
    OFF("Off"), BUTTERFLY("butterfly"), KARAMBIT("karambit");
    public final String id;
    KnifeStyle(String id) { this.id = id; }
    public KnifeStyle next() { return values()[(ordinal() + 1) % values().length]; }
}
