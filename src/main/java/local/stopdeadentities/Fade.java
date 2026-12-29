package local.stopdeadentities;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import local.stopdeadentities.mixin.RenderSetupAccessor;
import local.stopdeadentities.mixin.RenderTypeAccessor;
import local.stopdeadentities.mixin.TextureBindingAccessor;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Opacity of the entity being submitted right now, and the conversions that apply it. Render thread only. */
public final class Fade {
    /** Added to entity render states by a mixin. */
    public interface State {
        float stopdeadentities$opacity();
        void stopdeadentities$setOpacity(float opacity);
    }

    /** Added to the draw queue by a mixin: blocks that take part in the fade. */
    public interface Blocks {
        void stopdeadentities$submitBlock(PoseStack pose, BlockState state, int light, int overlay, int outline);
        void stopdeadentities$submitModel(PoseStack pose, BlockStateModel model, int color, int light, int overlay, int outline);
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
        if (type.pipeline().getBlendFunction().isPresent() || type.isOutline()) return type;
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

    /** Points quads that had no tint at the extra layer, so that opacity reaches them too. */
    public static List<BakedQuad> tintedQuads(List<BakedQuad> quads, int layerCount) {
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            boolean tinted = quad.isTinted() && quad.tintIndex() < layerCount;
            result.add(tinted ? quad : withTint(quad, layerCount));
        }
        return result;
    }

    /** A block model's quads. Blocks use one colour for every tinted quad, so those all get tint index 0. */
    public static List<BakedQuad> blockQuads(BlockStateModel model) {
        List<BakedQuad> result = new ArrayList<>();
        for (BlockModelPart part : model.collectParts(RandomSource.create(42))) {
            for (Direction direction : Direction.values()) addBlockQuads(result, part.getQuads(direction));
            addBlockQuads(result, part.getQuads(null));
        }
        return result;
    }

    private static void addBlockQuads(List<BakedQuad> result, List<BakedQuad> quads) {
        for (BakedQuad quad : quads) result.add(quad.isTinted() ? withTint(quad, 0) : quad);
    }

    private static BakedQuad withTint(BakedQuad quad, int tintIndex) {
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
            quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
            tintIndex, quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission());
    }
}
