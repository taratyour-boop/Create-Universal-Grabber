package grabber.mixin;

import grabber.GrabberEntity;
import grabber.MovingGrabberCargo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PistonMovingBlockEntity.class})
abstract class PistonMovingBlockEntityMixin extends BlockEntity implements MovingGrabberCargo {
   @Unique
   private GrabberEntity.PistonCargo universalgrabber$cargo;

   protected PistonMovingBlockEntityMixin(BlockEntityType<?> var1, BlockPos var2, BlockState var3) {
      super(var1, var2, var3);
   }

   @Override
   public void universalgrabber$accept(GrabberEntity.PistonCargo var1) {
      this.universalgrabber$cargo = var1;
   }

   @Inject(
      method = {"tick"},
      at = {@At("RETURN")}
   )
   private static void universalgrabber$advance(Level var0, BlockPos var1, BlockState var2, PistonMovingBlockEntity var3, CallbackInfo var4) {
      ((PistonMovingBlockEntityMixin)var3).universalgrabber$update();
   }

   @Inject(
      method = {"finalTick"},
      at = {@At("RETURN")}
   )
   private void universalgrabber$finish(CallbackInfo var1) {
      this.universalgrabber$update();
   }

   @Unique
   private void universalgrabber$update() {
      if (this.universalgrabber$cargo != null && this.level instanceof ServerLevel var1) {
         PistonMovingBlockEntity var7 = (PistonMovingBlockEntity)this;
         Direction var3 = var7.getMovementDirection();
         float var4 = this.isRemoved() ? 1.0F : var7.getProgress(1.0F);
         this.universalgrabber$cargo
            .move(var1, new Vec3((double)((float)var3.getStepX() * var4), (double)((float)var3.getStepY() * var4), (double)((float)var3.getStepZ() * var4)));
         if (this.isRemoved()) {
            if (!(this.level.getBlockEntity(this.worldPosition) instanceof GrabberEntity var5) || !var5.acceptPistonCargo(this.universalgrabber$cargo)) {
               this.universalgrabber$cargo.release();
            }

            this.universalgrabber$cargo = null;
         }
      }
   }

   public void setRemoved() {
      super.setRemoved();
      if (this.universalgrabber$cargo != null && this.level instanceof ServerLevel var1) {
         var1.getServer().tell(new TickTask(var1.getServer().getTickCount(), () -> {
            if (this.universalgrabber$cargo != null) {
               this.universalgrabber$cargo.release();
               this.universalgrabber$cargo = null;
            }
         }));
      }
   }
}
