package grabber;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

@Mod("universalgrabber")
public final class UniversalGrabber {
   public static final String ID = "universalgrabber";
   static final Blocks BLOCKS = DeferredRegister.createBlocks("universalgrabber");
   static final Items ITEMS = DeferredRegister.createItems("universalgrabber");
   static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "universalgrabber");
   static final DeferredBlock<GrabberBlock> BLOCK = BLOCKS.register("grabber", () -> new GrabberBlock(Properties.of().strength(3.0F).sound(SoundType.METAL)));
   static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrabberEntity>> TYPE = ENTITIES.register(
      "grabber", () -> Builder.of(GrabberEntity::new, new Block[]{(Block)BLOCK.get()}).build(null)
   );

   public UniversalGrabber(IEventBus var1) {
      BLOCKS.register(var1);
      ITEMS.register(var1);
      ENTITIES.register(var1);
      GrabberCreateIntegration.register();
   }

   static {
      ITEMS.registerSimpleBlockItem("grabber", BLOCK);
   }
}
