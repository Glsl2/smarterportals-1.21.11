package com.sciencegeek1100.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalForcer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = PortalForcer.class, priority = 1500)
public class PortalForcerMixin {

    @Shadow @Final private ServerLevel level;

    private int getDynamicSearchRadius() {
        ServerLevel overworld = this.level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return 128;

        double currentSize = Math.max(1.0, this.level.getWorldBorder().getSize());
        double overworldSize = Math.max(1.0, overworld.getWorldBorder().getSize());

        double calculatedRadius = 128.0 * (currentSize / overworldSize);

        return (int) Math.max(16, Math.min(256, Math.round(calculatedRadius)));
    }

    @ModifyConstant(
            method = "findClosestPortalPosition",
            constant = @Constant(intValue = 16),
            require = 0
    )
    private int dynamicNetherRadius(int originalRadius) {
        return getDynamicSearchRadius();
    }

    @ModifyConstant(
            method = "findClosestPortalPosition",
            constant = @Constant(intValue = 128),
            require = 0
    )
    private int dynamicOverworldRadius(int originalRadius) {
        return getDynamicSearchRadius();
    }
}