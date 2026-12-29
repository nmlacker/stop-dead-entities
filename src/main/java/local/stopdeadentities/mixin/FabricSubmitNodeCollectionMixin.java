package local.stopdeadentities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.Function;
import local.stopdeadentities.Fade;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fabric API adds its own block methods to this class and sends some block models through them.
 * The priority makes this apply after Fabric's mixin, so that those methods exist. Vanilla also has a
 * submitBlock, which is renamed in a real game. The full signature keeps the build from confusing the two.
 */
@Mixin(value = SubmitNodeCollection.class, priority = 1500)
abstract class FabricSubmitNodeCollectionMixin {
    @WrapOperation(method = "submitBlock(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/level/block/state/BlockState;IIILnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)V", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean stopdeadentities$fabricBlock(List<Object> queue, Object entry, Operation<Boolean> original,
                                                 PoseStack pose, BlockState state, int light, int overlay, int outline,
                                                 BlockAndTintGetter view, BlockPos pos) {
        if (!Fade.active()) return original.call(queue, entry);
        ((Fade.Blocks) this).stopdeadentities$submitBlock(pose, state, light, overlay, outline);
        return true;
    }

    @WrapOperation(method = "submitBlockStateModel", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean stopdeadentities$fabricModel(List<Object> queue, Object entry, Operation<Boolean> original,
                                                 PoseStack pose, Function<ChunkSectionLayer, RenderType> types, BlockStateModel model,
                                                 float r, float g, float b, int light, int overlay, int outline,
                                                 BlockAndTintGetter view, BlockPos pos, BlockState state) {
        if (!Fade.active()) return original.call(queue, entry);
        ((Fade.Blocks) this).stopdeadentities$submitModel(pose, model, ARGB.colorFromFloat(1, r, g, b), light, overlay, outline);
        return true;
    }
}
