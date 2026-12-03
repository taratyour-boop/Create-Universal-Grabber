package grabber;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import net.minecraft.world.level.block.state.BlockState;

final class GrabberCreateIntegration {
   static void register() {
      MovementBehaviour.REGISTRY.registerProvider(var0 -> var0 instanceof GrabberBlock ? new PulleyGrabberMovement() : null);
      BlockMovementChecks.registerAttachedCheck((var0, var1, var2, var3) -> {
         if (!(var0.getBlock() instanceof GrabberBlock)) {
            return CheckResult.PASS;
         } else if ((Boolean)var0.getValue(GrabberBlock.POWERED) && var3 == var0.getValue(GrabberBlock.FACING)) {
            BlockState var4 = var1.getBlockState(var2.relative(var3));
            return CheckResult.of(!var4.isAir() && !BlockMovementChecks.isNotSupportive(var4, var3.getOpposite()));
         } else {
            return CheckResult.FAIL;
         }
      });
      BlockMovementChecks.registerNotSupportiveCheck(
         (var0, var1) -> var0.getBlock() instanceof GrabberBlock && !var0.getValue(GrabberBlock.POWERED) && var1 == var0.getValue(GrabberBlock.FACING)
               ? CheckResult.SUCCESS
               : CheckResult.PASS
      );
   }
}
