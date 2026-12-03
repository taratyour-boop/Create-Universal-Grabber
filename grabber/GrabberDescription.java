package grabber;

import com.simibubi.create.foundation.item.ItemDescription.Modifier;
import net.createmod.catnip.lang.FontHelper.Palette;
import net.minecraft.world.item.BlockItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(
   modid = "universalgrabber",
   value = {Dist.CLIENT}
)
public final class GrabberDescription {
   private static Modifier description;

   @SubscribeEvent
   public static void describe(ItemTooltipEvent var0) {
      if (var0.getItemStack().getItem() instanceof BlockItem var1 && var1.getBlock() instanceof GrabberBlock) {
         if (description == null) {
            description = new Modifier(var1, Palette.STANDARD_CREATE);
         }

         description.modify(var0);
         return;
      }
   }
}
