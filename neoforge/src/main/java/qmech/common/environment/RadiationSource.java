package qmech.common.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Something that reports the ionizing radiation at a position, such as another mod's radiation system. Registered
 * with {@link Environments#registerRadiationSource}; the doses of all sources add.
 */
@FunctionalInterface
public interface RadiationSource {

    /**
     * The dose rate at {@code pos}, in Sv/h. Called on the server thread.
     */
    double doseRate(ServerLevel level, BlockPos pos);
}
