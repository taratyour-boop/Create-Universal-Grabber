package grabber.mixin;

import grabber.GrabberBlock;
import grabber.GrabberEntity;
import grabber.MovingGrabberCargo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PistonBaseBlock.class})
abstract class PistonBaseBlockMixin {
   @Unique
   private Map<BlockPos, GrabberEntity.PistonCargo> universalgrabber$movingCargo;

   @Redirect(
      method = {"isPushable"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z"
      )
   )
   private static boolean universalgrabber$blocksPiston(BlockState var0) {
      return var0.hasBlockEntity() && !(var0.getBlock() instanceof GrabberBlock);
   }

   @Redirect(
      method = {"moveBlocks"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;getToPush()Ljava/util/List;"
      )
   )
   private List<BlockPos> universalgrabber$collectCargo(PistonStructureResolver var1, Level var2, BlockPos var3, Direction var4, boolean var5) {
      List var6 = var1.getToPush();
      if (var2 instanceof ServerLevel) {
         Direction var7 = var5 ? var4 : var4.getOpposite();

         for (BlockPos var9 : var6) {
            BlockEntity var11 = var2.getBlockEntity(var9);
            if (var11 instanceof GrabberEntity) {
               GrabberEntity var10 = (GrabberEntity)var11;
               GrabberEntity.PistonCargo var12 = var10.takePistonCargo();
               if (var12 != null) {
                  if (this.universalgrabber$movingCargo == null) {
                     this.universalgrabber$movingCargo = new HashMap<>();
                  }

                  this.universalgrabber$movingCargo.put(var9.relative(var7), var12);
               }
            }
         }
      }

      return var6;
   }

   @Redirect(
      method = {"moveBlocks"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;setBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;)V"
      )
   )
   private void universalgrabber$transferCargo(Level var1, BlockEntity var2) {
      var1.setBlockEntity(var2);
      if (this.universalgrabber$movingCargo != null
         && var2 instanceof PistonMovingBlockEntity var3
         && !var3.isSourcePiston()
         && var3.getMovedState().getBlock() instanceof GrabberBlock) {
         GrabberEntity.PistonCargo var4 = this.universalgrabber$movingCargo.remove(var3.getBlockPos());
         if (var4 != null) {
            ((MovingGrabberCargo)var3).universalgrabber$accept(var4);
         }

         return;
      }
   }

   @Inject(
      method = {"moveBlocks"},
      at = {@At("RETURN")}
   )
   private void universalgrabber$cleanUp(Level var1, BlockPos var2, Direction var3, boolean var4, CallbackInfoReturnable<Boolean> var5) {
      if (this.universalgrabber$movingCargo != null) {
         this.universalgrabber$movingCargo.values().forEach(GrabberEntity.PistonCargo::release);
         this.universalgrabber$movingCargo = null;
      }
   }
}
