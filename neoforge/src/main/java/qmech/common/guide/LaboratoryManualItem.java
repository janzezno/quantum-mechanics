package qmech.common.guide;

import guideme.GuidesCommon;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.QMLang;
import qmech.common.registries.QMAttachmentTypes;
import qmech.common.registries.QMItems;

/**
 * The Laboratory Manual: opens the mod's guide, which GuideME shows. Every player gets one the first time they join,
 * unless the server config turns that off.
 */
public class LaboratoryManualItem extends Item {

    /** The guide the manual opens. The client builds it ({@code QMGuide}); its pages are under {@code assets/qmech/guides/qmech/guide}. */
    public static final ResourceLocation GUIDE_ID = QuantumMechanics.rl("guide");

    public LaboratoryManualItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // The guide is client-side: open it there and skip the round trip through the server.
        if (level.isClientSide()) {
            GuidesCommon.openGuide(player, GUIDE_ID);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(QMLang.MANUAL_HINT.translate().withStyle(ChatFormatting.GRAY));
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && QMConfig.SERVER.giveManualOnFirstJoin.get()) {
            giveOnce(player);
        }
    }

    /**
     * Unless they have had one this way before. It drops at their feet when the inventory is full.
     *
     * @return whether it gave one
     */
    public static boolean giveOnce(ServerPlayer player) {
        if (player.getData(QMAttachmentTypes.RECEIVED_MANUAL)) {
            return false;
        }
        player.setData(QMAttachmentTypes.RECEIVED_MANUAL, true);
        ItemHandlerHelper.giveItemToPlayer(player, QMItems.LABORATORY_MANUAL.toStack());
        return true;
    }
}
