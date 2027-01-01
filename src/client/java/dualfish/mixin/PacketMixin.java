package dualfish.mixin;

import dualfish.Tracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class PacketMixin {
    @Inject(method = "setTitleText", at = @At("TAIL"))
    private void df$title(ClientboundSetTitleTextPacket p, CallbackInfo ci) { Tracker.onText(p.text().getString()); }

    @Inject(method = "setSubtitleText", at = @At("TAIL"))
    private void df$sub(ClientboundSetSubtitleTextPacket p, CallbackInfo ci) { Tracker.onText(p.text().getString()); }

    @Inject(method = "setActionBarText", at = @At("TAIL"))
    private void df$bar(ClientboundSetActionBarTextPacket p, CallbackInfo ci) { Tracker.onText(p.text().getString()); }

    @Inject(method = "handleSystemChat", at = @At("TAIL"))
    private void df$chat(ClientboundSystemChatPacket p, CallbackInfo ci) { Tracker.onText(p.content().getString()); }
}
