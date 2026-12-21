package com.celestered.saltysea.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/saltysea-client.toml}. */
public final class SaltySeaClientConfig {
    private SaltySeaClientConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> TINT_COLOR;
    public static final ModConfigSpec.DoubleValue TINT_STRENGTH;
    public static final ModConfigSpec.IntValue BLEND_RADIUS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        TINT_COLOR = b.comment("Salt water is the biome's water colour blended toward this colour, so you can tell it from fresh water.")
                .define("tintColor", "#3A7F86", o -> o instanceof String s && parse(s) >= 0);
        TINT_STRENGTH = b.comment("How far to blend toward tintColor (0 = looks exactly like water, 1 = only tintColor).")
                .defineInRange("tintStrength", 0.35D, 0D, 1D);
        BLEND_RADIUS = b.comment("Where salt water meets fresh water the colours blend over this many blocks on each side,",
                        "like biome blending (0 = a hard edge, 2 = a 5x5 blend, vanilla's default biome blend).")
                .defineInRange("blendRadius", 2, 0, 2);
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

    private static String lastTintString;
    private static int lastTint = 0x3A7F86;

    public static int blendRadius() {
        try {
            return BLEND_RADIUS.get();
        } catch (IllegalStateException notLoaded) {
            return 2;
        }
    }

    /** The water colour blended toward the configured salt tint (RGB, no alpha). */
    public static int tint(int waterRgb) {
        return tint(waterRgb, 1F);
    }

    /** Like {@link #tint(int)}, but only {@code amount} (0..1) of the way: salt water mixed with fresh water. */
    public static int tint(int waterRgb, float amount) {
        int target;
        float strength;
        try {
            String hex = TINT_COLOR.get();
            if (!hex.equals(lastTintString)) {
                lastTint = Math.max(0, parse(hex));
                lastTintString = hex;
            }
            target = lastTint;
            strength = TINT_STRENGTH.get().floatValue() * amount;
        } catch (IllegalStateException notLoaded) {
            target = 0x3A7F86;
            strength = 0.35F * amount;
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
