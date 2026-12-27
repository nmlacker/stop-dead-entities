package local.stopdeadentities.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import local.stopdeadentities.Fade;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Everything an entity draws is queued here, including armour, held items and other mods' layers. */
@Mixin(SubmitNodeCollection.class)
abstract class SubmitNodeCollectionMixin {
    @Shadow
    public abstract void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline,
                                    int[] tints, List<BakedQuad> quads, ItemStackRenderState.FoilType foil);

    // --- models: body, armour, eyes
    @ModifyVariable(method = "submitModel", at = @At("HEAD"), argsOnly = true)
    private RenderType stopdeadentities$modelType(RenderType type) {
        return Fade.active() ? Fade.translucent(type) : type;
    }

    @ModifyVariable(method = "submitModel", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int stopdeadentities$modelTint(int tint) {
        return Fade.active() ? Fade.tint(tint) : tint;
    }

    @ModifyVariable(method = "submitModelPart", at = @At("HEAD"), argsOnly = true)
    private RenderType stopdeadentities$partType(RenderType type) {
        return Fade.active() ? Fade.translucent(type) : type;
    }

    @ModifyVariable(method = "submitModelPart", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int stopdeadentities$partTint(int tint) {
        return Fade.active() ? Fade.tint(tint) : tint;
    }

    // The enchantment glint cannot be made transparent, so drop it once the fade starts.
    @Inject(method = "submitModel", at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$modelGlint(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) RenderType type) {
        if (Fade.active() && Fade.isGlint(type)) ci.cancel();
    }

    // --- held items
    @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
    private List<BakedQuad> stopdeadentities$itemQuads(List<BakedQuad> quads, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) int[] tints) {
        // Runs before the tint array grows below; both are keyed on the original length.
        return Fade.active() ? Fade.translucentQuads(quads, tints.length) : quads;
    }

    @ModifyVariable(method = "submitItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;wasUsed:Z"), argsOnly = true)
    private int[] stopdeadentities$itemTints(int[] tints) {
        return Fade.active() ? Fade.tintLayers(tints) : tints;
    }

    @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
    private ItemStackRenderState.FoilType stopdeadentities$itemGlint(ItemStackRenderState.FoilType foil) {
        return Fade.active() ? ItemStackRenderState.FoilType.NONE : foil;
    }

    // --- blocks worn or carried: enderman, mooshroom, snow golem. Items can fade, so submit them as one.
    @Inject(method = "submitBlockModel", at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$block(PoseStack pose, RenderType type, List<BlockStateModelPart> parts, int[] tints,
                                        int light, int overlay, int outline, CallbackInfo ci) {
        if (!Fade.active()) return;
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            for (Direction direction : Direction.values()) quads.addAll(part.getQuads(direction));
            quads.addAll(part.getQuads(null));
        }
        submitItem(pose, ItemDisplayContext.NONE, light, overlay, outline, tints, quads, ItemStackRenderState.FoilType.NONE);
        ci.cancel();
    }

    // --- extras
    @ModifyVariable(method = "submitShadow", at = @At("HEAD"), argsOnly = true)
    private List<EntityRenderState.ShadowPiece> stopdeadentities$shadow(List<EntityRenderState.ShadowPiece> pieces) {
        if (!Fade.active()) return pieces;
        List<EntityRenderState.ShadowPiece> faded = new ArrayList<>(pieces.size());
        for (EntityRenderState.ShadowPiece p : pieces) {
            faded.add(new EntityRenderState.ShadowPiece(p.relativeX(), p.relativeY(), p.relativeZ(), p.shapeBelow(), p.alpha() * Fade.opacity()));
        }
        return faded;
    }

    // Flames and name tags have no opacity either.
    @Inject(method = {"submitFlame", "submitNameTag"}, at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$hide(CallbackInfo ci) {
        if (Fade.active()) ci.cancel();
    }
}
