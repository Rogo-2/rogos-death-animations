package rogo.deathanimations.mixin;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets our death screen read the death message and use Minecraft's own "Title screen" button logic. */
@Mixin(DeathScreen.class)
public interface DeathScreenAccessor {
	@Accessor("causeOfDeath")
	Component rda$getCauseOfDeath();

	@Accessor("hardcore")
	boolean rda$isHardcore();

	@Invoker("handleExitToTitleScreen")
	void rda$exitToTitle();

	@Accessor("delayTicker")
	void rda$setDelayTicker(int ticks);

	@Invoker("setButtonsActive")
	void rda$setButtonsActive(boolean active);

	@Accessor("exitButtons")
	java.util.List<net.minecraft.client.gui.components.Button> rda$getExitButtons();
}
