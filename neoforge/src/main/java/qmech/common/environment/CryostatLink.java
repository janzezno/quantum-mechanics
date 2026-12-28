package qmech.common.environment;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * A block entity in a Dilution Refrigerator's shell that the controller links at each formation check and unlinks when
 * the structure breaks or the controller goes. The link is not saved.
 */
public interface CryostatLink {

    /** The controller of the formed structure this block belongs to, or null when it belongs to none. */
    void link(@Nullable BlockPos controller);

    @Nullable
    BlockPos controller();
}
