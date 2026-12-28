package rogo.deathanimations.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import java.util.Locale;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/** "Reset everything": you have to type confirm first, so it can't happen by accident. */
public class ResetScreen extends Screen {
	private final Screen back;
	private final Screen settingsParent;
	private EditBox box;
	private Button reset;

	/** settingsParent: the screen the settings were opened from (a fresh settings screen opens on top of it after the reset). */
	public ResetScreen(Screen back, Screen settingsParent) {
		super(Component.literal("Reset everything"));
		this.back = back;
		this.settingsParent = settingsParent;
	}

	@Override
	protected void init() {
		int cx = this.width / 2, y = this.height / 2 - 10;
		box = this.addRenderableWidget(new EditBox(this.font, cx - 100, y, 200, 20, Component.literal("Type confirm")));
		box.setMaxLength(16);
		box.setHint(Component.literal("Type confirm"));
		box.setResponder(text -> reset.active = confirmed());
		reset = this.addRenderableWidget(Button.builder(Component.literal("Reset everything").withStyle(net.minecraft.ChatFormatting.RED), b -> doReset())
				.bounds(cx - 100, y + 30, 98, 20).build());
		reset.active = false;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose())
				.bounds(cx + 2, y + 30, 98, 20).build());
	}

	private boolean confirmed() {
		return box != null && box.getValue().trim().toLowerCase(Locale.ROOT).equals("confirm");
	}

	private void doReset() {
		if (!confirmed()) return;
		ModConfig.resetAll();
		Screens.open(new SettingsScreen(settingsParent));
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if ((event.key() == 257 || event.key() == 335) && confirmed()) { // Enter
			doReset();
			return true;
		}
		return super.keyPressed(event);
	}
	*///?} else {
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if ((keyCode == 257 || keyCode == 335) && confirmed()) { // Enter
			doReset();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	//?}

	@Override
	public void onClose() {
		Screens.open(back); // Cancel: back to the settings, nothing changed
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
		int cx = this.width / 2, y = this.height / 2 - 10;
		g.centeredText(this.font, this.title, cx, y - 50, 0xFFFFFFFF);
		g.centeredText(this.font, Component.literal("Every setting of the mod goes back to how it was when you installed it."), cx, y - 34, 0xFFA0A0A0);
		g.centeredText(this.font, Component.literal("Type confirm, then press Reset everything."), cx, y - 22, 0xFFA0A0A0);
		g.centeredText(this.font, Component.literal("This can't be undone."), cx, y + 58, 0xFFFF5555);
	}
}
