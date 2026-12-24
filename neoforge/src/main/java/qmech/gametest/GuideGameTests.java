package qmech.gametest;

import guideme.compiler.FrontmatterNavigation;
import guideme.compiler.IdUtils;
import guideme.compiler.PageCompiler;
import guideme.compiler.ParsedGuidePage;
import guideme.libs.mdast.MdAstYamlFrontmatter;
import guideme.libs.mdast.model.MdAstHeading;
import guideme.libs.mdast.model.MdAstLink;
import guideme.libs.mdast.model.MdAstNode;
import guideme.libs.mdast.model.MdAstParent;
import guideme.libs.mdast.mdx.model.MdxJsxAttribute;
import guideme.libs.mdast.mdx.model.MdxJsxAttributeNode;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.guide.LaboratoryManualItem;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.registries.QMAttachmentTypes;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRecipeTypes;
import qmech.common.registries.QMResearch;
import qmech.common.research.Research;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchProgress;
import qmech.common.research.ResearchStatus;

/**
 * The pages are client assets, which a server never loads, so the tests read them from the mod's files and parse them
 * with GuideME's own parser, as the client does.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class GuideGameTests {

    /** The guide's folder in the mod's resources, as {@code QMGuide} has GuideME load it. */
    private static final String[] GUIDE_FOLDER = {"assets", QuantumMechanics.MODID, "guides", QuantumMechanics.MODID, "guide"};
    private static final ResourceLocation START_PAGE = QuantumMechanics.rl("index.md");
    private static final ResourceLocation THEORY = QuantumMechanics.rl("theory/theory.md");

    private static final String RESEARCH_LOCKED = "ResearchLocked";
    private static final Set<String> RECIPE_TAGS = Set.of("RecipeFor", "RecipesFor", "Recipe");
    private static final Set<String> ITEM_TAGS = Set.of("ItemImage", "ItemLink");
    private static final Set<String> BLOCK_TAGS = Set.of("BlockImage", "Block");
    /** The tags the pages may use. GuideME shows any other as an error on the page. */
    private static final Set<String> KNOWN_TAGS = Set.of(RESEARCH_LOCKED, "RecipeFor", "RecipesFor", "Recipe", "ItemImage", "ItemLink", "BlockImage",
            "Block", "GameScene", "DilutionRefrigerator", "IsometricCamera", "Row", "Column");

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyGuidePageParsesWithATitleAndAPlaceInTheNavigation(GameTestHelper helper) {
        Map<ResourceLocation, ParsedGuidePage> pages = pages();
        helper.assertTrue(pages.containsKey(START_PAGE), "no start page among " + pages.keySet());
        for (ParsedGuidePage page : pages.values()) {
            MdAstNode first = page.getAstRoot().children().stream().filter(child -> !(child instanceof MdAstYamlFrontmatter))
                    .map(MdAstNode.class::cast).findFirst().orElse(null);
            // GuideME takes the first level-one heading as the title, and makes one reading PARSING ERROR for a page it can't parse.
            helper.assertTrue(first instanceof MdAstHeading heading && heading.depth == 1, page.getId() + " doesn't start with a title");
            helper.assertFalse(first.toText().contains("PARSING ERROR"), page.getId() + " doesn't parse: " + page.getAstRoot().toText());
            FrontmatterNavigation navigation = page.getFrontmatter().navigationEntry();
            helper.assertTrue(navigation != null, page.getId() + " is missing from the navigation");
            helper.assertTrue(navigation.parent() == null || pages.containsKey(navigation.parent()),
                    page.getId() + " sits under a page that doesn't exist: " + navigation.parent());
            helper.assertTrue(navigation.iconItemId() == null || BuiltInRegistries.ITEM.containsKey(navigation.iconItemId()),
                    page.getId() + " has an unknown icon: " + navigation.iconItemId());
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyLinkInTheGuideLeadsToAPage(GameTestHelper helper) {
        Map<ResourceLocation, ParsedGuidePage> pages = pages();
        int links = 0;
        for (ParsedGuidePage page : pages.values()) {
            for (MdAstLink link : nodes(page, MdAstLink.class)) {
                helper.assertFalse(link.url.startsWith("http"), page.getId() + " links outside the game: " + link.url);
                ResourceLocation target = linkTarget(page, link);
                helper.assertTrue(pages.containsKey(target), page.getId() + " links to a missing page: " + link.url);
                links++;
            }
        }
        helper.assertTrue(links > 0, "found no links: the walk misses them");
        helper.succeed();
    }

    private static ResourceLocation linkTarget(ParsedGuidePage page, MdAstLink link) {
        int fragment = link.url.indexOf('#');
        return IdUtils.resolveLink(fragment < 0 ? link.url : link.url.substring(0, fragment), page.getId());
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theoryIsOneClickAwayEvenBeforeResearch(GameTestHelper helper) {
        Map<ResourceLocation, ParsedGuidePage> pages = pages();
        helper.assertTrue(pages.containsKey(THEORY), "missing Theory chapter");
        Set<ResourceLocation> topics = new HashSet<>();
        for (ParsedGuidePage page : pages.values()) {
            if (page.getId().getPath().startsWith("theory/")) {
                helper.assertFalse(tags(page).stream().anyMatch(tag -> tag.element().name().equals(RESEARCH_LOCKED)),
                        page.getId() + " locks a physics explanation");
                if (!page.getId().equals(THEORY)) {
                    topics.add(page.getId());
                }
            }
        }
        helper.assertFalse(topics.isEmpty(), "empty Theory chapter");
        helper.assertTrue(openLinks(pages.get(THEORY)).containsAll(topics), "Theory index skips a topic");
        helper.assertTrue(openLinks(pages.get(START_PAGE)).contains(THEORY), "manual doesn't link to Theory");
        for (ParsedGuidePage page : pages.values()) {
            if (tags(page).stream().anyMatch(tag -> tag.element().name().equals(RESEARCH_LOCKED))) {
                helper.assertTrue(openLinks(page).stream().anyMatch(topics::contains), page.getId() + " needs a Theory link outside the lock");
            }
        }
        helper.succeed();
    }

    private static Set<ResourceLocation> openLinks(ParsedGuidePage page) {
        Set<ResourceLocation> links = new HashSet<>();
        walk(page.getAstRoot(), List.of(), (node, enclosing) -> {
            if (node instanceof MdAstLink link && enclosing.stream().noneMatch(tag -> tag.name().equals(RESEARCH_LOCKED))) {
                links.add(linkTarget(page, link));
            }
        });
        return links;
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyItemBlockAndRecipeTheGuideNamesExists(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map<ResourceLocation, ParsedGuidePage> pages = pages();
        Set<Item> withPages = itemsWithPages(helper, pages).keySet();
        for (ParsedGuidePage page : pages.values()) {
            for (Tag tag : tags(page)) {
                String name = tag.element().name();
                String where = page.getId() + " <" + name + ">";
                helper.assertTrue(KNOWN_TAGS.contains(name), where + " is not a tag the guide knows");
                @Nullable ResourceLocation id = id(tag.element());
                if (ITEM_TAGS.contains(name) || name.equals("RecipeFor") || name.equals("RecipesFor")) {
                    helper.assertTrue(id != null && BuiltInRegistries.ITEM.containsKey(id), where + " names an unknown item: " + id);
                }
                if (name.equals("ItemLink")) {
                    helper.assertTrue(withPages.contains(BuiltInRegistries.ITEM.get(id)), where + " links to an item no page is about: " + id);
                }
                if (name.equals("RecipeFor") || name.equals("RecipesFor")) {
                    Item item = BuiltInRegistries.ITEM.get(id);
                    helper.assertTrue(level.getRecipeManager().getRecipes().stream().anyMatch(recipe -> makes(level, recipe, item)),
                            where + " shows the recipe of " + id + ", which no recipe makes");
                }
                if (name.equals("Recipe")) {
                    helper.assertTrue(id != null && level.getRecipeManager().byKey(id).isPresent(), where + " names an unknown recipe: " + id);
                }
                if (BLOCK_TAGS.contains(name)) {
                    helper.assertTrue(id != null && BuiltInRegistries.BLOCK.containsKey(id), where + " names an unknown block: " + id);
                    assertStateProperties(helper, where, BuiltInRegistries.BLOCK.get(id), tag.element());
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void quantumSensingRevealsTheInteractiveRefrigeratorScene(GameTestHelper helper) {
        ParsedGuidePage page = pages().get(QuantumMechanics.rl("qubits/dilution_refrigerator.md"));
        List<Tag> previews = tags(page).stream().filter(tag -> tag.element().name().equals("DilutionRefrigerator")).toList();
        helper.assertValueEqual(previews.size(), 1, "refrigerator previews");
        List<MdxJsxElementFields> parents = previews.getFirst().enclosing();
        helper.assertTrue(!parents.isEmpty() && parents.getLast().name().equals("GameScene"), "preview must be a direct child of GameScene");
        MdxJsxAttribute interactive = parents.getLast().getAttribute("interactive");
        helper.assertTrue(interactive != null && interactive.hasExpressionValue() && "true".equals(interactive.getExpressionValue()), "interactive preview");
        helper.assertTrue(parents.stream().anyMatch(tag -> tag.name().equals(RESEARCH_LOCKED) && QMResearch.SUPERPOSITION.location().equals(lockedBehind(tag))),
                "preview must sit behind Quantum Sensing");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyItemOfTheModHasAGuidePage(GameTestHelper helper) {
        // So holding G over any of them opens its page.
        Set<Item> withPages = itemsWithPages(helper, pages()).keySet();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (id.getNamespace().equals(QuantumMechanics.MODID)) {
                helper.assertTrue(withPages.contains(BuiltInRegistries.ITEM.get(id)), "no page lists " + id + " in its item_ids");
            }
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyResearchLockNamesShippedResearch(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(helper.getLevel().registryAccess());
        int locks = 0;
        for (ParsedGuidePage page : pages().values()) {
            for (Tag tag : tags(page)) {
                if (tag.element().name().equals(RESEARCH_LOCKED)) {
                    ResourceLocation research = lockedBehind(tag.element());
                    helper.assertTrue(research != null && definitions.containsKey(research), page.getId() + " locks behind unknown research: " + research);
                    locks++;
                }
            }
        }
        helper.assertTrue(locks > 0, "found no locks: the walk misses them");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void contentResearchUnlocksShowsOnlyBehindThatResearch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<RecipeHolder<LaboratoryRecipe>> laboratory = level.getRecipeManager().getAllRecipesFor(QMRecipeTypes.LABORATORY.get());
        Map<ResourceLocation, ParsedGuidePage> pages = pages();
        int gated = 0;
        for (ParsedGuidePage page : pages.values()) {
            List<Tag> tags = tags(page);
            for (Tag tag : tags) {
                if (!RECIPE_TAGS.contains(tag.element().name())) {
                    continue;
                }
                ResourceLocation id = id(tag.element());
                for (RecipeHolder<LaboratoryRecipe> recipe : laboratory) {
                    boolean shown = tag.element().name().equals("Recipe") ? recipe.id().equals(id) : makes(level, recipe, BuiltInRegistries.ITEM.get(id));
                    Optional<ResourceLocation> research = recipe.value().research();
                    if (shown && research.isPresent()) {
                        helper.assertTrue(tag.enclosing().stream().anyMatch(outer -> outer.name().equals(RESEARCH_LOCKED) && research.get().equals(lockedBehind(outer))),
                                page.getId() + " shows " + recipe.id() + " outside a lock on " + research.get());
                        gated++;
                    }
                }
            }
            Set<ResourceLocation> locks = new HashSet<>();
            tags.stream().filter(tag -> tag.element().name().equals(RESEARCH_LOCKED)).forEach(tag -> locks.add(lockedBehind(tag.element())));
            for (Item item : itemIds(helper, page)) {
                for (RecipeHolder<LaboratoryRecipe> recipe : laboratory) {
                    recipe.value().research().filter(research -> makes(level, recipe, item)).ifPresent(research ->
                            helper.assertTrue(locks.contains(research), page.getId() + " is about " + item + " but has no lock on " + research));
                }
            }
        }
        helper.assertTrue(gated >= 6, "only " + gated + " gated recipes in the guide: every Tier 1 part has a page");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aLockedSectionSaysWhatItsResearchStillNeeds(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(helper.getLevel().registryAccess());
        ResourceLocation photoelectric = QMResearch.PHOTOELECTRIC_EFFECT.location();
        ResourceLocation duality = QMResearch.WAVE_PARTICLE_DUALITY.location();
        ResourceLocation matterWaves = QMResearch.MATTER_WAVES.location();
        ResearchProgress none = ResearchProgress.NONE;
        assertStatus(helper, ResearchStatus.of(definitions, none, photoelectric), ResearchStatus.State.AVAILABLE, List.of());
        assertStatus(helper, ResearchStatus.of(definitions, none, duality), ResearchStatus.State.NEEDS_PREREQUISITES, List.of(photoelectric));
        assertStatus(helper, ResearchStatus.of(definitions, none.meet(photoelectric, 0), photoelectric), ResearchStatus.State.AVAILABLE, List.of());
        ResearchProgress first = none.complete(photoelectric);
        assertStatus(helper, ResearchStatus.of(definitions, first, photoelectric), ResearchStatus.State.COMPLETE, List.of());
        assertStatus(helper, ResearchStatus.of(definitions, first, duality), ResearchStatus.State.AVAILABLE, List.of());
        assertStatus(helper, ResearchStatus.of(definitions, first, matterWaves), ResearchStatus.State.NEEDS_PREREQUISITES, List.of(duality));
        assertStatus(helper, ResearchStatus.of(definitions, first.complete(duality), duality), ResearchStatus.State.COMPLETE, List.of());
        assertStatus(helper, ResearchStatus.of(definitions, first, QuantumMechanics.rl("no_such_research")), ResearchStatus.State.UNKNOWN, List.of());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theLaboratoryManualIsCraftedFromABookAndCopper(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.BOOK)));
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent(), "no crafting recipe takes a book and copper");
        helper.assertTrue(recipe.get().value().assemble(input, level.registryAccess()).is(QMItems.LABORATORY_MANUAL.get()),
                "a book and copper make " + recipe.get().id());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aPlayerGetsOneManualForJoining(GameTestHelper helper) {
        // A mock player joins through the player list, as a real one does, so the login hook has already run.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.assertValueEqual(player.getInventory().countItem(QMItems.LABORATORY_MANUAL.get()), 1, "manuals after the first join");
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
        helper.assertFalse(LaboratoryManualItem.giveOnce(player), "giveOnce gives a second manual");
        helper.assertValueEqual(player.getInventory().countItem(QMItems.LABORATORY_MANUAL.get()), 1, "manuals after joining again");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theServerConfigTurnsTheManualOff(GameTestHelper helper) {
        // Tests run one after another on the server thread, and this one restores the setting before it returns.
        boolean configured = QMConfig.SERVER.giveManualOnFirstJoin.get();
        try {
            QMConfig.SERVER.giveManualOnFirstJoin.set(false);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            helper.assertValueEqual(player.getInventory().countItem(QMItems.LABORATORY_MANUAL.get()), 0, "manuals from joining while it is off");
            QMConfig.SERVER.giveManualOnFirstJoin.set(true);
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertValueEqual(player.getInventory().countItem(QMItems.LABORATORY_MANUAL.get()), 1, "manuals from joining once it is on");
        } finally {
            QMConfig.SERVER.giveManualOnFirstJoin.set(configured);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void dyingDoesNotEarnAnotherManual(GameTestHelper helper) {
        boolean configured = QMConfig.SERVER.giveManualOnFirstJoin.get();
        try {
            // Players who joined without one, so only the copy can tell the new player it had a manual.
            QMConfig.SERVER.giveManualOnFirstJoin.set(false);
            ServerPlayer dead = helper.makeMockServerPlayerInLevel();
            ServerPlayer respawned = helper.makeMockServerPlayerInLevel();
            helper.assertTrue(LaboratoryManualItem.giveOnce(dead), "no manual for the first life");
            NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, dead, true));
            helper.assertTrue(respawned.getData(QMAttachmentTypes.RECEIVED_MANUAL), "the respawned player forgot the manual");
            helper.assertFalse(LaboratoryManualItem.giveOnce(respawned), "the respawned player got another manual");
        } finally {
            QMConfig.SERVER.giveManualOnFirstJoin.set(configured);
        }
        helper.succeed();
    }

    private record Tag(MdxJsxElementFields element, List<MdxJsxElementFields> enclosing) {
    }

    private static Map<ResourceLocation, ParsedGuidePage> pages() {
        Path folder = ModList.get().getModFileById(QuantumMechanics.MODID).getFile().findResource(GUIDE_FOLDER);
        Map<ResourceLocation, ParsedGuidePage> pages = new TreeMap<>();
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".md")).toList()) {
                ResourceLocation id = QuantumMechanics.rl(folder.relativize(file).toString().replace('\\', '/'));
                pages.put(id, PageCompiler.parse(QuantumMechanics.MODID, "en_us", id, Files.readString(file)));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return pages;
    }

    private static List<Tag> tags(ParsedGuidePage page) {
        List<Tag> tags = new ArrayList<>();
        walk(page.getAstRoot(), List.of(), (node, enclosing) -> {
            if (node instanceof MdxJsxElementFields element) {
                tags.add(new Tag(element, enclosing));
            }
        });
        return tags;
    }

    private static <T> List<T> nodes(ParsedGuidePage page, Class<T> type) {
        List<T> nodes = new ArrayList<>();
        walk(page.getAstRoot(), List.of(), (node, enclosing) -> {
            if (type.isInstance(node)) {
                nodes.add(type.cast(node));
            }
        });
        return nodes;
    }

    private interface Visitor {
        void visit(MdAstNode node, List<MdxJsxElementFields> enclosing);
    }

    private static void walk(MdAstNode node, List<MdxJsxElementFields> enclosing, Visitor visitor) {
        visitor.visit(node, enclosing);
        List<MdxJsxElementFields> inner = enclosing;
        if (node instanceof MdxJsxElementFields element) {
            inner = new ArrayList<>(enclosing);
            inner.add(element);
        }
        if (node instanceof MdAstParent<?> parent) {
            for (Object child : parent.children()) {
                walk((MdAstNode) child, inner, visitor);
            }
        }
    }

    @Nullable
    private static ResourceLocation id(MdxJsxElementFields element) {
        String id = element.getAttributeString("id", null);
        return id == null ? null : IdUtils.resolveId(id.trim(), QuantumMechanics.MODID);
    }

    @Nullable
    private static ResourceLocation lockedBehind(MdxJsxElementFields lock) {
        String research = lock.getAttributeString("research", null);
        return research == null ? null : IdUtils.resolveId(research.trim(), QuantumMechanics.MODID);
    }

    private static List<Item> itemIds(GameTestHelper helper, ParsedGuidePage page) {
        Object ids = page.getFrontmatter().additionalProperties().get("item_ids");
        if (ids == null) {
            return List.of();
        }
        helper.assertTrue(ids instanceof List<?>, page.getId() + " has item_ids that aren't a list");
        List<Item> items = new ArrayList<>();
        for (Object id : (List<?>) ids) {
            ResourceLocation location = ResourceLocation.tryParse(String.valueOf(id));
            helper.assertTrue(location != null && BuiltInRegistries.ITEM.containsKey(location), page.getId() + " lists an unknown item: " + id);
            items.add(BuiltInRegistries.ITEM.get(location));
        }
        return items;
    }

    private static Map<Item, ResourceLocation> itemsWithPages(GameTestHelper helper, Map<ResourceLocation, ParsedGuidePage> pages) {
        Map<Item, ResourceLocation> items = new HashMap<>();
        for (ParsedGuidePage page : pages.values()) {
            for (Item item : itemIds(helper, page)) {
                ResourceLocation other = items.put(item, page.getId());
                helper.assertTrue(other == null, item + " is on two pages, " + other + " and " + page.getId());
            }
        }
        return items;
    }

    /** GuideME's {@code <RecipeFor>} matches the main result only, so a Mineral Digester byproduct needs {@code <Recipe id>}. */
    private static boolean makes(ServerLevel level, RecipeHolder<?> recipe, Item item) {
        return recipe.value().getResultItem(level.registryAccess()).is(item);
    }

    private static void assertStateProperties(GameTestHelper helper, String where, Block block, MdxJsxElementFields element) {
        for (MdxJsxAttributeNode node : element.attributes()) {
            if (node instanceof MdxJsxAttribute attribute && attribute.name.startsWith("p:")) {
                Property<?> property = block.getStateDefinition().getProperty(attribute.name.substring(2));
                helper.assertTrue(property != null, where + " sets a property the block doesn't have: " + attribute.name);
                helper.assertTrue(property.getValue(attribute.getStringValue()).isPresent(), where + " sets " + attribute.name + " to " + attribute.getStringValue());
            }
        }
    }

    private static void assertStatus(GameTestHelper helper, ResearchStatus status, ResearchStatus.State state, List<ResourceLocation> missing) {
        helper.assertValueEqual(status.state(), state, "the state of " + status.research());
        helper.assertValueEqual(status.missing(), missing, "what " + status.research() + " still needs");
        helper.assertValueEqual(status.unlocked(), state == ResearchStatus.State.COMPLETE, "whether " + status.research() + " unlocks its sections");
    }
}
