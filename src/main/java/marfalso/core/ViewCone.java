package marfalso.core;

public final class ViewCone {
    private ViewCone() {}

    /** Cono de 120 grados; yaw como en Minecraft (0 = +Z, 90 = -X). */
    public static boolean visible(int dx, int dz, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return dx * -Math.sin(yaw) + dz * Math.cos(yaw) >= 0.5 * Math.sqrt(dx * dx + dz * dz);
    }
}