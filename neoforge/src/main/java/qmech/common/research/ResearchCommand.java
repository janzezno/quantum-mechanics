package qmech.common.research;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import qmech.common.QMConfig;
import qmech.common.QMLang;

/**
 * {@code /qmech research grant|revoke <targets> (<research> | all)} and {@code list <target>}, for operators. Each acts
 * on the pool that counts for the player now, so with shared research it changes it for everyone who shares it.
 */
public final class ResearchCommand {

    private static final DynamicCommandExceptionType UNKNOWN_RESEARCH = new DynamicCommandExceptionType(
            id -> QMLang.COMMAND_RESEARCH_UNKNOWN.translate(String.valueOf(id)));
    private static final SimpleCommandExceptionType UNCHANGED = new SimpleCommandExceptionType(QMLang.COMMAND_RESEARCH_UNCHANGED.translate());

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_RESEARCH = (context, builder) -> SharedSuggestionProvider.suggestResource(
            Research.registry(context.getSource().registryAccess()).keySet(), builder);

    private ResearchCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("qmech")
                .then(Commands.literal("research")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(change("grant", Research::grant, Research::grantAll, QMLang.COMMAND_RESEARCH_GRANTED, QMLang.COMMAND_RESEARCH_GRANTED_ALL))
                        .then(change("revoke", Research::revoke, Research::revokeAll, QMLang.COMMAND_RESEARCH_REVOKED, QMLang.COMMAND_RESEARCH_REVOKED_ALL))
                        .then(Commands.literal("list")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> list(context.getSource(), EntityArgument.getPlayer(context, "target")))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> change(String name, Change one, AllChange all, QMLang oneDone, QMLang allDone) {
        return Commands.literal(name)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("all")
                                .executes(context -> changeAll(context, all, allDone)))
                        .then(Commands.argument("research", ResourceLocationArgument.id())
                                .suggests(SUGGEST_RESEARCH)
                                .executes(context -> changeOne(context, one, oneDone))));
    }

    private static int changeOne(CommandContext<CommandSourceStack> context, Change change, QMLang done) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ResourceLocation research = ResourceLocationArgument.getId(context, "research");
        if (!Research.registry(source.registryAccess()).containsKey(research)) {
            throw UNKNOWN_RESEARCH.create(research);
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int changed = apply(source.getServer(), targets, (server, player) -> change.apply(server, player.getUUID(), research));
        source.sendSuccess(() -> done.translate(ResearchDefinition.name(research), describe(targets)), true);
        return changed;
    }

    private static int changeAll(CommandContext<CommandSourceStack> context, AllChange change, QMLang done) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int changed = apply(source.getServer(), targets, (server, player) -> change.apply(server, player.getUUID()));
        source.sendSuccess(() -> done.translate(describe(targets)), true);
        return changed;
    }

    private static int apply(MinecraftServer server, Collection<ServerPlayer> targets, BiPredicate<MinecraftServer, ServerPlayer> change)
            throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : targets) {
            if (change.test(server, player)) {
                changed++;
            }
        }
        if (changed == 0) {
            throw UNCHANGED.create();
        }
        return changed;
    }

    private static int list(CommandSourceStack source, ServerPlayer player) {
        ResearchProgress progress = Research.progress(source.getServer(), player.getUUID());
        switch (QMConfig.SERVER.researchSharing.get()) {
            case TEAM -> source.sendSuccess(() -> QMLang.COMMAND_RESEARCH_LIST_TEAM.translate(player.getDisplayName()), false);
            case SERVER -> source.sendSuccess(QMLang.COMMAND_RESEARCH_LIST_SERVER::translate, false);
            case PLAYER -> {
            }
        }
        List<ResourceLocation> completed = progress.completed().stream().sorted(Comparator.naturalOrder()).toList();
        if (completed.isEmpty()) {
            source.sendSuccess(() -> QMLang.COMMAND_RESEARCH_LIST_NONE.translate(player.getDisplayName()), false);
        } else {
            Component names = ComponentUtils.formatList(completed, ResearchDefinition::name);
            source.sendSuccess(() -> QMLang.COMMAND_RESEARCH_LIST.translate(player.getDisplayName(), completed.size(), names), false);
        }
        Registry<ResearchDefinition> registry = Research.registry(source.registryAccess());
        progress.partial().keySet().stream().sorted(Comparator.naturalOrder()).forEach(research -> {
            Set<Integer> met = progress.metCriteria(research);
            ResearchDefinition definition = registry.get(research);
            int total = definition != null ? definition.criteria().size() : met.size();
            source.sendSuccess(() -> QMLang.COMMAND_RESEARCH_LIST_PARTIAL.translate(ResearchDefinition.name(research), met.size(), total), false);
        });
        return completed.size();
    }

    private static Component describe(Collection<ServerPlayer> targets) {
        return targets.size() == 1 ? targets.iterator().next().getDisplayName() : QMLang.COMMAND_PLAYERS.translate(targets.size());
    }

    @FunctionalInterface
    private interface Change {
        boolean apply(MinecraftServer server, UUID player, ResourceLocation research);
    }

    @FunctionalInterface
    private interface AllChange {
        boolean apply(MinecraftServer server, UUID player);
    }
}
