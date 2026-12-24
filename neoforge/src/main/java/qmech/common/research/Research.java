package qmech.common.research;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.network.ResearchProgressPayload;
import qmech.common.registries.QMRecipeTypes;
import qmech.common.registries.QMRegistries;

/**
 * Players' research, kept by the server per pool: a player's own, their team's or the whole server's, as
 * {@link ResearchSharing} says ({@link ResearchPools}). Everything here that takes a player works on the pool that counts
 * for them now.
 * <p>
 * A research is available once its prerequisites are complete. A {@linkplain #submit submitted} result counts only
 * toward available research, meeting in each the first open criterion it passes; the research completes when all are
 * met. Every change goes to the pool's online players as a {@link ResearchProgressPayload}, for display only.
 */
public final class Research {

    private Research() {
    }

    public static Registry<ResearchDefinition> registry(RegistryAccess registries) {
        return registries.registryOrThrow(QMRegistries.RESEARCH);
    }

    /** In id order: the server's, or on a client the synced copy. */
    public static Map<ResourceLocation, ResearchDefinition> definitions(RegistryAccess registries) {
        Map<ResourceLocation, ResearchDefinition> definitions = new LinkedHashMap<>();
        // holders() runs in id order; entrySet() would run in hash order.
        registry(registries).holders().forEach(holder -> definitions.put(holder.key().location(), holder.value()));
        return definitions;
    }

    /** {@code player} is whoever's research counts, such as a machine's owner: null for a machine nobody placed. */
    public static boolean isComplete(ServerLevel level, @Nullable UUID player, ResourceLocation research) {
        return player != null && progress(level.getServer(), player).isComplete(research);
    }

    /**
     * Always true while the server config turns research gates off. Gates ask this; anything that needs research actually
     * done, such as writing a Research Paper, asks {@link #isComplete}.
     */
    public static boolean isUnlocked(ServerLevel level, @Nullable UUID player, ResourceLocation research) {
        return !gated() || isComplete(level, player, research);
    }

    public static boolean gated() {
        return QMConfig.SERVER.researchGates.get();
    }

    /**
     * The research that counts for {@code player}: their pool's.
     */
    public static ResearchProgress progress(MinecraftServer server, UUID player) {
        return ResearchSavedData.get(server).get(ResearchPools.poolOf(server, player));
    }

    /** It exists, isn't complete, and its prerequisites are. */
    public static boolean isAvailable(MinecraftServer server, UUID player, ResourceLocation research) {
        ResearchDefinition definition = registry(server.registryAccess()).get(research);
        return definition != null && isAvailable(progress(server, player), research, definition);
    }

    static boolean isAvailable(ResearchProgress progress, ResourceLocation research, ResearchDefinition definition) {
        return !progress.isComplete(research) && definition.prerequisites().stream().allMatch(progress::isComplete);
    }

    /**
     * Counts {@code result} toward the research available to {@code player}, judged before the result counts, so completing
     * one doesn't let the same result count toward the next.
     *
     * @return what it counted toward, in registry order; empty if it proved nothing new
     */
    public static List<Credit> submit(MinecraftServer server, UUID player, ExperimentResult result) {
        UUID pool = ResearchPools.poolOf(server, player);
        Counted counted = count(definitions(server.registryAccess()), ResearchSavedData.get(server).get(pool), result);
        save(server, pool, counted.progress());
        return counted.credits();
    }

    /** {@link #submit} without the saving, for definitions of one's own. */
    public static Counted count(Map<ResourceLocation, ResearchDefinition> definitions, ResearchProgress before, ExperimentResult result) {
        ResearchProgress progress = before;
        List<Credit> credits = new ArrayList<>();
        for (Map.Entry<ResourceLocation, ResearchDefinition> entry : definitions.entrySet()) {
            ResourceLocation research = entry.getKey();
            ResearchDefinition definition = entry.getValue();
            if (!isAvailable(before, research, definition)) {
                continue;
            }
            Set<Integer> met = progress.metCriteria(research);
            for (int criterion = 0; criterion < definition.criteria().size(); criterion++) {
                if (!met.contains(criterion) && definition.criteria().get(criterion).test(result)) {
                    progress = progress.meet(research, criterion);
                    boolean completed = allCriteriaMet(progress, research, definition);
                    if (completed) {
                        progress = progress.complete(research);
                    }
                    credits.add(new Credit(research, criterion, completed));
                    break;
                }
            }
        }
        return new Counted(progress, List.copyOf(credits));
    }

    private static boolean allCriteriaMet(ResearchProgress progress, ResourceLocation research, ResearchDefinition definition) {
        Set<Integer> met = progress.metCriteria(research);
        for (int criterion = 0; criterion < definition.criteria().size(); criterion++) {
            if (!met.contains(criterion)) {
                return false;
            }
        }
        return true;
    }

    /** From a Research Paper: only if it is available, so a paper never skips a prerequisite. */
    public static Learned learn(MinecraftServer server, UUID player, ResourceLocation research) {
        ResearchDefinition definition = registry(server.registryAccess()).get(research);
        ResearchProgress progress = progress(server, player);
        if (definition == null) {
            return Learned.UNKNOWN_RESEARCH;
        }
        if (progress.isComplete(research)) {
            return Learned.ALREADY_KNOWN;
        }
        if (!isAvailable(progress, research, definition)) {
            return Learned.NEEDS_PREREQUISITES;
        }
        save(server, ResearchPools.poolOf(server, player), progress.complete(research));
        return Learned.LEARNED;
    }

    /** Prerequisites or not. Returns whether anything changed, as do the other grants and revokes. */
    public static boolean grant(MinecraftServer server, UUID player, ResourceLocation research) {
        return update(server, player, progress(server, player).complete(research));
    }

    /** Research that builds on it stays. In a shared pool it goes for everyone who shares it. */
    public static boolean revoke(MinecraftServer server, UUID player, ResourceLocation research) {
        return update(server, player, progress(server, player).revoke(research));
    }

    public static boolean grantAll(MinecraftServer server, UUID player) {
        ResearchProgress progress = progress(server, player);
        for (ResourceLocation research : registry(server.registryAccess()).keySet()) {
            progress = progress.complete(research);
        }
        return update(server, player, progress);
    }

    public static boolean revokeAll(MinecraftServer server, UUID player) {
        return update(server, player, ResearchProgress.NONE);
    }

    private static boolean update(MinecraftServer server, UUID player, ResearchProgress progress) {
        if (progress.equals(progress(server, player))) {
            return false;
        }
        save(server, ResearchPools.poolOf(server, player), progress);
        return true;
    }

    /**
     * The one place progress changes: stores a pool's research and sends it to the pool's online players.
     */
    private static void save(MinecraftServer server, UUID pool, ResearchProgress progress) {
        ResearchSavedData data = ResearchSavedData.get(server);
        if (progress.equals(data.get(pool))) {
            return;
        }
        data.set(pool, progress);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ResearchPools.poolOf(server, player.getUUID()).equals(pool)) {
                sync(player);
            }
        }
    }

    public static List<ServerPlayer> onlineSharers(MinecraftServer server, UUID player) {
        UUID pool = ResearchPools.poolOf(server, player);
        return server.getPlayerList().getPlayers().stream()
                .filter(online -> ResearchPools.poolOf(server, online.getUUID()).equals(pool))
                .toList();
    }

    /** Ticks between checks for players whose pool or gates changed. */
    static final int RECHECK_INTERVAL = 20;

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    /**
     * Resends research once a player's pool or the gates switch changed. Neither has an event that reaches every case (a
     * party disbanded, a config file edited), and asking once a second costs a map lookup per player.
     */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % RECHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (isStale(player)) {
                sync(player);
            }
        }
    }

    public static boolean isStale(ServerPlayer player) {
        ResearchSavedData.Sent sent = ResearchSavedData.get(player.server).sent(player.getUUID());
        return sent == null || sent.gated() != gated() || !sent.pool().equals(ResearchPools.poolOf(player.server, player.getUUID()));
    }

    /**
     * Also brings their research advancements in step.
     *
     * @return false for a connection that can't carry it, such as a GameTest mock player's or a client without the mod
     */
    public static boolean sync(ServerPlayer player) {
        MinecraftServer server = player.server;
        UUID pool = ResearchPools.poolOf(server, player.getUUID());
        boolean gated = gated();
        // Noted whether or not it can be sent, so that the recheck doesn't try again every second.
        ResearchSavedData.get(server).noteSent(player.getUUID(), new ResearchSavedData.Sent(pool, gated));
        // Advancements are vanilla's to send, so they follow whether or not this connection carries the mod's payload.
        ResearchAdvancements.update(player);
        if (!player.connection.hasChannel(ResearchProgressPayload.TYPE)) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new ResearchProgressPayload(ResearchSavedData.get(server).get(pool), gated));
        return true;
    }

    /**
     * The registry id plus one, or 0 for none or for research the registry doesn't know. Synced datapack registries give
     * each entry the same id on both sides, as vanilla's own holder codecs rely on.
     */
    public static int menuValue(RegistryAccess registries, @Nullable ResourceLocation research) {
        if (research == null) {
            return 0;
        }
        Registry<ResearchDefinition> registry = registry(registries);
        ResearchDefinition definition = registry.get(research);
        return definition != null ? registry.getId(definition) + 1 : 0;
    }

    @Nullable
    public static ResourceLocation fromMenuValue(RegistryAccess registries, int value) {
        if (value <= 0) {
            return null;
        }
        return registry(registries).getHolder(value - 1).map(holder -> holder.key().location()).orElse(null);
    }

    /** In recipe id order; works on both sides, since clients have the recipes. */
    public static List<ItemStack> unlocks(RecipeManager recipes, ResourceLocation research) {
        return recipes.getAllRecipesFor(QMRecipeTypes.LABORATORY.get()).stream()
                .filter(recipe -> recipe.value().research().filter(research::equals).isPresent())
                .sorted(Comparator.comparing(RecipeHolder::id))
                .map(recipe -> recipe.value().result().copy())
                .toList();
    }

    /**
     * Prerequisites before what builds on them: by the longest prerequisite chain leading to each, then by id. A cycle
     * (which {@link #validate} reports) is cut where the walk first meets it.
     */
    public static List<ResourceLocation> inTreeOrder(HolderLookup.RegistryLookup<ResearchDefinition> research) {
        Map<ResourceLocation, ResearchDefinition> definitions = new HashMap<>();
        research.listElements().forEach(holder -> definitions.put(holder.key().location(), holder.value()));
        return inTreeOrder(definitions);
    }

    public static List<ResourceLocation> inTreeOrder(Map<ResourceLocation, ResearchDefinition> definitions) {
        Map<ResourceLocation, Integer> depths = new HashMap<>();
        for (ResourceLocation id : definitions.keySet()) {
            depth(definitions, id, depths);
        }
        return definitions.keySet().stream()
                .sorted(Comparator.<ResourceLocation>comparingInt(depths::get).thenComparing(Comparator.naturalOrder()))
                .toList();
    }

    /** {@code depths} holds -1 for research whose walk is still open, which a cycle runs into. */
    private static int depth(Map<ResourceLocation, ResearchDefinition> definitions, ResourceLocation research, Map<ResourceLocation, Integer> depths) {
        Integer known = depths.get(research);
        if (known != null) {
            return Math.max(known, 0);
        }
        depths.put(research, -1);
        int depth = 0;
        for (ResourceLocation prerequisite : definitions.get(research).prerequisites()) {
            if (definitions.containsKey(prerequisite)) {
                depth = Math.max(depth, depth(definitions, prerequisite, depths) + 1);
            }
        }
        depths.put(research, depth);
        return depth;
    }

    public static void onServerStarted(ServerStartedEvent event) {
        for (String problem : validate(event.getServer())) {
            QuantumMechanics.LOGGER.error("Research: {}", problem);
        }
        if (QMConfig.SERVER.researchSharing.get() == ResearchSharing.TEAM && !ResearchPools.hasTeams()) {
            QuantumMechanics.LOGGER.warn("Research sharing is TEAM, but FTB Teams isn't installed: every player researches on their own");
        }
    }

    /** Mistakes a datapack could make: unknown research in a prerequisite or a Laboratory recipe, and prerequisite cycles. */
    public static List<String> validate(MinecraftServer server) {
        Registry<ResearchDefinition> registry = registry(server.registryAccess());
        List<String> problems = new ArrayList<>();
        List<ResourceLocation> ids = registry.keySet().stream().sorted(Comparator.naturalOrder()).toList();
        for (ResourceLocation research : ids) {
            for (ResourceLocation prerequisite : registry.get(research).prerequisites()) {
                if (!registry.containsKey(prerequisite)) {
                    problems.add(research + " needs " + prerequisite + ", which doesn't exist");
                }
            }
        }
        Map<ResourceLocation, Boolean> visiting = new HashMap<>();
        for (ResourceLocation research : ids) {
            findCycle(registry, research, visiting, new ArrayList<>()).ifPresent(problems::add);
        }
        for (RecipeHolder<LaboratoryRecipe> recipe : server.getRecipeManager().getAllRecipesFor(QMRecipeTypes.LABORATORY.get())) {
            recipe.value().research().filter(research -> !registry.containsKey(research))
                    .ifPresent(research -> problems.add("recipe " + recipe.id() + " needs " + research + ", which doesn't exist"));
        }
        return problems;
    }

    /** {@code visiting}: true while a research's search is open, false once it finished. */
    private static Optional<String> findCycle(Registry<ResearchDefinition> registry, ResourceLocation research, Map<ResourceLocation, Boolean> visiting,
            List<ResourceLocation> path) {
        Boolean open = visiting.get(research);
        if (open != null) {
            if (!open) {
                return Optional.empty();
            }
            List<ResourceLocation> cycle = new ArrayList<>(path.subList(path.indexOf(research), path.size()));
            cycle.add(research);
            return Optional.of("research needs itself: " + String.join(" → ", cycle.stream().map(ResourceLocation::toString).toList()));
        }
        ResearchDefinition definition = registry.get(research);
        if (definition == null) {
            return Optional.empty();
        }
        visiting.put(research, true);
        path.add(research);
        Optional<String> found = Optional.empty();
        for (ResourceLocation prerequisite : definition.prerequisites()) {
            Optional<String> cycle = findCycle(registry, prerequisite, visiting, path);
            // Search on after a find, so that every search started here closes and a later one can't run into it.
            if (found.isEmpty()) {
                found = cycle;
            }
        }
        path.removeLast();
        visiting.put(research, false);
        return found;
    }

    public record Counted(ResearchProgress progress, List<Credit> credits) {
    }

    public enum Learned {
        LEARNED,
        ALREADY_KNOWN,
        NEEDS_PREREQUISITES,
        /** The paper names research the registry doesn't have, as after a datapack removed it. */
        UNKNOWN_RESEARCH
    }

    /** {@code criterion} is the index of the criterion the result met. */
    public record Credit(ResourceLocation research, int criterion, boolean completed) {
    }
}
