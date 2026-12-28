package me.maartin0.CarpetSurvivalBots.mixin;

import carpet.patches.NetHandlerPlayServerFake;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetHandlerPlayServerFake.class)
abstract class FakePlayerJoinMixin {
    @Inject(method = "disconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void ignoreKickWhileJoining(DisconnectionDetails details, CallbackInfo ci) {
        if (((ServerGamePacketListenerImpl) (Object) this).player.tickCount == 0) ci.cancel();
    }
}
