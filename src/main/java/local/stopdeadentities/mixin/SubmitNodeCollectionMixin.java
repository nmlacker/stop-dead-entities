package local.stopdeadentities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import local.stopdeadentities.Fade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Everything an entity draws is queued here, including armour, held items and other mods' layers. */
@Mixin(SubmitNodeCollection.class)
abstract class SubmitNodeCollectionMixin implements Fade.Blocks {
    @Shadow
    public abstract void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline,
                                    int[] tints, List<BakedQuad> quads, RenderType type, ItemStackRenderState.FoilType foil);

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
    private RenderType stopdeadentities$itemType(RenderType type) {
        return Fade.active() ? Fade.translucent(type) : type;
    }

    @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
    private List<BakedQuad> stopdeadentities$itemQuads(List<BakedQuad> quads, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) int[] tints) {
        // Runs before the tint array grows below; both are keyed on the original length.
        return Fade.active() ? Fade.tintedQuads(quads, tints.length) : quads;
    }

    @ModifyVariable(method = "submitItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;wasUsed:Z"), argsOnly = true)
    private int[] stopdeadentities$itemTints(int[] tints) {
        return Fade.active() ? Fade.tintLayers(tints) : tints;
    }

    @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
    private ItemStackRenderState.FoilType stopdeadentities$itemGlint(ItemStackRenderState.FoilType foil) {
        return Fade.active() ? ItemStackRenderState.FoilType.NONE : foil;
    }

    // --- blocks worn or carried: enderman, mooshroom, snow golem. Items can fade, so queue them as one.
    @WrapOperation(method = "submitBlock", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean stopdeadentities$block(List<Object> queue, Object entry, Operation<Boolean> original,
                                           PoseStack pose, BlockState state, int light, int overlay, int outline) {
        if (!Fade.active()) return original.call(queue, entry);
        stopdeadentities$submitBlock(pose, state, light, overlay, outline);
        return true;
    }

    @WrapOperation(method = "submitBlockModel", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean stopdeadentities$blockModel(List<Object> queue, Object entry, Operation<Boolean> original,
                                                PoseStack pose, RenderType type, BlockStateModel model, float r, float g, float b,
                                                int light, int overlay, int outline) {
        if (!Fade.active()) return original.call(queue, entry);
        stopdeadentities$submitModel(pose, model, ARGB.colorFromFloat(1, r, g, b), light, overlay, outline);
        return true;
    }

    @Override
    public void stopdeadentities$submitBlock(PoseStack pose, BlockState state, int light, int overlay, int outline) {
        if (state.getRenderShape() == RenderShape.INVISIBLE) return;
        Minecraft mc = Minecraft.getInstance();
        int color = ARGB.opaque(mc.getBlockColors().getColor(state, null, null, 0));
        stopdeadentities$submitModel(pose, mc.getBlockRenderer().getBlockModel(state), color, light, overlay, outline);
    }

    @Override
    public void stopdeadentities$submitModel(PoseStack pose, BlockStateModel model, int color, int light, int overlay, int outline) {
        submitItem(pose, ItemDisplayContext.NONE, light, overlay, outline, new int[]{color}, Fade.blockQuads(model),
            Sheets.translucentBlockItemSheet(), ItemStackRenderState.FoilType.NONE);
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
