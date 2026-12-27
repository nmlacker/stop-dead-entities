package local.stopdeadentities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import local.stopdeadentities.mixin.RenderSetupAccessor;
import local.stopdeadentities.mixin.RenderTypeAccessor;
import local.stopdeadentities.mixin.TextureBindingAccessor;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** Opacity of the entity being submitted right now, and the conversions that apply it. Render thread only. */
public final class Fade {
    /** Added to entity render states by a mixin. */
    public interface State {
        float stopdeadentities$opacity();
        void stopdeadentities$setOpacity(float opacity);
    }

    private static float opacity = 1;

    private Fade() {}

    public static void begin(float value) { opacity = value; }
    public static void end() { opacity = 1; }
    public static boolean active() { return opacity < 1; }
    public static float opacity() { return opacity; }

    public static int tint(int argb) {
        return ARGB.color(Math.round(ARGB.alpha(argb) * opacity), argb);
    }

    /** A blending equivalent of the render type, or the same one if it already blends or has no texture. */
    public static RenderType translucent(RenderType type) {
        if (type.hasBlending() || type.isOutline()) return type;
        Map<String, ?> textures = ((RenderSetupAccessor) (Object) ((RenderTypeAccessor) type).stopdeadentities$state()).stopdeadentities$textures();
        Object binding = textures.get("Sampler0");
        if (binding == null) return type;
        Identifier texture = ((TextureBindingAccessor) binding).stopdeadentities$location();
        return type.toString().contains("armor") ? RenderTypes.armorTranslucent(texture) : RenderTypes.entityTranslucent(texture);
    }

    public static boolean isGlint(RenderType type) {
        return type.toString().contains("glint");
    }

    /** Tint layers with opacity applied, plus one extra layer for quads that had no tint. */
    public static int[] tintLayers(int[] layers) {
        int[] result = Arrays.copyOf(layers, layers.length + 1);
        result[layers.length] = -1;
        for (int i = 0; i < result.length; i++) result[i] = tint(result[i]);
        return result;
    }

    public static List<BakedQuad> translucentQuads(List<BakedQuad> quads, int layerCount) {
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            BakedQuad.MaterialInfo info = quad.materialInfo();
            boolean tinted = info.isTinted() && info.tintIndex() < layerCount;
            result.add(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
                new BakedQuad.MaterialInfo(info.sprite(), ChunkSectionLayer.TRANSLUCENT,
                    RenderTypes.itemTranslucent(info.sprite().atlasLocation()),
                    tinted ? info.tintIndex() : layerCount, info.shade(), info.lightEmission())));
        }
        return result;
    }
}
