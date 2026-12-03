package grabber;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import java.util.LinkedHashMap;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;

final class TankTransfer {
   private final LinkedHashMap<BlockPos, CompoundTag> entries = new LinkedHashMap<>();

   void capture(ServerLevel var1, BlockPos var2) {
      if (var1.getBlockEntity(var2) instanceof FluidTankBlockEntity var3) {
         this.entries.put(var2.immutable(), var3.saveWithoutMetadata(var1.registryAccess()));
      }
   }

   void restore(ServerLevel var1, BlockPos var2) {
      for (Entry var4 : this.entries.entrySet()) {
         BlockPos var5 = ((BlockPos)var4.getKey()).offset(var2);
         if (var1.getBlockEntity(var5) instanceof FluidTankBlockEntity var6) {
            CompoundTag var8 = (CompoundTag)var4.getValue();
            NbtUtils.readBlockPos(var8, "Controller").ifPresent(var2x -> var8.put("Controller", NbtUtils.writeBlockPos(var2x.offset(var2))));
            var8.put("LastKnownPos", NbtUtils.writeBlockPos(var5));
            var6.loadWithComponents(var8, var1.registryAccess());
            var6.setChanged();
            var6.sendDataImmediately();
         }
      }
   }
}
