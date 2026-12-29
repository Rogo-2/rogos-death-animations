package rogo.deathanimations.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Settings with tabs: General, then one tab per target (My kills, Other players, My own death, Mobs).
 * Each target tab has its settings on the left and a big live preview on the right.
 * Choosing a custom sound swaps the settings for a sound list, while the preview stays.
 */
public class SettingsScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFFA0A0A0;
	private static final int DARK_GREY = 0xFF808080;
	/** section names (the same gold as Minecraft's headings) */
	private static final int SECTION = 0xFFFFAA00;
	private static final int ROW = 24;
	private static final int LIST_ROW = 22;
	private static final int TAB_Y = 17;
	private static final int TOP = 43;
	private static final int MARGIN = 10;

	private enum SoundCategory {
		SUGGESTED("Suggested"), EXTRA("Mod sounds"), ALL("Minecraft"), OWN("Custom sounds"), FAVORITES("Favorites");
		final String label;

		SoundCategory(String label) {
			this.label = label;
		}
	}

	private final Screen lastScreen;
	private boolean pendingEnabled;
	private int pendingMasterVolume;
	private ShowIn pendingShowIn;
	private int pendingEffectLimit;
	private boolean pendingHoverBoxes;
	private final Map<Target, ModConfig.TargetSettings> pending = new EnumMap<>(Target.class);
	private final Map<Target, PreviewPanel> previews = new EnumMap<>(Target.class);
	private ModConfig.OwnDeathSettings pendingOwnDeath;
	/** My own death tab, the timeline steps: 0 = effect, 1 = camera, 2 = screen (death screen, screen effects, big text), 3 = respawn */
	private int ownDeathPage = 0;
	private String lastPreset = null;
	private int ownDeathHelpY = -1;
	/** null = General tab */
	private Target tab = null;

	private ColorPickerWidget picker;
	private int soundHintY = -1;
	private int soundHintX = 0;
	private int colourRowY = 0;
	private EditBox hexBox;
	private boolean updatingColor = false;

	// sound list
	private boolean pickingSound = false;
	private int ownListTop = 0;
	private SoundCategory soundCategory = SoundCategory.SUGGESTED;
	private String search = "";
	private int scroll = 0;
	private List<String> shownSounds = new ArrayList<>();
	private final List<Button> soundRows = new ArrayList<>();
	private final List<Button> starButtons = new ArrayList<>();

	public SettingsScreen(Screen lastScreen) {
		super(Component.literal("Rogo's Death Animations"));
		this.lastScreen = lastScreen;
		ModConfig config = ModConfig.get();
		this.pendingEnabled = config.enabled;
		this.pendingMasterVolume = config.masterVolume;
		ModConfig.previewMasterVolume = config.masterVolume;
		this.pendingShowIn = config.showIn;
		this.pendingEffectLimit = config.effectLimit;
		this.pendingHoverBoxes = config.hoverBoxes;
		this.pendingOwnDeath = config.ownDeath.copy();
		for (Target target : Target.values()) {
			ModConfig.TargetSettings copy = config.settingsFor(target).copy();
			pending.put(target, copy);
			previews.put(target, new PreviewPanel(copy, target == Target.MOBS));
		}
	}

	// ------------------------------------------------------------ layout

	private int totalWidth() {
		return this.width - 2 * MARGIN;
	}

	private int left() {
		return MARGIN;
	}

	/** Settings take a bit more than half (at most 340 wide), the preview gets the rest. */
	private int panelWidth() {
		return Math.min(340, (totalWidth() - 6) * 11 / 20);
	}

	private int half() {
		return (panelWidth() - 4) / 2;
	}

	private int previewX1() {
		return left() + panelWidth() + 6;
	}

	/** bottom of the preview box; its buttons sit right under it, on the same row as Done / Cancel */
	private int previewY2() {
		return this.height - 32;
	}

	/** bottom of the settings / sound list on the left (Reset tab sits under it, above Cancel) */
	private int panelBottom() {
		return this.height - 58;
	}

	@Override
	protected void init() {
		picker = null;
		hexBox = null;
		soundHintY = -1;
		ownDeathHelpY = -1;
		timelineLineY = -1;
		ownDeathAboutY = -1;
		tabAboutY = -1;
		swatchColor = null;
		soundRows.clear();
		starButtons.clear();
		panelLines.clear();
		panelTitles.clear();
		panelWidgets.clear();
		dropdownList = null;
		pendingDropdown = null;
		builtScroll = panelScroll;
		contentBottom = 0;
		panelTop = TOP;
		colourNoteY = -1;
		particlesNoteY = -1;
		homeInfoY = -1;
		swatchY = -1;
		stageArrowX = -1;
		hoverNoteY = -1;
		resetWarningX = -1;
		addTabs();
		if (tab == null) initGeneral();
		else if (pickingSound) initSoundList(tab);
		else initTarget(tab);
		addBottomButtons();
		if (!pendingHoverBoxes) {
			for (var child : this.children()) if (child instanceof AbstractWidget w) w.setTooltip(null);
		} else if (openDropdown != null) {
			// an open dropdown covers the settings behind it: only its own rows show hover boxes
			for (var child : this.children()) if (child instanceof AbstractWidget w && w != dropdownList) w.setTooltip(null);
		}
		// the page got shorter (colour box closed): don't stay scrolled past the end
		if (panelScroll > maxScroll()) setPanelScroll(maxScroll());
		// the colour palette just opened: scroll so you can see all of it
		if (scrollToPicker && picker != null) {
			int pickerBottom = picker.getY() + picker.getHeight() + panelScroll;
			if (pickerBottom - panelScroll > panelBottom()) setPanelScroll(pickerBottom - panelBottom() + 4);
		}
		scrollToPicker = false;
		// the scroll bar, when the settings are longer than the screen
		if (tab != null && !pickingSound && maxScroll() > 0) {
			this.addRenderableWidget(new PanelScrollBar(left() + panelWidth() + 1, panelTop, 3, panelBottom() - panelTop,
					this::maxScroll, () -> panelScroll, this::setPanelScroll));
		}
		// an open dropdown goes on top of everything
		if (pendingDropdown != null) addDropdownOptions(pendingDropdown);
	}

	// ------------------------------------------------------------ hover boxes, sections, scrolling

	/** Every hover box waits half a second, so they don't pop up while you just move the mouse across. */
	@Override
	protected <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry> T addRenderableWidget(T widget) {
		if (widget instanceof AbstractWidget w) w.setTooltipDelay(java.time.Duration.ofMillis(500));
		return super.addRenderableWidget(widget);
	}

	/** A hover box. Each line of the text gets an empty line after it, so the parts stand apart. */
	private static net.minecraft.client.gui.components.Tooltip tip(String text) {
		return net.minecraft.client.gui.components.Tooltip.create(Component.literal(text.replace("\n", "\n\n")));
	}

	/** how far the settings on the left are scrolled down (only when the colour box makes them too long) */
	private int panelScroll = 0;
	/** where the scrolling part starts (under the page buttons on My own death) */
	private int panelTop = TOP;
	/** bottom of everything in the scrolling part, as if it wasn't scrolled */
	private int contentBottom = 0;
	private final List<Integer> panelLines = new ArrayList<>();
	private final List<Object[]> panelTitles = new ArrayList<>();
	private boolean colourPickerOpen = false;
	private boolean scrollToPicker = false;
	private int colourNoteY = -1;
	private int particlesNoteY = -1;
	private String particlesNote = "", particlesWarning = "";
	/** the small square that shows the colour, next to the colour code (-1 = none) */
	private int swatchX = -1, swatchY = -1;
	private java.util.function.IntSupplier swatchColor;

	private int maxScroll() {
		return Math.max(0, contentBottom - panelBottom());
	}

	/** Adds a widget to the scrolling settings part: hidden while it's scrolled out of view. */
	private <T extends AbstractWidget> T panel(T widget) {
		this.addRenderableWidget(widget);
		int base = widget.getY() + panelScroll; // where it is when not scrolled
		panelWidgets.add(new Object[]{widget, base});
		contentBottom = Math.max(contentBottom, base + widget.getHeight());
		if (widget.getY() < panelTop || widget.getY() + widget.getHeight() > panelBottom()) setVisible(widget, false);
		return widget;
	}

	/** the scrolling widgets with where they'd be unscrolled, and how far it was scrolled when they were built */
	private final List<Object[]> panelWidgets = new ArrayList<>();
	private int builtScroll = 0;

	/** Scrolls the settings: moves the widgets instead of rebuilding (so dragging the scroll bar works). */
	private void setPanelScroll(int value) {
		if (openDropdown != null) { // a dropdown is anchored to its button: close it first
			openDropdown = null;
			panelScroll = Math.max(0, Math.min(maxScroll(), value));
			this.rebuildWidgets();
			return;
		}
		panelScroll = Math.max(0, Math.min(maxScroll(), value));
		for (Object[] pw : panelWidgets) {
			AbstractWidget w = (AbstractWidget) pw[0];
			w.setY((int) pw[1] - panelScroll);
			setVisible(w, w.getY() >= panelTop && w.getY() + w.getHeight() <= panelBottom());
		}
	}

	// ---- dropdowns: a button that opens its list of choices right under it

	private String openDropdown = null;
	private record Dropdown(int x, int y, int w, List<String> labels, List<String> tips, int selected, java.util.function.IntConsumer pick) {
	}
	private Dropdown pendingDropdown;
	private DropdownList dropdownList;
	/** Before 1.21.9: the next mouse release belongs to the dropdown (see mouseClicked). */
	private boolean swallowRelease;

	/** A button like "Style: Crystal Shatter ▼". Clicking it opens the list (in columns if it's long). */
	private Button dropdown(String key, String title, List<String> labels, List<String> tips, int selected,
							java.util.function.IntConsumer pick, int x, int y, int w) {
		Button button = Button.builder(Component.literal(title + ": " + labels.get(selected) + (key.equals(openDropdown) ? " ▲" : " ▼")), b -> {
			openDropdown = key.equals(openDropdown) ? null : key;
			this.rebuildWidgets();
		}).bounds(x, y, w, 20).build();
		if (key.equals(openDropdown)) pendingDropdown = new Dropdown(x, y + 20, w, labels, tips, selected, pick);
		return button;
	}

	private void addDropdownOptions(Dropdown dd) {
		dropdownList = this.addRenderableWidget(new DropdownList(dd.x(), dd.y() + 1, dd.w(), this.height - 34, dd.labels(),
				pendingHoverBoxes ? dd.tips() : null, dd.selected(), index -> {
			openDropdown = null;
			dd.pick().accept(index);
			this.rebuildWidgets();
		}));
	}

	/** True for a setting that sits behind the open dropdown, right under the mouse (it shouldn't change the cursor). */
	public static boolean coveredByDropdown(AbstractWidget widget) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (!(Screens.current() instanceof SettingsScreen s) || s.openDropdown == null || s.dropdownList == null || widget == s.dropdownList) return false;
		//? if >=1.21.5 {
		double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()), my = mc.mouseHandler.getScaledYPos(mc.getWindow());
		//?} else {
		/*double mx = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
		double my = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
		*///?}
		return s.dropdownList.isMouseOver(mx, my);
	}

	/** While a dropdown is open, clicks go to its choices first; a click anywhere else closes it. */
	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		if (openDropdown != null && dropdownList != null) {
			if (dropdownList.isMouseOver(event.x(), event.y())) return dropdownList.mouseClicked(event, doubleClick);
			openDropdown = null;
			this.rebuildWidgets();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (openDropdown != null && dropdownList != null) {
			boolean overList = dropdownList.isMouseOver(mouseX, mouseY); // (picking a choice rebuilds the screen)
			boolean handled = !overList || dropdownList.mouseClicked(mouseX, mouseY, button);
			if (!overList) {
				openDropdown = null;
				this.rebuildWidgets();
			}
			// the release of this click belongs to the dropdown too: old versions would send it to the slider
			// behind the list after it closes, which then played a second click sound
			this.swallowRelease = true;
			this.setDragging(false);
			this.setFocused(null);
			return handled;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}
	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (swallowRelease) {
			swallowRelease = false;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	*///?}

	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (openDropdown != null && event.key() == 256) { // Esc closes the dropdown, not the settings
			openDropdown = null;
			this.rebuildWidgets();
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (openDropdown != null && keyCode == 256) { // Esc closes the dropdown, not the settings
			openDropdown = null;
			this.rebuildWidgets();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	/** how far the drawn things (section names, lines, notes) moved since the widgets were built */
	private int scrollShift() {
		return builtScroll - panelScroll;
	}

	/** A section: a vanilla line (unless it's the first one), then its name. Returns where its first row goes. */
	private int section(String title, int y, boolean line) {
		if (line) {
			panelLines.add(y + 1);
			y += 8;
		}
		panelTitles.add(new Object[]{title, y});
		return y + 12;
	}

	/** Tab order: Home first, My own death last. */
	private static final Target[] TAB_ORDER = {Target.MY_KILLS, Target.OTHER_PLAYERS, Target.MOBS, Target.MY_DEATH};

	private void addTabs() {
		int count = TAB_ORDER.length + 1;
		int tabWidth = totalWidth() / count;
		int x = left();
		for (int i = 0; i < count; i++) {
			Target target = i == 0 ? null : TAB_ORDER[i - 1];
			int width = i == count - 1 ? left() + totalWidth() - x : tabWidth; // the last one takes what's left
			String label = target == null ? "Home" : target.label;
			this.addRenderableWidget(new TabWidget(x, TAB_Y - 2, width, 24, Component.literal(label), target == tab, () -> {
				tab = target;
				pickingSound = false;
				panelScroll = 0;
				confirmingReset = false;
				openDropdown = null;
				if (tab != null) previews.get(tab).restart(false);
				this.rebuildWidgets();
			}));
			x += width;
		}
	}

	private void initGeneral() {
		int cx = this.width / 2, col = 150, x1 = cx - col - 2, x2 = cx + 2;
		int y = TOP + 4;
		AbstractWidget enabled = this.addRenderableWidget(CycleButton.onOffBuilder(pendingEnabled)
				.create(x1, y, 2 * col + 4, 20, Component.literal("Mod enabled"), (button, value) -> pendingEnabled = value));
		enabled.setTooltip(tip("Turns the whole mod on or off."));
		y += ROW;

		// ---- General
		y = homeSection("General", y);
		AbstractWidget volume = this.addRenderableWidget(new ValueSlider(x1, y, col, 20, "Master volume", 0, 200, 10,
				v -> v == 0 ? "Off" : v + "%", () -> pendingMasterVolume, v -> ModConfig.previewMasterVolume = pendingMasterVolume = v, () -> {
		}));
		volume.setTooltip(tip("Volume of every sound the mod plays, on top of each tab's own volume.\nOnly for this mod: Minecraft's own volume settings still count too."));
		CycleButton<ShowIn> showIn = this.addRenderableWidget(Cycle.builder((ShowIn v) -> Component.literal(v.label), pendingShowIn)
				.withValues(ShowIn.values())
				.create(x2, y, col, 20, Component.literal("Works in"), (button, value) -> pendingShowIn = value));
		showIn.setTooltip(tip("Where the mod does anything: everywhere, only in singleplayer, or only on servers."));
		y += ROW;
		List<Integer> limits = new ArrayList<>(List.of(0, 3, 5, 10, 20));
		if (!limits.contains(pendingEffectLimit)) limits.add(pendingEffectLimit);
		CycleButton<Integer> limit = this.addRenderableWidget(Cycle.builder(
						(Integer n) -> Component.literal(n == 0 ? "No limit" : n + " at once"), pendingEffectLimit)
				.withValues(limits)
				.create(x1, y, col, 20, Component.literal("Effect limit"), (button, value) -> pendingEffectLimit = value));
		limit.setTooltip(tip("How many deaths can have an effect at the same time.\n"
				+ "Extra ones get the normal Minecraft death. Helps in big fights.\nYour own death always plays."));
		Button reset = this.addRenderableWidget(Button.builder(Component.literal("Reset everything").withStyle(ChatFormatting.RED),
				b -> Screens.open(new ResetScreen(this, lastScreen))).bounds(x2, y, col, 20).build());
		reset.setTooltip(tip("Puts every setting of the mod back to default. You have to type confirm first."));
		y += ROW;

		// ---- Help: Rogo's videos, and the hover boxes
		y = homeSection("Help", y);
		Button showcase = this.addRenderableWidget(Button.builder(Component.literal(ModLinks.SHOWCASE.isEmpty() ? "Showcase (soon)" : "Watch the showcase"),
				link(ModLinks.SHOWCASE)).bounds(x1, y, col, 20).build());
		showcase.setTooltip(tip(ModLinks.SHOWCASE.isEmpty() ? "A quick video of everything the mod can do. Coming soon."
				: "A quick video of everything the mod can do (opens YouTube)."));
		showcase.active = !ModLinks.SHOWCASE.isEmpty();
		tutorialButtonY = y;
		Button tutorial = this.addRenderableWidget(Button.builder(Component.literal(ModLinks.TUTORIAL.isEmpty() ? "Tutorial (soon)" : "Watch the tutorial"),
				link(ModLinks.TUTORIAL)).bounds(x2, y, col, 20).build());
		tutorial.setTooltip(tip(ModLinks.TUTORIAL.isEmpty() ? "A full walkthrough of every setting. Coming soon."
				: "A full walkthrough of every setting (opens YouTube)."));
		tutorial.active = !ModLinks.TUTORIAL.isEmpty();
		y += ROW;
		hoverNoteX = x2 + 2;
		hoverNoteY = y + 1;
		this.addRenderableWidget(CycleButton.onOffBuilder(pendingHoverBoxes)
				.create(x1, y, col, 20, Component.literal("Hover boxes"), (button, value) -> {
					pendingHoverBoxes = value;
					this.rebuildWidgets(); // shows / hides them right away
				}));
		y += ROW;

		// ---- About: what the mod is, where to look when you're stuck, and Rogo's other mods
		y = homeSection("About", y);
		homeInfoY = y;
		if (!ModLinks.OTHER_MODS.isEmpty()) {
			int aboutHeight = aboutLines(2 * col + 4).size() * 10;
			var linkScreen = this;
			TextLink more = this.addRenderableWidget(new TextLink(x1, y + aboutHeight + 2, Component.literal("Check out my other mods"),
					() -> net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(linkScreen, java.net.URI.create(ModLinks.OTHER_MODS))));
			more.setTooltip(tip("Rogo's other mods on CurseForge (opens your browser)."));
		}
	}

	private int homeInfoY = -1;
	private int tutorialButtonY = -1;
	private int aboutTutorialLine = 0;

	/** The About text on Home, wrapped to the width. */
	private List<net.minecraft.util.FormattedCharSequence> aboutLines(int width) {
		List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
		String[] parts = {
				"Changes how deaths look: your kills, other players' deaths, mobs, and your own death. "
						+ "Each tab has its own style, colours, sound and preview.",
				"Everything is only on your screen. Visual only, safe for PvP.",
				"Master volume is only for this mod. Minecraft's own volume settings still count on top of it.",
				"Remember to click Done to save your changes.",
				"Stuck, or not sure what something does? Watch the tutorial above.",
				"Found a bug or have an idea? Message Rogo_2 on Discord.",
				"Made by Rogo · version " + ModLinks.VERSION};
		for (int i = 0; i < parts.length; i++) {
			lines.addAll(this.font.split(Component.literal(parts[i]), width));
			if (parts[i].contains("tutorial above")) aboutTutorialLine = lines.size() - 1; // the red line to the Tutorial button starts after this one
		}
		return lines;
	}
	private int hoverNoteX = -1, hoverNoteY = -1;

	/** A section on the Home tab: a vanilla line, then its name. */
	private int homeSection(String title, int y) {
		panelLines.add(y + 1);
		panelTitles.add(new Object[]{title, y + 8});
		return y + 20;
	}

	private Button.OnPress link(String url) {
		if (url.isEmpty()) return b -> {
		};
		return net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLink(this, java.net.URI.create(url));
	}

	private int generalPreviewLabelY = -1;


	private void initTarget(Target target) {
		ModConfig.TargetSettings s = pending.get(target);
		PreviewPanel preview = previews.get(target);
		// hold the mouse on the preview and drag left / right to turn the model
		this.addRenderableWidget(new PreviewDragWidget(previewX1(), TOP, left() + totalWidth() - previewX1(), previewY2() - TOP - 26,
				dx -> preview.addTurn(dx * 1.5)));
		Runnable changed = () -> preview.restart(false);
		int x = left(), half = half(), x2 = left() + half + 4, y = TOP, w = panelWidth();
		DeathStyle style = s.style;

		// one line at the top: whose deaths this tab is for
		tabAboutY = y;
		y += this.font.split(Component.literal(target.about), w).size() * 10 + 4;
		panelTop = y;

		if (target == Target.MY_DEATH) {
			// ---- Preset: one-click looks (or Custom = your own settings)
			OwnDeathPresets.Preset on = OwnDeathPresets.matching(pending.get(Target.MY_DEATH), pendingOwnDeath);
			lastPreset = on == null ? null : on.name();
			List<String> presetNames = new ArrayList<>(), presetTips = new ArrayList<>();
			presetNames.add(CUSTOM);
			presetTips.add("Your own settings from the steps below.");
			for (OwnDeathPresets.Preset p : OwnDeathPresets.ALL) {
				presetNames.add(p.name());
				presetTips.add(p.description() + ".");
			}
			int selectedPreset = on == null ? 0 : OwnDeathPresets.ALL.indexOf(on) + 1;
			Button preset = this.addRenderableWidget(dropdown("preset", "Preset", presetNames, presetTips, selectedPreset, i -> {
				if (i > 0) OwnDeathPresets.ALL.get(i - 1).apply().apply(pending.get(Target.MY_DEATH), pendingOwnDeath);
				preview.restart(false);
			}, x, y, w));
			preset.setTooltip(tip((on == null ? "Custom: your own settings from the steps below." : on.name() + ": " + on.description() + ".")
					+ "\nClick to pick a preset. Changing anything below makes it Custom."
					+ "\nPresets don't change auto respawn or button times."));
			y += ROW + 4;

			// ---- the timeline: Effect → Camera → Screen → Respawn
			timelineLineY = y - 3;
			int arrowGap = 12, sw = (w - 3 * arrowGap) / 4;
			String[] steps = {"Effect", "Camera", "Screen", "Respawn"};
			timelineArrows.clear();
			for (int i = 0; i < 4; i++) {
				int page = i, sx = x + i * (sw + arrowGap);
				int bw = i == 3 ? x + w - sx : sw;
				Component label = ownDeathPage == page ? Component.literal(steps[i]).withStyle(ChatFormatting.YELLOW) : Component.literal(steps[i]);
				Button step = this.addRenderableWidget(Button.builder(label, b -> {
					ownDeathPage = page;
					panelScroll = 0;
					confirmingReset = false;
					this.rebuildWidgets();
				}).bounds(sx, y + 2, bw, 20).build());
				step.setTooltip(tip(STEP_ABOUT[i]));
				if (i < 3) timelineArrows.add(sx + sw + arrowGap / 2);
			}
			timelineArrowY = y + 8;
			y += ROW;
			// one line (or two) about the open step, then a line
			ownDeathAboutY = y + 2;
			y += 4 + this.font.split(Component.literal(STEP_ABOUT[ownDeathPage]), w).size() * 10 + 4;
			aboutLineY = y;
			y += 6;
			panelTop = y;
			if (ownDeathPage == 1) {
				initOwnDeathCamera(y - panelScroll);
				return;
			}
			if (ownDeathPage == 2) {
				initOwnDeathScreen(y - panelScroll);
				return;
			}
			if (ownDeathPage == 3) {
				initOwnDeathRespawn(y - panelScroll);
				return;
			}
		}

		y -= panelScroll;

		// ---- Style
		y = section("Style", y, false);
		List<String> styleNames = new ArrayList<>(), styleTips = new ArrayList<>();
		for (DeathStyle st : DeathStyle.values()) {
			styleNames.add(st.label);
			styleTips.add(st.description());
		}
		Button styleButton = panel(dropdown("style", "Style", styleNames, styleTips, style.ordinal(), i -> {
			s.style = DeathStyle.values()[i];
			preview.restart(false);
		}, x, y, w));
		styleButton.setTooltip(tip(style.description()));
		y += ROW;
		CycleButton<Boolean> motion = panel(Cycle.builder(
						(Boolean inPlace) -> Component.literal(inPlace ? "Stop in place" : "Keep moving"), s.stopInPlace)
				.withValues(true, false)
				.create(x, y, half, 20, Component.literal("Body"), (button, value) -> {
					s.stopInPlace = value;
					changed.run();
				}));
		motion.setTooltip(tip(style.hidesBody ? "This style hides the body, so there's nothing to move."
				: "Stop in place: the body stops where it died.\nKeep moving: it keeps the speed it had (knockback, falling)."));
		motion.active = !style.hidesBody;
		ValueSlider duration = panel(new ValueSlider(x2, y, half, 20, "Time",
				ModConfig.MIN_DURATION_TICKS, ModConfig.MAX_DURATION_TICKS, ModConfig.DURATION_STEP_TICKS,
				ticks -> String.format(Locale.ROOT, "%.2fs", ticks / 20.0),
				() -> s.durationTicks, v -> s.durationTicks = v, changed));
		duration.setTooltip(tip(style == DeathStyle.LAUNCH ? "How long the body flies up (it also spins faster when it's shorter)."
				: style == DeathStyle.FADE ? "How long the body takes to fade away."
				: style.hidesBody ? "This style hides the body right away, so there's no time to set."
				: "How long the body stays before it goes."));
		duration.active = !style.hidesBody;
		y += ROW;

		// ---- Particles
		y = section("Particles", y, true);
		ValueSlider amount = panel(new ValueSlider(x, y, half, 20, "Amount", 0, 300, 10,
				v -> v + "%", () -> s.particleAmount, v -> s.particleAmount = v, changed));
		amount.setTooltip(tip("How many particles. 0% = none."));
		ValueSlider speed = panel(new ValueSlider(x2, y, half, 20, "Speed", 25, 300, 5,
				v -> v + "%", () -> s.particleSpeed, v -> s.particleSpeed = v, changed));
		speed.setTooltip(tip("How fast the particles play out. They go the same distance, just faster or slower.\nUnder 100%: they land, lie there a second, then go."));
		y += ROW;
		ValueSlider size = panel(new ValueSlider(x, y, half, 20, "Size", 25, 300, 5,
				v -> v + "%", () -> s.effectSize, v -> s.effectSize = v, changed));
		size.setTooltip(tip("How big the particles are. Bigger ones also spread a bit further."));
		ValueSlider height = panel(new ValueSlider(x2, y, half, 20, "Height", 2, 20, 1,
				v -> v + " blocks", () -> s.launchHeight, v -> s.launchHeight = v, changed));
		height.setTooltip(tip(style == DeathStyle.LAUNCH ? "How high the body flies before the firework."
				: "Only for Launch: how high the body flies."));
		height.active = style == DeathStyle.LAUNCH;
		amount.active = speed.active = size.active = style.hasParticles;
		y += ROW;
		CycleButton<Boolean> trail = panel(CycleButton.onOffBuilder(s.launchTrail)
				.create(x, y, half, 20, Component.literal("Trail"), (button, value) -> {
					s.launchTrail = value;
					changed.run();
				}));
		trail.setTooltip(tip(style == DeathStyle.LAUNCH ? "Sparks in your colour follow the body up."
				: "Only for Launch: sparks follow the body up."));
		trail.active = style == DeathStyle.LAUNCH;
		y += ROW;
		var particleSetting = Minecraft.getInstance().options.particles().get();
		particlesNoteY = y - 2;
		particlesWarning = particleSetting == net.minecraft.server.level.ParticleStatus.ALL ? ""
				: "Your Particles setting is " + (particleSetting == net.minecraft.server.level.ParticleStatus.MINIMAL ? "Minimal" : "Decreased")
				+ ", so some won't show.";
		particlesNote = "Particle mods (like Sodium Extra) can also hide some.";
		y += particlesWarning.isEmpty() ? 10 : 20;
		contentBottom = Math.max(contentBottom, y + panelScroll);

		// ---- Colour: mode | colour code | open / close the colour box
		y = section("Colour", y, true);
		CycleButton<ColorMode> mode = panel(Cycle.builder((ColorMode m) -> Component.literal(m.label), s.colorMode)
				.withValues(ColorMode.values())
				.create(x, y, half, 20, Component.literal("Colour"), (button, value) -> {
					s.colorMode = value;
					changed.run();
					this.rebuildWidgets();
				}));
		mode.setTooltip(tip(style.usesColor ? "Default: the style's own colours.\nCustom: pick your own.\nRainbow: every particle a random colour."
				: "This style has no colours."));
		mode.active = style.usesColor;
		colourRowY = y;
		boolean customColour = s.colorMode == ColorMode.CUSTOM && style.usesColor;
		if (customColour) {
			int codeWidth = 54;
			swatchX = x2;
			swatchY = y;
			swatchColor = () -> s.color;
			hexBox = panel(new EditBox(this.font, x2 + 24, y, codeWidth, 20, Component.literal("Colour code")));
			hexBox.setMaxLength(7);
			hexBox.setValue(hex(s.color));
			hexBox.setTooltip(tip("Colour code, like #FF0000 for red."));
			hexBox.setResponder(text -> {
				if (updatingColor) return;
				Integer parsed = parseHex(text);
				if (parsed == null) return;
				s.color = parsed;
				updatingColor = true;
				if (picker != null) picker.setColor(parsed);
				updatingColor = false;
				changed.run();
			});
			Button toggle = panel(Button.builder(Component.literal(colourPickerOpen ? "Close palette ▲" : "Palette ▼"), b -> {
				colourPickerOpen = !colourPickerOpen;
				scrollToPicker = colourPickerOpen;
				this.rebuildWidgets();
			}).bounds(x2 + 24 + codeWidth + 4, y, half - 24 - codeWidth - 4, 20).build());
			toggle.setTooltip(tip(colourPickerOpen ? "Closes the colour palette." : "Opens a colour palette to pick the colour with the mouse."));
			y += ROW;
			if (colourPickerOpen) {
				picker = panel(new ColorPickerWidget(x, y, w, 90, s.color, rgb -> {
					s.color = rgb;
					if (hexBox != null) {
						updatingColor = true;
						hexBox.setValue(hex(rgb));
						updatingColor = false;
					}
					changed.run();
				}));
				y += 90 + 4;
			}
		} else {
			y += ROW;
			if (style.usesColor) {
				colourNoteY = y - 2; // "Auto: the style's own colours" under the row
				y += 10;
			}
		}

		// ---- Sound
		y = section("Sound", y, true);
		boolean custom = s.soundMode == SoundMode.CUSTOM;
		CycleButton<SoundMode> soundMode = panel(Cycle.builder((SoundMode m) -> Component.literal(m.label), s.soundMode)
				.withValues(SoundMode.values())
				.create(x, y, half, 20, Component.literal("Sound"), (button, value) -> {
					s.soundMode = value;
					changed.run();
					this.rebuildWidgets(); // shows or hides the "your sound" button
				}));
		soundMode.setTooltip(tip("Style's sound: the style's own sound.\nVanilla: Minecraft's death sound.\nCustom: pick any sound.\nOff: silent."));
		ValueSlider volume = panel(new ValueSlider(x2, y, half, 20, "Volume", 0, 200, 10,
				v -> v == 0 ? "Off" : v + "%", () -> s.soundVolume, v -> s.soundVolume = v, () -> {
		}));
		y += ROW;
		if (custom) {
			// the sound you picked, under the row (full width, so long names fit)
			String full = SoundList.pretty(s.customSound);
			String name = this.font.width(full) <= w - 10 ? full : this.font.plainSubstrByWidth(full, w - 16) + "...";
			Button soundButton = panel(Button.builder(Component.literal(name), button -> openSoundList())
					.bounds(x, y, w, 20).build());
			soundButton.setTooltip(tip("Click to pick another sound."));
			soundHintX = x + 2;
			soundHintY = y + 22; // "↑ Click to change" under the button
			contentBottom = Math.max(contentBottom, soundHintY + 10 + panelScroll);
		}
		volume.setTooltip(tip("Volume of this tab's sounds, from 0% (silent) up to 200%.\nMaster volume on Home counts on top of it."));
		volume.active = s.soundMode != SoundMode.OFF; // also Minecraft's own death sound (Vanilla, or a style without its own sound)
	}

	// ------------------------------------------------------------ my own death: camera & screen


	private static final String CUSTOM = "Custom";
	/** what each step of My own death is about (the line under the timeline) */
	private static final String[] STEP_ABOUT = {
			"What happens to your body when you die: the effect, its colour and its sound.",
			"What your camera does while you're dead.",
			"What you see while you're dead: the death screen, screen effects and death text.",
			"How you come back: auto respawn and the respawn animation."};
	private int timelineLineY = -1, timelineArrowY = -1, ownDeathAboutY = -1, aboutLineY = -1, tabAboutY = -1;
	private final List<Integer> timelineArrows = new ArrayList<>();

	private void initOwnDeathCamera(int y) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		int x = left(), half = half(), x2 = left() + half + 4, w = panelWidth();

		y = section("Camera", y, false);
		CycleButton<CameraMode> camera = panel(Cycle.builder((CameraMode m) -> Component.literal(m.label), o.camera)
				.withValues(CameraMode.values())
				.create(x, y, w, 20, Component.literal("Camera"), (button, value) -> {
					o.camera = value;
					this.rebuildWidgets();
				}));
		camera.setTooltip(tip("First person: stays in your eyes, like normal.\nPull back: pulls back and up, looking at your body.\n"
				+ "Fly up: rises up and tips forward to look down.\nCircle: slowly circles around your body.\nLook at killer: you turn to look at whoever killed you.\n"
				+ "With Launch, Pull back, Fly up and Circle rise with your body to keep it in view."));
		y += ROW;
		ValueSlider distance = panel(new ValueSlider(x, y, half, 20, "Distance", 2, 20, 1,
				v -> v + " blocks", () -> o.cameraDistance, v -> o.cameraDistance = v, () -> {
		}));
		distance.setTooltip(tip("How far the camera goes from your body."));
		ValueSlider speed = panel(new ValueSlider(x2, y, half, 20, "Speed", 25, 300, 5,
				v -> v + "%", () -> o.cameraSpeed, v -> o.cameraSpeed = v, () -> {
		}));
		speed.setTooltip(tip("How fast the camera moves."));
		distance.active = o.camera != CameraMode.FIRST_PERSON && o.camera != CameraMode.LOOK_AT_KILLER;
		speed.active = o.camera != CameraMode.FIRST_PERSON;
		y += ROW;
		ownDeathHelpY = y + 4;
		contentBottom = Math.max(contentBottom, ownDeathHelpY + 40 + panelScroll);
	}

	private void initOwnDeathScreen(int y) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		int x = left(), half = half(), x2 = left() + half + 4, w = panelWidth();

		// ---- Death screen
		y = section("Death screen", y, false);
		CycleButton<Boolean> screenButton = panel(Cycle.builder(
						(Boolean custom) -> Component.literal(custom ? "Cinematic" : "Vanilla"), o.customScreen)
				.withValues(true, false)
				.create(x, y, half, 20, Component.literal("Death screen"), (button, value) -> {
					o.customScreen = value;
					this.rebuildWidgets();
				}));
		screenButton.setTooltip(tip("Cinematic: nothing in the way while you watch, the buttons come after.\n"
				+ "Vanilla: Minecraft's red death screen (the camera still works behind it)."));
		// each screen has its own button time (Minecraft's own screen starts at its default, 1 second)
		ValueSlider delay = o.customScreen
				? panel(new ValueSlider(x2, y, half, 20, "Buttons after", 0, 200, 10,
				ticks -> String.format(Locale.ROOT, "%.1fs", ticks / 20.0), () -> o.buttonDelayTicks, v -> o.buttonDelayTicks = v, () -> {
		}))
				: panel(new ValueSlider(x2, y, half, 20, "Buttons after", 0, 200, 5,
				ticks -> String.format(Locale.ROOT, "%.1fs", ticks / 20.0) + (ticks == 20 ? " (default)" : ""),
				() -> o.vanillaButtonDelayTicks, v -> o.vanillaButtonDelayTicks = v, () -> {
		}));
		delay.setTooltip(tip(o.customScreen ? "How long you watch before the Respawn and Title screen buttons show up.\nNever before your death effect is done."
				: "When Minecraft's death screen turns its buttons on.\nMinecraft's default is 1 second."));
		delay.active = !(o.customScreen && o.autoRespawnMode == AutoRespawnMode.ON);
		y += ROW;

		// ---- Screen effects
		y = section("Screen effects", y, true);
		ValueSlider gray = panel(new ValueSlider(x, y, half, 20, "Black & white", 0, 100, 25,
				SettingsScreen::percentOrOff, () -> o.grayPercent, v -> o.grayPercent = v, () -> {
		}));
		gray.setTooltip(tip("Takes the colour out of the world while you're dead."));
		ValueSlider blur = panel(new ValueSlider(x2, y, half, 20, "Blur", 0, 100, 25,
				SettingsScreen::percentOrOff, () -> o.blurPercent, v -> o.blurPercent = v, () -> {
		}));
		blur.setTooltip(tip("Blurs the world while you're dead."));
		y += ROW;
		ValueSlider red = panel(new ValueSlider(x, y, half, 20, "Red edge", 0, 100, 5,
				SettingsScreen::percentOrOff, () -> o.redEdgePercent, v -> o.redEdgePercent = v, () -> {
		}));
		red.setTooltip(tip("A red glow around the edges of your screen."));
		ValueSlider darken = panel(new ValueSlider(x2, y, half, 20, "Dim", 0, 100, 5,
				SettingsScreen::percentOrOff, () -> o.darkenPercent, v -> o.darkenPercent = v, () -> {
		}));
		darken.setTooltip(tip("Makes the whole screen darker while you're dead (not the fade to black)."));
		y += ROW;
		// with auto respawn, the screen fades to black at the end of your death
		ValueSlider fadeOut = panel(new ValueSlider(x, y, half, 20, "Fade out", 2, 40, 1,
				ticks -> String.format(Locale.ROOT, "%.2fs", ticks / 20.0), () -> o.fadeOutTicks, v -> o.fadeOutTicks = v, () -> {
		}));
		fadeOut.setTooltip(tip("Cinematic with auto respawn: how long the screen takes to fade to black before you respawn."));
		fadeOut.active = o.autoRespawnMode != AutoRespawnMode.OFF && o.customScreen;
		y += ROW;

		// ---- Death text
		y = section("Death text", y, true);
		java.util.List<String> choices = new java.util.ArrayList<>();
		choices.add(TEXT_OFF);
		choices.addAll(java.util.List.of(TEXT_PRESETS));
		choices.add(TEXT_CUSTOM);
		String current = o.deathText.isBlank() ? TEXT_OFF
				: java.util.List.of(TEXT_PRESETS).contains(o.deathText) ? o.deathText : TEXT_CUSTOM;
		CycleButton<String> text = panel(Cycle.builder((String c) -> Component.literal(c), current)
				.withValues(choices)
				.create(x, y, w, 20, Component.literal("Death text"), (button, value) -> {
					if (value.equals(TEXT_OFF)) o.deathText = "";
					else if (value.equals(TEXT_CUSTOM)) o.deathText = customTextMemory.isBlank() ? "YOUR TEXT" : customTextMemory;
					else o.deathText = value;
					this.rebuildWidgets();
				}));
		text.setTooltip(tip(o.customScreen ? "Big text in the middle of your screen when you die.\nYour own: type anything."
				: "Needs the Cinematic death screen.\nMinecraft's own death screen stays fully vanilla."));
		text.active = o.customScreen;
		y += ROW;
		if (current.equals(TEXT_CUSTOM)) {
			EditBox box = panel(new EditBox(this.font, x, y, w, 20, Component.literal("Your text")));
			box.setMaxLength(32);
			box.setValue(o.deathText);
			box.setResponder(t -> {
				o.deathText = t;
				customTextMemory = t;
			});
			y += ROW;
		}
		boolean textOn = !o.deathText.isBlank() && o.customScreen; // big text and killer info only on the Cinematic screen
		CycleButton<TextAnimation> anim = panel(Cycle.builder((TextAnimation a) -> Component.literal(a.label), o.textAnimation)
				.withValues(TextAnimation.values())
				.create(x, y, half, 20, Component.literal("Animation"), (button, value) -> o.textAnimation = value));
		anim.setTooltip(tip("How the text comes in."));
		ValueSlider size = panel(new ValueSlider(x2, y, half, 20, "Size", 50, 300, 10,
				v -> v + "%", () -> o.textSize, v -> o.textSize = v, () -> {
		}));
		size.setTooltip(tip("How big the text is."));
		y += ROW;
		ValueSlider shows = panel(new ValueSlider(x, y, half, 20, "Shows after", 0, 60, 5,
				ticks -> String.format(Locale.ROOT, "%.2fs", ticks / 20.0), () -> o.textDelayTicks, v -> o.textDelayTicks = v, () -> {
		}));
		shows.setTooltip(tip("How long after you die the text shows up."));
		CycleButton<KillerInfo> killer = panel(Cycle.builder((KillerInfo k) -> Component.literal(k.label), o.killerInfo)
				.withValues(KillerInfo.values())
				.create(x2, y, half, 20, Component.literal("Killer info"), (button, value) -> o.killerInfo = value));
		killer.setTooltip(tip(o.customScreen ? "Shows who killed you under the text, or what did (Gravity, Lava...)."
				: "Needs the Cinematic death screen."));
		anim.active = size.active = shows.active = textOn;
		killer.active = o.customScreen;
		y += ROW;
		// colour: the same as the effect's (Default / Custom with swatch, code and Palette / Rainbow)
		CycleButton<ColorMode> colorMode = panel(Cycle.builder((ColorMode m) -> Component.literal(m.label), o.textColorMode)
				.withValues(ColorMode.values())
				.create(x, y, half, 20, Component.literal("Colour"), (button, value) -> {
					o.textColorMode = value;
					this.rebuildWidgets();
				}));
		colorMode.setTooltip(tip("Default: red.\nCustom: pick your own.\nRainbow: the colours keep changing."));
		colorMode.active = textOn;
		if (textOn && o.textColorMode == ColorMode.CUSTOM) {
			int codeWidth = 54;
			swatchX = x2;
			swatchY = y;
			swatchColor = () -> o.textColor;
			hexBox = panel(new EditBox(this.font, x2 + 24, y, codeWidth, 20, Component.literal("Colour code")));
			hexBox.setMaxLength(7);
			hexBox.setValue(hex(o.textColor));
			hexBox.setTooltip(tip("Colour code, like #FF0000 for red."));
			hexBox.setResponder(t -> {
				if (updatingColor) return;
				Integer parsed = parseHex(t);
				if (parsed == null) return;
				o.textColor = parsed;
				updatingColor = true;
				if (picker != null) picker.setColor(parsed);
				updatingColor = false;
			});
			Button toggle = panel(Button.builder(Component.literal(colourPickerOpen ? "Close palette ▲" : "Palette ▼"), b -> {
				colourPickerOpen = !colourPickerOpen;
				scrollToPicker = colourPickerOpen;
				this.rebuildWidgets();
			}).bounds(x2 + 24 + codeWidth + 4, y, half - 24 - codeWidth - 4, 20).build());
			toggle.setTooltip(tip(colourPickerOpen ? "Closes the colour palette." : "Opens a colour palette to pick the colour with the mouse."));
			y += ROW;
			if (colourPickerOpen) {
				picker = panel(new ColorPickerWidget(x, y, w, 90, o.textColor, rgb -> {
					o.textColor = rgb;
					if (hexBox != null) {
						updatingColor = true;
						hexBox.setValue(hex(rgb));
						updatingColor = false;
					}
				}));
				y += 94;
			}
		} else {
			y += ROW;
		}
		ownDeathHelpY = y + 4;
		contentBottom = Math.max(contentBottom, ownDeathHelpY + 26 + panelScroll);
	}

	private void initOwnDeathRespawn(int y) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		int x = left(), half = half(), x2 = left() + half + 4, w = panelWidth();

		// ---- Auto respawn
		y = section("Auto respawn", y, false);
		CycleButton<AutoRespawnMode> auto = panel(Cycle.builder(
						(AutoRespawnMode m) -> Component.literal(m.label), o.autoRespawnMode)
				.withValues(AutoRespawnMode.values())
				.create(x, y, half, 20, Component.literal("Auto respawn"), (button, value) -> {
					o.autoRespawnMode = value;
					this.rebuildWidgets();
				}));
		auto.setTooltip(tip("Server default: if the server has instant respawn, you respawn by itself after the animation.\n"
				+ "On: fades to black and respawns you by itself (needs the Cinematic death screen).\n"
				+ "Off: always the death screen with buttons, even where respawn is instant."));
		ValueSlider after = panel(new ValueSlider(x2, y, half, 20, "Respawn after", 0, 200, 10,
				ticks -> String.format(Locale.ROOT, "%.1fs", ticks / 20.0), () -> o.buttonDelayTicks, v -> o.buttonDelayTicks = v, () -> {
		}));
		after.setTooltip(tip("With auto respawn On: how long you watch before you respawn.\nNever before your death effect is done."));
		after.active = o.autoRespawnMode == AutoRespawnMode.ON && o.customScreen;
		y += ROW;

		// ---- Respawn animation
		y = section("Respawn animation", y, true);
		CycleButton<RespawnAnimation> anim = panel(Cycle.builder((RespawnAnimation r) -> Component.literal(r.label), o.respawnAnim)
				.withValues(RespawnAnimation.values())
				.create(x, y, w, 20, Component.literal("Respawn animation"), (button, value) -> {
					o.respawnAnim = value;
					this.rebuildWidgets();
				}));
		anim.setTooltip(tip("How the camera comes back into your eyes after you respawn."));
		y += ROW;
		ValueSlider rDistance = panel(new ValueSlider(x, y, half, 20, "Distance", 2, 20, 1,
				v -> v + " blocks", () -> o.respawnDistance, v -> o.respawnDistance = v, () -> {
		}));
		rDistance.setTooltip(tip("How far away the respawn animation starts."));
		ValueSlider rSpeed = panel(new ValueSlider(x2, y, half, 20, "Speed", 25, 300, 5,
				v -> v + "%", () -> o.respawnSpeed, v -> o.respawnSpeed = v, () -> {
		}));
		rSpeed.setTooltip(tip("How fast the camera flies back into your eyes."));
		rDistance.active = rSpeed.active = o.respawnAnim != RespawnAnimation.OFF;
		y += ROW;
		// with auto respawn, the screen comes back from black after you respawn
		ValueSlider fadeIn = panel(new ValueSlider(x, y, half, 20, "Fade in", 2, 40, 1,
				ticks -> String.format(Locale.ROOT, "%.2fs", ticks / 20.0), () -> o.fadeInTicks, v -> o.fadeInTicks = v, () -> {
		}));
		fadeIn.setTooltip(tip("Cinematic with auto respawn: how long the screen takes to come back from black after you respawn."));
		fadeIn.active = o.autoRespawnMode != AutoRespawnMode.OFF && o.customScreen;
		y += ROW;

		ownDeathHelpY = y + 4;
		contentBottom = Math.max(contentBottom, ownDeathHelpY + 26 + panelScroll);
	}

	private static String percentOrOff(int value) {
		return value == 0 ? "Off" : value + "%";
	}

	private static final String[] TEXT_PRESETS = {"ELIMINATED", "GAME OVER", "DEFEATED", "GG", "KO", "R.I.P."};
	private static final String TEXT_OFF = "Off", TEXT_CUSTOM = "Your own";

	/** what you typed for "Your own", kept while you click through the other texts */
	private String customTextMemory = "";

	/** Grey help under the settings of My own death (only the useful bits). */
	private void drawOwnDeathHelp(Gfx g) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		String[] lines = switch (ownDeathPage) {
			case 1 -> pending.get(Target.MY_DEATH).style == DeathStyle.LAUNCH
					&& (o.camera == CameraMode.PULL_BACK || o.camera == CameraMode.FLY_UP || o.camera == CameraMode.CIRCLE)
					? new String[]{"!Your death effect is Launch, so this camera rises with your body to keep it in view"
							+ (o.camera == CameraMode.FLY_UP ? " (it goes up and back, not straight up)." : "."),
					"While you're dead, everything around you freezes in place."}
					: new String[]{"While you're dead, everything around you freezes in place."};
			case 2 -> new String[]{o.customScreen ? "Killer info shows who killed you, or what (Gravity, Lava...). In the preview it shows you."
					: "!Death text and killer info need the Cinematic death screen."};
			case 3 -> new String[]{switch (o.autoRespawnMode) {
				case ON -> o.customScreen ? "Fades to black and respawns you by itself." : "Auto respawn On needs the Cinematic death screen.";
				case OFF -> "Always shows the death screen, even where respawn is instant.";
				case SERVER_DEFAULT -> "Follows the server: if it has instant respawn, you respawn by itself after the animation.";
			}};
			default -> new String[0];
		};
		int y = ownDeathHelpY + scrollShift(), bottom = panelBottom();
		for (String line : lines) {
			boolean warning = line.startsWith("!"); // lines starting with ! are warnings (red)
			if (warning) line = line.substring(1);
			for (var part : this.font.split(Component.literal(line), panelWidth())) {
				if (y >= panelTop && y + 9 <= bottom) g.text(this.font, part, left(), y, warning ? 0xFFFF5555 : GREY);
				y += 10;
			}
			y += 3;
		}
	}

	// ------------------------------------------------------------ sound list

	private void openSoundList() {
		pickingSound = true;
		scroll = 0;
		ModConfig.TargetSettings s = pending.get(tab);
		// start on the page that has the current sound
		soundCategory = SoundList.suggested().contains(s.customSound) ? SoundCategory.SUGGESTED : SoundCategory.ALL;
		this.rebuildWidgets();
	}

	private void initSoundList(Target target) {
		ModConfig.TargetSettings s = pending.get(target);
		int x = left(), w = panelWidth(), y = TOP;

		// row 1: back + search
		this.addRenderableWidget(Button.builder(Component.literal("< Back"), button -> {
			PreviewPanel.stopListSound();
			pickingSound = false;
			this.rebuildWidgets();
		}).bounds(x, y, 56, 20).build());
		EditBox searchBox = this.addRenderableWidget(new EditBox(this.font, x + 60, y, w - 60, 20, Component.literal("Search")));
		//? if >=1.21.9 {
		searchBox.setHint(Component.literal("Search sounds...").withStyle(EditBox.SEARCH_HINT_STYLE));
		//?} else {
		/*searchBox.setHint(Component.literal("Search sounds...").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
		*///?}
		searchBox.setValue(search);
		searchBox.setResponder(text -> {
			search = text;
			scroll = 0;
			refreshSoundRows();
		});
		y += ROW;

		// row 2: categories
		SoundCategory[] categories = SoundCategory.values();
		int textTotal = 0;
		for (SoundCategory c : categories) textTotal += this.font.width(c.label) + 10;
		int tx = x;
		for (int i = 0; i < categories.length; i++) {
			SoundCategory category = categories[i];
			// each tab gets room for its name, and the leftover space is shared out
			int tw = i == categories.length - 1 ? x + w - tx : (this.font.width(category.label) + 10) * w / textTotal;
			int tabX = tx;
			tx += tw;
			this.addRenderableWidget(new TabWidget(tabX, y, tw, 22, Component.literal(category.label), category == soundCategory, () -> {
				soundCategory = category;
				scroll = 0;
				this.rebuildWidgets();
			}));
		}
		y += 22;
		soundTabsLineY = y - 2; // vanilla line under the list tabs
		soundAboutY = y + 4;    // one line about this list (two when the sound pack is off)
		y += 18;
		if (soundCategory == SoundCategory.OWN && !MySounds.packOn()) y += 12;

		// My sounds: open the folder, and reload after adding / removing files
		if (soundCategory == SoundCategory.OWN) {
			int half = half();
			Button open = this.addRenderableWidget(Button.builder(Component.literal("Open folder"), b -> MySounds.openFolder())
					.bounds(x, y, half, 20).build());
			open.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Put your .ogg sound files in this folder, then press Reload custom sounds.")));
			reloadButtonX = x + half + 4 + half / 2;
			reloadButtonY = y;
			Button reload = this.addRenderableWidget(Button.builder(Component.literal("Reload custom sounds"), b -> {
				MySounds.buildAndReload();
				scroll = 0;
				this.rebuildWidgets(); // the red warning goes away once the pack is on
			}).bounds(x + half + 4, y, half, 20).build());
			reload.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Loads the sound files from the folder. The game loads for a few seconds, like when you change resource packs.")));
			y += ROW;
			ownListTop = y;
		}

		// the list
		int rows = Math.max(1, (panelBottom() - y) / LIST_ROW);
		for (int i = 0; i < rows; i++) {
			int index = i;
			Button star = this.addRenderableWidget(Button.builder(Component.literal("☆"), button -> toggleFavorite(index))
					.bounds(x, y + i * LIST_ROW, 20, 20).build());
			starButtons.add(star);
			Button row = this.addRenderableWidget(Button.builder(Component.empty(), button -> pickSound(s, index))
					.bounds(x + 22, y + i * LIST_ROW, w - 6 - 22, 20).build());
			soundRows.add(row);
		}
		// the scroll bar on the right: grab and drag it, or click it to jump
		this.addRenderableWidget(new ScrollBarWidget(x + w - 6, y, 6, rows * LIST_ROW - 2, rows,
				() -> shownSounds.size(), () -> scroll, value -> {
			scroll = value;
			refreshSoundRows();
		}));
		refreshSoundRows();
	}

	/** Star / unstar a sound. Saved right away, favourites are shared by all tabs. */
	private void toggleFavorite(int row) {
		int index = scroll + row;
		if (index >= shownSounds.size()) return;
		String id = shownSounds.get(index);
		List<String> favorites = ModConfig.get().favoriteSounds;
		if (!favorites.remove(id)) favorites.add(id);
		ModConfig.save();
		refreshSoundRows();
	}

	private void pickSound(ModConfig.TargetSettings s, int row) {
		int index = scroll + row;
		if (index >= shownSounds.size()) return;
		s.customSound = shownSounds.get(index);
		s.soundMode = SoundMode.CUSTOM;
		float volume = Math.min(1F, s.soundVolume / 100F);
		if (volume > 0) PreviewPanel.playOnly(SoundList.event(s.customSound), volume, 1F);
		previews.get(tab).restart(false);
		refreshSoundRows();
	}

	private void refreshSoundRows() {
		if (tab == null || soundRows.isEmpty()) return;
		ModConfig.TargetSettings s = pending.get(tab);
		List<String> source = switch (soundCategory) {
			case SUGGESTED -> SoundList.suggested();
			case ALL -> SoundList.all();
			case EXTRA -> SoundList.extra();
			case OWN -> MySounds.ids();
			case FAVORITES -> ModConfig.get().favoriteSounds;
		};
		shownSounds = new ArrayList<>();
		for (String id : source) if (SoundList.matches(id, search)) shownSounds.add(id);
		if (soundCategory == SoundCategory.FAVORITES) shownSounds.sort(SoundList.BY_NAME);
		scroll = Math.max(0, Math.min(scroll, shownSounds.size() - soundRows.size()));

		for (int i = 0; i < soundRows.size(); i++) {
			Button row = soundRows.get(i);
			Button star = starButtons.get(i);
			int index = scroll + i;
			boolean has = index < shownSounds.size();
			setVisible(row, has);
			setVisible(star, has);
			if (!has) continue;
			String id = shownSounds.get(index);
			star.setMessage(ModConfig.get().favoriteSounds.contains(id)
					? Component.literal("★").withStyle(ChatFormatting.YELLOW)
					: Component.literal("☆"));
			String name = this.font.plainSubstrByWidth(SoundList.pretty(id), row.getWidth() - 12);
			row.setMessage(id.equals(s.customSound)
					? Component.literal(name).withStyle(ChatFormatting.YELLOW)
					: Component.literal(name));
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!pickingSound && tab != null && mouseX < left() + panelWidth() + 4 && maxScroll() > 0) {
			setPanelScroll(panelScroll - (int) Math.signum(scrollY) * 16);
			return true;
		}
		if (pickingSound && mouseX < left() + panelWidth()) {
			scroll -= (int) Math.signum(scrollY) * 3;
			refreshSoundRows();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private static void setVisible(AbstractWidget widget, boolean visible) {
		//? if >=26.4 {
		widget.setVisible(visible);
		//?} else {
		/*widget.visible = visible;
		*///?}
	}

	// ------------------------------------------------------------ bottom buttons

	private void addBottomButtons() {
		if (tab != null) {
			// under the preview: the two preview buttons together, then reset and zoom
			Target target = tab;
			int px1 = previewX1(), px2 = left() + totalWidth(), y = previewY2() + 4;
			// smaller buttons, lined up on the right, so there's clear space between Cancel and them
			int gap = 4, arrowGap = 16, bw = Math.min(110, (px2 - px1 - gap - arrowGap - 12) / 3);
			int bx = (px1 + px2) / 2 - bw / 2 - gap - bw; // Preview on stage sits right in the middle under the preview
			if (bx + 3 * bw + gap + arrowGap > px2) bx = px2 - (3 * bw + gap + arrowGap); // narrow screen: keep it inside
			stageArrowX = bx + 2 * bw + gap + arrowGap / 2;
			stageArrowY = y + 6;
			boolean cameraPage = target == Target.MY_DEATH && ownDeathPage != 0; // camera, screen, text, presets: whole death
			Button here = this.addRenderableWidget(Button.builder(Component.literal("Preview in box"),
					button -> previews.get(target).restart(true)).bounds(bx, y, bw, 20).build());
			here.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(cameraPage
					? "The camera can only be previewed on the stage." : "Plays it in this box. Click again to start over.")));
			here.active = !cameraPage;
			Button inWorld = this.addRenderableWidget(Button.builder(Component.literal("Preview on stage"), button -> {
				PreviewPanel.stopListSound();
				previews.values().forEach(p -> p.restart(false)); // the box stops (and its sounds) when the stage starts
				WorldPreview.ownEffectNote = target == Target.MY_DEATH && !cameraPage; // shows "only the effect" on the stage
				if (cameraPage) WorldPreview.startAsYou(pending.get(Target.MY_DEATH), pendingOwnDeath, this);
				else WorldPreview.start(pending.get(target), target == Target.MOBS, this);
			}).bounds(bx + bw + gap, y, bw, 20).build());
			if (cameraPage) inWorld.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Plays your death on the stage, from your own eyes: the effect, the camera and the respawn animation.\n"
							+ "Only you can see it.")));
			else if (target == Target.MY_DEATH) inWorld.setTooltip(tip("Plays only the effect on the stage, seen from the side.\n"
					+ "The Camera, Screen and Respawn steps show your whole death from your own eyes."));
			else inWorld.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Plays it for real on a stage high above you. Only you can see it.\n"
							+ "The settings come back by themselves when it's done.")));
			Button stage = this.addRenderableWidget(Button.builder(Component.literal("Stage settings"),
					button -> Screens.open(new StageSettingsScreen(this, pendingHoverBoxes))).bounds(bx + 2 * bw + gap + arrowGap, y, bw, 20).build());
			stage.setTooltip(tip("How Preview on stage looks: camera angle and distance, time, weather, crosshair, chat, quality and sound."));
			int rw = 110, rx = left() + (2 * half() + 4 - rw) / 2, ry = this.height - 52;
			int yesX = 0, noX = 0;
			if (confirmingReset && !pickingSound) { // the question sits on the right, so the warning has room on its left
				int right = left() + 2 * half() + 4;
				noX = right - 34;
				yesX = noX - 38;
				rw = 90;
				rx = yesX - 4 - rw;
			}
			String question = target == Target.MY_DEATH ? "Reset all steps?" : "Are you sure?";
			Button resetTab = this.addRenderableWidget(Button.builder(Component.literal(confirmingReset ? question : "Reset tab"), button -> {
				confirmingReset = true;
				this.rebuildWidgets();
			}).bounds(rx, ry, rw, 20).build());
			resetTab.setTooltip(tip(target == Target.MY_DEATH
					? "Puts every step of My own death back to default: Effect, Camera, Screen and Respawn." : "Puts this tab back to default."));
			resetTab.active = !confirmingReset;
			setVisible(resetTab, !pickingSound);
			resetWarningX = confirmingReset && !pickingSound ? rx - 4 : -1;
			resetWarningY = ry + 1;
			resetWarningAll = target == Target.MY_DEATH;
			if (confirmingReset && !pickingSound) {
				this.addRenderableWidget(Button.builder(Component.literal("Yes").withStyle(ChatFormatting.RED), button -> {
					confirmingReset = false;
					lastPreset = null;
					if (target == Target.MY_DEATH) pendingOwnDeath = new ModConfig.OwnDeathSettings(); // every step...
					copyInto(ModConfig.defaultFor(target), pending.get(target));                        // ...and the effect
					previews.get(target).restart(false);
					this.rebuildWidgets();
				}).bounds(yesX, ry, 34, 20).build());
				this.addRenderableWidget(Button.builder(Component.literal("No"), button -> {
					confirmingReset = false;
					this.rebuildWidgets();
				}).bounds(noX, ry, 34, 20).build());
			}
			resetTab.setTooltip(tip(target == Target.MY_DEATH
					? "Puts every step of My own death back to default: Effect, Camera, Screen and Respawn." : "Puts this tab back to default."));
			// zoom: small, in the bottom right corner of the preview box
			int zw = 90;
			ValueSlider zoom = this.addRenderableWidget(new ValueSlider(px2 - zw - 3, previewY2() - 23, zw, 20, "Zoom", 40, 250, 10,
					v -> v + "%", () -> ModConfig.get().previewZoom, v -> ModConfig.get().previewZoom = v, () -> {
			}));
			zoom.setTooltip(tip("How close the box preview is."));
		}

		// Done and Cancel: bottom left under the settings (in the middle on the General tab)
		int y = this.height - 28;
		int bw = tab == null ? 150 : half();
		int x = tab == null ? this.width / 2 - bw - 3 : left();
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> saveAndClose()).bounds(x, y, bw, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> closeWithoutAsking())
				.bounds(x + bw + (tab == null ? 6 : 4), y, bw, 20).build());
	}

	/** Copies all values into an existing settings object (the preview keeps pointing to it). */
	private static void copyInto(ModConfig.TargetSettings from, ModConfig.TargetSettings to) {
		to.style = from.style;
		to.stopInPlace = from.stopInPlace;
		to.durationTicks = from.durationTicks;
		to.colorMode = from.colorMode;
		to.color = from.color;
		to.particleAmount = from.particleAmount;
		to.particleSpeed = from.particleSpeed;
		to.effectSize = from.effectSize;
		to.soundVolume = from.soundVolume;
		to.soundMode = from.soundMode;
		to.customSound = from.customSound;
	}

	private static String hex(int rgb) {
		return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
	}

	private static Integer parseHex(String text) {
		String t = text.trim();
		if (t.startsWith("#")) t = t.substring(1);
		if (!t.matches("[0-9a-fA-F]{6}")) return null;
		return Integer.parseInt(t, 16);
	}

	/** Done: keeps every change and closes. */
	void saveAndClose() {
		ModConfig config = ModConfig.get();
		config.enabled = pendingEnabled;
		config.masterVolume = pendingMasterVolume;
		config.showIn = pendingShowIn;
		config.effectLimit = pendingEffectLimit;
		config.hoverBoxes = pendingHoverBoxes;
		pending.forEach((target, settings) -> config.targets.put(target, settings.copy()));
		config.ownDeath = pendingOwnDeath.copy();
		ModConfig.save();
		closeWithoutAsking();
	}

	/** True if anything was changed since the settings opened (and Done wasn't clicked yet). */
	private boolean hasChanges() {
		ModConfig config = ModConfig.get();
		if (config.enabled != pendingEnabled || config.masterVolume != pendingMasterVolume || config.showIn != pendingShowIn
				|| config.effectLimit != pendingEffectLimit || config.hoverBoxes != pendingHoverBoxes) return true;
		if (!ModConfig.asJson(config.ownDeath).equals(ModConfig.asJson(pendingOwnDeath))) return true;
		for (var entry : pending.entrySet()) {
			if (!ModConfig.asJson(config.settingsFor(entry.getKey())).equals(ModConfig.asJson(entry.getValue()))) return true;
		}
		return false;
	}

	/** Esc (or anything else that closes the settings): with unsaved changes it asks first. */
	@Override
	public void onClose() {
		if (hasChanges()) {
			PreviewPanel.stopListSound();
			Screens.open(new SaveChangesScreen(this));
			return;
		}
		closeWithoutAsking();
	}

	/** Closes the settings; changes that weren't saved with Done are dropped (Cancel, Don't save). */
	void closeWithoutAsking() {
		ModConfig.previewMasterVolume = null; // back to the saved Master volume
		PreviewPanel.stopListSound();
		ModConfig.save(); // keeps the zoom (other changes only count after Done)
		Screens.open(this.lastScreen);
	}

	// ------------------------------------------------------------ drawing

	// The preview is drawn with the background, so the buttons on top of it stay visible.
	//? if >=26.4 {
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Gfx g = new Gfx(graphics);
		drawPreview(g);
		draw(g); // names, lines and notes under the widgets (so an open dropdown covers them)
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
	}
	//?}
	//? if >=26.1 <26.4 {
	/*@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractBackground(graphics, mouseX, mouseY, delta);
		Gfx g = new Gfx(graphics);
		drawPreview(g);
		draw(g); // names, lines and notes under the widgets (so an open dropdown covers them)
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}
	*///?}
	//? if <26.1 {
	/*@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.renderBackground(graphics, mouseX, mouseY, delta);
		Gfx g = new Gfx(graphics);
		drawPreview(g);
		draw(g); // names, lines and notes under the widgets (so an open dropdown covers them)
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
	}
	*///?}

	private void drawPreview(Gfx g) {
		g.headerSeparator(0, TAB_Y + 20, this.width); // vanilla line under the tabs (they sit on it)
		if (tab == null) return;
		if (resetWarningX >= 0) { // what Reset tab will do, left of it, in red (also without hover boxes)
			String[] lines = {"This resets everything", "in the \"" + tab.label + "\" tab."};
			for (int i = 0; i < 2; i++) {
				g.text(this.font, Component.literal(lines[i]), resetWarningX - this.font.width(lines[i]), resetWarningY - 1 + i * 10, 0xFFFF5555);
			}
		}
		if (stageArrowX >= 0) g.centeredText(this.font, Component.literal("→"), stageArrowX, stageArrowY, GREY);
		int px1 = previewX1(), py1 = TOP, px2 = left() + totalWidth(), py2 = previewY2();
		previews.get(tab).render(g, px1, py1, px2, py2);
		// vanilla-style line above the bottom buttons (the same texture Minecraft's own menus use)
		g.footerSeparator(0, this.height - 32, this.width);
		// and a matching up-and-down line between Cancel and the preview buttons (same two colours as Minecraft's line)
		int lineX = (left() + 2 * half() + 4 + previewX1()) / 2;
		g.fill(lineX - 1, this.height - 30, lineX, this.height, 0xBF000000);
		g.fill(lineX, this.height - 30, lineX + 1, this.height, 0x33FFFFFF);
		g.fill(px1 - 1, py1 - 1, px2 + 1, py1, 0xFF505868);
		g.fill(px1 - 1, py2, px2 + 1, py2 + 1, 0xFF505868);
		g.fill(px1 - 1, py1, px1, py2, 0xFF505868);
		g.fill(px2, py1, px2 + 1, py2, 0xFF505868);
		g.text(this.font, previews.get(tab).title(), px1 + 4, py1 + 4, 0xFFC0C8D8);
		if (tab == Target.MY_DEATH && ownDeathPage == 0 && !pickingSound) {
			for (var part : this.font.split(Component.literal("Only the effect. Camera, Screen and Respawn show your whole death on the stage."), px2 - px1 - 8)) {
				py1 += 10;
				g.text(this.font, part, px1 + 4, py1 + 4, 0xFF909AAA);
			}
		}
	}

	private void draw(Gfx g) {
		g.centeredText(this.font, this.title, this.width / 2, 5, WHITE);


		if (tab == null) {
			// Home: sections with a line and a name, over the two columns
			int col = 150, x1 = this.width / 2 - col - 2;
			for (int lineY : panelLines) g.footerSeparator(x1, lineY, 2 * col + 4);
			for (Object[] t : panelTitles) g.text(this.font, Component.literal((String) t[0]), x1, (int) t[1], SECTION);
			if (hoverNoteY >= 0) {
				g.text(this.font, Component.literal("← Shows a small help box"), hoverNoteX, hoverNoteY, GREY);
				g.text(this.font, Component.literal("when you hover a setting."), hoverNoteX + 12, hoverNoteY + 10, GREY);
			}
			if (homeInfoY >= 0) {
				int ly = homeInfoY;
				var lines = aboutLines(2 * col + 4);
				for (var line : lines) {
					g.text(this.font, line, x1, ly, GREY);
					ly += 10;
				}
				// a line from "...watch the tutorial above." up to the Tutorial button, ending in an arrow
				if (!lines.isEmpty() && tutorialButtonY >= 0) {
					int endX = x1 + this.font.width(lines.get(aboutTutorialLine)) + 3;
					int lineY = homeInfoY + aboutTutorialLine * 10 + 4;
					int sideX = x1 + 2 * col + 4 + 8;
					int buttonY = tutorialButtonY + 10;
					g.fill(endX, lineY, sideX + 1, lineY + 1, 0xFFFF5555);          // right, along the text
					g.fill(sideX, buttonY, sideX + 1, lineY + 1, 0xFFFF5555);       // up, beside everything
					g.fill(x1 + 2 * col + 6, buttonY, sideX + 1, buttonY + 1, 0xFFFF5555); // left, to the button
					for (int i = 0; i < 3; i++) {                             // arrow tip pointing at the button
						g.fill(x1 + 2 * col + 6 + i, buttonY - i, x1 + 2 * col + 7 + i, buttonY + 1 + i, 0xFFFF5555);
					}
				}
			}
			return;
		}

		// the line at the top of the tab: whose deaths it's for
		if (!pickingSound && tabAboutY >= 0) {
			int ty = tabAboutY;
			for (var part : this.font.split(Component.literal(tab.about), panelWidth())) {
				g.text(this.font, part, left(), ty, GREY);
				ty += 10;
			}
		}

		// My own death: a line under Preset, arrows between the steps, and what the open step is about
		if (tab == Target.MY_DEATH && !pickingSound && timelineLineY >= 0) {
			g.footerSeparator(left(), timelineLineY, panelWidth());
			for (int ax : timelineArrows) g.centeredText(this.font, Component.literal("→"), ax, timelineArrowY, GREY);
			int ay = ownDeathAboutY;
			for (var part : this.font.split(Component.literal(STEP_ABOUT[ownDeathPage]), panelWidth())) {
				g.text(this.font, part, left(), ay, GREY);
				ay += 10;
			}
			g.footerSeparator(left(), aboutLineY, panelWidth()); // between the timeline and the settings
		}

		ModConfig.TargetSettings s = pending.get(tab);
		if (pickingSound) {
			drawSoundListExtras(g);
			return;
		}
		// sections: a line and a name, only where they're in view (the settings can scroll)
		int bottom = panelBottom(), d = scrollShift();
		for (int lineY0 : panelLines) {
			int lineY = lineY0 + d;
			if (lineY >= panelTop && lineY + 2 <= bottom) g.footerSeparator(left(), lineY, panelWidth());
		}
		for (Object[] t : panelTitles) {
			int ty = (int) t[1] + d;
			if (ty >= panelTop && ty + 9 <= bottom) g.text(this.font, Component.literal((String) t[0]), left(), ty, SECTION);
		}
		int colourNoteY = this.colourNoteY + d, soundHintY = this.soundHintY + d, swatchY = this.swatchY + d;
		if (this.colourNoteY >= 0 && colourNoteY >= panelTop && colourNoteY + 9 <= bottom && s.style.usesColor && s.colorMode != ColorMode.CUSTOM) {
			String note = s.colorMode == ColorMode.AUTO ? "Default: the style's own colours" : "Rainbow: every particle a random colour";
			g.text(this.font, Component.literal(note), left(), colourNoteY, DARK_GREY);
		}
		int particlesNoteY = this.particlesNoteY + d;
		if (this.particlesNoteY >= 0) {
			int py = particlesNoteY;
			if (!particlesWarning.isEmpty()) { // Minecraft's own setting hides some: red
				if (py >= panelTop && py + 9 <= bottom) g.text(this.font, Component.literal(particlesWarning), left(), py, 0xFFFF5555);
				py += 10;
			}
			if (py >= panelTop && py + 9 <= bottom) g.text(this.font, Component.literal(particlesNote), left(), py, DARK_GREY);
		}
		if (this.soundHintY >= 0 && soundHintY >= panelTop && soundHintY + 9 <= bottom) {
			if (s.customSound.startsWith("rogos-death-animations:my.") && !MySounds.packOn()) {
				// one of your own sounds, but its resource pack is turned off
				g.text(this.font, Component.literal("Sound pack is off, this custom sound won't play."), soundHintX, soundHintY, 0xFFFF5555);
			} else {
				g.text(this.font, Component.literal("↑ Click to change").withStyle(ChatFormatting.UNDERLINE), soundHintX, soundHintY, GREY);
			}
		}
		if (this.swatchY >= 0 && swatchY >= panelTop && swatchY + 20 <= bottom) {
			g.fill(swatchX, swatchY, swatchX + 20, swatchY + 20, 0xFFA0A0A0);       // light frame, like a text box
			g.fill(swatchX + 1, swatchY + 1, swatchX + 19, swatchY + 19, 0xFF000000);
			int colour = swatchColor == null ? s.color : swatchColor.getAsInt();
			g.fill(swatchX + 2, swatchY + 2, swatchX + 18, swatchY + 18, 0xFF000000 | (colour & 0xFFFFFF));
		}
		if (ownDeathHelpY >= 0) drawOwnDeathHelp(g);
	}

	private int soundTabsLineY = -1, soundAboutY = -1;
	/** the little arrow from Preview on stage to Stage settings */
	private int stageArrowX = -1, stageArrowY = -1;
	/** Reset tab was clicked: it asks "Are you sure?" with Yes / No */
	private boolean confirmingReset = false;
	private int resetWarningX = -1, resetWarningY;
	private boolean resetWarningAll;

	private int reloadButtonX = -1, reloadButtonY = -1;

	private void drawSoundListExtras(Gfx g) {
		// the line under the tabs, and what this list is
		if (soundTabsLineY >= 0) g.headerSeparator(left(), soundTabsLineY, panelWidth());
		String about = switch (soundCategory) {
			case SUGGESTED -> "Minecraft sounds we picked that fit a death.";
			case EXTRA -> "Sounds that aren't from Minecraft, made for this mod.";
			case ALL -> "Every sound in Minecraft.";
			case OWN -> "Your own custom sounds. They can be anything!";
			case FAVORITES -> "Sounds you starred.";
		};
		boolean packWarning = soundCategory == SoundCategory.OWN && !MySounds.packOn();
		if (packWarning && soundAboutY >= 0) {
			// red warning, with a red line down to the Reload custom sounds button
			int red = 0xFFFF5555;
			g.text(this.font, Component.literal("Sound pack is off, custom sounds won't play."), left(), soundAboutY, red);
			String second = "Press Reload custom sounds";
			g.text(this.font, Component.literal(second), left(), soundAboutY + 12, red);
			int lineY = soundAboutY + 16, startX = left() + this.font.width(second) + 3;
			if (reloadButtonX > startX) {
				g.fill(startX, lineY, reloadButtonX + 1, lineY + 1, red);                // right, along the text
				g.fill(reloadButtonX, lineY, reloadButtonX + 1, reloadButtonY - 2, red); // down to the button
				for (int i = 0; i < 3; i++) {                                            // arrow tip
					g.fill(reloadButtonX - i, reloadButtonY - 3 - i, reloadButtonX + 1 + i, reloadButtonY - 2 - i, red);
				}
			}
		} else if (soundAboutY >= 0) {
			g.text(this.font, Component.literal(about), left(), soundAboutY, GREY);
		}
		int listTop = soundCategory == SoundCategory.OWN ? ownListTop : soundAboutY + 14; // where the list starts
		int x2 = left() + panelWidth();
		if (soundCategory == SoundCategory.OWN && shownSounds.isEmpty() && search.isBlank()) {
			int y = ownListTop + 6;
			String[] lines = {"No custom sounds yet.",
					"1. Press Open folder and put .ogg files in it.",
					"2. Press Reload custom sounds.",
					"Only .ogg works (Audacity can convert mp3/wav).",
					"Sounds you add are only on your computer."};
			for (int i = 0; i < lines.length; i++) {
				g.text(this.font, Component.literal(lines[i]), left(), y + i * 12, i == 0 ? WHITE : GREY);
			}
			return;
		}
		if (shownSounds.isEmpty() && soundCategory == SoundCategory.FAVORITES && search.isBlank()) {
			g.text(this.font, Component.literal("No favorites yet."), left(), listTop + 6, WHITE);
			g.text(this.font, Component.literal("Click the ☆ next to a sound to add it here."), left(), listTop + 18, GREY);
			return;
		}
		if (shownSounds.isEmpty()) {
			g.text(this.font, Component.literal("No sounds found."), left(), listTop + 6, GREY);
			return;
		}
	}
}
