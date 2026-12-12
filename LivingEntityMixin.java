package pl.simplecheat.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.simplecheat.Modules;

/**
 * NoSwing: pomija animacje machniecia reka tylko dla lokalnego gracza.
 * require = 0 sprawia, ze nietrafiona sygnatura nie wywali gry (modul po prostu nie zadziala).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@Inject(method = "swingHand(Lnet/minecraft/util/Hand;Z)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void simplecheat$noSwing(Hand hand, boolean fromServerPlayer, CallbackInfo ci) {
		if (Modules.NO_SWING.isEnabled() && (Object) this instanceof ClientPlayerEntity) {
			ci.cancel();
		}
	}
}
