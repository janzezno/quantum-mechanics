package qmech.common.scanner;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.registries.QMRegistries;
import qmech.common.registries.QMScannerTargets;

/**
 * Reads the {@code qmech:scanner_target} registry: the targets in a fixed order, and the one a scanner is tuned to.
 */
public final class ScannerTargets {

    private ScannerTargets() {
    }

    /**
     * Every target with blocks in this pack, ordered by id, so stepping through them is the same on server and client
     * (both hold the same tags).
     */
    public static List<Holder.Reference<ScannerTarget>> all(HolderLookup.Provider registries) {
        return registries.lookup(QMRegistries.SCANNER_TARGET).stream()
                .flatMap(HolderLookup.RegistryLookup::listElements)
                .filter(target -> !target.value().isEmpty())
                .sorted(Comparator.comparing(target -> target.key().location()))
                .toList();
    }

    /**
     * The target {@code settings} name. If they name none, or one a datapack has since removed or emptied, Niobium,
     * the scanner's first job, or else the first target. Null only when no target has blocks.
     */
    public static Holder.@Nullable Reference<ScannerTarget> resolve(HolderLookup.Provider registries, ScannerSettings settings) {
        List<Holder.Reference<ScannerTarget>> targets = all(registries);
        if (targets.isEmpty()) {
            return null;
        }
        Optional<ResourceKey<ScannerTarget>> chosen = settings.target();
        return chosen.flatMap(key -> targets.stream().filter(target -> target.is(key)).findFirst())
                .or(() -> targets.stream().filter(target -> target.is(QMScannerTargets.NIOBIUM)).findFirst())
                .orElse(targets.getFirst());
    }

    public static Holder.@Nullable Reference<ScannerTarget> step(HolderLookup.Provider registries, ScannerSettings settings, boolean up) {
        List<Holder.Reference<ScannerTarget>> targets = all(registries);
        Holder.Reference<ScannerTarget> current = resolve(registries, settings);
        if (current == null) {
            return null;
        }
        int index = targets.indexOf(current);
        return targets.get(Math.floorMod(index + (up ? 1 : -1), targets.size()));
    }

    /**
     * The target's name, its icon's, or the bare id if a datapack has removed it since the scan.
     */
    public static Component name(HolderLookup.Provider registries, ResourceKey<ScannerTarget> key) {
        return registries.lookup(QMRegistries.SCANNER_TARGET).flatMap(lookup -> lookup.get(key))
                .map(target -> target.value().name())
                .orElseGet(() -> QMLang.SCAN_TARGET_UNKNOWN.translate(key.location().toString()));
    }
}
