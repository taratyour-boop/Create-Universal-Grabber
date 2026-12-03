package grabber;

import com.simibubi.create.AllCreativeModeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(
   modid = "universalgrabber",
   bus = Bus.MOD
)
public final class GrabberCreativeTabs {
   @SubscribeEvent
   public static void register(RegisterEvent var0) {
      var0.register(
         Registries.CREATIVE_MODE_TAB,
         var0x -> var0x.register(
               ResourceLocation.fromNamespaceAndPath("universalgrabber", "main"),
               CreativeModeTab.builder()
                  .title(Component.translatable("itemGroup.universalgrabber"))
                  .icon(() -> new ItemStack((ItemLike)UniversalGrabber.BLOCK.get()))
                  .displayItems((var0xx, var1) -> var1.accept((ItemLike)UniversalGrabber.BLOCK.get()))
                  .build()
            )
      );
   }

   @SubscribeEvent
   public static void populateCreate(BuildCreativeModeTabContentsEvent var0) {
      if (var0.getTabKey().equals(AllCreativeModeTabs.BASE_CREATIVE_TAB.getKey())) {
         var0.accept((ItemLike)UniversalGrabber.BLOCK.get());
      }
   }
}
