package qmech.common.materials;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record MineralDigestingInput(ItemStack mineral, ItemStack canister) implements RecipeInput {

    @Override
    public ItemStack getItem(int index) {
        return switch (index) {
            case 0 -> mineral;
            case 1 -> canister;
            default -> throw new IllegalArgumentException("No slot " + index);
        };
    }

    @Override
    public int size() {
        return 2;
    }
}
