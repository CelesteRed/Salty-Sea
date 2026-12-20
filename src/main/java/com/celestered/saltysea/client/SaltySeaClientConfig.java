package com.celestered.saltysea.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/saltysea-client.toml}. */
public final class SaltySeaClientConfig {
    private SaltySeaClientConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> TINT_COLOR;
    public static final ModConfigSpec.DoubleValue TINT_STRENGTH;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        TINT_COLOR = b.comment("Salt water is the biome's water colour blended toward this colour, so you can tell it from fresh water.")
                .define("tintColor", "#3A7F86", o -> o instanceof String s && parse(s) >= 0);
        TINT_STRENGTH = b.comment("How far to blend toward tintColor (0 = looks exactly like water, 1 = only tintColor).")
                .defineInRange("tintStrength", 0.35D, 0D, 1D);
        SPEC = b.build();
    }

    static int parse(String s) {
        try {
            String hex = s.startsWith("#") ? s.substring(1) : s;
            return hex.length() == 6 ? Integer.parseInt(hex, 16) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** The water colour blended toward the configured salt tint (RGB, no alpha). */
    public static int tint(int waterRgb) {
        int target;
        float strength;
        try {
            target = Math.max(0, parse(TINT_COLOR.get()));
            strength = TINT_STRENGTH.get().floatValue();
        } catch (IllegalStateException notLoaded) {
            target = 0x3A7F86;
            strength = 0.35F;
        }
        int r = blend((waterRgb >> 16) & 255, (target >> 16) & 255, strength);
        int g = blend((waterRgb >> 8) & 255, (target >> 8) & 255, strength);
        int b = blend(waterRgb & 255, target & 255, strength);
        return (r << 16) | (g << 8) | b;
    }

    private static int blend(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }
}
