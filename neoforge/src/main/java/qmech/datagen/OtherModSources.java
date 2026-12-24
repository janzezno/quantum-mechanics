package qmech.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;

/**
 * The heat and noise entries for other mods' blocks, each mod's behind a {@code neoforge:mod_loaded} condition. Any FE
 * holder without a noise entry already counts as weak noise, so the entries correct that guess: cables and storage are
 * silent, AE2's devices (no FE) are full machines, and only burners with an {@code active} or {@code lit} state get heat.
 * Ids read from Mekanism 10.7.20.86, AE2 19.2.20, Oritech 1.2.14 and Powah 6.2.10.
 */
public final class OtherModSources {

    /** A noise entry that silences a block and keeps the FE guess off it. */
    public static final double SILENT = 0;

    private static final List<String> POWAH_TIERS = List.of("starter", "basic", "hardened", "blazing", "niotic", "spirited", "nitro");
    private static final List<String> MEKANISM_TIERS = List.of("basic", "advanced", "elite", "ultimate");

    public record Entry(ResourceLocation block, double amount) {
    }

    public record ModSources(String modId, List<Entry> heat, List<Entry> noise) {
    }

    public static final List<ModSources> ALL = List.of(mekanism(), mekanismGenerators(), ae2(), oritech(), powah());

    private OtherModSources() {
    }

    private static ModSources mekanism() {
        String mod = "mekanism";
        List<Entry> noise = new ArrayList<>();
        Stream.concat(
                MEKANISM_TIERS.stream().flatMap(tier -> Stream.of(tier + "_universal_cable", tier + "_energy_cube", tier + "_induction_cell",
                        tier + "_induction_provider")),
                Stream.of("creative_energy_cube", "induction_casing", "induction_port")
        ).forEach(block -> noise.add(entry(mod, block, SILENT)));
        return new ModSources(mod, List.of(
                entry(mod, "resistive_heater", 40),
                entry(mod, "fuelwood_heater", 30),
                entry(mod, "superheating_element", 40)
        ), noise);
    }

    private static ModSources mekanismGenerators() {
        String mod = "mekanismgenerators";
        return new ModSources(mod, List.of(
                entry(mod, "heat_generator", 20),
                entry(mod, "fusion_reactor_controller", 40)
        ), List.of());
    }

    private static ModSources ae2() {
        String mod = "ae2";
        List<Entry> noise = new ArrayList<>();
        Stream.of("controller", "drive", "chest", "interface", "pattern_provider", "molecular_assembler", "inscriber", "charger", "io_port",
                        "spatial_io_port", "quantum_ring", "quantum_link", "wireless_access_point", "vibration_chamber")
                .forEach(block -> noise.add(entry(mod, block, 1)));
        Stream.of("cable_bus", "energy_cell", "dense_energy_cell", "creative_energy_cell")
                .forEach(block -> noise.add(entry(mod, block, SILENT)));
        return new ModSources(mod, List.of(entry(mod, "vibration_chamber", 15)), noise);
    }

    private static ModSources oritech() {
        String mod = "oritech";
        List<Entry> noise = new ArrayList<>();
        Stream.of("energy_pipe", "energy_pipe_connection", "framed_energy_pipe", "framed_energy_pipe_connection", "energy_pipe_duct_block",
                        "superconductor", "superconductor_connection", "framed_superconductor", "framed_superconductor_connection",
                        "superconductor_duct_block", "small_storage_block", "large_storage_block", "creative_storage_block")
                .forEach(block -> noise.add(entry(mod, block, SILENT)));
        return new ModSources(mod, List.of(
                entry(mod, "powered_furnace_block", 15),
                entry(mod, "reactor_rod", 30),
                entry(mod, "reactor_double_rod", 30),
                entry(mod, "reactor_quad_rod", 30)
        ), noise);
    }

    private static ModSources powah() {
        String mod = "powah";
        List<Entry> noise = new ArrayList<>();
        POWAH_TIERS.forEach(tier -> {
            noise.add(entry(mod, "energy_cable_" + tier, SILENT));
            noise.add(entry(mod, "energy_cell_" + tier, SILENT));
            noise.add(entry(mod, "ender_cell_" + tier, SILENT));
        });
        noise.add(entry(mod, "energy_cell_creative", SILENT));
        return new ModSources(mod, POWAH_TIERS.stream().map(tier -> entry(mod, "magmator_" + tier, 20)).toList(), noise);
    }

    private static Entry entry(String mod, String block, double amount) {
        return new Entry(ResourceLocation.fromNamespaceAndPath(mod, block), amount);
    }
}
