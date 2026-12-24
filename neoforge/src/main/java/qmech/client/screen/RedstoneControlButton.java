package qmech.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.machine.MachineMenu;
import qmech.common.machine.RedstoneControl;
import qmech.common.network.SetRedstoneControlPayload;

/** The click only asks the server; the icon changes once the server's value comes back through the menu data. */
final class RedstoneControlButton extends Button {

    private static final ItemStack IGNORED_ICON = new ItemStack(Items.GUNPOWDER);
    private static final ItemStack HIGH_ICON = new ItemStack(Items.REDSTONE);
    private static final ItemStack LOW_ICON = new ItemStack(Items.REDSTONE_TORCH);
    private static final ItemStack NEVER_ICON = new ItemStack(Items.BARRIER);

    private final MachineMenu menu;
    @Nullable
    private RedstoneControl shown;

    RedstoneControlButton(int x, int y, MachineMenu menu) {
        super(x, y, 18, 18, Component.empty(),
                button -> PacketDistributor.sendToServer(new SetRedstoneControlPayload(menu.containerId, menu.redstoneControl().next())),
                DEFAULT_NARRATION);
        this.menu = menu;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        RedstoneControl mode = menu.redstoneControl();
        if (mode != shown) {
            shown = mode;
            Component name = QMLang.REDSTONE_CONTROL.translate(mode.displayName());
            setMessage(name);
            setTooltip(Tooltip.create(name.copy().append(CommonComponents.NEW_LINE).append(QMLang.REDSTONE_CONTROL_HINT.translate())));
        }
        renderDefaultSprite(guiGraphics);
        guiGraphics.renderItem(icon(mode), getX() + 1, getY() + 1);
    }

    private void renderDefaultSprite(GuiGraphics guiGraphics) {
        guiGraphics.blitSprite(SPRITES.get(active, isHoveredOrFocused()), getX(), getY(), getWidth(), getHeight());
    }

    private static ItemStack icon(RedstoneControl mode) {
        return switch (mode) {
            case IGNORED -> IGNORED_ICON;
            case HIGH -> HIGH_ICON;
            case LOW -> LOW_ICON;
            case NEVER -> NEVER_ICON;
        };
    }
}
