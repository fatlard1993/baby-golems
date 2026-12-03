package justfatlard.baby_golems.integration;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.block_tip.api.BlockTipApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/**
 * A baby golem on the card: called a baby, with how far it has grown as a green bar over its health
 * (the colour the card fills for a growing crop) and how many ingots that is in words.
 *
 * <p>Compiled against block-tip's API and guarded at the call site by a mod-loaded check, so a
 * server without it never loads this class.
 */
public final class BabyGolemTips {
	private BabyGolemTips() {}

	private static final String GROWTH_COLOR = "#FF5CC23A";

	public static void register() {
		BlockTipApi.nameEntity(BabyGolemTips::name);
		BlockTipApi.meterEntity(BabyGolemTips::growth);
		BlockTipApi.describeEntity(BabyGolemTips::fed);
	}

	/** A golem somebody has named keeps its name. */
	public static String name(Entity entity, ServerPlayer player) {
		if (!Babies.is(entity) || entity.hasCustomName()) return null;
		return "Baby " + entity.getName().getString();
	}

	public static BlockTipApi.Meter growth(Entity entity, ServerPlayer player) {
		if (!Babies.is(entity)) return null;
		return new BlockTipApi.Meter(Babies.grown((Mob) entity), GROWTH_COLOR);
	}

	public static String fed(Entity entity, ServerPlayer player) {
		if (!Babies.is(entity)) return null;
		Kind kind = Kind.of(entity);
		return "Fed " + Babies.fed((Mob) entity) + "/" + kind.ingotsToGrow() + " "
			+ new ItemStack(kind.ingot()).getHoverName().getString() + "s";
	}
}
