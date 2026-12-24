package qmech.client.render;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import qmech.QuantumMechanics;
import qmech.common.beamline.DetectionScreenBlockEntity;

/**
 * One GPU texture per Detection Screen in view, refilled when the screen's image version changes and freed on the next
 * client tick once the screen is gone. Freed ids are reused, so the memoized render types keyed by them stay as few as
 * the screens ever in view at once. Render thread only.
 */
public final class DetectionScreenTextures {

    /** The block texture's glass has the same colour. */
    private static final int BACKGROUND = 0x0A0C0E;
    /** A pixel's brightness from its first hit; it rises to full at {@link #FULL_HITS}. */
    private static final double FIRST_HIT_BRIGHTNESS = 0.45;
    private static final int FULL_HITS = 64;

    private static final Map<DetectionScreenBlockEntity, Entry> ENTRIES = new IdentityHashMap<>();
    private static final Deque<ResourceLocation> FREE_IDS = new ArrayDeque<>();
    private static int nextId;

    private DetectionScreenTextures() {
    }

    public static ResourceLocation texture(DetectionScreenBlockEntity screen) {
        Entry entry = ENTRIES.computeIfAbsent(screen, ignored -> new Entry(allocateId()));
        if (entry.version != screen.imageVersion()) {
            entry.fill(screen);
        }
        return entry.id;
    }

    public static void sweep() {
        Iterator<Map.Entry<DetectionScreenBlockEntity, Entry>> iterator = ENTRIES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<DetectionScreenBlockEntity, Entry> next = iterator.next();
            if (next.getKey().isRemoved()) {
                next.getValue().free();
                iterator.remove();
            }
        }
    }

    public static void clear() {
        ENTRIES.values().forEach(Entry::free);
        ENTRIES.clear();
    }

    private static ResourceLocation allocateId() {
        ResourceLocation id = FREE_IDS.poll();
        return id != null ? id : QuantumMechanics.rl("detection_screen/" + nextId++);
    }

    static int pixelColor(int hits, int beamColor) {
        if (hits == 0) {
            return BACKGROUND;
        }
        double rise = Math.log1p(Math.min(hits, FULL_HITS)) / Math.log1p(FULL_HITS);
        return BeamColors.blend(BACKGROUND, beamColor, FIRST_HIT_BRIGHTNESS + (1 - FIRST_HIT_BRIGHTNESS) * rise);
    }

    private static final class Entry {

        private final ResourceLocation id;
        private final DynamicTexture texture;
        private int version = Integer.MIN_VALUE;

        private Entry(ResourceLocation id) {
            this.id = id;
            this.texture = new DynamicTexture(DetectionScreenBlockEntity.BINS, DetectionScreenBlockEntity.ROWS, true);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }

        private void fill(DetectionScreenBlockEntity screen) {
            NativeImage pixels = texture.getPixels();
            if (pixels == null) {
                return;
            }
            int beamColor = BeamColors.of(screen.setup());
            int bins = DetectionScreenBlockEntity.BINS;
            for (int row = 0; row < DetectionScreenBlockEntity.ROWS; row++) {
                for (int column = 0; column < bins; column++) {
                    pixels.setPixelRGBA(column, row, abgr(pixelColor(screen.pixel(row * bins + column), beamColor)));
                }
            }
            texture.upload();
            version = screen.imageVersion();
        }

        private void free() {
            Minecraft.getInstance().getTextureManager().release(id);
            FREE_IDS.push(id);
        }

        private static int abgr(int rgb) {
            return 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
        }
    }
}
