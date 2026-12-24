package qmech.common.research;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

/**
 * Analyses Research Data and studies Research Papers for its owner, the player who placed it, and writes papers on
 * research the owner has completed. One job at a time, at {@value #ENERGY_PER_TICK} FE per tick. An item that teaches
 * nothing moves to the output unused, so automation never jams, and a job runs only while the output has room for all it
 * may put there.
 */
public class ResearchStationBlockEntity extends MachineBlockEntity {

    public static final int CAPACITY = 20_000;
    /** The most FE neighbours may push in per tick: ten times a job's draw. */
    public static final int MAX_RECEIVE = 200;
    public static final int ENERGY_PER_TICK = 20;
    public static final int ANALYSE_TIME = 100;
    public static final int STUDY_TIME = 200;
    public static final int WRITE_TIME = 200;

    public static final int INPUT_SLOT = 0;
    public static final int PAPER_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.input(stack -> stack.is(QMItems.RESEARCH_DATA.get()) || stack.is(QMItems.RESEARCH_PAPER.get())),
            MachineInventory.SlotSpec.input(stack -> stack.is(Items.PAPER)),
            MachineInventory.SlotSpec.output());

    public static final int DATA_PROGRESS = BASE_DATA_COUNT;
    public static final int DATA_JOB = BASE_DATA_COUNT + 1;
    /** The research the running job is about, as a {@link Research#menuValue}. */
    public static final int DATA_JOB_RESEARCH = BASE_DATA_COUNT + 2;
    public static final int DATA_OUTCOME = BASE_DATA_COUNT + 3;
    public static final int DATA_OUTCOME_RESEARCH = BASE_DATA_COUNT + 4;
    public static final int DATA_WRITE_RESEARCH = BASE_DATA_COUNT + 5;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 6;

    private static final String TAG_JOB = "job";
    private static final String TAG_PROGRESS = "progress";
    private static final String TAG_WRITE = "write";

    private Job job = Job.NONE;
    /** Ticks of work done on {@link #job}. Saved with it, so a reload continues the same job. */
    private int progress;
    private Outcome outcome = Outcome.NONE;
    @Nullable
    private ResourceLocation outcomeResearch;
    /** The research the owner picked for papers, or null to write none. */
    @Nullable
    private ResourceLocation writeResearch;
    /** The paper written on {@link #writeResearch}, built once per pick. */
    @Nullable
    private ItemStack paperToWrite;

    public ResearchStationBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.RESEARCH_STATION.get(), pos, state, CAPACITY, MAX_RECEIVE, 0, SLOTS);
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        Job next = nextJob(level);
        if (next != job) {
            job = next;
            progress = 0;
            setChanged();
        }
        if (job == Job.NONE) {
            clearOutputFull();
            return false;
        }
        // Checked before redstone control, so the menu says why the job waits even while the station is off.
        if (!outputHasRoom(level)) {
            setOutcome(Outcome.OUTPUT_FULL, null);
            return false;
        }
        clearOutputFull();
        if (!mayWork) {
            return false;
        }
        if (progress < job.time()) {
            if (energy().getEnergyStored() < ENERGY_PER_TICK) {
                return false;
            }
            energy().consume(ENERGY_PER_TICK);
            progress++;
            setChanged();
        }
        if (progress >= job.time()) {
            // The room was checked above; finishing still refuses to overfill the output, so no item is ever lost.
            if (!finish(level)) {
                return false;
            }
            progress = 0;
        }
        return true;
    }

    private Job nextJob(ServerLevel level) {
        ItemStack input = inventory().getStackInSlot(INPUT_SLOT);
        if (input.is(QMItems.RESEARCH_DATA.get())) {
            return Job.ANALYSE;
        }
        if (input.is(QMItems.RESEARCH_PAPER.get())) {
            return Job.STUDY;
        }
        if (writeResearch != null && !inventory().getStackInSlot(PAPER_SLOT).isEmpty() && Research.isComplete(level, owner(), writeResearch)) {
            return Job.WRITE;
        }
        return Job.NONE;
    }

    /** The whole input for analysing or studying, since an item that teaches nothing moves there whole; the paper for writing. */
    private boolean outputHasRoom(ServerLevel level) {
        ItemStack product = switch (job) {
            case ANALYSE, STUDY -> inventory().getStackInSlot(INPUT_SLOT);
            case WRITE -> paperToWrite(level.getServer());
            case NONE -> ItemStack.EMPTY;
        };
        return inventory().insertOutput(OUTPUT_SLOT, product, true).isEmpty();
    }

    private void clearOutputFull() {
        if (outcome == Outcome.OUTPUT_FULL) {
            setOutcome(Outcome.NONE, null);
        }
    }

    /** Returns false if it must wait for room in the output. */
    private boolean finish(ServerLevel level) {
        ItemStack input = inventory().getStackInSlot(INPUT_SLOT);
        return switch (job) {
            case ANALYSE -> analyse(level, input);
            case STUDY -> study(level, input);
            case WRITE -> write(level);
            case NONE -> true;
        };
    }

    private boolean analyse(ServerLevel level, ItemStack input) {
        ResearchData data = input.get(QMDataComponents.RESEARCH_DATA);
        UUID owner = owner();
        if (owner == null) {
            return reject(input, Outcome.NO_OWNER, null);
        }
        if (data == null) {
            return reject(input, Outcome.NOTHING_NEW, null);
        }
        if (!ResearchPools.share(level.getServer(), data.recorder(), owner)) {
            return reject(input, Outcome.NOT_YOURS, null);
        }
        List<Research.Credit> credits = Research.submit(level.getServer(), owner, data.result());
        if (credits.isEmpty()) {
            return reject(input, Outcome.NOTHING_NEW, null);
        }
        inventory().extractItem(INPUT_SLOT, 1, false);
        // A completed research is the bigger news; datapacks can make one result count toward several.
        Research.Credit shown = credits.stream().filter(Research.Credit::completed).findFirst().orElse(credits.getFirst());
        setOutcome(shown.completed() ? Outcome.COMPLETED : Outcome.COUNTED, shown.research());
        for (Research.Credit credit : credits) {
            if (credit.completed()) {
                announce(level.getServer(), owner, credit.research());
            }
        }
        return true;
    }

    private boolean study(ServerLevel level, ItemStack input) {
        ResearchPaper paper = input.get(QMDataComponents.RESEARCH_PAPER);
        UUID owner = owner();
        if (owner == null) {
            return reject(input, Outcome.NO_OWNER, null);
        }
        if (paper == null) {
            return reject(input, Outcome.UNKNOWN_RESEARCH, null);
        }
        ResourceLocation research = paper.research();
        return switch (Research.learn(level.getServer(), owner, research)) {
            case LEARNED -> {
                inventory().extractItem(INPUT_SLOT, 1, false);
                setOutcome(Outcome.LEARNED, research);
                announce(level.getServer(), owner, research);
                yield true;
            }
            case ALREADY_KNOWN -> reject(input, Outcome.ALREADY_KNOWN, research);
            case NEEDS_PREREQUISITES -> reject(input, Outcome.NEEDS_PREREQUISITES, research);
            case UNKNOWN_RESEARCH -> reject(input, Outcome.UNKNOWN_RESEARCH, research);
        };
    }

    private boolean write(ServerLevel level) {
        ItemStack paper = paperToWrite(level.getServer());
        if (!inventory().insertOutput(OUTPUT_SLOT, paper, true).isEmpty()) {
            setOutcome(Outcome.OUTPUT_FULL, null);
            return false;
        }
        inventory().extractItem(PAPER_SLOT, 1, false);
        inventory().insertOutput(OUTPUT_SLOT, paper.copy(), false);
        setOutcome(Outcome.WROTE, writeResearch);
        return true;
    }

    /** Returns false if the output has no room for the whole stack. */
    private boolean reject(ItemStack input, Outcome why, @Nullable ResourceLocation research) {
        if (!inventory().insertOutput(OUTPUT_SLOT, input.copy(), true).isEmpty()) {
            setOutcome(Outcome.OUTPUT_FULL, null);
            return false;
        }
        ItemStack moved = inventory().extractItem(INPUT_SLOT, input.getCount(), false);
        inventory().insertOutput(OUTPUT_SLOT, moved, false);
        setOutcome(why, research);
        return true;
    }

    private void setOutcome(Outcome outcome, @Nullable ResourceLocation research) {
        this.outcome = outcome;
        this.outcomeResearch = research;
    }

    private static void announce(MinecraftServer server, UUID owner, ResourceLocation research) {
        for (ServerPlayer player : Research.onlineSharers(server, owner)) {
            player.sendSystemMessage(QMLang.RESEARCH_COMPLETED_MESSAGE.translate(ResearchDefinition.name(research)).withStyle(ChatFormatting.GOLD));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
        }
    }

    private ItemStack paperToWrite(MinecraftServer server) {
        if (paperToWrite == null) {
            paperToWrite = writeResearch != null ? ResearchPaperItem.create(writeResearch, ownerName(server)) : ItemStack.EMPTY;
        }
        return paperToWrite;
    }

    /** From the player if online, else from the server's profile cache. */
    private Optional<String> ownerName(MinecraftServer server) {
        UUID owner = owner();
        if (owner == null) {
            return Optional.empty();
        }
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) {
            return Optional.of(player.getGameProfile().getName());
        }
        GameProfileCache profiles = server.getProfileCache();
        return profiles != null ? profiles.get(owner).map(GameProfile::getName) : Optional.empty();
    }

    /** Null stops; research the registry doesn't know is ignored. */
    public void setWriteResearch(@Nullable ResourceLocation research) {
        if (research != null && (level == null || !Research.registry(level.registryAccess()).containsKey(research))) {
            return;
        }
        if (!Objects.equals(research, writeResearch)) {
            writeResearch = research;
            paperToWrite = null;
            setChanged();
        }
    }

    @Nullable
    public ResourceLocation writeResearch() {
        return writeResearch;
    }

    public Job job() {
        return job;
    }

    public int progress() {
        return progress;
    }

    public Outcome outcome() {
        return outcome;
    }

    @Nullable
    public ResourceLocation outcomeResearch() {
        return outcomeResearch;
    }

    /** The paper's for studying, the picked one for writing. */
    @Nullable
    private ResourceLocation jobResearch() {
        return switch (job) {
            case STUDY -> {
                ResearchPaper paper = inventory().getStackInSlot(INPUT_SLOT).get(QMDataComponents.RESEARCH_PAPER);
                yield paper != null ? paper.research() : null;
            }
            case WRITE -> writeResearch;
            default -> null;
        };
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_JOB -> job.ordinal();
            case DATA_JOB_RESEARCH -> researchMenuValue(jobResearch());
            case DATA_OUTCOME -> outcome.ordinal();
            case DATA_OUTCOME_RESEARCH -> researchMenuValue(outcomeResearch);
            case DATA_WRITE_RESEARCH -> researchMenuValue(writeResearch);
            default -> super.menuValue(index);
        };
    }

    private int researchMenuValue(@Nullable ResourceLocation research) {
        return level != null ? Research.menuValue(level.registryAccess(), research) : 0;
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ResearchStationMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(TAG_JOB, job.serializedName());
        tag.putInt(TAG_PROGRESS, progress);
        if (writeResearch != null) {
            tag.putString(TAG_WRITE, writeResearch.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_JOB)) {
            job = Job.bySerializedName(tag.getString(TAG_JOB));
            progress = tag.getInt(TAG_PROGRESS);
        }
        if (tag.contains(TAG_WRITE)) {
            writeResearch = ResourceLocation.tryParse(tag.getString(TAG_WRITE));
            paperToWrite = null;
        }
    }

    public enum Job {
        NONE(0, null),
        ANALYSE(ANALYSE_TIME, QMLang.STATION_ANALYSING),
        STUDY(STUDY_TIME, QMLang.STATION_STUDYING),
        WRITE(WRITE_TIME, QMLang.STATION_WRITING);

        private final int time;
        @Nullable
        private final QMLang text;

        Job(int time, @Nullable QMLang text) {
            this.time = time;
            this.text = text;
        }

        public int time() {
            return time;
        }

        public Component describe(@Nullable ResourceLocation research) {
            return text == null ? Component.empty() : text.translate(researchName(research));
        }

        public static Job byId(int id) {
            Job[] values = values();
            return id >= 0 && id < values.length ? values[id] : NONE;
        }

        String serializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Job bySerializedName(String name) {
            for (Job job : values()) {
                if (job.serializedName().equals(name)) {
                    return job;
                }
            }
            return NONE;
        }
    }

    public enum Outcome {
        NONE(null, Tone.NEUTRAL),
        COUNTED(QMLang.STATION_COUNTED, Tone.SUCCESS),
        COMPLETED(QMLang.STATION_COMPLETED, Tone.SUCCESS),
        LEARNED(QMLang.STATION_LEARNED, Tone.SUCCESS),
        WROTE(QMLang.STATION_WROTE, Tone.SUCCESS),
        NOTHING_NEW(QMLang.STATION_NOTHING_NEW, Tone.PROBLEM),
        NOT_YOURS(QMLang.STATION_NOT_YOURS, Tone.PROBLEM),
        ALREADY_KNOWN(QMLang.STATION_ALREADY_KNOWN, Tone.PROBLEM),
        NEEDS_PREREQUISITES(QMLang.STATION_NEEDS_PREREQUISITES, Tone.PROBLEM),
        UNKNOWN_RESEARCH(QMLang.STATION_UNKNOWN_RESEARCH, Tone.PROBLEM),
        NO_OWNER(QMLang.STATION_NO_OWNER, Tone.PROBLEM),
        OUTPUT_FULL(QMLang.STATION_OUTPUT_FULL, Tone.PROBLEM);

        @Nullable
        private final QMLang text;
        private final Tone tone;

        Outcome(@Nullable QMLang text, Tone tone) {
            this.text = text;
            this.tone = tone;
        }

        public Tone tone() {
            return tone;
        }

        public Component describe(@Nullable ResourceLocation research) {
            return text == null ? Component.empty() : text.translate(researchName(research));
        }

        public static Outcome byId(int id) {
            Outcome[] values = values();
            return id >= 0 && id < values.length ? values[id] : NONE;
        }
    }

    /** For the menu's text colour; the text says it too, for players who can't tell colours apart. */
    public enum Tone {
        NEUTRAL,
        SUCCESS,
        PROBLEM
    }

    private static Component researchName(@Nullable ResourceLocation research) {
        return research != null ? ResearchDefinition.name(research) : Component.literal("?");
    }
}
