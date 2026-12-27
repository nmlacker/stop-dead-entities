package local.stopdeadentities.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.Function;
import local.stopdeadentities.Fade;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.render.FabricOrderedSubmitNodeCollector;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric API adds its own block and item methods to this class and sends most block models through them.
 * The priority makes this apply after Fabric's mixin, so that those methods exist.
 */
@Mixin(value = SubmitNodeCollection.class, priority = 1500)
abstract class FabricSubmitNodeCollectionMixin {
    @Inject(method = "submitBlockModel(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/function/Function;ZLjava/util/List;Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/Mesh;[IIII)V",
        at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$blockMesh(PoseStack pose, Function<ChunkSectionLayer, RenderType> types, boolean translucent,
                                            List<BlockStateModelPart> parts, Mesh mesh, int[] tints, int light, int overlay, int outline, CallbackInfo ci) {
        if (!Fade.active()) return;
        ci.cancel();
        SubmitNodeCollection self = (SubmitNodeCollection) (Object) this;
        // Vanilla parts take the vanilla route, which already fades.
        if (!parts.isEmpty()) self.submitBlockModel(pose, Sheets.translucentBlockSheet(), parts, tints, light, overlay, outline);
        Mesh faded = stopdeadentities$fade(mesh);
        stopdeadentities$unfaded(() -> ((FabricOrderedSubmitNodeCollector) self).submitBlockModel(
            pose, layer -> Sheets.translucentBlockSheet(), true, List.of(), faded, tints, light, overlay, outline));
    }

    @Inject(method = "submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILjava/util/List;Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/MeshView;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V",
        at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$itemMesh(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints,
                                           List<BakedQuad> quads, MeshView mesh, FoilType foil, CallbackInfo ci) {
        if (!Fade.active()) return;
        ci.cancel();
        SubmitNodeCollection self = (SubmitNodeCollection) (Object) this;
        if (!quads.isEmpty()) self.submitItem(pose, context, light, overlay, outline, tints, quads, FoilType.NONE);
        Mesh faded = stopdeadentities$fade(mesh);
        stopdeadentities$unfaded(() -> ((FabricOrderedSubmitNodeCollector) self).submitItem(
            pose, context, light, overlay, outline, tints, List.of(), faded, FoilType.NONE));
    }

    /** Runs with fading paused, because the mesh passed on is already faded. */
    @Unique
    private static void stopdeadentities$unfaded(Runnable submit) {
        float opacity = Fade.opacity();
        Fade.end();
        try {
            submit.run();
        } finally {
            Fade.begin(opacity);
        }
    }

    @Unique
    private static Mesh stopdeadentities$fade(MeshView mesh) {
        MutableMesh copy = Renderer.get().mutableMesh();
        QuadEmitter emitter = copy.emitter();
        int color = ARGB.white(Fade.opacity());
        emitter.pushTransform(quad -> {
            quad.multiplyColor(color);
            quad.chunkLayer(ChunkSectionLayer.TRANSLUCENT);
            quad.foilType(FoilType.NONE);
            if (quad.itemRenderType() != null) quad.itemRenderType(Fade.translucent(quad.itemRenderType()));
            return true;
        });
        mesh.outputTo(emitter);
        emitter.popTransform();
        return copy.immutableCopy();
    }
}
