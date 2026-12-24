package qmech.common.energy;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMConfig;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.physics.optics.Blackbody;
import qmech.physics.optics.LaserLine;
import qmech.physics.optics.PhotonSpectrum;
import qmech.physics.optics.Photovoltaics;

/**
 * Turns sunlight on its top and a Power Laser's beam on its front into FE through a stack of up to two solar cells, top
 * cell first; each keeps its band gap from every photon above the gap that reaches it ({@link Photovoltaics}). A silicon
 * cell alone at a clear noon makes {@value #SILICON_PEAK_FE_PER_TICK} FE per tick. {@code energy.sunlightMultiplier}
 * scales the sunlight's FE and never a beam's, so FE → light → FE stays lossy. Output below a whole FE carries over.
 */
public class PhotonicGeneratorBlockEntity extends MachineBlockEntity {

    public static final int CAPACITY = 20_000;
    /** At the default sunlight; {@link #outputLimit} scales it up with {@code energy.sunlightMultiplier}. */
    public static final int MAX_OUTPUT = 120;
    /** FE per tick of a Silicon Solar Cell alone in a clear noon sun. */
    public static final double SILICON_PEAK_FE_PER_TICK = 45;
    /** Crystalline silicon's band gap at room temperature, in eV. */
    public static final double SILICON_BAND_GAP_EV = 1.12;
    /** FE per tick the sunlight on top would give if all of it were kept; scaled so silicon gives {@link #SILICON_PEAK_FE_PER_TICK}. */
    public static final double SUNLIGHT_FE_PER_TICK = SILICON_PEAK_FE_PER_TICK / Photovoltaics.efficiency(Blackbody.SUN, SILICON_BAND_GAP_EV);
    public static final int SAMPLE_INTERVAL = 20;

    public static final int TOP_CELL_SLOT = 0;
    public static final int BOTTOM_CELL_SLOT = 1;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.storage(PhotonicGeneratorBlockEntity::isSolarCell),
            MachineInventory.SlotSpec.storage(PhotonicGeneratorBlockEntity::isSolarCell));

    /** Sunlight and shares are in 1/{@link #FRACTION_SCALE}; output and beam power in thousandths of an FE per tick. */
    public static final int DATA_STATUS = BASE_DATA_COUNT;
    public static final int DATA_SUNLIGHT = BASE_DATA_COUNT + 1;
    public static final int DATA_TOP_SHARE = BASE_DATA_COUNT + 2;
    public static final int DATA_BOTTOM_SHARE = BASE_DATA_COUNT + 3;
    public static final int DATA_OUTPUT = BASE_DATA_COUNT + 4;
    /** The wavelength of the beam on the front in nm, or 0 for none. */
    public static final int DATA_BEAM_WAVELENGTH = BASE_DATA_COUNT + 5;
    public static final int DATA_BEAM_LIGHT = BASE_DATA_COUNT + 6;
    public static final int DATA_BEAM_TOP_SHARE = BASE_DATA_COUNT + 7;
    public static final int DATA_BEAM_BOTTOM_SHARE = BASE_DATA_COUNT + 8;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 9;
    public static final int FRACTION_SCALE = 10_000;

    public static final int STATUS_NO_CELLS = 0;
    public static final int STATUS_NO_SKY = 1;
    public static final int STATUS_NIGHT = 2;
    public static final int STATUS_STOPPED = 3;
    public static final int STATUS_FULL = 4;
    public static final int STATUS_GENERATING = 5;
    /** A beam arrives, but its photons clear neither cell's gap, and there's no sunlight. */
    public static final int STATUS_BEAM_BELOW_GAP = 6;

    private static final String TAG_FE_FRACTION = "fe_fraction";

    private final EnergyOutput output = new EnergyOutput(this);
    /** Each slot's share of the light's power, or null until the cells are read again. */
    @Nullable
    private double[] shares;
    /** Each slot's share of the beam's power at {@link #beamSharesNm}, or null until read again. */
    @Nullable
    private double[] beamShares;
    private int beamSharesNm;
    /** Beam power handed over since the last tick, in FE per tick, and its wavelength. */
    private double incomingBeam;
    private int incomingBeamNm;
    private double beamLight;
    private int beamNm;
    private double sunlight;
    private boolean openSky;
    private int sampleCooldown;
    /** FE made but not yet whole, from 0 to 1. */
    private double feFraction;
    private double powerPerTick;
    private int status = STATUS_NO_CELLS;

    public PhotonicGeneratorBlockEntity(BlockPos pos, BlockState state) {
        // Neighbours may pull up to MAX_OUTPUT per call but can't push energy in.
        super(QMBlockEntityTypes.PHOTONIC_GENERATOR.get(), pos, state, CAPACITY, 0, MAX_OUTPUT, SLOTS);
    }

    public static boolean isSolarCell(ItemStack stack) {
        return SolarCell.of(stack) != null;
    }

    @Override
    @Nullable
    public SoundEvent runningSound() {
        return null;
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        if (--sampleCooldown <= 0) {
            sampleCooldown = SAMPLE_INTERVAL;
            openSky = Sunlight.hasOpenSky(level, pos);
            sunlight = openSky ? Sunlight.onTopOf(level, pos) : 0;
        }
        // Each hand-over is used exactly once, whichever of laser and generator ticks first.
        beamLight = incomingBeam;
        beamNm = beamLight > 0 ? incomingBeamNm : 0;
        incomingBeam = 0;
        double sunMultiplier = QMConfig.SERVER.sunlightMultiplier.get();
        double available = SUNLIGHT_FE_PER_TICK * sunMultiplier * efficiency() * sunlight + beamLight * beamEfficiency();
        powerPerTick = mayWork ? available : 0;
        boolean generated = false;
        if (!hasCells()) {
            status = STATUS_NO_CELLS;
        } else if (available == 0) {
            status = beamLight > 0 ? STATUS_BEAM_BELOW_GAP : !openSky ? STATUS_NO_SKY : STATUS_NIGHT;
        } else if (!mayWork) {
            status = STATUS_STOPPED;
        } else if (energy().room() <= 0) {
            // A full buffer wastes the light, as a disconnected panel does.
            status = STATUS_FULL;
            feFraction = 0;
        } else {
            status = STATUS_GENERATING;
            feFraction += powerPerTick;
            int whole = (int) feFraction;
            energy().generate(whole);
            feFraction -= whole;
            generated = true;
        }
        int limit = outputLimit(sunMultiplier);
        energy().setMaxExtract(limit);
        output.push(level, pos, limit);
        return generated;
    }

    /**
     * The most FE handed to neighbours per tick at a sunlight multiplier: {@link #MAX_OUTPUT}, scaled up with the
     * multiplier but never down, since a beam alone can still deliver up to half of it.
     */
    public static int outputLimit(double sunlightMultiplier) {
        return (int) Math.ceil(MAX_OUTPUT * Math.max(1, sunlightMultiplier));
    }

    @Override
    protected void onInventoryChanged(int slot) {
        super.onInventoryChanged(slot);
        shares = null;
        beamShares = null;
    }

    /**
     * Takes a Power Laser's beam on the front for one tick: {@code lightPerTick} FE per tick of light at
     * {@code wavelengthNm}. The generator turns it into FE on its next tick.
     */
    public void receiveBeam(double lightPerTick, int wavelengthNm) {
        incomingBeam += lightPerTick;
        incomingBeamNm = wavelengthNm;
    }

    private boolean hasCells() {
        return !inventory().getStackInSlot(TOP_CELL_SLOT).isEmpty() || !inventory().getStackInSlot(BOTTOM_CELL_SLOT).isEmpty();
    }

    public double beamEfficiency() {
        return beamShare(TOP_CELL_SLOT) + beamShare(BOTTOM_CELL_SLOT);
    }

    /** 0 for an empty slot or no beam. */
    public double beamShare(int slot) {
        if (beamNm == 0) {
            return 0;
        }
        if (beamShares == null || beamSharesNm != beamNm) {
            beamShares = readCells(LaserLine.ofWavelength(beamNm / 1e9));
            beamSharesNm = beamNm;
        }
        return beamShares[slot];
    }

    public double beamLight() {
        return beamLight;
    }

    public int beamWavelengthNm() {
        return beamNm;
    }

    public double efficiency() {
        double[] cells = shares();
        return cells[TOP_CELL_SLOT] + cells[BOTTOM_CELL_SLOT];
    }

    /** 0 for an empty slot. */
    public double cellShare(int slot) {
        return shares()[slot];
    }

    private double[] shares() {
        if (shares == null) {
            shares = readCells(Blackbody.SUN);
        }
        return shares;
    }

    private double[] readCells(PhotonSpectrum light) {
        double[] result = new double[SLOTS.size()];
        SolarCell top = SolarCell.of(inventory().getStackInSlot(TOP_CELL_SLOT));
        SolarCell bottom = SolarCell.of(inventory().getStackInSlot(BOTTOM_CELL_SLOT));
        if (top != null && bottom != null) {
            double[] both = Photovoltaics.contributions(light, top.bandGapEv(), bottom.bandGapEv());
            result[TOP_CELL_SLOT] = both[0];
            result[BOTTOM_CELL_SLOT] = both[1];
        } else if (top != null) {
            result[TOP_CELL_SLOT] = Photovoltaics.efficiency(light, top.bandGapEv());
        } else if (bottom != null) {
            // An empty top slot lets all the light through.
            result[BOTTOM_CELL_SLOT] = Photovoltaics.efficiency(light, bottom.bandGapEv());
        }
        return result;
    }

    /** At the last reading, 0 to 1. */
    public double sunlight() {
        return sunlight;
    }

    public double powerPerTick() {
        return powerPerTick;
    }

    public int status() {
        return status;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_STATUS -> status;
            case DATA_SUNLIGHT -> (int) Math.round(sunlight * FRACTION_SCALE);
            case DATA_TOP_SHARE -> (int) Math.round(cellShare(TOP_CELL_SLOT) * FRACTION_SCALE);
            case DATA_BOTTOM_SHARE -> (int) Math.round(cellShare(BOTTOM_CELL_SLOT) * FRACTION_SCALE);
            case DATA_OUTPUT -> (int) Math.round(powerPerTick * 1000);
            case DATA_BEAM_WAVELENGTH -> beamNm;
            case DATA_BEAM_LIGHT -> (int) Math.round(beamLight * 1000);
            case DATA_BEAM_TOP_SHARE -> (int) Math.round(beamShare(TOP_CELL_SLOT) * FRACTION_SCALE);
            case DATA_BEAM_BOTTOM_SHARE -> (int) Math.round(beamShare(BOTTOM_CELL_SLOT) * FRACTION_SCALE);
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new PhotonicGeneratorMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble(TAG_FE_FRACTION, feFraction);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feFraction = Math.clamp(tag.getDouble(TAG_FE_FRACTION), 0, 1);
        shares = null;
        beamShares = null;
    }

    public double feFraction() {
        return feFraction;
    }
}
