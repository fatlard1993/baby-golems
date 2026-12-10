package justfatlard.baby_golems;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Mob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Golems that breed: two grown ones given a block of their metal make a baby, and the baby grows
 * only as it is fed ingots of it. See {@link Kind} for which golems, {@link Love} for the breeding
 * and {@link Babies} for the growing.
 */
public class Main implements ModInitializer {
	public static final String MOD_ID = "baby-golems-justfatlard";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final String BLOCK_TIP = "block-tip";

	@Override
	public void onInitialize() {
		// Their attachments register as the classes load, and must be registered before the first
		// golem is read from a save, which is before anything else here would load them.
		Babies.init();
		Love.init();
		Feeding.register();
		ServerTickEvents.END_LEVEL_TICK.register(Love::tick);
		ServerLifecycleEvents.SERVER_STARTING.register(server -> Shapes.register());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Love.forgetAll());
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && Babies.is(mob)) {
				Babies.applySize(mob);
				Gentle.calm(mob);
			}
		});

		// Isolated in its own class and only reached from here: it names block-tip's types directly,
		// so it must not load without that mod.
		if (FabricLoader.getInstance().isModLoaded(BLOCK_TIP)) {
			justfatlard.baby_golems.integration.BabyGolemTips.register();
		}

		LOGGER.info("[{}] Golems breed", MOD_ID);
	}
}
