package qmech.client;

import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.energy.SolarCell;

/** Every item in the {@code qmech:solar_cells} data map, a pack's own cells included. */
public final class SolarCellTooltip {

    private SolarCellTooltip() {
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        SolarCell cell = SolarCell.of(event.getItemStack());
        if (cell != null) {
            event.getToolTip().add(QMLang.SOLAR_CELL_BAND_GAP.translate(Units.withPlaces(cell.bandGapEv(), 2) + " eV").withStyle(ChatFormatting.GRAY));
        }
    }
}
