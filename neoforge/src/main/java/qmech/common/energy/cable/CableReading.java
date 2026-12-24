package qmech.common.energy.cable;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.Units;

/**
 * What a cable network shows on right-click.
 *
 * @param cables    cables in the network
 * @param connected blocks it connects to that hold FE (machines, generators)
 * @param rating    the most FE it takes in per tick
 * @param flow      what it carried and lost per tick over the last full reading window; null until it has run one
 * @param cooling   the superconducting run the cable read belongs to; null for a cable that has no critical temperature
 */
public record CableReading(int cables, int connected, int rating, @Nullable Flow flow, @Nullable Cooling cooling) {

    public static final CableReading NONE = new CableReading(0, 0, 0, null, null);

    public Component describe() {
        Component network = describeFlow();
        return cooling == null ? network : cooling.describe(network);
    }

    private Component describeFlow() {
        Component size = QMLang.CABLE_READING_SIZE.translate(cables, connected);
        if (flow == null) {
            return QMLang.CABLE_READING_MEASURING.translate(size);
        }
        if (flow.carried() <= 0) {
            return QMLang.CABLE_READING_IDLE.translate(size);
        }
        return QMLang.CABLE_READING_FLOW.translate(size, String.format(Locale.ROOT, "%.1f", flow.carried()), rating, String.format(Locale.ROOT, "%.1f", flow.lost()),
                String.format(Locale.ROOT, "%.1f %%", flow.lostShare() * 100));
    }

    /**
     * @param carried FE taken in per tick
     * @param lost    FE turned into heat per tick
     */
    public record Flow(double carried, double lost) {

        public static final Flow IDLE = new Flow(0, 0);

        public double lostShare() {
            return carried > 0 ? lost / carried : 0;
        }
    }

    /**
     * The cooling of one run of touching superconducting cables.
     *
     * @param blocks              cables in the run
     * @param coldHeads           Cryocoolers on the run with their cold head below the critical temperature
     * @param coolingDown         Cryocoolers on the run that run but whose cold head is still warmer
     * @param needed              cold heads the run needs to superconduct
     * @param criticalTemperature the cable's critical temperature in K
     * @param superconducting     whether the run is cold enough to lose nothing
     */
    public record Cooling(int blocks, int coldHeads, int coolingDown, int needed, double criticalTemperature, boolean superconducting) {

        private Component describe(Component network) {
            QMLang text = superconducting ? QMLang.CABLE_READING_SUPERCONDUCTING
                    : coldHeads + coolingDown >= needed ? QMLang.CABLE_READING_COOLING_DOWN : QMLang.CABLE_READING_WARM;
            return text.translate(network, Units.temperature(criticalTemperature), coldHeads, needed);
        }
    }
}
