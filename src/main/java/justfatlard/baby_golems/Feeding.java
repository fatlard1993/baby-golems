package justfatlard.baby_golems;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/**
 * What a golem does with what it is handed: a block of its metal puts a grown one in love, an
 * ingot of it grows a baby, and its spawn egg hatches one.
 *
 * <p>Ahead of the golem's own use of the item, so an iron ingot given to a baby iron golem grows it
 * rather than only mending it, and a gold ingot does the same for a baby gold golem. Given to a grown
 * one, an ingot mends it as it always has.
 */
final class Feeding {
	private Feeding() {}

	static void register() {
		UseEntityCallback.EVENT.register(Feeding::onUse);
	}

	private static InteractionResult onUse(Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit) {
		if (!(level instanceof ServerLevel server) || !(entity instanceof Mob golem) || player.isSpectator()) return InteractionResult.PASS;
		Kind kind = Kind.of(golem);
		if (kind == null) return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);

		// Answered as SUCCESS_SERVER, which has the server swing the player's arm: a client without
		// this mod predicted nothing for these items and would not swing it on its own.
		if (held.getItem() instanceof SpawnEggItem && SpawnEggItem.spawnsEntity(held, golem.getType())) {
			return hatch(server, player, golem, held);
		}
		if (kind.breedsWith().test(held)) {
			if (!Love.canFallInLove(golem)) return InteractionResult.PASS;
			held.consume(1, player);
			Love.fallInLove(server, golem);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (!Babies.is(golem)) return InteractionResult.PASS;
		if (held.is(kind.ingot())) return feed(server, player, golem, kind, held);
		if (kind.notForBabies().test(held)) {
			player.sendOverlayMessage(Component.translatableWithFallback(
				"message.baby-golems-justfatlard.too_young", "Too young for that"));
			return InteractionResult.FAIL;
		}
		return InteractionResult.PASS;
	}

	/**
	 * A spawn egg used on a golem of its kind hatches a newborn beside it, as an egg used on an animal
	 * does. The game's own egg path asks the offspring to be a baby, which a golem has no way to
	 * say yes to, so it hatches nothing; this answers first.
	 */
	private static InteractionResult hatch(ServerLevel level, Player player, Mob golem, ItemStack egg) {
		Mob baby = Babies.newbornBeside(level, golem, EntitySpawnReason.SPAWN_ITEM_USE);
		if (baby == null) return InteractionResult.PASS;
		baby.applyComponentsFromItemStack(egg);
		level.addFreshEntityWithPassengers(baby);
		egg.consume(1, player);
		return InteractionResult.SUCCESS_SERVER;
	}

	/**
	 * One ingot: a step of growth, and a quarter of its health mended, which is what an iron ingot
	 * does for an iron golem. The last ingot grows it up.
	 */
	private static InteractionResult feed(ServerLevel level, Player player, Mob baby, Kind kind, ItemStack ingot) {
		int fed = Babies.fed(baby) + 1;
		if (!Babies.roomToGrow(baby, Math.min(1F, (float) fed / kind.ingotsToGrow()))) {
			player.sendOverlayMessage(Component.translatableWithFallback(
				"message.baby-golems-justfatlard.no_room", "No room to grow here"));
			// Refused, rather than passed on: a baby iron golem would otherwise take the ingot as a mend.
			return InteractionResult.FAIL;
		}
		ingot.consume(1, player);

		boolean grownUp = fed >= kind.ingotsToGrow();
		if (grownUp) {
			Babies.growUp(baby);
		} else {
			baby.setAttached(Babies.FED, fed);
			Babies.applySize(baby);
		}
		baby.heal(baby.getMaxHealth() / 4F);

		baby.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, grownUp ? 0.8F : 1.2F + baby.getRandom().nextFloat() * 0.2F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, baby.getX(), baby.getY() + baby.getBbHeight() * 0.6, baby.getZ(),
			grownUp ? 20 : 5, baby.getBbWidth() * 0.5, baby.getBbHeight() * 0.3, baby.getBbWidth() * 0.5, 0.0);
		player.sendOverlayMessage(grownUp
			? Component.translatableWithFallback("message.baby-golems-justfatlard.grown", "Fully grown")
			: Component.translatableWithFallback("message.baby-golems-justfatlard.fed", "Fed %s/%s",
				fed, kind.ingotsToGrow()));
		return InteractionResult.SUCCESS_SERVER;
	}
}
