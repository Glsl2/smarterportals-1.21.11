package com.sciencegeek1100.mixin;

import com.sciencegeek1100.SmarterNetherPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockFixMixin {

	@Shadow
	protected abstract TeleportTransition getExitPortal(ServerLevel level, Entity entity, BlockPos pos,
			BlockPos scaledPos, boolean isNether, WorldBorder border);

	@Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
	private void customPortalScalingAndTranslation(ServerLevel level, Entity entity, BlockPos pos,
			CallbackInfoReturnable<TeleportTransition> cir) {

		// Find destination level (ServerWorld -> ServerLevel)
		ResourceKey<Level> destKey = level.dimension() == Level.NETHER ? Level.OVERWORLD : Level.NETHER;
		ServerLevel destLevel = level.getServer().getLevel(destKey);

		if (destLevel == null)
			return;

		ResourceKey<Level> currentKey = level.dimension();

		// Only override if strictly between Overworld and Nether, no End, maybe add custom dimensions later
		if ((currentKey == Level.OVERWORLD && destKey == Level.NETHER) ||
				(currentKey == Level.NETHER && destKey == Level.OVERWORLD)) {

			WorldBorder curBorder = level.getWorldBorder();
			WorldBorder destBorder = destLevel.getWorldBorder();

			// Get world border centers
			double curCX = curBorder.getCenterX();
			double curCZ = curBorder.getCenterZ();

			double destCX = destBorder.getCenterX();
			double destCZ = destBorder.getCenterZ();

			// Dynamically calculate the scale factor
			double curSize = Math.max(1.0, curBorder.getSize());
			double destSize = Math.max(1.0, destBorder.getSize());
			double scale = destSize / curSize;

			// Offset from the current world's center
			double deltaX = entity.getX() - curCX;
			double deltaZ = entity.getZ() - curCZ;

			// Apply scale and translate to the destination center
			double targetX = destCX + (deltaX * scale);
			double targetZ = destCZ + (deltaZ * scale);
			double targetY = entity.getY();

			boolean isDestNether = destKey == Level.NETHER;

			// Convert coords to whole numbers
			BlockPos scaledPos = destBorder.clampToBounds(targetX, targetY, targetZ);

			// Create a portal
			TeleportTransition target = this.getExitPortal(destLevel, entity, pos, scaledPos, isDestNether, destBorder);

			if (SmarterNetherPortals.DEBUG) SmarterNetherPortals.LOGGER.info(String.format(
					"%s -> %s | Border Sizes: %.0f -> %.0f (Scale: %.3f) | Entity Pos: (%.1f, %.1f, %.1f) -> New Portal Pos: (%d, %d, %d)",
					currentKey.identifier().getPath(), destKey.identifier().getPath(),
					curSize, destSize, scale,
					entity.getX(), entity.getY(), entity.getZ(),
					scaledPos.getX(), scaledPos.getY(), scaledPos.getZ()));

			cir.setReturnValue(target);
		}
	}
}