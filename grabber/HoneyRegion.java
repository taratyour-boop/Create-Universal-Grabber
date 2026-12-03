package grabber;

import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

final class HoneyRegion {
   static Entity create(ServerLevel var0, AABB var1) {
      return new HoneyGlueEntity(var0, var1);
   }
}
