package qmech.client.guide;

import guideme.compiler.PageCompiler;
import guideme.document.LytErrorSink;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import guideme.scene.GuidebookScene;
import guideme.scene.element.SceneElementTagCompiler;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import qmech.common.environment.DilutionRefrigeratorStructure;
import qmech.common.multiblock.MultiblockPattern.Cell;

public final class RefrigeratorSceneElementCompiler implements SceneElementTagCompiler {

    @Override
    public Set<String> getTagNames() {
        return Set.of("DilutionRefrigerator");
    }

    @Override
    public void compile(GuidebookScene scene, PageCompiler compiler, LytErrorSink errorSink, MdxJsxElementFields element) {
        BlockPos controller = new BlockPos(1, 1, 0);
        for (Cell cell : DilutionRefrigeratorStructure.PATTERN.cells(Direction.NORTH)) {
            scene.getLevel().setBlockAndUpdate(controller.offset(cell.offset()), cell.previewState());
        }
    }
}
