package qmech.datagen;

import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineBlock;
import qmech.common.registries.QMBlocks;

public class QMBlockStateProvider extends BlockStateProvider {

    private final ExistingFileHelper existingFileHelper;
    private final Casing tier0 = tierCasing(0);
    private final Casing tier1 = tierCasing(1);
    private final Casing tier2 = tierCasing(2);
    private ModelFile orientableGlow;

    public QMBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, QuantumMechanics.MODID, existingFileHelper);
        this.existingFileHelper = existingFileHelper;
    }

    private record Casing(ResourceLocation side, ResourceLocation top) {

        Casing withTop(ResourceLocation top) {
            return new Casing(side, top);
        }
    }

    private Casing tierCasing(int tier) {
        return new Casing(modLoc("block/casing_t" + tier + "_side"), modLoc("block/casing_t" + tier + "_top"));
    }

    @Override
    protected void registerStatesAndModels() {
        orientableGlow = orientableGlow();

        simpleBlockWithItem(QMBlocks.LAB_TILE.get(), cubeAll(QMBlocks.LAB_TILE.get()));
        ore(QMBlocks.NIOBIUM_ORE.get(), "niobium_ore", "stone");
        ore(QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), "deepslate_niobium_ore", "deepslate");
        ore(QMBlocks.MONAZITE_ORE.get(), "monazite_ore", "stone");
        ore(QMBlocks.DEEPSLATE_MONAZITE_ORE.get(), "deepslate_monazite_ore", "deepslate");
        simpleBlockWithItem(QMBlocks.NIOBIUM_BLOCK.get(), cubeAll(QMBlocks.NIOBIUM_BLOCK.get()));
        simpleBlockWithItem(QMBlocks.RAW_NIOBIUM_BLOCK.get(), cubeAll(QMBlocks.RAW_NIOBIUM_BLOCK.get()));
        simpleBlockWithItem(QMBlocks.RAW_MONAZITE_BLOCK.get(), cubeAll(QMBlocks.RAW_MONAZITE_BLOCK.get()));

        machine(QMBlocks.BASIC_GENERATOR.get(), "basic_generator", tier0);
        machine(QMBlocks.LABORATORY_WORKBENCH.get(), "laboratory_workbench", tier0.withTop(modLoc("block/laboratory_workbench_top")));
        machine(QMBlocks.RESEARCH_STATION.get(), "research_station", tier0);
        machine(QMBlocks.MINERAL_DIGESTER.get(), "mineral_digester", tier0);

        machine(QMBlocks.LIGHT_SOURCE.get(), "light_source", tier0);
        horizontal(QMBlocks.PHOTOELECTRIC_CELL.get(), orientable("photoelectric_cell", tier0));

        machine(QMBlocks.LASER_EMITTER.get(), "laser_emitter", tier1);
        machine(QMBlocks.ELECTRON_GUN.get(), "electron_gun", tier1);
        horizontal(QMBlocks.SLIT_PLATE.get(), slitPlate());
        horizontal(QMBlocks.WHICH_PATH_DETECTOR.get(), throughBeam("which_path_detector", modLoc("block/which_path_detector_front")));
        detectionScreen();
        horizontal(QMBlocks.QUANTUM_ANALYZER.get(), orientable("quantum_analyzer", tier1));

        machine(QMBlocks.ATOM_OVEN.get(), "atom_oven", tier1);
        horizontal(QMBlocks.STERN_GERLACH_MAGNET.get(), throughBeam("stern_gerlach_magnet", modLoc("block/stern_gerlach_magnet_front")));
        horizontal(QMBlocks.SPIN_DETECTOR.get(), orientable("spin_detector", tier1));

        reflector(QMBlocks.MIRROR.get(), "mirror");
        reflector(QMBlocks.BEAM_SPLITTER.get(), "beam_splitter");
        horizontal(QMBlocks.PHASE_SHIFTER.get(), throughBeam("phase_shifter", modLoc("block/phase_shifter_front")));
        horizontal(QMBlocks.POLARIZER.get(), throughBeam("polarizer", modLoc("block/polarizer_front")));
        horizontal(QMBlocks.WAVE_PLATE.get(), throughBeam("wave_plate", modLoc("block/wave_plate_front")));
        horizontal(QMBlocks.SINGLE_PHOTON_DETECTOR.get(), orientable("single_photon_detector", tier1));

        machine(QMBlocks.QUBIT_GENERATOR.get(), "qubit_generator", tier2);
        machine(QMBlocks.GATE_STATION.get(), "gate_station", tier2);
        machine(QMBlocks.MEASUREMENT_CHAMBER.get(), "measurement_chamber", tier2);
        machine(QMBlocks.BELL_TEST_APPARATUS.get(), "bell_test_apparatus", tier2);
        machine(QMBlocks.BLOCH_VIEWER.get(), "bloch_viewer", tier2);
        machine(QMBlocks.QUBIT_STORAGE.get(), "qubit_storage", tier2);
        machine(QMBlocks.SCANNER_DOCK.get(), "scanner_dock", tier2);
        machine(QMBlocks.CRYOCOOLER.get(), "cryocooler", tier2);
        simpleBlockWithItem(QMBlocks.DECOHERENCE_SHIELD.get(), cubeAll(QMBlocks.DECOHERENCE_SHIELD.get()));
        simpleBlockWithItem(QMBlocks.CRYOSTAT_CASING.get(), cubeAll(QMBlocks.CRYOSTAT_CASING.get()));
        simpleBlockWithItem(QMBlocks.CRYOSTAT_PORT.get(), cubeAll(QMBlocks.CRYOSTAT_PORT.get()));
        simpleBlockWithItem(QMBlocks.MIXING_CHAMBER.get(), cubeAll(QMBlocks.MIXING_CHAMBER.get()));
        ResourceLocation casing = modLoc("block/cryostat_casing");
        machine(QMBlocks.DILUTION_REFRIGERATOR.get(), "dilution_refrigerator", new Casing(casing, casing));
        machine(QMBlocks.ENTANGLEMENT_SOURCE.get(), "entanglement_source", new Casing(casing, casing));
        machine(QMBlocks.PHOTONIC_GENERATOR.get(), "photonic_generator", tier2.withTop(modLoc("block/photonic_generator_top")));
        machine(QMBlocks.POWER_LASER.get(), "power_laser", tier2);
        cable(QMBlocks.COPPER_CABLE.get(), "copper_cable");
        cable(QMBlocks.NIOBIUM_CABLE.get(), "niobium_cable");
    }

    private void cable(Block block, String name) {
        ResourceLocation texture = modLoc("block/" + name);
        ModelFile core = models().getBuilder(name + "_core")
                .texture("cable", texture).texture("particle", texture)
                .element().from(5, 5, 5).to(11, 11, 11).allFaces((direction, face) -> face.texture("#cable")).end();
        ModelFile arm = models().getBuilder(name + "_side")
                .texture("cable", texture).texture("particle", texture)
                .element().from(5, 5, 0).to(11, 11, 5)
                .face(Direction.NORTH).texture("#cable").cullface(Direction.NORTH).end()
                .face(Direction.EAST).texture("#cable").end()
                .face(Direction.WEST).texture("#cable").end()
                .face(Direction.UP).texture("#cable").end()
                .face(Direction.DOWN).texture("#cable").end()
                .end();
        MultiPartBlockStateBuilder builder = getMultipartBuilder(block);
        builder.part().modelFile(core).addModel().end();
        builder.part().modelFile(arm).uvLock(true).addModel().condition(PipeBlock.NORTH, true).end();
        builder.part().modelFile(arm).rotationY(90).uvLock(true).addModel().condition(PipeBlock.EAST, true).end();
        builder.part().modelFile(arm).rotationY(180).uvLock(true).addModel().condition(PipeBlock.SOUTH, true).end();
        builder.part().modelFile(arm).rotationY(270).uvLock(true).addModel().condition(PipeBlock.WEST, true).end();
        builder.part().modelFile(arm).rotationX(270).uvLock(true).addModel().condition(PipeBlock.UP, true).end();
        builder.part().modelFile(arm).rotationX(90).uvLock(true).addModel().condition(PipeBlock.DOWN, true).end();
        itemModels().withExistingParent(name, mcLoc("block/block"))
                .texture("cable", texture).texture("particle", texture)
                .element().from(0, 5, 5).to(16, 11, 11).allFaces((direction, face) -> face.texture("#cable")).end();
    }

    /**
     * Vanilla's own rock texture under the mod's overlay, as the grass block is built, so the rock follows a resource pack
     * and no vanilla texture is copied.
     */
    private void ore(Block block, String name, String rock) {
        ResourceLocation rockTexture = mcLoc("block/" + rock);
        ModelFile model = models().withExistingParent(name, mcLoc("block/block"))
                .renderType("cutout_mipped")
                .texture("particle", rockTexture)
                .texture("rock", rockTexture)
                .texture("overlay", modLoc("block/" + name + "_overlay"))
                .element().allFaces((direction, face) -> face.texture("#rock").cullface(direction)).end()
                .element().allFaces((direction, face) -> face.texture("#overlay").cullface(direction)).end();
        simpleBlockWithItem(block, model);
    }

    private void reflector(Block block, String name) {
        ResourceLocation side = modLoc("block/" + name + "_side");
        ResourceLocation top = modLoc("block/" + name + "_top");
        horizontal(block, models().cube(name, top, top, side, side, side, side).texture("particle", side));
    }

    private void horizontal(Block block, ModelFile model) {
        horizontalBlock(block, model);
        simpleBlockItem(block, model);
    }

    private ModelFile orientable(String name, Casing casing) {
        return models().orientable(name, casing.side(), modLoc("block/" + name + "_front"), casing.top());
    }

    private ModelFile throughBeam(String name, ResourceLocation face) {
        return models().cube(name, tier1.top(), tier1.top(), face, face, tier1.side(), tier1.side()).texture("particle", tier1.side());
    }

    private void detectionScreen() {
        ModelFile model = throughBeam("detection_screen", modLoc("block/detection_screen_front"));
        horizontalBlock(QMBlocks.DETECTION_SCREEN.get(), model);
        ResourceLocation icon = modLoc("block/detection_screen_icon");
        itemModels().getBuilder("detection_screen").parent(model).texture("north", icon).texture("south", icon);
    }

    private ModelFile slitPlate() {
        ResourceLocation plate = modLoc("block/slit_plate");
        return models().getBuilder("slit_plate")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .renderType("cutout")
                .texture("plate", plate)
                .texture("particle", plate)
                .element().from(0, 0, 7).to(16, 16, 9)
                .face(Direction.NORTH).texture("#plate").end()
                .face(Direction.SOUTH).texture("#plate").end()
                .face(Direction.EAST).uvs(0, 0, 2, 16).texture("#plate").end()
                .face(Direction.WEST).uvs(0, 0, 2, 16).texture("#plate").end()
                .face(Direction.UP).uvs(0, 0, 16, 2).texture("#plate").cullface(Direction.UP).end()
                .face(Direction.DOWN).uvs(0, 0, 16, 2).texture("#plate").cullface(Direction.DOWN).end()
                .end();
    }

    /** When a {@code <name>_front_active_glow} overlay exists, the active model draws it at full brightness. */
    private void machine(Block block, String name, Casing casing) {
        ModelFile idle = models().orientable(name, casing.side(), modLoc("block/" + name + "_front"), casing.top());
        ResourceLocation activeFront = modLoc("block/" + name + "_front_active");
        ResourceLocation glow = modLoc("block/" + name + "_front_active_glow");
        ModelFile active = existingFileHelper.exists(glow, PackType.CLIENT_RESOURCES, ".png", "textures")
                ? models().getBuilder(name + "_active").parent(orientableGlow)
                        .texture("side", casing.side()).texture("front", activeFront).texture("top", casing.top())
                        .texture("bottom", casing.top()).texture("front_glow", glow)
                : models().orientable(name + "_active", casing.side(), activeFront, casing.top());
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(MachineBlock.ACTIVE) ? active : idle)
                // The orientable model faces north; Direction.toYRot() counts from south.
                .rotationY(((int) state.getValue(MachineBlock.FACING).toYRot() + 180) % 360)
                .build());
        simpleBlockItem(block, idle);
    }

    private ModelFile orientableGlow() {
        return models().getBuilder("orientable_glow")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .renderType("cutout")
                .texture("particle", "#front")
                .element()
                .face(Direction.DOWN).texture("#bottom").cullface(Direction.DOWN).end()
                .face(Direction.UP).texture("#top").cullface(Direction.UP).end()
                .face(Direction.NORTH).texture("#front").cullface(Direction.NORTH).end()
                .face(Direction.SOUTH).texture("#side").cullface(Direction.SOUTH).end()
                .face(Direction.WEST).texture("#side").cullface(Direction.WEST).end()
                .face(Direction.EAST).texture("#side").cullface(Direction.EAST).end()
                .end()
                .element()
                .shade(false)
                .ao(false)
                .emissivity(15, 15)
                .face(Direction.NORTH).texture("#front_glow").cullface(Direction.NORTH).end()
                .end();
    }
}
