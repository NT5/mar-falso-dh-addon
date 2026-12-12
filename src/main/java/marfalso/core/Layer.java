package marfalso.core;

/** Tramo vertical no vacio de una columna; top es exclusivo. */
public record Layer<B>(Kind kind, int bottom, int top, B block) {
    public enum Kind { WATER, SAND, SPONGE, WET_SPONGE, OTHER }
}