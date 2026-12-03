package grabber;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface GrabberWrench extends IWrenchable {
   default InteractionResult onWrenched(BlockState var1, UseOnContext var2) {
      Level var3 = var2.getLevel();
      if (var3.getBlockEntity(var2.getClickedPos()) instanceof GrabberEntity var4) {
         if (!var3.isClientSide) {
            boolean var6 = var4.toggleReleaseMode();
            if (var2.getPlayer() != null) {
               var2.getPlayer().displayClientMessage(Component.translatable(var6 ? "universalgrabber.mode.physics" : "universalgrabber.mode.blocks"), true);
            }

            IWrenchable.playRotateSound(var3, var2.getClickedPos());
         }

         return InteractionResult.sidedSuccess(var3.isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }
}
