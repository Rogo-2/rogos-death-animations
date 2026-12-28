package rogo.deathanimations.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/** Esc in the settings with unsaved changes: Save / Don't save / Go back (so nobody loses their work by accident). */
public class SaveChangesScreen extends Screen {
	private final SettingsScreen settings;

	public SaveChangesScreen(SettingsScreen settings) {
		super(Component.literal("Save your changes?"));
		this.settings = settings;
	}

	@Override
	protected void init() {
		int cx = this.width / 2, y = this.height / 2;
		this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> settings.saveAndClose())
				.bounds(cx - 154, y, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Don't save").withStyle(net.minecraft.ChatFormatting.RED), b -> settings.closeWithoutAsking())
				.bounds(cx - 50, y, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Go back"), b -> this.onClose())
				.bounds(cx + 54, y, 100, 20).build());
	}

	@Override
	public void onClose() {
		Screens.open(settings); // Esc here: back to the settings, nothing lost
	}

	//? if >=26.4 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		draw(new Gfx(graphics));
	}
	*///?}
	//? if >=26.1 <26.4 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		draw(new Gfx(graphics));
	}
	*///?}
	//? if <26.1 {
	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		draw(new Gfx(graphics));
	}
	//?}

	private void draw(Gfx g) {
		int cx = this.width / 2, y = this.height / 2;
		g.centeredText(this.font, this.title, cx, y - 40, 0xFFFFFFFF);
		g.centeredText(this.font, Component.literal("You changed some settings but didn't click Done."), cx, y - 24, 0xFFA0A0A0);
	}
}
