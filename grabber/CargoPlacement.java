package grabber;

import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.simulated_team.simulated.util.SimAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Quaterniond;

final class CargoPlacement {
   private static final String MARKER = "UniversalGrabberAssembled";

   static void mark(ServerSubLevel var0) {
      CompoundTag var1 = var0.getUserDataTag();
      if (var1 == null) {
         var1 = new CompoundTag();
      }

      var1.putBoolean("UniversalGrabberAssembled", true);
      var0.setUserDataTag(var1);
   }

   static void place(ServerLevel var0, ServerSubLevel var1) {
      if (!var1.isRemoved()
         && var1.getUserDataTag() != null
         && var1.getUserDataTag().getBoolean("UniversalGrabberAssembled")
         && ModList.get().isLoaded("simulated")) {
         Quaterniond var2 = var1.logicalPose().orientation();
         if (!(Math.abs(var2.w()) < 0.999)) {
            BoundingBox3ic var3 = var1.getPlot().getBoundingBox();
            long var4 = (long)(var3.maxX() - var3.minX() + 1) * (long)(var3.maxY() - var3.minY() + 1) * (long)(var3.maxZ() - var3.minZ() + 1);
            if (var4 > 0L && var4 <= 8192L) {
               BlockPos var6 = new BlockPos(var3.minX(), var3.minY(), var3.minZ());
               BlockPos var7 = new BlockPos(var3.maxX(), var3.maxY(), var3.maxZ());
               BlockPos var8 = BlockPos.containing(var1.logicalPose().transformPosition(var6.getCenter()));
               TankTransfer var9 = new TankTransfer();
               int var10 = 0;

               for (BlockPos var12 : BlockPos.betweenClosed(var6, var7)) {
                  if (!var0.hasChunkAt(var12)) {
                     return;
                  }

                  if (!var0.getBlockState(var12).isAir()) {
                     var9.capture(var0, var12);
                     BlockPos var13 = var8.offset(var12.subtract(var6));
                     Vec3 var14 = var1.logicalPose().transformPosition(var12.getCenter());
                     var10++;
                     if (var10 > 4000
                        || !BlockPos.containing(var14).equals(var13)
                        || !var0.hasChunkAt(var13)
                        || !var0.isInWorldBounds(var13)
                        || !var0.getWorldBorder().isWithinBounds(var13)
                        || !var0.getBlockState(var13).isAir()) {
                        return;
                     }
                  }
               }

               if (var10 > 0) {
                  SimAssemblyHelper.disassembleSubLevel(var0, var1, var6, var8, Rotation.NONE, false);
                  var9.restore(var0, var8.subtract(var6));
               }
            }
         }
      }
   }
}
