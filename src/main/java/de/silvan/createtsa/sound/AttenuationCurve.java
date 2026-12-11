package de.silvan.createtsa.sound;

public final class AttenuationCurve {
    private AttenuationCurve() {}
    public static double gain(double distance, double range, double full, double exponent) {
        double t = Math.max(0.0, Math.min(1.0, (distance - full) / (range - full)));
        return 1.0 - Math.pow(t, exponent);
    }
}
