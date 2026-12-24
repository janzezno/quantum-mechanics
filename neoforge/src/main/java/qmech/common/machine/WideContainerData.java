package qmech.common.machine;

import net.minecraft.world.inventory.ContainerData;

/**
 * Vanilla menu data sends each value as a 16-bit short; this sends every value as two slots, low half first, since
 * energy buffers exceed 32,767 FE.
 */
public final class WideContainerData implements ContainerData {

    private final ContainerData values;

    public WideContainerData(ContainerData values) {
        this.values = values;
    }

    @Override
    public int get(int index) {
        int value = values.get(index >> 1);
        return (index & 1) == 0 ? value & 0xFFFF : value >>> 16;
    }

    @Override
    public void set(int index, int half) {
        int value = values.get(index >> 1);
        int bits = half & 0xFFFF;
        values.set(index >> 1, (index & 1) == 0 ? (value & 0xFFFF0000) | bits : (value & 0xFFFF) | (bits << 16));
    }

    @Override
    public int getCount() {
        return values.getCount() * 2;
    }
}
