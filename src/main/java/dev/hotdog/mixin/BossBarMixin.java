package dev.hotdog.mixin;

import dev.hotdog.HotdogClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Watches the Watcher's boss bar for the run log. It changes nothing on screen. */
@Mixin(value = BossHealthOverlay.class, priority = 400)
public abstract class BossBarMixin {
    @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V", at = @At("HEAD"))
    private void hotdog$bar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event, CallbackInfo ci) {
        if (event instanceof LerpingBossEvent && event.getName().getString().contains("The Watcher")) {
            HotdogClient.onWatcherBar(((LerpingBossEventAccessor) event).hotdog$target());
        }
    }
}
