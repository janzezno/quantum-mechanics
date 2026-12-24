package qmech.client.guide;

import guideme.Guide;
import guideme.compiler.TagCompiler;
import guideme.compiler.tags.RecipeTypeMappingSupplier;
import qmech.common.guide.LaboratoryManualItem;

/** The Laboratory Manual's guide; GuideME loads its pages from {@code assets/qmech/guides/qmech/guide}. */
public final class QMGuide {

    private QMGuide() {
    }

    public static Guide create() {
        return Guide.builder(LaboratoryManualItem.GUIDE_ID)
                .extension(TagCompiler.EXTENSION_POINT, new ResearchLockedTagCompiler())
                .extension(RecipeTypeMappingSupplier.EXTENSION_POINT, new LaboratoryRecipeMapping())
                .extension(RecipeTypeMappingSupplier.EXTENSION_POINT, new MineralDigestingRecipeMapping())
                .build();
    }
}
