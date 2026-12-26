package rogo.deathanimations.client;

import net.minecraft.ChatFormatting;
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
		SUGGESTED("Suggested"), EXTRA("Extra"), ALL("Minecraft"), OWN("Custom sounds"), FAVORITES("Favorites");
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
	/** My own death tab: 4 = presets (first), 0 = the death effect, 1 = camera, 2 = death screen & screen effects, 3 = text */
	private int ownDeathPage = 4;
	private String lastPreset = null;
	private int ownDeathHelpY = -1;
	private int ownDeathEffectsLabelY = -1;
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
		ownDeathEffectsLabelY = -1;
		presetsLineY = -1;
		soundRows.clear();
		starButtons.clear();
		panelLines.clear();
		panelTitles.clear();
		contentBottom = 0;
		panelTop = TOP;
		colourNoteY = -1;
		homeInfoY = -1;
		swatchY = -1;
		stageArrowX = -1;
		hoverNoteY = -1;
		addTabs();
		if (tab == null) initGeneral();
		else if (pickingSound) initSoundList(tab);
		else initTarget(tab);
		addBottomButtons();
		if (!pendingHoverBoxes) {
			for (var child : this.children()) if (child instanceof AbstractWidget w) w.setTooltip(null);
		}
		// the page got shorter (colour box closed): don't stay scrolled past the end
		if (panelScroll > maxScroll()) {
			panelScroll = maxScroll();
			this.rebuildWidgets();
		}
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
	private int colourNoteY = -1;
	/** the small square that shows the colour, next to the colour code (-1 = none) */
	private int swatchX = -1, swatchY = -1;

	private int maxScroll() {
		return Math.max(0, contentBottom - panelBottom());
	}

	/** Adds a widget to the scrolling settings part: hidden while it's scrolled out of view. */
	private <T extends AbstractWidget> T panel(T widget) {
		this.addRenderableWidget(widget);
		contentBottom = Math.max(contentBottom, widget.getY() + widget.getHeight() + panelScroll);
		if (widget.getY() < panelTop || widget.getY() + widget.getHeight() > panelBottom()) setVisible(widget, false);
		return widget;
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
				v -> v == 0 ? "Off" : v + "%", () -> pendingMasterVolume, v -> pendingMasterVolume = v, () -> {
		}));
		volume.setTooltip(tip("Volume of every sound the mod plays, on top of each tab's own volume."));
		CycleButton<ShowIn> showIn = this.addRenderableWidget(CycleButton.builder((ShowIn v) -> Component.literal(v.label), pendingShowIn)
				.withValues(ShowIn.values())
				.create(x2, y, col, 20, Component.literal("Works in"), (button, value) -> pendingShowIn = value));
		showIn.setTooltip(tip("Where the mod does anything: everywhere, only in singleplayer, or only on servers."));
		y += ROW;
		List<Integer> limits = new ArrayList<>(List.of(0, 3, 5, 10, 20));
		if (!limits.contains(pendingEffectLimit)) limits.add(pendingEffectLimit);
		CycleButton<Integer> limit = this.addRenderableWidget(CycleButton.builder(
						(Integer n) -> Component.literal(n == 0 ? "No limit" : n + " at once"), pendingEffectLimit)
				.withValues(limits)
				.create(x1, y, col, 20, Component.literal("Effect limit"), (button, value) -> pendingEffectLimit = value));
		limit.setTooltip(tip("How many deaths can have an effect at the same time.\n"
				+ "Extra ones get the normal Minecraft death. Helps in big fights.\nYour own death always plays."));
		Button reset = this.addRenderableWidget(Button.builder(Component.literal("Reset everything").withStyle(ChatFormatting.RED),
				b -> Screens.open(new ResetScreen(this, lastScreen))).bounds(x2, y, col, 20).build());
		reset.setTooltip(tip("Puts every setting of the mod back to default. You have to type confirm first."));
		y += ROW;

		// ---- Tutorial: Rogo's videos, and the hover boxes
		y = homeSection("Tutorial", y);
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

		// ---- About: what the mod is, and where to look when you're stuck
		y = homeSection("About", y);
		homeInfoY = y;
	}

	private int homeInfoY = -1;
	private int tutorialButtonY = -1;

	/** The About text on Home, wrapped to the width. */
	private List<net.minecraft.util.FormattedCharSequence> aboutLines(int width) {
		List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
		String[] parts = {
				"Changes how deaths look: your kills, other players' deaths, mobs, and your own death. "
						+ "Each tab has its own style, colours, sound and preview.",
				"Everything is only on your screen. Visual only, safe for PvP.",
				"Stuck, or not sure what something does? Watch the tutorial above."};
		for (String part : parts) lines.addAll(this.font.split(Component.literal(part), width));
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

		if (target == Target.MY_DEATH) {
			// five pages: presets (one click), then the details: effect, camera, screen, text
			int fifth = (w - 8) / 5;
			addPageButton("Presets", 4, x, y, fifth);
			addPageButton("Effect", 0, x + (fifth + 2), y, fifth);
			addPageButton("Camera", 1, x + 2 * (fifth + 2), y, fifth);
			addPageButton("Screen", 2, x + 3 * (fifth + 2), y, fifth);
			addPageButton("Text", 3, x + 4 * (fifth + 2), y, w - 4 * (fifth + 2));
			y += ROW + 6; // a line under the page buttons (drawn in draw())
			panelTop = y;
			if (ownDeathPage == 4) {
				initOwnDeathPresets(y);
				return;
			}
			if (ownDeathPage == 1) {
				initOwnDeathCamera(y);
				return;
			}
			if (ownDeathPage == 2) {
				initOwnDeathScreen(y);
				return;
			}
			if (ownDeathPage == 3) {
				initOwnDeathText(y);
				return;
			}
		}

		y -= panelScroll;

		// ---- Style
		y = section("Style", y, false);
		CycleButton<DeathStyle> styleButton = panel(CycleButton.builder((DeathStyle st) -> Component.literal(st.label), s.style)
				.withValues(DeathStyle.values())
				.create(x, y, w, 20, Component.literal("Style"), (button, value) -> {
					s.style = value;
					preview.restart(false);
					this.rebuildWidgets(); // some settings only apply to some styles
				}));
		styleButton.setTooltip(tip(style.description()));
		y += ROW;
		CycleButton<Boolean> motion = panel(CycleButton.builder(
						(Boolean inPlace) -> Component.literal(inPlace ? "Stop in place" : "Keep moving"), s.stopInPlace)
				.withValues(true, false)
				.displayOnlyValue()
				.create(x, y, half, 20, Component.literal("Motion"), (button, value) -> {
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
		duration.setTooltip(tip("How long the effect lasts."));
		duration.active = !style.hidesBody;
		y += ROW;

		// ---- Particles
		y = section("Particles", y, true);
		ValueSlider amount = panel(new ValueSlider(x, y, half, 20, "Amount", 0, 300, 10,
				v -> v + "%", () -> s.particleAmount, v -> s.particleAmount = v, changed));
		amount.setTooltip(tip("How many particles. 0% = none."));
		ValueSlider speed = panel(new ValueSlider(x2, y, half, 20, "Speed", 25, 300, 5,
				v -> v + "%", () -> s.particleSpeed, v -> s.particleSpeed = v, changed));
		speed.setTooltip(tip("How fast the particles fly out."));
		y += ROW;
		ValueSlider size = panel(new ValueSlider(x, y, half, 20, "Size", 25, 300, 5,
				v -> v + "%", () -> s.effectSize, v -> s.effectSize = v, changed));
		size.setTooltip(tip("How big the effect is: bigger particles that spread further."));
		amount.active = speed.active = style.hasParticles;
		size.active = style.hasParticles || style == DeathStyle.LAUNCH;
		y += ROW;

		// ---- Colour: mode | colour code | open / close the colour box
		y = section("Colour", y, true);
		CycleButton<ColorMode> mode = panel(CycleButton.builder((ColorMode m) -> Component.literal(m.label), s.colorMode)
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
		CycleButton<SoundMode> soundMode = panel(CycleButton.builder((SoundMode m) -> Component.literal(m.label), s.soundMode)
				.withValues(SoundMode.values())
				.create(x, y, half, 20, Component.literal("Sound"), (button, value) -> {
					s.soundMode = value;
					changed.run();
					this.rebuildWidgets(); // shows or hides the "your sound" button
				}));
		soundMode.setTooltip(tip("Default: the style's own sound.\nVanilla: Minecraft's death sound.\nCustom: pick any sound.\nOff: silent."));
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
		volume.setTooltip(tip("Volume of this tab's sound (Master volume on Home counts too)."));
		volume.active = (style.hasSound && s.soundMode == SoundMode.DEFAULT) || s.soundMode == SoundMode.CUSTOM;
	}

	// ------------------------------------------------------------ my own death: camera & screen


	private void addPageButton(String label, int page, int x, int y, int width) {
		Component text = ownDeathPage == page
				? Component.literal(label).withStyle(ChatFormatting.YELLOW) : Component.literal(label);
		this.addRenderableWidget(Button.builder(text, button -> {
			ownDeathPage = page;
			this.rebuildWidgets();
		}).bounds(x, y, width, 20).build());
	}

	private void initOwnDeathCamera(int y) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		int x = left(), half = half(), x2 = left() + half + 4, w = panelWidth();

		this.addRenderableWidget(CycleButton.builder((CameraMode m) -> Component.literal(m.label), o.camera)
				.withValues(CameraMode.values())
				.create(x, y, w, 20, Component.literal("Camera"), (button, value) -> {
					o.camera = value;
					this.rebuildWidgets();
				}));
		y += ROW;

		ValueSlider distance = this.addRenderableWidget(new ValueSlider(x, y, half, 20, "Distance", 2, 20, 1,
				v -> v + " blocks", () -> o.cameraDistance, v -> o.cameraDistance = v, () -> {
		}));
		ValueSlider speed = this.addRenderableWidget(new ValueSlider(x2, y, half, 20, "Speed", 25, 300, 5,
				v -> v + "%", () -> o.cameraSpeed, v -> o.cameraSpeed = v, () -> {
		}));
		distance.active = o.camera != CameraMode.FIRST_PERSON && o.camera != CameraMode.LOOK_AT_KILLER;
		speed.active = o.camera != CameraMode.FIRST_PERSON;
		y += ROW;

		this.addRenderableWidget(CycleButton.builder((RespawnAnimation r) -> Component.literal(r.label), o.respawnAnim)
				.withValues(RespawnAnimation.values())
				.create(x, y, w, 20, Component.literal("Respawn animation"), (button, value) -> o.respawnAnim = value));
		y += ROW;
		ownDeathHelpY = y + 4;
	}

	private void initOwnDeathScreen(int y) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		int x = left(), half = half(), x2 = left() + half + 4, w = panelWidth();

		CycleButton<Boolean> screenButton = this.addRenderableWidget(CycleButton.builder(
						(Boolean custom) -> Component.literal(custom ? "Cinematic" : "Vanilla"), o.customScreen)
				.withValues(true, false)
				.create(x, y, w, 20, Component.literal("Death screen"), (button, value) -> {
					o.customScreen = value;
					this.rebuildWidgets();
				}));
		screenButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"Cinematic: nothing in the way while you watch, the buttons come after.\n"
						+ "Vanilla: Minecraft's red death screen (the camera still works behind it).")));
		y += ROW;

		CycleButton<AutoRespawnMode> autoButton = this.addRenderableWidget(CycleButton.builder(
						(AutoRespawnMode m) -> Component.literal(m.label), o.autoRespawnMode)
				.withValues(AutoRespawnMode.values())
				.create(x, y, w, 20, Component.literal("Auto respawn"), (button, value) -> {
					o.autoRespawnMode = value;
					this.rebuildWidgets(); // the slider below changes its name
				}));
		autoButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"Server default: if the server/world has instant respawn, you respawn by itself after the animation. Otherwise the buttons.\n"
						+ "On: the animation plays, fades to black and you respawn by itself (needs the Cinematic screen).\n"
						+ "Off: always the death screen with buttons, so the animation plays everywhere.")));
		y += ROW;

		// with auto respawn: when you respawn; otherwise: when the buttons show up
		boolean auto = o.autoRespawnMode == AutoRespawnMode.ON;
		ValueSlider delay = this.addRenderableWidget(new ValueSlider(x, y, w, 20, auto ? "Respawn after" : "Buttons after", 0, 200, 10,
				ticks -> String.format(Locale.ROOT, "%.1fs", ticks / 20.0), () -> o.buttonDelayTicks, v -> o.buttonDelayTicks = v, () -> {
		}));
		delay.active = o.customScreen;
		y += ROW + 6;

		// screen effects while you're dead
		ownDeathEffectsLabelY = y;
		y += 12;
		this.addRenderableWidget(new ValueSlider(x, y, half, 20, "Black & white", 0, 100, 25,
				SettingsScreen::percentOrOff, () -> o.grayPercent, v -> o.grayPercent = v, () -> {
		}));
		this.addRenderableWidget(new ValueSlider(x2, y, half, 20, "Blur", 0, 100, 25,
				SettingsScreen::percentOrOff, () -> o.blurPercent, v -> o.blurPercent = v, () -> {
		}));
		y += ROW;
		this.addRenderableWidget(new ValueSlider(x, y, half, 20, "Red edge", 0, 100, 5,
				SettingsScreen::percentOrOff, () -> o.redEdgePercent, v -> o.redEdgePercent = v, () -> {
		}));
		this.addRenderableWidget(new ValueSlider(x2, y, half, 20, "Darken", 0, 100, 5,
				SettingsScreen::percentOrOff, () -> o.darkenPercent, v -> o.darkenPercent = v, () -> {
		}));
		y += ROW;
		ownDeathHelpY = y + 4;
	}

	private void initOwnDeathPresets(int y) {
		int x = left(), w = panelWidth();
		// which one is on: a preset if your settings are exactly that preset, otherwise Custom
		OwnDeathPresets.Preset on = OwnDeathPresets.matching(pending.get(Target.MY_DEATH), pendingOwnDeath);
		lastPreset = on == null ? null : on.name();

		Component customLabel = on == null
				? Component.literal("Custom").withStyle(ChatFormatting.YELLOW) : Component.literal("Custom");
		Button custom = this.addRenderableWidget(Button.builder(customLabel, b -> {
			ownDeathPage = 0; // your own settings: start on the Effect page
			this.rebuildWidgets();
		}).bounds(x, y, w, 20).build());
		custom.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"Your own settings. Changing anything on the other pages makes it Custom.")));
		y += 22;
		presetsLineY = y + 3; // a line between Custom and the presets
		y += 8;

		for (OwnDeathPresets.Preset preset : OwnDeathPresets.ALL) {
			Component label = preset == on
					? Component.literal(preset.name()).withStyle(ChatFormatting.YELLOW)
					: Component.literal(preset.name());
			Button button = this.addRenderableWidget(Button.builder(label, b -> {
				preset.apply().apply(pending.get(Target.MY_DEATH), pendingOwnDeath);
				previews.get(Target.MY_DEATH).restart(false);
				this.rebuildWidgets();
			}).bounds(x, y, w, 20).build());
			button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(preset.description())));
			y += 22;
		}
		ownDeathHelpY = y + 4;
	}

	private int presetsLineY = -1;

	private static String percentOrOff(int value) {
		return value == 0 ? "Off" : value + "%";
	}

	// ---- big text page

	private static final String[] TEXT_PRESETS = {"ELIMINATED", "GAME OVER", "DEFEATED", "GG", "KO", "R.I.P."};
	private static final String TEXT_OFF = "Off", TEXT_CUSTOM = "Your own";

	private void initOwnDeathText(int y) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		int x = left(), half = half(), x2 = left() + half + 4, w = panelWidth();

		java.util.List<String> choices = new java.util.ArrayList<>();
		choices.add(TEXT_OFF);
		choices.addAll(java.util.List.of(TEXT_PRESETS));
		choices.add(TEXT_CUSTOM);
		String current = o.deathText.isBlank() ? TEXT_OFF
				: java.util.List.of(TEXT_PRESETS).contains(o.deathText) ? o.deathText : TEXT_CUSTOM;
		this.addRenderableWidget(CycleButton.builder((String c) -> Component.literal(c), current)
				.withValues(choices)
				.create(x, y, w, 20, Component.literal("Big text"), (button, value) -> {
					if (value.equals(TEXT_OFF)) o.deathText = "";
					else if (value.equals(TEXT_CUSTOM)) o.deathText = customTextMemory.isBlank() ? "YOUR TEXT" : customTextMemory;
					else o.deathText = value;
					this.rebuildWidgets();
				}));
		y += ROW;

		if (current.equals(TEXT_CUSTOM)) {
			EditBox box = this.addRenderableWidget(new EditBox(this.font, x, y, w, 20, Component.literal("Your text")));
			box.setMaxLength(32);
			box.setValue(o.deathText);
			box.setResponder(text -> {
				o.deathText = text;
				customTextMemory = text;
			});
			y += ROW;
		}

		boolean textOn = !o.deathText.isBlank();
		CycleButton<TextAnimation> anim = this.addRenderableWidget(CycleButton.builder((TextAnimation a) -> Component.literal(a.label), o.textAnimation)
				.withValues(TextAnimation.values())
				.create(x, y, half, 20, Component.literal("Animation"), (button, value) -> o.textAnimation = value));
		anim.active = textOn;
		ValueSlider size = this.addRenderableWidget(new ValueSlider(x2, y, half, 20, "Size", 50, 300, 10,
				v -> v + "%", () -> o.textSize, v -> o.textSize = v, () -> {
		}));
		y += ROW;

		this.addRenderableWidget(new ValueSlider(x, y, half, 20, "Shows after", 0, 60, 5,
				ticks -> String.format(Locale.ROOT, "%.2fs", ticks / 20.0), () -> o.textDelayTicks, v -> o.textDelayTicks = v, () -> {
		}));
		this.addRenderableWidget(CycleButton.builder((KillerInfo k) -> Component.literal(k.label), o.killerInfo)
				.withValues(KillerInfo.values())
				.create(x2, y, half, 20, Component.literal("Killer"), (button, value) -> o.killerInfo = value));
		y += ROW;

		// the same colour choice as the effects: Auto (red) / Custom (colour box + code) / Rainbow
		CycleButton<ColorMode> colorMode = this.addRenderableWidget(CycleButton.builder((ColorMode m) -> Component.literal(m.label), o.textColorMode)
				.withValues(ColorMode.values())
				.create(x, y, half, 20, Component.literal("Colour"), (button, value) -> {
					o.textColorMode = value;
					this.rebuildWidgets();
				}));
		colorMode.active = textOn;
		if (textOn && o.textColorMode == ColorMode.CUSTOM) {
			hexBox = this.addRenderableWidget(new EditBox(this.font, x2, y, half, 20, Component.literal("Colour code")));
			hexBox.setMaxLength(7);
			hexBox.setValue(hex(o.textColor));
			hexBox.setResponder(text -> {
				if (updatingColor) return;
				Integer parsed = parseHex(text);
				if (parsed == null) return;
				o.textColor = parsed;
				updatingColor = true;
				if (picker != null) picker.setColor(parsed);
				updatingColor = false;
			});
			int pickerY = y + ROW;
			int pickerHeight = Math.min(80, panelBottom() - pickerY);
			if (pickerHeight >= 40) {
				picker = this.addRenderableWidget(new ColorPickerWidget(x, pickerY, w, pickerHeight, o.textColor, rgb -> {
					o.textColor = rgb;
					if (hexBox != null) {
						updatingColor = true;
						hexBox.setValue(hex(rgb));
						updatingColor = false;
					}
				}));
				y = pickerY + pickerHeight - ROW;
			}
		}
		y += ROW;
		ownDeathHelpY = y + 4;
	}

	/** what you typed for "Your own", kept while you click through the other texts */
	private String customTextMemory = "";

	private void addToggle(String label, boolean value, java.util.function.Consumer<Boolean> setter, int x, int y, int width) {
		this.addRenderableWidget(CycleButton.onOffBuilder(value)
				.create(x, y, width, 20, Component.literal(label), (button, v) -> setter.accept(v)));
	}

	private void drawOwnDeathHelp(Gfx g) {
		ModConfig.OwnDeathSettings o = pendingOwnDeath;
		String camera = switch (o.camera) {
			case FIRST_PERSON -> "Camera stays in your eyes, like normal.";
			case PULL_BACK -> "Camera pulls back and up, looking at your body.";
			case FLY_UP -> "Camera rises up and tips forward to look down.";
			case CIRCLE -> "Camera slowly circles around your body.";
			case LOOK_AT_KILLER -> "You turn to look at whoever killed you.";
		};
		String screen = switch (o.autoRespawnMode) {
			case ON -> o.customScreen ? "Fades to black and respawns you by itself." : "Auto respawn On needs the Cinematic screen.";
			case OFF -> "Always shows the death screen, even where respawn is instant.";
			case SERVER_DEFAULT -> "Follows the server: if it has instant respawn, you respawn by itself after the animation.";
		};
		if (presetsLineY >= 0 && ownDeathPage == 4) {
			g.footerSeparator(left(), presetsLineY, panelWidth());
		}
		if (ownDeathEffectsLabelY >= 0 && ownDeathPage == 2) {
			g.text(this.font, Component.literal("While you're dead:"), left(), ownDeathEffectsLabelY, WHITE);
		}
		int y = ownDeathHelpY;
		String freeze = "While you're dead, everything around you freezes in place.";
		String[] lines = switch (ownDeathPage) {
			case 1 -> new String[]{camera, freeze, "Preview on stage shows your whole death from your own eyes."};
			case 3 -> new String[]{"Killer info shows who killed you, or what (Gravity, Lava...).",
					"In the preview it shows you."};
			case 4 -> new String[]{lastPreset == null ? "Pick a look with one click. Hover to see what it does."
					: "\"" + lastPreset + "\" is on. Changing anything on the other pages makes it Custom.",
					"Presets don't change your death screen or auto respawn."};
			default -> new String[]{screen, "Hover the buttons for more. Preview on stage shows it all."};
		};
		for (String line : lines) {
			for (var part : this.font.split(Component.literal(line), panelWidth())) {
				g.text(this.font, part, left(), y, GREY);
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
		searchBox.setHint(Component.literal("Search sounds...").withStyle(EditBox.SEARCH_HINT_STYLE));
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
					"Put your .ogg sound files in this folder, then press Reload.")));
			reloadButtonX = x + half + 4 + half / 2;
			reloadButtonY = y;
			Button reload = this.addRenderableWidget(Button.builder(Component.literal("Reload custom sounds"), b -> {
				MySounds.buildAndReload();
				scroll = 0;
				this.rebuildWidgets(); // the red warning goes away once the pack is on
			}).bounds(x + half + 4, y, half, 20).build());
			reload.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Loads the files from the folder (a few seconds of loading, like F3+T).")));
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
			panelScroll = Math.max(0, Math.min(maxScroll(), panelScroll - (int) Math.signum(scrollY) * 16));
			this.rebuildWidgets();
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
		//? if >=26.1 {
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
					? "The camera can only be previewed on the stage." : "Plays it in this box.")));
			here.active = !cameraPage;
			Button inWorld = this.addRenderableWidget(Button.builder(Component.literal("Preview on stage"), button -> {
				PreviewPanel.stopListSound();
				if (cameraPage) WorldPreview.startAsYou(pending.get(Target.MY_DEATH), pendingOwnDeath, this);
				else WorldPreview.start(pending.get(target), target == Target.MOBS, this);
			}).bounds(bx + bw + gap, y, bw, 20).build());
			if (cameraPage) inWorld.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Plays your death on the stage, from your own eyes: the effect, the camera and the respawn animation.\n"
							+ "Only you can see it. Esc stops it.")));
			else inWorld.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Plays it for real on a stage high above you. Only you can see it.\n"
							+ "Esc stops it. The settings come back by themselves.")));
			Button stage = this.addRenderableWidget(Button.builder(Component.literal("Stage settings"),
					button -> Screens.open(new StageSettingsScreen(this, pendingHoverBoxes))).bounds(bx + 2 * bw + gap + arrowGap, y, bw, 20).build());
			stage.setTooltip(tip("How Preview on stage is filmed: angle, distance, time of day..."));
			int rw = 110, rx = left() + (2 * half() + 4 - rw) / 2, ry = this.height - 52;
			Button resetTab = this.addRenderableWidget(Button.builder(Component.literal(confirmingReset ? "Are you sure?" : "Reset tab"), button -> {
				confirmingReset = true;
				this.rebuildWidgets();
			}).bounds(rx, ry, rw, 20).build());
			resetTab.setTooltip(tip(target == Target.MY_DEATH && ownDeathPage != 0
					? "Puts the camera, screen and text pages back to default." : "Puts this tab back to default."));
			resetTab.active = !confirmingReset;
			setVisible(resetTab, !pickingSound);
			if (confirmingReset && !pickingSound) {
				this.addRenderableWidget(Button.builder(Component.literal("Yes").withStyle(ChatFormatting.RED), button -> {
					confirmingReset = false;
					lastPreset = null;
					if (target == Target.MY_DEATH && ownDeathPage != 0) pendingOwnDeath = new ModConfig.OwnDeathSettings();
					else copyInto(ModConfig.defaultFor(target), pending.get(target));
					previews.get(target).restart(false);
					this.rebuildWidgets();
				}).bounds(rx + rw + 4, ry, 36, 20).build());
				this.addRenderableWidget(Button.builder(Component.literal("No"), button -> {
					confirmingReset = false;
					this.rebuildWidgets();
				}).bounds(rx + rw + 44, ry, 36, 20).build());
			}
			resetTab.setTooltip(tip(target == Target.MY_DEATH && ownDeathPage != 0
					? "Puts the camera, screen and text pages back to default." : "Puts this tab back to default."));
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
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			ModConfig config = ModConfig.get();
			config.enabled = pendingEnabled;
			config.masterVolume = pendingMasterVolume;
			config.showIn = pendingShowIn;
			config.effectLimit = pendingEffectLimit;
			config.hoverBoxes = pendingHoverBoxes;
			pending.forEach((target, settings) -> config.targets.put(target, settings.copy()));
			config.ownDeath = pendingOwnDeath.copy();
			ModConfig.save();
			this.onClose();
		}).bounds(x, y, bw, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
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

	@Override
	public void onClose() {
		PreviewPanel.stopListSound();
		ModConfig.save(); // keeps the zoom (other changes only count after Done)
		Screens.open(this.lastScreen);
	}

	// ------------------------------------------------------------ drawing

	// The preview is drawn with the background, so the buttons on top of it stay visible.
	//? if >=26.1 {
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		drawPreview(new Gfx(graphics));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		draw(new Gfx(graphics));
	}
	//?} else {
	/*@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.renderBackground(graphics, mouseX, mouseY, delta);
		drawPreview(new Gfx(graphics));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		draw(new Gfx(graphics));
	}
	*///?}

	private void drawPreview(Gfx g) {
		g.headerSeparator(0, TAB_Y + 20, this.width); // vanilla line under the tabs (they sit on it)
		if (tab == null) return;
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
					int endX = x1 + this.font.width(lines.get(lines.size() - 1)) + 3;
					int lineY = ly - 6;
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

		// My own death: a line under the page buttons
		if (tab == Target.MY_DEATH && !pickingSound) g.footerSeparator(left(), TOP + ROW + 1, panelWidth());

		ModConfig.TargetSettings s = pending.get(tab);
		if (ownDeathHelpY >= 0) {
			drawOwnDeathHelp(g);
			return;
		}
		if (pickingSound) {
			drawSoundListExtras(g);
			return;
		}
		// sections: a line and a name, only where they're in view (the settings can scroll)
		int bottom = panelBottom();
		for (int lineY : panelLines) {
			if (lineY >= panelTop && lineY + 2 <= bottom) g.footerSeparator(left(), lineY, panelWidth());
		}
		for (Object[] t : panelTitles) {
			int ty = (int) t[1];
			if (ty >= panelTop && ty + 9 <= bottom) g.text(this.font, Component.literal((String) t[0]), left(), ty, SECTION);
		}
		if (colourNoteY >= panelTop && colourNoteY + 9 <= bottom && s.style.usesColor && s.colorMode != ColorMode.CUSTOM) {
			String note = s.colorMode == ColorMode.AUTO ? "Default: the style's own colours" : "Rainbow: every particle a random colour";
			g.text(this.font, Component.literal(note), left(), colourNoteY, DARK_GREY);
		}
		if (soundHintY >= panelTop && soundHintY + 9 <= bottom) {
			if (s.customSound.startsWith("rogos-death-animations:my.") && !MySounds.packOn()) {
				// one of your own sounds, but its resource pack is turned off
				g.text(this.font, Component.literal("Sound pack is off, this custom sound won't play."), soundHintX, soundHintY, 0xFFFF5555);
			} else {
				g.text(this.font, Component.literal("↑ Click to change").withStyle(ChatFormatting.UNDERLINE), soundHintX, soundHintY, GREY);
			}
		}
		if (swatchY >= panelTop && swatchY + 20 <= bottom) {
			g.fill(swatchX, swatchY, swatchX + 20, swatchY + 20, 0xFFA0A0A0);       // light frame, like a text box
			g.fill(swatchX + 1, swatchY + 1, swatchX + 19, swatchY + 19, 0xFF000000);
			g.fill(swatchX + 2, swatchY + 2, swatchX + 18, swatchY + 18, 0xFF000000 | (s.color & 0xFFFFFF));
		}
		// scroll bar on the right edge of the settings while they're longer than the screen
		int max = maxScroll();
		if (max > 0) {
			int trackX = left() + panelWidth() + 2, trackTop = panelTop, trackH = bottom - panelTop;
			int barH = Math.max(16, trackH * trackH / (trackH + max));
			int barY = trackTop + (trackH - barH) * panelScroll / max;
			g.fill(trackX, trackTop, trackX + 2, bottom, 0x40FFFFFF);
			g.fill(trackX, barY, trackX + 2, barY + barH, 0xFFC0C0C0);
		}
	}

	private int soundTabsLineY = -1, soundAboutY = -1;
	/** the little arrow from Preview on stage to Stage settings */
	private int stageArrowX = -1, stageArrowY = -1;
	/** Reset tab was clicked: it asks "Are you sure?" with Yes / No */
	private boolean confirmingReset = false;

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
