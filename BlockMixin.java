package pl.simplecheat.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.simplecheat.Modules;

/**
 * X-Ray: gdy modul jest wlaczony, rysujemy sciany tylko blokow z listy rud.
 * Sygnatura shouldDrawSide dotyczy 1.21.4 - w innych wersjach moze wymagac poprawki.
 */
@Mixin(Block.class)
public abstract class BlockMixin {

	@Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true, require = 0)
	private static void simplecheat$xray(BlockState state, BlockState otherState, Direction side,
										 CallbackInfoReturnable<Boolean> cir) {
		if (Modules.XRAY.isEnabled()) {
			cir.setReturnValue(Modules.Xray.BLOCKS.contains(state.getBlock()));
		}
	}
}
