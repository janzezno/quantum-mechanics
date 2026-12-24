package qmech.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.registries.QMResearch;
import qmech.common.registries.QMTriggerTypes;
import qmech.common.research.Research;
import qmech.common.research.ResearchCompletedTrigger;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchSharing;
import qmech.datagen.QMAdvancementProvider;

/**
 * Every test that makes a mock player removes it within the same tick, so no Detection Screen of another test can send
 * it hits it can't carry. Research in the server's shared pool is revoked within the same tick too, since other tests
 * read it.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class ResearchAdvancementGameTests {

    private static final ResourceLocation PHOTOELECTRIC = QMResearch.PHOTOELECTRIC_EFFECT.location();
    private static final ResourceLocation SPIN = QMResearch.SPIN.location();
    private static final ResourceLocation ERASER = QMResearch.QUANTUM_ERASER.location();

    private ResearchAdvancementGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void completingResearchGrantsItsAdvancementAndRevokingTakesItBack(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            ResearchSharingGameTests.with(ResearchSharing.PLAYER, () -> {
                helper.assertFalse(hasAdvancement(player, SPIN), "a new player has the Spin advancement");
                Research.grant(server, player.getUUID(), SPIN);
                helper.assertTrue(hasAdvancement(player, SPIN), "completing Spin didn't grant its advancement");
                helper.assertFalse(hasAdvancement(player, PHOTOELECTRIC), "completing Spin granted another research's advancement");
                Research.grant(server, player.getUUID(), PHOTOELECTRIC);
                Research.revoke(server, player.getUUID(), SPIN);
                helper.assertFalse(hasAdvancement(player, SPIN), "revoking Spin left its advancement");
                helper.assertTrue(hasAdvancement(player, PHOTOELECTRIC), "revoking Spin took another research's advancement");
                Research.grantAll(server, player.getUUID());
                for (ResourceLocation research : Research.registry(server.registryAccess()).keySet()) {
                    helper.assertTrue(hasAdvancement(player, research), "granting all research didn't grant " + research + "'s advancement");
                }
                Research.revokeAll(server, player.getUUID());
                helper.assertFalse(hasAdvancement(player, PHOTOELECTRIC), "revoking all research left an advancement");
            });
        } finally {
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aPlayerGainsAndLosesAdvancementsWithTheResearchTheyShare(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID alice = UUID.randomUUID();
        ServerPlayer bob = helper.makeMockServerPlayerInLevel();
        try {
            ResearchSharingGameTests.with(ResearchSharing.SERVER, () -> {
                Research.grant(server, alice, PHOTOELECTRIC);
                helper.assertTrue(hasAdvancement(bob, PHOTOELECTRIC), "Bob didn't gain the advancement of research Alice completed for the server");
            });
            ResearchSharingGameTests.with(ResearchSharing.PLAYER, () -> {
                helper.assertTrue(Research.isStale(bob), "Bob's research isn't due again after the mode changed");
                // What the once-a-second recheck does for a stale player.
                Research.sync(bob);
                helper.assertFalse(hasAdvancement(bob, PHOTOELECTRIC), "Bob kept the advancement of research that no longer counts for him");
            });
        } finally {
            ResearchSharingGameTests.with(ResearchSharing.SERVER, () -> Research.revoke(server, alice, PHOTOELECTRIC));
            server.getPlayerList().remove(bob);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aPlayerWhoLogsInGainsTheAdvancementsOfResearchAlreadyDone(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ResearchSharingGameTests.with(ResearchSharing.SERVER, () -> {
            Research.grant(server, UUID.randomUUID(), ERASER);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            try {
                helper.assertTrue(hasAdvancement(player, ERASER), "logging in didn't grant the advancement of research the server had done");
            } finally {
                Research.revoke(server, player.getUUID(), ERASER);
                server.getPlayerList().remove(player);
            }
        });
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aDatapackReloadBringsResearchAdvancementsBackInStep(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            ResearchSharingGameTests.with(ResearchSharing.PLAYER, () -> {
                Research.grant(server, player.getUUID(), SPIN);
                // An admin's /advancement revoke, or a progress file a reload reads back without it.
                AdvancementHolder advancement = advancement(server, SPIN);
                player.getAdvancements().revoke(advancement, advancement.value().criteria().keySet().iterator().next());
                helper.assertFalse(hasAdvancement(player, SPIN), "the advancement survived its revoke");
                // The players' half of /reload: their advancements reload, then NeoForge's OnDatapackSyncEvent.
                server.getPlayerList().reloadResources();
                helper.assertTrue(hasAdvancement(player, SPIN), "a reload left a player without the advancement of research they have");
            });
        } finally {
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyShippedResearchHasAnAdvancementInTheResearchTree(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        helper.assertTrue(server.getAdvancements().get(QMAdvancementProvider.ROOT) != null, "no root advancement");
        for (Map.Entry<ResourceLocation, ResearchDefinition> entry : Research.definitions(server.registryAccess()).entrySet()) {
            ResourceLocation research = entry.getKey();
            AdvancementHolder advancement = advancement(server, research);
            helper.assertTrue(advancement.value().criteria().values().stream().anyMatch(criterion -> asksFor(criterion, research)),
                    research + "'s advancement doesn't ask for it");
            ResourceLocation parent = entry.getValue().prerequisites().stream().findFirst()
                    .map(QMAdvancementProvider::advancement).orElse(QMAdvancementProvider.ROOT);
            helper.assertTrue(advancement.value().parent().equals(Optional.of(parent)), research + "'s advancement hangs from " + advancement.value().parent());
            DisplayInfo display = advancement.value().display().orElseThrow();
            helper.assertTrue(display.shouldShowToast() && !display.shouldAnnounceChat(), research + "'s advancement isn't toast only");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void packsWriteTheResearchCriterionInJson(GameTestHelper helper) {
        ResourceLocation packResearch = ResourceLocation.fromNamespaceAndPath("mypack", "cold_atoms");
        Criterion<?> named = parse("{\"trigger\": \"qmech:research_completed\", \"conditions\": {\"research\": \"mypack:cold_atoms\"}}");
        helper.assertTrue(asksFor(named, packResearch), "the criterion doesn't ask for the research it names");
        helper.assertFalse(asksFor(named, SPIN), "the criterion asks for research it doesn't name");
        Criterion<?> any = parse("{\"trigger\": \"qmech:research_completed\"}");
        helper.assertTrue(asksFor(any, packResearch) && asksFor(any, SPIN), "a criterion without research isn't met by any research");
        helper.succeed();
    }

    private static Criterion<?> parse(String json) {
        return Criterion.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    private static boolean asksFor(Criterion<?> criterion, ResourceLocation research) {
        return criterion.trigger() == QMTriggerTypes.RESEARCH_COMPLETED.get()
                && criterion.triggerInstance() instanceof ResearchCompletedTrigger.TriggerInstance instance
                && instance.matches(research);
    }

    private static AdvancementHolder advancement(MinecraftServer server, ResourceLocation research) {
        AdvancementHolder advancement = server.getAdvancements().get(QMAdvancementProvider.advancement(research));
        if (advancement == null) {
            throw new IllegalStateException(research + " has no advancement");
        }
        return advancement;
    }

    private static boolean hasAdvancement(ServerPlayer player, ResourceLocation research) {
        return player.getAdvancements().getOrStartProgress(advancement(player.server, research)).isDone();
    }
}
