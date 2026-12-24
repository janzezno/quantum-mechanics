package qmech.common.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Sunlight on a horizontal surface, from 0 to 1 (a clear sky, sun overhead): the sine of the sun's height (Lambert's
 * cosine law), dimmed by rain and thunder where the biome has weather. None without open sky; moonlight is left out, and
 * the spectrum is the sun's at every height.
 */
public final class Sunlight {

    /** Share of sunlight that reaches the ground under rain clouds. */
    public static final double RAIN = 0.3;
    /** Share of sunlight that reaches the ground in a thunderstorm. */
    public static final double THUNDER = 0.1;

    private Sunlight() {
    }

    public static double onTopOf(Level level, BlockPos pos) {
        if (!hasOpenSky(level, pos)) {
            return 0;
        }
        BlockPos above = pos.above();
        double sunHeight = Math.cos(level.getSunAngle(1.0F));
        boolean weather = level.getBiome(above).value().hasPrecipitation();
        return of(sunHeight, weather ? level.getRainLevel(1.0F) : 0, weather ? level.getThunderLevel(1.0F) : 0);
    }

    /**
     * Whether the top of the block at {@code pos} sees the sky: a dimension with one, and full sky light above, so
     * glass lets it through and leaves don't.
     */
    public static boolean hasOpenSky(Level level, BlockPos pos) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling() && level.canSeeSky(pos.above());
    }

    /**
     * The sunlight under an open sky.
     *
     * @param sunHeight the sine of the sun's height above the horizon; negative at night
     * @param rain      how far it rains, 0 to 1
     * @param thunder   how far it storms, 0 to {@code rain}
     */
    public static double of(double sunHeight, double rain, double thunder) {
        double clouds = 1 - (1 - RAIN) * rain - (RAIN - THUNDER) * thunder;
        return Math.max(0, sunHeight) * Math.clamp(clouds, 0, 1);
    }
}
