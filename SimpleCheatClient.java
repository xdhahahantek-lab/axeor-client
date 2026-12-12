package pl.simplecheat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class SimpleCheatClient implements ClientModInitializer {

	private static KeyBinding guiKey;

	@Override
	public void onInitializeClient() {
		guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.simplecheat.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.simplecheat"));

		HudRenderCallback.EVENT.register(Hud::render);
		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

		// przy zamykaniu gry cofamy zmiany w ustawieniach (np. pole widzenia z Zoom)
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			if (Modules.ZOOM.isEnabled()) {
				Modules.ZOOM.setEnabled(false);
			}
		});
	}

	private void onTick(MinecraftClient mc) {
		while (guiKey.wasPressed()) {
			if (mc.currentScreen == null && mc.player != null) {
				mc.setScreen(new ClickGuiScreen());
			}
		}

		if (mc.player == null || mc.world == null) {
			return;
		}
		for (Feature f : Modules.ALL) {
			if (f.isEnabled()) {
				f.onTick(mc);
			}
		}
	}
}
