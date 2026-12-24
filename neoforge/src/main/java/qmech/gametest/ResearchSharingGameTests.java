package qmech.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.beamline.BeamParticle;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Research;
import qmech.common.research.ResearchPools;
import qmech.common.research.ResearchSharing;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.research.ResearchStationBlockEntity.Outcome;

/**
 * The config is server-wide, so a test that changes it either finishes within its own tick and puts it back, or runs in
 * a batch of its own whose {@code @BeforeBatch} sets it and {@code @AfterBatch} puts it back. Teams come from
 * {@link #TEAMS} the same way, except in the FTB Teams test, which makes a real party.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ResearchSharingGameTests {

    private static final String TEAM_BATCH = "research_team";
    private static final String GATES_OFF_BATCH = "research_gates_off";
    private static final ResourceLocation DUALITY = QMResearch.WAVE_PARTICLE_DUALITY.location();
    private static final ResourceLocation PHOTOELECTRIC = QMResearch.PHOTOELECTRIC_EFFECT.location();

    /** The fake teams: player to team. A player not in it is in a team of their own. */
    private static final Map<UUID, UUID> TEAMS = new ConcurrentHashMap<>();
    private static final ResearchPools.Teams FAKE_TEAMS = (server, player) -> TEAMS.getOrDefault(player, player);

    private static ResearchSharing sharingBeforeBatch = ResearchSharing.PLAYER;
    private static ResearchPools.Teams teamsBeforeBatch = FAKE_TEAMS;
    private static boolean gatesBeforeBatch = true;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void inTeamModeEveryMemberHasTheTeamsResearch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID team = UUID.randomUUID();
        UUID alice = member(team);
        UUID bob = member(team);
        UUID carol = UUID.randomUUID();
        with(ResearchSharing.TEAM, FAKE_TEAMS, () -> {
            Research.grant(server, alice, PHOTOELECTRIC);
            helper.assertTrue(Research.isComplete(helper.getLevel(), bob, PHOTOELECTRIC), "Bob doesn't have his teammate's research");
            helper.assertFalse(Research.isComplete(helper.getLevel(), carol, PHOTOELECTRIC), "Carol has research of a team she isn't in");
            helper.assertTrue(ResearchPools.share(server, alice, bob), "teammates don't share research");
            helper.assertFalse(ResearchPools.share(server, alice, carol), "Carol shares research with a team she isn't in");

            // Bob's result counts toward what the team can work on, now that Alice's research opened it.
            helper.assertFalse(Research.submit(server, bob, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)).isEmpty(),
                    "Bob's result counted toward nothing");
            helper.assertValueEqual(Research.progress(server, alice).metCriteria(DUALITY).size(), 1, "criteria the team met");
        });
        helper.assertFalse(Research.isComplete(helper.getLevel(), bob, PHOTOELECTRIC), "Bob kept the team's research in player mode");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void inServerModeEveryoneHasTheSameResearch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ResourceLocation research = testResearch();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        with(ResearchSharing.SERVER, FAKE_TEAMS, () -> {
            Research.grant(server, alice, research);
            helper.assertTrue(Research.progress(server, bob).isComplete(research), "Bob doesn't have the server's research");
            Research.revoke(server, bob, research);
            helper.assertFalse(Research.progress(server, alice).isComplete(research), "a revoke left the server's research with Alice");
        });
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void switchingModesLosesNoResearch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ResourceLocation everyones = testResearch();
        UUID alice = UUID.randomUUID();
        with(ResearchSharing.PLAYER, FAKE_TEAMS, () -> Research.grant(server, alice, PHOTOELECTRIC));
        with(ResearchSharing.SERVER, FAKE_TEAMS, () -> {
            helper.assertFalse(Research.progress(server, alice).isComplete(PHOTOELECTRIC), "Alice's own research counts in server mode");
            Research.grant(server, alice, everyones);
        });
        with(ResearchSharing.PLAYER, FAKE_TEAMS, () -> {
            helper.assertTrue(Research.progress(server, alice).isComplete(PHOTOELECTRIC), "Alice lost her own research");
            helper.assertFalse(Research.progress(server, alice).isComplete(everyones), "the server's research counts as Alice's own");
        });
        with(ResearchSharing.SERVER, FAKE_TEAMS, () -> {
            helper.assertTrue(Research.progress(server, alice).isComplete(everyones), "the server lost its research");
            Research.revoke(server, alice, everyones);
        });
        with(ResearchSharing.TEAM, FAKE_TEAMS,
                () -> helper.assertTrue(Research.progress(server, alice).isComplete(PHOTOELECTRIC), "Alice, in no team, lost her own research"));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theTeamOwnsItsResearch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID team = UUID.randomUUID();
        UUID alice = member(team);
        UUID bob = member(team);
        with(ResearchSharing.TEAM, FAKE_TEAMS, () -> {
            Research.grant(server, alice, PHOTOELECTRIC);
            TEAMS.remove(alice);
            helper.assertFalse(Research.progress(server, alice).isComplete(PHOTOELECTRIC), "Alice kept research she did for the team she left");
            helper.assertTrue(Research.progress(server, bob).isComplete(PHOTOELECTRIC), "the team lost research when Alice left");
            UUID dave = member(team);
            helper.assertTrue(Research.progress(server, dave).isComplete(PHOTOELECTRIC), "Dave, joining, doesn't have the team's research");
            TEAMS.put(alice, team);
            helper.assertTrue(Research.progress(server, alice).isComplete(PHOTOELECTRIC), "Alice, back in the team, doesn't have its research");
        });
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aPlayerIsSentTheirResearchAgainWhenTheirPoolOrTheGatesChange(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        // Created and removed within this tick, so no Detection Screen of another test can send it hits it can't carry.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            with(ResearchSharing.PLAYER, FAKE_TEAMS, () -> {
                helper.assertFalse(Research.isStale(player), "stale after logging in");
                TEAMS.put(player.getUUID(), UUID.randomUUID());
                helper.assertFalse(Research.isStale(player), "stale after a team change in player mode");
            });
            with(ResearchSharing.TEAM, FAKE_TEAMS, () -> {
                helper.assertTrue(Research.isStale(player), "not stale after the mode changed which pool counts");
                Research.sync(player);
                helper.assertFalse(Research.isStale(player), "stale after a sync");
                TEAMS.remove(player.getUUID());
                helper.assertTrue(Research.isStale(player), "not stale after leaving the team");
            });
            Research.sync(player);
            withGates(false, () -> helper.assertTrue(Research.isStale(player), "not stale after the gates switched off"));
        } finally {
            TEAMS.remove(player.getUUID());
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void ftbTeamsPartiesShareResearch(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        // Created and removed within this tick, so no Detection Screen of another test can send it hits it can't carry.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        UUID id = player.getUUID();
        try {
            CommandSourceStack source = server.createCommandSourceStack().withEntity(player).withPermission(2).withSuppressedOutput();
            helper.assertTrue(ResearchPools.hasTeams(), "FTB Teams gave research sharing no teams");
            with(ResearchSharing.TEAM, () -> {
                Research.grant(server, id, PHOTOELECTRIC);
                helper.assertValueEqual(ResearchPools.poolOf(server, id), id, "a player in no party: their pool");
                execute(helper, dispatcher, "ftbteams party create qmech_test_" + Long.toHexString(server.overworld().getGameTime()), source);
                UUID party = ResearchPools.poolOf(server, id);
                helper.assertFalse(party.equals(id), "a player in a party still has their own pool");
                helper.assertFalse(Research.progress(server, id).isComplete(PHOTOELECTRIC), "a new party has its founder's own research");
                Research.grant(server, id, DUALITY);
                execute(helper, dispatcher, "ftbteams party leave", source);
                helper.assertValueEqual(ResearchPools.poolOf(server, id), id, "a player who left their party: their pool");
                helper.assertTrue(Research.progress(server, id).isComplete(PHOTOELECTRIC), "the player's own research after leaving");
                helper.assertFalse(Research.progress(server, id).isComplete(DUALITY), "the player kept the party's research after leaving");
            });
        } finally {
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @BeforeBatch(batch = TEAM_BATCH)
    public static void teamMode(ServerLevel level) {
        sharingBeforeBatch = QMConfig.SERVER.researchSharing.get();
        teamsBeforeBatch = ResearchPools.setTeams(FAKE_TEAMS);
        QMConfig.SERVER.researchSharing.set(ResearchSharing.TEAM);
    }

    @AfterBatch(batch = TEAM_BATCH)
    public static void endTeamMode(ServerLevel level) {
        QMConfig.SERVER.researchSharing.set(sharingBeforeBatch);
        ResearchPools.setTeams(teamsBeforeBatch);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = TEAM_BATCH, timeoutTicks = 300)
    public static void aWorkbenchCraftsWithItsOwnersTeamsResearch(GameTestHelper helper) {
        UUID team = UUID.randomUUID();
        UUID owner = member(team);
        UUID teammate = member(team);
        LaboratoryWorkbenchBlockEntity workbench = ResearchGameTests.workbenchWithElectronGunIngredients(helper);
        workbench.setOwner(owner);
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(workbench.missingResearch(), DUALITY, "the research the workbench waits for");
                    ItemStack silicon = workbench.inventory().extractItem(4, 1, false);
                    helper.assertFalse(workbench.itemCapability(null).insertItem(4, silicon, true).isEmpty(), "locked for the team");
                    // Both players are offline: the owner's team is found from their UUID alone.
                    Research.grant(helper.getLevel().getServer(), teammate, DUALITY);
                    helper.assertTrue(workbench.itemCapability(null).insertItem(4, silicon, false).isEmpty(), "team grant did not open delivery");
                })
                .thenWaitUntil(() -> {
                    ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                    helper.assertTrue(output.is(QMItems.ELECTRON_GUN.get()), "output is " + output);
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = TEAM_BATCH, timeoutTicks = ResearchStationGameTests.TIMEOUT)
    public static void aStationTakesDataItsOwnersTeammateRecorded(GameTestHelper helper) {
        UUID team = UUID.randomUUID();
        UUID owner = member(team);
        UUID teammate = member(team);
        Research.grant(helper.getLevel().getServer(), owner, PHOTOELECTRIC);
        ResearchStationBlockEntity station = ResearchStationGameTests.station(helper, owner);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT,
                ResearchStationGameTests.dataFor(teammate, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)));
        helper.startSequence()
                .thenWaitUntil(() -> ResearchStationGameTests.assertOutcome(helper, station, Outcome.COUNTED, DUALITY))
                .thenExecute(() -> helper.assertValueEqual(Research.progress(helper.getLevel().getServer(), teammate).metCriteria(DUALITY).size(), 1,
                        "criteria the team met"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = TEAM_BATCH, timeoutTicks = ResearchStationGameTests.TIMEOUT)
    public static void aStationRefusesDataFromOutsideItsOwnersTeam(GameTestHelper helper) {
        UUID owner = member(UUID.randomUUID());
        UUID outsider = member(UUID.randomUUID());
        Research.grant(helper.getLevel().getServer(), owner, PHOTOELECTRIC);
        ResearchStationBlockEntity station = ResearchStationGameTests.station(helper, owner);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT,
                ResearchStationGameTests.dataFor(outsider, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)));
        helper.startSequence()
                .thenWaitUntil(() -> ResearchStationGameTests.assertOutcome(helper, station, Outcome.NOT_YOURS, null))
                .thenSucceed();
    }

    @BeforeBatch(batch = GATES_OFF_BATCH)
    public static void gatesOff(ServerLevel level) {
        gatesBeforeBatch = QMConfig.SERVER.researchGates.get();
        QMConfig.SERVER.researchGates.set(false);
    }

    @AfterBatch(batch = GATES_OFF_BATCH)
    public static void endGatesOff(ServerLevel level) {
        QMConfig.SERVER.researchGates.set(gatesBeforeBatch);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = GATES_OFF_BATCH, timeoutTicks = 300)
    public static void withGatesOffAWorkbenchNobodyPlacedCraftsAGatedRecipe(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = ResearchGameTests.workbenchWithElectronGunIngredients(helper);
        ItemStack silicon = workbench.inventory().extractItem(4, 1, false);
        helper.assertTrue(workbench.itemCapability(null).insertItem(4, silicon, false).isEmpty(), "gates off but delivery refused");
        helper.succeedWhen(() -> {
            helper.assertTrue(workbench.missingResearch() == null, "waits for " + workbench.missingResearch() + " with gates off");
            ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(output.is(QMItems.ELECTRON_GUN.get()), "output is " + output);
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void gatesOffOpenGatedContentButCompleteNoResearch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID player = UUID.randomUUID();
        helper.assertFalse(Research.isUnlocked(level, player, DUALITY), "unlocked with gates on and no research");
        withGates(false, () -> {
            helper.assertTrue(Research.isUnlocked(level, player, DUALITY), "locked with gates off");
            helper.assertTrue(Research.isUnlocked(level, null, DUALITY), "locked for a machine nobody placed with gates off");
            helper.assertFalse(Research.isComplete(level, player, DUALITY), "gates off completed research");
        });
        helper.succeed();
    }

    private static UUID member(UUID team) {
        UUID player = UUID.randomUUID();
        TEAMS.put(player, team);
        return player;
    }

    /**
     * Research no definition has, for the server's shared pool, which every test in server mode sees.
     */
    private static ResourceLocation testResearch() {
        return QuantumMechanics.rl("test_shared_" + UUID.randomUUID());
    }

    private static void with(ResearchSharing sharing, ResearchPools.Teams teams, Runnable body) {
        ResearchSharing before = QMConfig.SERVER.researchSharing.get();
        ResearchPools.Teams teamsBefore = ResearchPools.setTeams(teams);
        QMConfig.SERVER.researchSharing.set(sharing);
        try {
            body.run();
        } finally {
            QMConfig.SERVER.researchSharing.set(before);
            ResearchPools.setTeams(teamsBefore);
        }
    }

    static void with(ResearchSharing sharing, Runnable body) {
        ResearchSharing before = QMConfig.SERVER.researchSharing.get();
        QMConfig.SERVER.researchSharing.set(sharing);
        try {
            body.run();
        } finally {
            QMConfig.SERVER.researchSharing.set(before);
        }
    }

    private static void withGates(boolean gates, Runnable body) {
        boolean before = QMConfig.SERVER.researchGates.get();
        QMConfig.SERVER.researchGates.set(gates);
        try {
            body.run();
        } finally {
            QMConfig.SERVER.researchGates.set(before);
        }
    }

    private static void execute(GameTestHelper helper, CommandDispatcher<CommandSourceStack> dispatcher, String command, CommandSourceStack source) {
        try {
            dispatcher.execute(command, source);
        } catch (CommandSyntaxException e) {
            helper.fail(command + " failed: " + e.getMessage());
        }
    }
}
