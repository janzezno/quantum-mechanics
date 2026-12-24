package qmech.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchMenu;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRecipeTypes;

/** JEI runs in dev but its plugin only on a client, so these tests check what the server side can. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class CompatGameTests {

    private static final String JEI_PACKAGE = "qmech/compat/jei/";
    /** JEI's package as class files name it. Built from dots so this class's own constants don't contain it. */
    private static final byte[] JEI_REFERENCE = "mezz.jei.".replace('.', '/').getBytes(StandardCharsets.UTF_8);
    private static final String EMI_PACKAGE = "qmech/compat/emi/";
    private static final byte[] EMI_REFERENCE = "dev.emi.".replace('.', '/').getBytes(StandardCharsets.UTF_8);
    private static final String JADE_PACKAGE = "qmech/compat/jade/";
    private static final byte[] JADE_REFERENCE = "snownee.jade.".replace('.', '/').getBytes(StandardCharsets.UTF_8);
    private static final String FTB_TEAMS_PACKAGE = "qmech/compat/ftbteams/";
    private static final byte[] FTB_REFERENCE = "dev.ftb.".replace('.', '/').getBytes(StandardCharsets.UTF_8);
    /** AE2's root package as class files name it. GuideME lives in {@code guideme}, so this doesn't catch it. */
    private static final byte[] AE2_REFERENCE = "appeng.".replace('.', '/').getBytes(StandardCharsets.UTF_8);
    /** Mekanism's class packages; a bare "mekanism/" would also match this mod's recipe paths ("compat/mekanism/..."). */
    private static final List<byte[]> MEKANISM_REFERENCES = Stream.of("api", "common", "client", "generators")
            .map(area -> ("mekanism." + area + ".").replace('.', '/').getBytes(StandardCharsets.UTF_8))
            .toList();

    /** The dev runtime always has JEI, so only the class files can show a stray reference. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyTheJeiPackageReferencesJei(GameTestHelper helper) {
        assertOnlyPackageReferences(helper, JEI_PACKAGE, List.of(JEI_REFERENCE), "JEI");
    }

    /** Dev runs have EMI only with {@code -Pviewer=emi}. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyTheEmiPackageReferencesEmi(GameTestHelper helper) {
        assertOnlyPackageReferences(helper, EMI_PACKAGE, List.of(EMI_REFERENCE), "EMI");
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyTheJadePackageReferencesJade(GameTestHelper helper) {
        assertOnlyPackageReferences(helper, JADE_PACKAGE, List.of(JADE_REFERENCE), "Jade");
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyTheFtbTeamsPackageReferencesFtbMods(GameTestHelper helper) {
        assertOnlyPackageReferences(helper, FTB_TEAMS_PACKAGE, List.of(FTB_REFERENCE), "FTB mods");
    }

    /** This mod ships only data for Mekanism, under a {@code mod_loaded} condition, so no class may name one of its classes. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void noClassReferencesMekanism(GameTestHelper helper) {
        assertOnlyPackageReferences(helper, null, MEKANISM_REFERENCES, "Mekanism");
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void noClassReferencesAe2(GameTestHelper helper) {
        assertOnlyPackageReferences(helper, null, List.of(AE2_REFERENCE), "AE2");
    }

    private static void assertOnlyPackageReferences(GameTestHelper helper, @Nullable String compatPackage, List<byte[]> references, String what) {
        Path root = ModList.get().getModFileById(QuantumMechanics.MODID).getFile().findResource(QuantumMechanics.MODID);
        List<String> offenders = new ArrayList<>();
        int compatClasses = 0;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".class")).toList()) {
                String name = QuantumMechanics.MODID + "/" + root.relativize(file).toString().replace('\\', '/');
                byte[] bytes = Files.readAllBytes(file);
                boolean named = references.stream().anyMatch(reference -> contains(bytes, reference));
                if (compatPackage != null && name.startsWith(compatPackage)) {
                    compatClasses += named ? 1 : 0;
                } else if (named) {
                    offenders.add(name);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // Otherwise the walk read the wrong files and proves nothing.
        helper.assertTrue(compatPackage == null || compatClasses > 0, "no class in " + compatPackage + " references " + what);
        helper.assertTrue(offenders.isEmpty(), "classes outside " + (compatPackage != null ? compatPackage : "any compat package") + " reference " + what
                + ": " + offenders);
        helper.succeed();
    }

    /**
     * Moves ingredients as JEI's transfer button does ({@code QMJeiPlugin.registerRecipeTransferHandlers}): category input i
     * to {@code FIRST_INPUT_SLOT + i}, taken from the player slots.
     */
    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theTransferSlotsFillTheWorkbenchForEveryRecipe(GameTestHelper helper) {
        List<RecipeHolder<LaboratoryRecipe>> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(QMRecipeTypes.LABORATORY.get());
        helper.assertTrue(!recipes.isEmpty(), "no Laboratory recipes loaded");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<LaboratoryWorkbenchBlockEntity> workbenches = new ArrayList<>();
        for (int i = 0; i < recipes.size(); i++) {
            BlockPos pos = new BlockPos(i % 7, 1, i / 7);
            helper.setBlock(pos, QMBlocks.LABORATORY_WORKBENCH.get());
            LaboratoryWorkbenchBlockEntity workbench = helper.getBlockEntity(pos);
            AbstractContainerMenu menu = workbench.createMenu(1, player.getInventory(), player);
            checkSlotLayout(helper, menu, workbench, player);

            LaboratoryRecipe recipe = recipes.get(i).value();
            for (int ingredient = 0; ingredient < recipe.ingredients().size(); ingredient++) {
                SizedIngredient sized = recipe.ingredients().get(ingredient);
                ItemStack shown = sized.getItems()[0].copy();
                Slot slot = menu.getSlot(LaboratoryWorkbenchMenu.FIRST_INPUT_SLOT + ingredient);
                String what = recipes.get(i).id() + " ingredient " + ingredient + " (" + shown + ")";
                helper.assertTrue(slot.mayPlace(shown), what + " is refused by its slot");
                helper.assertTrue(slot.safeInsert(shown).isEmpty(), what + " doesn't fit its slot");
            }
            workbenches.add(workbench);
        }
        helper.runAfterDelay(2, () -> {
            for (int i = 0; i < recipes.size(); i++) {
                RecipeHolder<LaboratoryRecipe> found = workbenches.get(i).recipe();
                helper.assertValueEqual(found != null ? found.id() : null, recipes.get(i).id(), "the recipe the workbench found");
            }
            helper.succeed();
        });
    }

    private static void checkSlotLayout(GameTestHelper helper, AbstractContainerMenu menu, LaboratoryWorkbenchBlockEntity workbench, Player player) {
        helper.assertValueEqual(menu.slots.size(), LaboratoryWorkbenchMenu.FIRST_PLAYER_SLOT + MachineMenu.PLAYER_SLOTS, "menu slots");
        for (int input = 0; input < LaboratoryWorkbenchBlockEntity.INPUT_SLOTS; input++) {
            Slot slot = menu.getSlot(LaboratoryWorkbenchMenu.FIRST_INPUT_SLOT + input);
            helper.assertTrue(slot instanceof SlotItemHandler handlerSlot && handlerSlot.getItemHandler() == workbench.inventory()
                    && slot.getSlotIndex() == input, "menu slot " + slot.index + " is not the workbench's input " + input);
        }
        for (int i = 0; i < MachineMenu.PLAYER_SLOTS; i++) {
            Slot slot = menu.getSlot(LaboratoryWorkbenchMenu.FIRST_PLAYER_SLOT + i);
            helper.assertTrue(slot.container == player.getInventory(), "menu slot " + slot.index + " is not the player's inventory");
        }
    }

    private static boolean contains(byte[] bytes, byte[] pattern) {
        outer:
        for (int start = 0; start <= bytes.length - pattern.length; start++) {
            for (int i = 0; i < pattern.length; i++) {
                if (bytes[start + i] != pattern[i]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }
}
