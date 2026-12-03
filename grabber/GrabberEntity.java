package grabber;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public final class GrabberEntity extends BlockEntity implements BlockEntitySubLevelActor {
   private FixedConstraintHandle joint;
   private ServerSubLevel mount;
   private ServerSubLevel target;
   private Vec3 targetAnchor;
   private UUID animal;
   private Vec3 animalAnchor;
   private int attempts;
   private int cooldown;
   private long lastTick = Long.MIN_VALUE;
   private long nextMotionReport;
   private Vec3 mountAnchor;
   private CompoundTag pendingCargo;
   private int restoreTicks;
   private boolean lastRedstoneSignal;
   private boolean keepPhysical;

   boolean toggleReleaseMode() {
      this.keepPhysical = !this.keepPhysical;
      this.setChanged();
      return this.keepPhysical;
   }

   public GrabberEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)UniversalGrabber.TYPE.get(), var1, var2);
   }

   public void tick() {
      if (this.level instanceof ServerLevel var1) {
         this.tick(var1, (ServerSubLevel)Sable.HELPER.getContaining(var1, this.worldPosition));
      }
   }

   private void tick(ServerLevel var1, ServerSubLevel var2) {
      long var3 = var1.getGameTime();
      if (this.lastTick != var3) {
         this.lastTick = var3;
         boolean var5 = var1.hasNeighborSignal(this.worldPosition);
         BlockState var6 = this.getBlockState();
         boolean var7 = (Boolean)var6.getValue(GrabberBlock.POWERED);
         if (var5 != this.lastRedstoneSignal) {
            this.lastRedstoneSignal = var5;
            this.setChanged();
            if (var5) {
               var7 = !var7;
               var6 = (BlockState)var6.setValue(GrabberBlock.POWERED, var7);
               var1.setBlock(this.worldPosition, var6, 3);
               LogUtils.getLogger().debug("Universal Grabber toggled at {}: active={}", this.worldPosition, var7);
            }
         }

         if (!var7) {
            ServerSubLevel var18 = this.target;
            if (var18 == null && this.pendingCargo != null) {
               ServerSubLevelContainer var20 = SubLevelContainer.getContainer(var1);
               if (var20 != null && var20.getSubLevel(this.pendingCargo.getUUID("Target")) instanceof ServerSubLevel var22) {
                  var18 = var22;
               }
            }

            this.pendingCargo = null;
            this.releaseWithReason("switched off by redstone pulse");
            if (!this.keepPhysical && var18 != null) {
               CargoPlacement.place(var1, var18);
            }
         } else {
            if (this.pendingCargo != null) {
               ServerSubLevelContainer var8 = SubLevelContainer.getContainer(var1);
               if (var8 != null && var8.getSubLevel(this.pendingCargo.getUUID("Target")) instanceof ServerSubLevel var9 && var9 != var2 && !var9.isRemoved()) {
                  this.target = var9;
                  this.mount = var2;
                  this.targetAnchor = new Vec3(
                     this.pendingCargo.getDouble("AnchorX"), this.pendingCargo.getDouble("AnchorY"), this.pendingCargo.getDouble("AnchorZ")
                  );
                  this.pendingCargo = null;
               } else {
                  if (++this.restoreTicks < 100) {
                     return;
                  }

                  this.pendingCargo = null;
               }
            }

            if ((this.target != null || this.animal != null) && var2 != this.mount) {
               this.releaseWithReason("grabber changed physical body");
            }

            if (this.target != null) {
               if (!this.target.isRemoved() && (this.joint == null || this.joint.isValid())) {
                  if (this.joint == null) {
                     this.attach(var1);
                     return;
                  } else {
                     this.reportJointMotion(var3);
                     return;
                  }
               }

               this.releaseWithReason(this.target.isRemoved() ? "target removed" : "Sable invalidated the joint");
            }

            if (this.animal == null || !this.carryAnimal(var1)) {
               if (this.cooldown > 0) {
                  this.cooldown--;
               } else {
                  this.cooldown = 3;
                  Direction var17 = (Direction)var6.getValue(GrabberBlock.FACING);
                  Vec3 var19 = new Vec3((double)var17.getStepX(), (double)var17.getStepY(), (double)var17.getStepZ());
                  Vec3 var21 = Vec3.atCenterOf(this.worldPosition);
                  Vec3 var11 = toWorld(var2, var21.add(var19.scale(0.501)));
                  Vec3 var12 = toWorld(var2, var21.add(var19.scale(2.51)));
                  ClipContext var13 = new ClipContext(var11, var12, Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
                  ((ClipContextExtension)var13).sable$setIgnoredSubLevel(var2);
                  BlockHitResult var14 = GrabberTargets.find(var1, var13);
                  if (var14.getType() == Type.BLOCK) {
                     ServerSubLevel var15 = (ServerSubLevel)Sable.HELPER.getContaining(var1, var14.getBlockPos());
                     Vec3 var16 = var14.getLocation();
                     if (var15 == null) {
                        var15 = GrabberTargets.assembleAdjacentBlock(var1, var14, var11);
                        if (var15 != null) {
                           CargoPlacement.mark(var15);
                           var16 = var15.logicalPose().transformPositionInverse(var14.getLocation());
                        }
                     }

                     if (var15 != null && var15 != var2 && !var15.isRemoved()) {
                        this.mount = var2;
                        this.target = var15;
                        this.targetAnchor = var16;
                        this.attach(var1);
                     }
                  } else {
                     this.findAnimal(var1, var2, var11, var12);
                  }
               }
            }
         }
      }
   }

   private void attach(ServerLevel var1) {
      try {
         PhysicsPipeline var2 = SubLevelContainer.getContainer(var1).physicsSystem().getPipeline();
         Direction var3 = (Direction)this.getBlockState().getValue(GrabberBlock.FACING);
         Vec3 var4 = Vec3.atCenterOf(this.worldPosition).add((double)var3.getStepX() * 0.5, (double)var3.getStepY() * 0.5, (double)var3.getStepZ() * 0.5);
         Vec3 var5 = toWorld(this.mount, var4);
         Quaterniond var6 = this.mount == null ? new Quaterniond() : new Quaterniond(this.mount.logicalPose().orientation()).invert();
         var6.mul(this.target.logicalPose().orientation());
         FixedConstraintHandle var7 = (FixedConstraintHandle)var2.addConstraint(
            this.mount, this.target, new FixedConstraintConfiguration(vector(var4), vector(this.targetAnchor), var6)
         );
         if (var7 != null && var7.isValid()) {
            this.joint = var7;
            this.mountAnchor = var4;
            this.nextMotionReport = var1.getGameTime() + 20L;
            if (this.mount != null) {
               var7.setContactsEnabled(false);
               var2.wakeUp(this.mount);
            }

            var2.wakeUp(this.target);
            LogUtils.getLogger()
               .debug(
                  "Universal Grabber attached at {} (mount={}, target={}, anchorY={})",
                  new Object[]{this.worldPosition, this.mount == null ? "static world" : this.mount, this.target, var5.y}
               );
            return;
         }
      } catch (RuntimeException var8) {
         if (this.attempts == 0) {
            LogUtils.getLogger().warn("Universal Grabber could not attach at {}", this.worldPosition, var8);
         }
      }

      if (++this.attempts >= 5) {
         this.detach();
      }
   }

   private void reportJointMotion(long var1) {
      if (this.mount != null && var1 >= this.nextMotionReport) {
         this.nextMotionReport = var1 + 20L;
         Vec3 var3 = toWorld(this.mount, this.mountAnchor);
         Vec3 var4 = toWorld(this.target, this.targetAnchor);
         LogUtils.getLogger()
            .debug("Universal Grabber joint at {}: mountY={}, loadY={}, anchorGap={}", new Object[]{this.worldPosition, var3.y, var4.y, var3.distanceTo(var4)});
      }
   }

   private void releaseWithReason(String var1) {
      if (this.joint != null) {
         LogUtils.getLogger().debug("Universal Grabber released at {}: {}", this.worldPosition, var1);
      }

      this.detach();
   }

   private void findAnimal(ServerLevel var1, ServerSubLevel var2, Vec3 var3, Vec3 var4) {
      double var5 = var3.distanceToSqr(var4);

      for (Animal var8 : var1.getEntitiesOfClass(Animal.class, new AABB(var3, var4).inflate(0.5), GrabberEntity::canCarry)) {
         Optional var9 = var8.getBoundingBox().clip(var3, var4);
         if (var9.isPresent() && ((Vec3)var9.get()).distanceToSqr(var3) < var5) {
            var5 = ((Vec3)var9.get()).distanceToSqr(var3);
            this.animal = var8.getUUID();
            this.mount = var2;
            this.animalAnchor = var2 == null ? var8.position() : var2.logicalPose().transformPositionInverse(var8.position());
         }
      }
   }

   private boolean carryAnimal(ServerLevel var1) {
      if (var1.getEntity(this.animal) instanceof Animal var2 && canCarry(var2)) {
         Vec3 var4 = toWorld(this.mount, this.animalAnchor);
         if (var2.position().distanceToSqr(var4) < 16.0) {
            var2.teleportTo(var4.x, var4.y, var4.z);
            var2.setDeltaMovement(Vec3.ZERO);
            var2.fallDistance = 0.0F;
            return true;
         }
      }

      this.detach();
      return false;
   }

   private static boolean canCarry(Animal var0) {
      return var0.isAlive() && !var0.isPassenger() && !var0.isVehicle();
   }

   private static Vec3 toWorld(ServerSubLevel var0, Vec3 var1) {
      return var0 == null ? var1 : var0.logicalPose().transformPosition(var1);
   }

   private static Vector3d vector(Vec3 var0) {
      return new Vector3d(var0.x, var0.y, var0.z);
   }

   public void sable$tick(ServerSubLevel var1) {
      if (this.level instanceof ServerLevel var2) {
         this.tick(var2, var1);
      }
   }

   public Iterable<SubLevel> sable$getConnectionDependencies() {
      return this.target != null && this.joint != null && this.joint.isValid() ? List.of(this.target) : List.of();
   }

   protected void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      var1.putBoolean("KeepPhysical", this.keepPhysical);
      var1.putBoolean("LastRedstoneSignal", this.lastRedstoneSignal);
      if (this.pendingCargo != null) {
         var1.put("UniversalGrabberCargo", this.pendingCargo.copy());
      }

      if (this.target != null && this.joint != null && this.joint.isValid() && !this.target.isRemoved()) {
         Vec3 var3 = toWorld(this.mount, Vec3.atCenterOf(this.worldPosition));
         Vec3 var4 = toWorld(this.mount, this.mountAnchor).subtract(var3);
         PulleyGrabberMovement.saveCargo(var1, this.target, this.targetAnchor, var4);
      }
   }

   protected void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      this.keepPhysical = var1.getBoolean("KeepPhysical");
      this.lastRedstoneSignal = var1.getBoolean("LastRedstoneSignal");
      CompoundTag var3 = var1.getCompound("UniversalGrabberCargo");
      this.pendingCargo = var3.hasUUID("Target") ? var3.copy() : null;
      this.restoreTicks = 0;
   }

   public GrabberEntity.PistonCargo takePistonCargo() {
      if (this.joint != null && this.joint.isValid() && this.target != null && !this.target.isRemoved()) {
         GrabberEntity.PistonCargo var1 = new GrabberEntity.PistonCargo(
            this.mount, this.target, this.mountAnchor, this.targetAnchor, this.joint, this.keepPhysical
         );
         this.joint = null;
         this.detach();
         return var1;
      } else {
         return null;
      }
   }

   public boolean acceptPistonCargo(GrabberEntity.PistonCargo var1) {
      if (this.level instanceof ServerLevel var2
         && !var1.target.isRemoved()
         && var1.joint.isValid()
         && Sable.HELPER.getContaining(var2, this.worldPosition) == var1.mount) {
         this.detach();
         this.mount = var1.mount;
         this.target = var1.target;
         this.mountAnchor = var1.currentAnchor();
         this.targetAnchor = var1.targetAnchor;
         this.keepPhysical = var1.keepPhysical;
         this.joint = var1.joint;
         this.lastRedstoneSignal = var2.hasNeighborSignal(this.worldPosition);
         this.setChanged();
         this.nextMotionReport = var2.getGameTime() + 20L;
         LogUtils.getLogger().debug("Universal Grabber retained piston cargo at {}", this.worldPosition);
         return true;
      }

      return false;
   }

   public void release() {
      this.detach();
   }

   public void detach() {
      if (this.joint != null && this.joint.isValid()) {
         this.joint.remove();
      }

      this.joint = null;
      this.mount = null;
      this.target = null;
      this.targetAnchor = null;
      this.mountAnchor = null;
      this.animal = null;
      this.animalAnchor = null;
      this.attempts = 0;
      this.cooldown = 0;
   }

   public void setRemoved() {
      this.releaseWithReason("grabber block entity removed");
      super.setRemoved();
   }

   public static final class PistonCargo {
      private final ServerSubLevel mount;
      private final ServerSubLevel target;
      private final Vec3 mountAnchor;
      private final Vec3 targetAnchor;
      private final boolean keepPhysical;
      private final Quaterniond relative;
      private FixedConstraintHandle joint;
      private Vec3 displacement = Vec3.ZERO;

      private PistonCargo(ServerSubLevel var1, ServerSubLevel var2, Vec3 var3, Vec3 var4, FixedConstraintHandle var5, boolean var6) {
         this.keepPhysical = var6;
         this.mount = var1;
         this.target = var2;
         this.mountAnchor = var3;
         this.targetAnchor = var4;
         this.joint = var5;
         this.relative = var1 == null ? new Quaterniond() : new Quaterniond(var1.logicalPose().orientation()).invert();
         this.relative.mul(var2.logicalPose().orientation());
      }

      public void move(ServerLevel var1, Vec3 var2) {
         if (!this.displacement.equals(var2) && !this.target.isRemoved() && this.joint.isValid()) {
            try {
               PhysicsPipeline var3 = SubLevelContainer.getContainer(var1).physicsSystem().getPipeline();
               FixedConstraintHandle var4 = (FixedConstraintHandle)var3.addConstraint(
                  this.mount,
                  this.target,
                  new FixedConstraintConfiguration(GrabberEntity.vector(this.mountAnchor.add(var2)), GrabberEntity.vector(this.targetAnchor), this.relative)
               );
               if (var4 != null && var4.isValid()) {
                  this.joint.remove();
                  this.joint = var4;
                  this.displacement = var2;
                  if (this.mount != null) {
                     this.joint.setContactsEnabled(false);
                     var3.wakeUp(this.mount);
                  }

                  var3.wakeUp(this.target);
               }
            } catch (RuntimeException var5) {
               LogUtils.getLogger().warn("Universal Grabber could not move piston cargo", var5);
               this.release();
            }
         }
      }

      private Vec3 currentAnchor() {
         return this.mountAnchor.add(this.displacement);
      }

      public void release() {
         if (this.joint.isValid()) {
            this.joint.remove();
         }
      }
   }
}
