package grabber;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.pulley.PulleyContraption;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

final class PulleyGrabberMovement implements MovementBehaviour {
   static final String CARGO = "UniversalGrabberCargo";

   static void saveCargo(CompoundTag var0, ServerSubLevel var1, Vec3 var2, Vec3 var3) {
      CompoundTag var4 = new CompoundTag();
      var4.putUUID("Target", var1.getUniqueId());
      putPoint(var4, "Anchor", var2);
      putPoint(var4, "Offset", var3);
      var0.put("UniversalGrabberCargo", var4);
   }

   public void tick(MovementContext var1) {
      if (var1.world instanceof ServerLevel var2
         && var1.contraption instanceof PulleyContraption
         && (Boolean)var1.state.getValue(GrabberBlock.POWERED)
         && var1.position != null
         && var1.blockEntityData != null
         && var1.blockEntityData.contains("UniversalGrabberCargo")) {
         ServerSubLevelContainer var12 = SubLevelContainer.getContainer(var2);
         CompoundTag var4 = var1.blockEntityData.getCompound("UniversalGrabberCargo");
         if (var4.hasUUID("Target") && var12.getSubLevel(var4.getUUID("Target")) instanceof ServerSubLevel var5 && !var5.isRemoved()) {
            Vec3 var13 = var1.position;
            if (Sable.HELPER.getContaining(var2, var13) instanceof ServerSubLevel var7) {
               var13 = var7.logicalPose().transformPosition(var13);
            }

            Vec3 var14 = var13.add(point(var4, "Offset"));
            PhysicsPipeline var15 = var12.physicsSystem().getPipeline();

            try {
               if (var1.temporaryData instanceof PulleyGrabberMovement.Cargo var9 && var9.joint.isValid()) {
                  if (!var14.equals(var9.lastPoint)) {
                     var9.joint.setFrame1(vector(var14), var9.orientation);
                     var9.lastPoint = var14;
                     var15.wakeUp(var5);
                  }

                  return;
               }

               Quaterniond var16 = new Quaterniond(var5.logicalPose().orientation());
               GenericConstraintHandle var17 = (GenericConstraintHandle)var15.addConstraint(
                  null,
                  var5,
                  new GenericConstraintConfiguration(
                     vector(var14), vector(point(var4, "Anchor")), var16, new Quaterniond(), EnumSet.allOf(ConstraintJointAxis.class)
                  )
               );
               if (var17 != null && var17.isValid()) {
                  var1.temporaryData = new PulleyGrabberMovement.Cargo(var17, var16, var14);
                  var15.wakeUp(var5);
                  LogUtils.getLogger().debug("Universal Grabber pulley attached cargo {}", var5.getUniqueId());
               }
            } catch (RuntimeException var11) {
               this.stopMoving(var1);
               var1.blockEntityData.remove("UniversalGrabberCargo");
               LogUtils.getLogger().warn("Universal Grabber could not carry pulley cargo", var11);
            }

            return;
         }

         return;
      }
   }

   public void stopMoving(MovementContext var1) {
      if (var1.temporaryData instanceof PulleyGrabberMovement.Cargo var2) {
         if (var2.joint.isValid()) {
            var2.joint.remove();
         }

         var1.temporaryData = null;
      }
   }

   private static void putPoint(CompoundTag var0, String var1, Vec3 var2) {
      var0.putDouble(var1 + "X", var2.x);
      var0.putDouble(var1 + "Y", var2.y);
      var0.putDouble(var1 + "Z", var2.z);
   }

   private static Vec3 point(CompoundTag var0, String var1) {
      return new Vec3(var0.getDouble(var1 + "X"), var0.getDouble(var1 + "Y"), var0.getDouble(var1 + "Z"));
   }

   private static Vector3d vector(Vec3 var0) {
      return new Vector3d(var0.x, var0.y, var0.z);
   }

   private static final class Cargo {
      private final GenericConstraintHandle joint;
      private final Quaterniond orientation;
      private Vec3 lastPoint;

      private Cargo(GenericConstraintHandle var1, Quaterniond var2, Vec3 var3) {
         this.joint = var1;
         this.orientation = var2;
         this.lastPoint = var3;
      }
   }
}
