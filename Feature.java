package pl.simplecheat;

import net.minecraft.client.MinecraftClient;

/** Pojedynczy modul (funkcja), ktory mozna wlaczyc/wylaczyc z menu. */
public abstract class Feature {

	public enum Category {
		COMBAT("Combat", "Fighting helpers", "FEATURES"),
		MOVEMENT("Movement", "Move faster and further", "FEATURES"),
		PLAYER("Player", "Quality of life", "FEATURES"),
		VISUALS("Visuals", "See more of the world", "FEATURES"),
		CONFIG("Config", "Save and load your setup", "OTHER"),
		HUD("HUD", "Overlay on your screen", "OTHER");

		public final String label;
		public final String description;
		public final String section;

		Category(String label, String description, String section) {
			this.label = label;
			this.description = description;
			this.section = section;
		}

		/** Czy moduly z tej kategorii pokazuja sie na liscie aktywnych modulow w HUD. */
		public boolean listed() {
			return section.equals("FEATURES");
		}
	}

	public final String name;
	public final String description;
	public final Category category;

	/** 0..1, plynnie rosnie po wlaczeniu (uzywane przez HUD i menu). */
	public float anim = 0f;
	/** 0..1, podswietlenie po najechaniu myszka w menu. */
	public float hover = 0f;

	private boolean enabled = false;

	protected Feature(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void setEnabled(boolean value) {
		if (value == enabled) {
			return;
		}
		enabled = value;
		if (value) {
			onEnable();
		} else {
			onDisable();
		}
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Wywolywane co tick, tylko gdy modul jest wlaczony i gracz jest w swiecie. */
	public void onTick(MinecraftClient mc) {
	}
}
