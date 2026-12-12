package marfalso.core;

/** Bloque de superficie por bioma. Es el unico sitio donde se miran nombres de biomas. */
public enum Surface {
    GRASS, SAND, SNOW, TERRACOTTA, GRAVEL, STONE;

    public static Surface of(String biomePath, boolean ocean, boolean beach, boolean badlands, float temperature) {
        if (ocean) return temperature >= 0.5f ? SAND : GRAVEL;
        if (beach) return SAND;
        if (badlands) return TERRACOTTA;
        if (biomePath.contains("desert")) return SAND;
        if (biomePath.contains("stony")) return STONE;
        return temperature <= 0 ? SNOW : GRASS;
    }
}
