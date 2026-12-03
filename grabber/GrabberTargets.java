package grabber;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

final class GrabberTargets {
   private static final ResourceLocation HONEY_GLUE = ResourceLocation.fromNamespaceAndPath("simulated", "honey_glue");
   private static final ResourceLocation FLUID_TANK = ResourceLocation.fromNamespaceAndPath("create", "fluid_tank");
   private static final Map<ServerLevel, Long> lastReport = new WeakHashMap<>();

   static BlockHitResult find(ServerLevel var0, ClipContext var1) {
      SubLevel var2 = ((ClipContextExtension)var1).sable$getIgnoredSubLevel();
      Vec3 var3 = var1.getFrom();
      Vec3 var4 = var1.getTo();
      Vec3 var5 = var4.subtract(var3).normalize();
      Vec3 var6 = Math.abs(var5.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
      Vec3 var7 = var5.cross(var6).normalize();
      Vec3 var8 = var5.cross(var7);
      Vec3[] var9 = new Vec3[]{Vec3.ZERO, var7.scale(0.3), var7.scale(-0.3), var8.scale(0.3), var8.scale(-0.3)};
      Iterable var10 = Sable.HELPER.getAllIntersecting(var0, new BoundingBox3d(new AABB(var3, var4).inflate(0.4)));
      BlockHitResult var11 = clipLocal(var0, var3, var4);
      BlockHitResult var12 = null;
      double var13 = var11.getType() == Type.BLOCK ? var11.getLocation().distanceTo(var3) + 1.0E-4 : Double.POSITIVE_INFINITY;

      for (SubLevel var16 : var10) {
         if (var16 instanceof ServerSubLevel var17 && var17 != var2 && !var17.isRemoved()) {
            Pose3d var18 = var17.logicalPose();

            for (Vec3 var22 : var9) {
               Vec3 var23 = var3.add(var22);
               Vec3 var24 = var4.add(var22);
               Vec3 var25 = var18.transformPositionInverse(var23);
               BlockHitResult var26 = clipLocal(var0, var25, var18.transformPositionInverse(var24));
               double var27 = var26.getLocation().distanceTo(var25);
               if (var26.getType() == Type.BLOCK
                  && var27 < var13
                  && Sable.HELPER.getContaining(var0, var26.getBlockPos()) == var17
                  && clearPath(var0, var23, var24, var27)) {
                  var12 = var26;
                  var13 = var27;
               }
            }
         }
      }

      if (var12 == null && var11.getType() == Type.BLOCK) {
         return var11;
      } else {
         return var12 != null ? var12 : var11;
      }
   }

   private static boolean clearPath(ServerLevel var0, Vec3 var1, Vec3 var2, double var3) {
      BlockHitResult var5 = clipLocal(var0, var1, var2);
      return var5.getType() != Type.BLOCK || var5.getLocation().distanceTo(var1) + 1.0E-4 >= var3;
   }

   private static BlockHitResult clipLocal(ServerLevel var0, Vec3 var1, Vec3 var2) {
      ClipContext var3 = new ClipContext(var1, var2, Block.COLLIDER, Fluid.NONE, CollisionContext.empty());
      ((ClipContextExtension)var3).sable$setDoNotProject(true);
      return var0.clip(var3);
   }

   private static boolean canMove(ServerLevel var0, BlockPos var1, BlockState var2) {
      return BuiltInRegistries.BLOCK.getKey(var2.getBlock()).equals(FLUID_TANK) && var0.getBlockEntity(var1) instanceof FluidTankBlockEntity
         ? true
         : BlockMovementChecks.isMovementAllowed(var2, var0, var1);
   }

   private static ServerSubLevel rejected(ServerLevel var0, BlockPos var1, String var2) {
      long var3 = var0.getGameTime();
      if (var3 - lastReport.getOrDefault(var0, -100L) >= 40L) {
         lastReport.put(var0, var3);
         LogUtils.getLogger().debug("Universal Grabber assembly refused: {} at {}, {}", new Object[]{var2, var1, var0.getBlockState(var1)});
      }

      return null;
   }

   static ServerSubLevel assembleAdjacentBlock(ServerLevel var0, BlockHitResult var1, Vec3 var2) {
      BlockPos var3 = var1.getBlockPos();
      BlockState var4 = var0.getBlockState(var3);
      if (!(var1.getLocation().distanceTo(var2) > 1.0)
         && !var4.is((net.minecraft.world.level.block.Block)UniversalGrabber.BLOCK.get())
         && canMove(var0, var3, var4)
         && !(var4.getDestroySpeed(var0, var3) < 0.0F)
         && var4.getFluidState().isEmpty()
         && Sable.HELPER.getContaining(var0, var3) == null) {
         LinkedHashSet var5 = new LinkedHashSet();
         ArrayDeque var6 = new ArrayDeque();
         HashSet var7 = new HashSet();
         LinkedHashMap var8 = new LinkedHashMap();
         var5.add(var3);
         var6.add(var3);

         while (!var6.isEmpty()) {
            BlockPos var9 = (BlockPos)var6.removeFirst();
            List var10 = var0.getEntitiesOfClass(
               Entity.class,
               new AABB(var9),
               var1x -> BuiltInRegistries.ENTITY_TYPE.getKey(var1x.getType()).equals(HONEY_GLUE) && var1x.getBoundingBox().contains(Vec3.atCenterOf(var9))
            );

            for (Entity var12 : var10) {
               var8.putIfAbsent(var12, var12.getBoundingBox());
            }

            for (SuperGlueEntity var29 : var0.getEntitiesOfClass(SuperGlueEntity.class, new AABB(var9), var1x -> var1x.contains(var9))) {
               var8.putIfAbsent(var29, var29.getBoundingBox());
            }

            FluidTankBlockEntity var25 = var0.getBlockEntity(var9) instanceof FluidTankBlockEntity var30 ? var30 : null;

            for (Direction var15 : Direction.values()) {
               BlockPos var16 = var9.relative(var15);
               if (!var5.contains(var16) && var0.hasChunkAt(var16)) {
                  label152:
                  if (!SuperGlueEntity.isGlued(var0, var9, var15, var7)) {
                     if (var25 != null) {
                        BlockEntity var18 = var0.getBlockEntity(var16);
                        if (var18 instanceof FluidTankBlockEntity) {
                           FluidTankBlockEntity var17 = (FluidTankBlockEntity)var18;
                           if (var25.getController().equals(var17.getController())) {
                              break label152;
                           }
                        }
                     }

                     if (var10.stream().noneMatch(var1x -> var1x.getBoundingBox().contains(Vec3.atCenterOf(var16)))) {
                        continue;
                     }
                  }

                  BlockState var41 = var0.getBlockState(var16);
                  if (!var41.isAir()) {
                     if (var5.size() >= 4000
                        || var41.is((net.minecraft.world.level.block.Block)UniversalGrabber.BLOCK.get())
                        || !canMove(var0, var16, var41)
                        || var41.getDestroySpeed(var0, var16) < 0.0F
                        || !var41.getFluidState().isEmpty()
                        || Sable.HELPER.getContaining(var0, var16) != null) {
                        return rejected(var0, var16, "glued block or size limit");
                     }

                     var5.add(var16);
                     var6.addLast(var16);
                  }
               }
            }
         }

         for (AABB var21 : var8.values()) {
            BlockPos var26 = BlockPos.containing(var21.minX, var21.minY, var21.minZ);
            BlockPos var32 = BlockPos.containing(Math.nextDown(var21.maxX), Math.nextDown(var21.maxY), Math.nextDown(var21.maxZ));

            for (BlockPos var37 : BlockPos.betweenClosed(var26, var32)) {
               if (var21.contains(var37.getCenter()) && (!var0.hasChunkAt(var37) || !var5.contains(var37) && !var0.getBlockState(var37).isAir())) {
                  return rejected(var0, var37, "shared glue region");
               }
            }
         }

         TankTransfer var20 = new TankTransfer();

         for (BlockPos var27 : var5) {
            var20.capture(var0, var27);
         }

         ServerSubLevel var23 = SubLevelAssemblyHelper.assembleBlocks(var0, var3, var5, BoundingBox3i.from(var5));
         if (var23 == null) {
            return null;
         } else {
            BlockPos var28 = var23.getPlot().getCenterBlock().subtract(var3);
            var20.restore(var0, var28);

            for (Entry var36 : var8.entrySet()) {
               Entity var38 = (Entity)var36.getKey();
               AABB var39 = (AABB)var36.getValue();
               if (!var38.isRemoved() && var38.getBoundingBox().equals(var39)) {
                  AABB var40 = var39.move((double)var28.getX(), (double)var28.getY(), (double)var28.getZ());
                  boolean var42 = !var0.getEntitiesOfClass(
                        var38.getClass(), var40, var2x -> var2x.getType() == var38.getType() && var2x.getBoundingBox().equals(var40)
                     )
                     .isEmpty();
                  if (var42
                     || var0.addFreshEntity((Entity)(var38 instanceof SuperGlueEntity ? new SuperGlueEntity(var0, var40) : HoneyRegion.create(var0, var40)))) {
                     var38.discard();
                  }
               }
            }

            return var23;
         }
      } else {
         return rejected(var0, var3, "contact or initial block");
      }
   }
}
