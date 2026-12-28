package qmech.common.scanner;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.environment.Environments;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.Qubits;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMSoundEvents;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Gates;
import qmech.physics.quantum.RamseySensing;

/**
 * A handheld Ramsey magnetometer. Each scan spends {@link #SHOTS} prepared Qubit Cells, settled where the holder stands
 * and turned by the target blocks' field ({@link RamseySensing}), and judges the batch once: a target within
 * {@link #RANGE} blocks, nothing, or can't tell. A find also gives the field's direction, which the needle shows. It never
 * peeks at a state and never gives a distance. Sneak-use opens the screen.
 */
public class QuantumScannerItem extends Item {

    /** Target blocks farther away, in blocks, give no field. */
    public static final int RANGE = 20;
    /** 18 strength, 12 axis and 6 contrast probes. */
    public static final int SHOTS = 36;
    /** A block's field is its strength within r₀ = 4 blocks, falling as (r₀/r)² out to {@link #RANGE}; phase 1.5 rad · tanh(B/0.025). */
    public static final RamseySensing SENSOR = new RamseySensing(4, 0.025, 1.5, RANGE);
    /** A "nothing" rules out a vein of this many blocks at the edge of the range, or anything nearer or larger. */
    public static final int REFERENCE_BLOCKS = 5;
    public static final int COOLDOWN_TICKS = 20;
    /**
     * The item property that turns the needle (set on the client by {@code ScannerNeedle}): the share of a turn
     * clockwise from straight ahead, shown by one of {@link #NEEDLE_FRAMES} item models.
     */
    public static final ResourceLocation NEEDLE = QuantumMechanics.rl("needle");
    public static final int NEEDLE_FRAMES = 32;

    public QuantumScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack scanner = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isSecondaryUseActive()) {
                serverPlayer.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new QuantumScannerMenu(containerId, inventory, hand),
                        scanner.getHoverName()), buffer -> buffer.writeEnum(hand));
            } else {
                Scan scan = scan(serverPlayer, scanner, new SplittableRandom(level.getRandom().nextLong()));
                player.displayClientMessage(scan.message(), true);
                player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            }
        }
        return InteractionResultHolder.sidedSuccess(scanner, level.isClientSide());
    }

    public record Scan(@Nullable ScanReading reading, Component message) {
    }

    /** A magazine with fewer than {@link #SHOTS} prepared cells spends nothing: a batch is never cut short or topped up. */
    public static Scan scan(ServerPlayer player, ItemStack scanner, RandomGenerator random) {
        ServerLevel level = player.serverLevel();
        ScannerSettings settings = scanner.getOrDefault(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT);
        Holder.Reference<ScannerTarget> target = ScannerTargets.resolve(level.registryAccess(), settings);
        if (target == null) {
            return new Scan(null, QMLang.SCAN_NO_TARGETS.translate().withStyle(ChatFormatting.RED));
        }
        ProbeMagazine magazine = scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
        if (magazine.prepared().size() < SHOTS) {
            // Refused before the field is summed, which is the costly part.
            return new Scan(null, QMLang.SCAN_TOO_FEW_CELLS.translate(SHOTS, magazine.prepared().size()).withStyle(ChatFormatting.RED));
        }
        Vec3 eye = player.getEyePosition();
        Scan scan = spend(level, eye, scanner, target.key(), field(level, eye, target.value()), random);
        if (scan.reading() != null) {
            // Everyone near hears it, the holder included: the sound says only what the verdict line says.
            level.playSound(null, player.getX(), player.getY(), player.getZ(), sound(scan.reading().verdict(level.registryAccess())), SoundSource.PLAYERS,
                    1.0F, 1.0F);
        }
        return scan;
    }

    /** A find, or nothing found for every other verdict; an undecided scan's words say why. */
    public static SoundEvent sound(RamseySensing.Verdict verdict) {
        return verdict == RamseySensing.Verdict.DETECTED ? QMSoundEvents.SCANNER_FIND.get() : QMSoundEvents.SCANNER_NOTHING.get();
    }

    /** {@code field} is in world axes, and each cell is settled at {@code eye}. Fewer prepared cells spend nothing. */
    public static Scan spend(ServerLevel level, Vec3 eye, ItemStack scanner, ResourceKey<ScannerTarget> target, double[] field, RandomGenerator random) {
        ProbeMagazine magazine = scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
        if (magazine.prepared().size() < SHOTS) {
            return new Scan(null, QMLang.SCAN_TOO_FEW_CELLS.translate(SHOTS, magazine.prepared().size()).withStyle(ChatFormatting.RED));
        }
        RamseySensing.Turns turns = SENSOR.turns(field[0], field[1], field[2]);
        Decoherence decoherence = Environments.decoherence(level, BlockPos.containing(eye));
        long now = level.getGameTime();
        int[] plus = new int[RamseySensing.GROUPS];
        for (int shot = 0; shot < SHOTS; shot++) {
            // RamseySensing.shot through Qubits, so a probe that is half of a pair collapses its partner.
            QubitState probe = Qubits.settle(level.getServer(), magazine.prepared().get(shot), decoherence, now);
            RamseySensing.Probe how = RamseySensing.probe(shot);
            probe = Qubits.apply(level.getServer(), probe, Gates.rz(how.turn(turns)));
            if (Qubits.measure(level.getServer(), probe, how.basis(), random).outcome() == 0) {
                plus[how.group()]++;
            }
        }
        List<QubitState> left = magazine.prepared().subList(SHOTS, magazine.prepared().size());
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(left, magazine.spent() + SHOTS));
        ScanReading reading = new ScanReading(target, SHOTS, plus[RamseySensing.STRENGTH_GROUP], plus[RamseySensing.CONTRAST_GROUP], plus[0], plus[1],
                plus[2]);
        scanner.set(QMDataComponents.SCAN_READING, reading);
        return new Scan(reading, reading.describe(level.registryAccess()));
    }

    /**
     * The target blocks' field at {@code eye} in world axes, each block pointing from the eye towards it. Only loaded chunks
     * count; a section out of range, or whose palette can't hold the target, is skipped unread.
     */
    public static double[] field(Level level, Vec3 eye, ScannerTarget target) {
        double range = SENSOR.fieldRange();
        Predicate<BlockState> isTarget = state -> state.is(target.blocks());
        double[] field = new double[3];
        int minX = SectionPos.blockToSectionCoord(Mth.floor(eye.x - range));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(eye.x + range));
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(eye.z - range));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(eye.z + range));
        int minY = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(Mth.floor(eye.y - range)));
        int maxY = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(Mth.floor(eye.y + range)));
        for (int chunkX = minX; chunkX <= maxX; chunkX++) {
            for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
                ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                for (int sectionY = minY; sectionY <= maxY; sectionY++) {
                    SectionPos pos = SectionPos.of(chunkX, sectionY, chunkZ);
                    if (distanceSquared(eye, pos) > range * range) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
                    if (section.hasOnlyAir() || !section.maybeHas(isTarget)) {
                        continue;
                    }
                    addSection(section, pos, eye, target.strength(), isTarget, field);
                }
            }
        }
        return field;
    }

    private static double distanceSquared(Vec3 eye, SectionPos pos) {
        double dx = Math.max(0, Math.max(pos.minBlockX() - eye.x, eye.x - (pos.maxBlockX() + 1)));
        double dy = Math.max(0, Math.max(pos.minBlockY() - eye.y, eye.y - (pos.maxBlockY() + 1)));
        double dz = Math.max(0, Math.max(pos.minBlockZ() - eye.z, eye.z - (pos.maxBlockZ() + 1)));
        return dx * dx + dy * dy + dz * dz;
    }

    private static void addSection(LevelChunkSection section, SectionPos pos, Vec3 eye, double strength, Predicate<BlockState> isTarget, double[] field) {
        double range = SENSOR.fieldRange();
        for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                    double dx = pos.minBlockX() + x + 0.5 - eye.x;
                    double dy = pos.minBlockY() + y + 0.5 - eye.y;
                    double dz = pos.minBlockZ() + z + 0.5 - eye.z;
                    double distanceSquared = dx * dx + dy * dy + dz * dz;
                    if (distanceSquared > range * range || distanceSquared == 0 || !isTarget.test(section.getBlockState(x, y, z))) {
                        continue;
                    }
                    double distance = Math.sqrt(distanceSquared);
                    double size = SENSOR.field(strength, distance) / distance;
                    field[0] += dx * size;
                    field[1] += dy * size;
                    field[2] += dz * size;
                }
            }
        }
    }

    public static double referencePhase(double strength) {
        return SENSOR.phase(REFERENCE_BLOCKS * SENSOR.field(strength, RANGE));
    }

    /**
     * Moves prepared cells from the player's main inventory into the magazine, leaving an empty shell in each slot while
     * the magazine has one. Returns how many went in.
     */
    public static int load(Player player, ItemStack scanner) {
        ProbeMagazine magazine = scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
        List<QubitState> prepared = new ArrayList<>(magazine.prepared());
        int spent = magazine.spent();
        Inventory inventory = player.getInventory();
        int loaded = 0;
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            ItemStack stack = inventory.items.get(slot);
            QubitState state = stack.is(QMItems.QUBIT_CELL.get()) ? stack.get(QMDataComponents.QUBIT_STATE) : null;
            if (state == null) {
                continue;
            }
            if (spent > 0) {
                spent--;
                inventory.setItem(slot, new ItemStack(QMItems.QUBIT_CELL.get()));
            } else if (prepared.size() < ProbeMagazine.CAPACITY) {
                inventory.setItem(slot, ItemStack.EMPTY);
            } else {
                break;
            }
            prepared.add(state);
            loaded++;
        }
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(prepared, spent));
        return loaded;
    }

    /** Prepared cells first, then shells, which top up stacks of empty cells before free slots. Returns how many came out. */
    public static int unload(Player player, ItemStack scanner) {
        ProbeMagazine magazine = scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
        Inventory inventory = player.getInventory();
        // Into free slots only: Inventory.add reports success to a creative player without room and drops the item.
        int prepared = 0;
        while (prepared < magazine.prepared().size() && inventory.getFreeSlot() >= 0) {
            ItemStack cell = new ItemStack(QMItems.QUBIT_CELL.get());
            cell.set(QMDataComponents.QUBIT_STATE, magazine.prepared().get(prepared));
            inventory.setItem(inventory.getFreeSlot(), cell);
            prepared++;
        }
        int spent = 0;
        ItemStack shell = new ItemStack(QMItems.QUBIT_CELL.get());
        while (prepared == magazine.prepared().size() && spent < magazine.spent()) {
            int slot = inventory.getSlotWithRemainingSpace(shell);
            slot = slot >= 0 ? slot : inventory.getFreeSlot();
            if (slot < 0) {
                break;
            }
            int count = inventory.getItem(slot).getCount();
            int moved = Math.min(shell.getMaxStackSize() - count, magazine.spent() - spent);
            inventory.setItem(slot, shell.copyWithCount(count + moved));
            spent += moved;
        }
        List<QubitState> left = magazine.prepared().subList(prepared, magazine.prepared().size());
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(left, magazine.spent() - spent));
        return prepared + spent;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ProbeMagazine magazine = stack.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
        tooltip.add(QMLang.SCANNER_CELLS.translate(magazine.prepared().size(), magazine.spent(), ProbeMagazine.CAPACITY).withStyle(ChatFormatting.GRAY));
        ScannerSettings settings = stack.getOrDefault(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT);
        HolderLookup.Provider registries = context.registries();
        if (registries != null) {
            Holder.Reference<ScannerTarget> target = ScannerTargets.resolve(registries, settings);
            if (target != null) {
                tooltip.add(QMLang.SCANNER_TARGET.translate(target.value().name()).withStyle(ChatFormatting.GRAY));
            }
            ScanReading reading = stack.get(QMDataComponents.SCAN_READING);
            if (reading != null) {
                tooltip.add(QMLang.SCANNER_LAST.translate(reading.describe(registries)));
            }
        }
        tooltip.add(QMLang.SCANNER_RANGE.translate(RANGE, SHOTS).withStyle(ChatFormatting.GRAY));
        tooltip.add(QMLang.SCANNER_USE_HINT.translate().withStyle(ChatFormatting.DARK_GRAY));
    }
}
