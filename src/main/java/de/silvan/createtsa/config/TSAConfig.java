package de.silvan.createtsa.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TSAConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue WARNING_SECONDS;
    public static final ModConfigSpec.DoubleValue VOLUME;
    public static final ModConfigSpec.IntValue MAX_RANGE, FULL_VOLUME_RANGE;
    public static final ModConfigSpec.DoubleValue ATTENUATION_EXPONENT;
    public static final ModConfigSpec.BooleanValue ANNOUNCEMENTS, NEXT_STOP, ARRIVAL, GONG;
    public static final ModConfigSpec.IntValue AFTER_DEPARTURE, ARRIVAL_DISTANCE, INTERIOR_RANGE;
    public static final ModConfigSpec.DoubleValue INTERIOR_VOLUME;
    public static final ModConfigSpec.BooleanValue SIGNAL_DELAY;
    public static final ModConfigSpec.IntValue SIGNAL_DELAY_SECONDS;
    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("departure");
        ENABLED = builder.define("enabled", true);
        WARNING_SECONDS = builder.comment("Warning time in seconds (20 ticks per second)")
                .defineInRange("warningSeconds", 5, 1, 60);
        VOLUME = builder.comment("Base sound volume (client output is capped by Minecraft)")
                .defineInRange("volume", 1.0, 0.1, 4.0);
        MAX_RANGE = builder.comment("Maximum audible distance in blocks")
                .defineInRange("maxRange", 64, 2, 256);
        FULL_VOLUME_RANGE = builder.comment("Full volume radius; capped below maxRange")
                .defineInRange("fullVolumeRange", 8, 0, 255);
        ATTENUATION_EXPONENT = builder.comment("1 = linear; above 1 = louder at medium distances")
                .defineInRange("attenuationExponent", 1.5, 0.1, 8.0);
        builder.pop();
        builder.push("announcements");
        ANNOUNCEMENTS = builder.define("enabled", true);
        NEXT_STOP = builder.define("nextStopEnabled", true);
        ARRIVAL = builder.define("arrivalEnabled", true);
        GONG = builder.define("gongEnabled", true);
        SIGNAL_DELAY = builder.define("signalDelayEnabled", true);
        SIGNAL_DELAY_SECONDS = builder.comment("Continuous stop at an occupied signal before an announcement")
                .defineInRange("signalDelaySeconds", 10, 1, 300);
        AFTER_DEPARTURE = builder.defineInRange("afterDepartureSeconds", 5, 0, 60);
        ARRIVAL_DISTANCE = builder.defineInRange("arrivalDistance", 100, 5, 1000);
        INTERIOR_RANGE = builder.defineInRange("maxRange", 12, 2, 64);
        INTERIOR_VOLUME = builder.defineInRange("volume", 1.0, 0.1, 1.0);
        builder.pop();
        SPEC = builder.build();
    }
    private TSAConfig() {}
}
