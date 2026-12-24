package qmech.client.guide;

import guideme.color.SymbolicColor;
import guideme.compiler.IndexingContext;
import guideme.compiler.IndexingSink;
import guideme.compiler.PageCompiler;
import guideme.compiler.tags.BlockTagCompiler;
import guideme.compiler.tags.MdxAttrs;
import guideme.document.block.LytBlock;
import guideme.document.block.LytBlockContainer;
import guideme.document.block.LytParagraph;
import guideme.document.block.LytVBox;
import guideme.document.flow.LytFlowSpan;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import guideme.style.TextStyle;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.research.ClientResearch;
import qmech.common.research.Research;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchStatus;

/**
 * {@code <ResearchLocked research="qmech:...">}: its content shows once the reader has completed that research, and a
 * panel naming what is left shows until then. GuideME compiles a page each time it opens, so the lock follows
 * {@link ClientResearch}. Search indexes every page once for all readers, so locked content stays out of it.
 */
public class ResearchLockedTagCompiler extends BlockTagCompiler {

    public static final String TAG_NAME = "ResearchLocked";
    public static final String RESEARCH_ATTRIBUTE = "research";

    private static final int SPACING = 5;

    @Override
    public Set<String> getTagNames() {
        return Set.of(TAG_NAME);
    }

    @Override
    protected void compile(PageCompiler compiler, LytBlockContainer parent, MdxJsxElementFields el) {
        ResourceLocation research = MdxAttrs.getRequiredId(compiler, parent, el, RESEARCH_ATTRIBUTE);
        if (research == null) {
            return;
        }
        ResearchStatus status = status(research);
        if (status != null && (status.unlocked() || ClientResearch.isUnlocked(research))) {
            compiler.compileBlockContext(el.children(), parent);
        } else {
            parent.append(lockPanel(research, status));
        }
    }

    @Override
    public void index(IndexingContext indexer, MdxJsxElementFields el, IndexingSink sink) {
        // Locked content stays out of the search index.
    }

    @Nullable
    private static ResearchStatus status(ResourceLocation research) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return null;
        }
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(connection.registryAccess());
        return ResearchStatus.of(definitions, ClientResearch.progress(), research);
    }

    private static LytBlock lockPanel(ResourceLocation research, @Nullable ResearchStatus status) {
        LytVBox panel = new LytVBox();
        panel.setBackgroundColor(SymbolicColor.BLOCKQUOTE_BACKGROUND);
        panel.setPadding(SPACING);
        panel.setGap(SPACING);
        panel.setMarginTop(SPACING);
        panel.setMarginBottom(SPACING);
        panel.append(paragraph(QMLang.GUIDE_LOCKED.translate(ResearchDefinition.name(research)),
                TextStyle.builder().bold(true).color(SymbolicColor.GOLD).build()));
        Component detail = status == null ? null : detail(status);
        if (detail != null) {
            panel.append(paragraph(detail, TextStyle.builder().color(SymbolicColor.GRAY).build()));
        }
        return panel;
    }

    @Nullable
    private static Component detail(ResearchStatus status) {
        return switch (status.state()) {
            case COMPLETE -> null;
            case AVAILABLE -> QMLang.GUIDE_LOCKED_AVAILABLE.translate();
            case NEEDS_PREREQUISITES -> QMLang.GUIDE_LOCKED_PREREQUISITES.translate(status.missing().stream()
                    .map(prerequisite -> ResearchDefinition.name(prerequisite).getString())
                    .collect(Collectors.joining(", ")));
            case UNKNOWN -> QMLang.GUIDE_LOCKED_UNKNOWN.translate();
        };
    }

    private static LytParagraph paragraph(Component text, TextStyle style) {
        LytFlowSpan span = new LytFlowSpan();
        span.setStyle(style);
        span.appendText(text.getString());
        LytParagraph paragraph = new LytParagraph();
        paragraph.append(span);
        return paragraph;
    }
}
