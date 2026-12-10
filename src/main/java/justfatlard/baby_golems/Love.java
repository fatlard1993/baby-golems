package justfatlard.baby_golems;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/**
 * Breeding, as animals breed: two grown golems of a kind, each given a block of their metal, look for
 * each other, walk together, and make a baby; copper golems make twins or triplets, and
 * now and then quadruplets.
 * Then neither breeds again for five minutes.
 *
 * <p>Who is in love is kept here rather than on the golem: it lasts thirty seconds, and a golem
 * that unloads in the middle of it has lost nothing worth saving. The cooldown is on the golem,
 * because five minutes outlasts a save.
 */
public final class Love {
	private Love() {}

	/** {@code Animal.inLove}'s thirty seconds. */
	static final int LOVE_TICKS = 600;
	/** The five minutes {@code Animal.spawnChildFromBreeding} sets on each parent. */
	static final int COOLDOWN_TICKS = 6000;
	/** How far a golem in love looks for another: {@code BreedGoal}'s eight blocks. */
	static final double SEEK = 8.0;
	/** Near enough to breed: within this of each other, edge to edge. */
	private static final double TOUCHING = 1.5;
	private static final int REPATH = 10;
	/** How often a copper litter is quadruplets; otherwise it is twins or triplets, evenly. */
	static final float QUADRUPLETS_CHANCE = 0.05F;

	/** The game time a grown golem may breed again. */
	public static final AttachmentType<Long> READY_AT = AttachmentRegistry.createPersistent(
		Identifier.fromNamespaceAndPath(Main.MOD_ID, "ready_at"), Codec.LONG);

	/**
	 * Loads the class, which is what registers {@link #READY_AT}. It must happen at init, or a
	 * golem read from a save before then forgets its cooldown.
	 */
	static void init() {}

	/** Golems in love, and the ticks they have left. */
	private static final Map<Mob, Integer> IN_LOVE = new IdentityHashMap<>();

	public static boolean inLove(Mob golem) {
		return IN_LOVE.containsKey(golem);
	}

	public static boolean canFallInLove(Mob golem) {
		return !Babies.is(golem) && !inLove(golem) && golem.isAlive()
			&& golem.level().getGameTime() >= golem.getAttachedOrElse(READY_AT, 0L);
	}

	static void fallInLove(ServerLevel level, Mob golem) {
		IN_LOVE.put(golem, LOVE_TICKS);
		hearts(level, golem, 7);
	}

	/** Every server tick of every level: nothing at all while nobody is in love. */
	static void tick(ServerLevel level) {
		if (IN_LOVE.isEmpty()) return;
		List<Mob> lovers = new ArrayList<>();
		for (Iterator<Map.Entry<Mob, Integer>> it = IN_LOVE.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Mob, Integer> entry = it.next();
			Mob golem = entry.getKey();
			if (golem.level() != level) continue;
			if (golem.isRemoved() || !golem.isAlive() || entry.getValue() <= 1) {
				it.remove();
				continue;
			}
			entry.setValue(entry.getValue() - 1);
			lovers.add(golem);
		}
		boolean beat = level.getGameTime() % REPATH == 0;
		for (Mob golem : lovers) {
			if (!inLove(golem)) continue;
			if (beat) hearts(level, golem, 1);
			Mob partner = partnerOf(golem, lovers);
			if (partner == null) continue;
			if (touching(golem, partner)) breed(level, golem, partner);
			else if (beat) approach(golem, partner);
		}
	}

	static void forgetAll() {
		IN_LOVE.clear();
	}

	/** The nearest other golem of its kind in love, within {@link #SEEK}. */
	private static @Nullable Mob partnerOf(Mob golem, List<Mob> lovers) {
		Mob nearest = null;
		double best = SEEK * SEEK;
		for (Mob other : lovers) {
			if (other == golem || other.getType() != golem.getType() || !inLove(other)) continue;
			double distance = other.distanceToSqr(golem);
			if (distance <= best) {
				best = distance;
				nearest = other;
			}
		}
		return nearest;
	}

	private static boolean touching(Mob a, Mob b) {
		double reach = TOUCHING + (a.getBbWidth() + b.getBbWidth()) / 2;
		return a.distanceToSqr(b) <= reach * reach;
	}

	/**
	 * Walks it toward its partner. Both ways of asking, because golems think in two ways: the iron
	 * golem by goals, which follow its navigation, and the copper golem by its brain, which goes
	 * where its walk target says. A golem that has no such memory ignores the second.
	 */
	private static void approach(Mob golem, Mob partner) {
		golem.getNavigation().moveTo(partner, 1.0);
		golem.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(partner, 1.0F, 1));
		golem.getLookControl().setLookAt(partner);
	}

	private static void breed(ServerLevel level, Mob mother, Mob father) {
		IN_LOVE.remove(mother);
		IN_LOVE.remove(father);
		long ready = level.getGameTime() + COOLDOWN_TICKS;
		mother.setAttached(READY_AT, ready);
		father.setAttached(READY_AT, ready);

		int litter = litter(Kind.of(mother), mother.getRandom());
		for (int i = 0; i < litter; i++) {
			Mob baby = Babies.newbornBeside(level, mother, EntitySpawnReason.BREEDING);
			if (baby == null) return;
			level.addFreshEntityWithPassengers(baby);
			hearts(level, baby, 7);
		}
		if (level.getGameRules().get(GameRules.MOB_DROPS)) {
			ExperienceOrb.award(level, mother.position(), mother.getRandom().nextInt(7) + 1);
		}
	}

	/** How many babies one breeding makes. */
	static int litter(@Nullable Kind kind, RandomSource random) {
		if (kind != Kind.COPPER) return 1;
		if (random.nextFloat() < QUADRUPLETS_CHANCE) return 4;
		return 2 + random.nextInt(2);
	}

	private static void hearts(ServerLevel level, Mob golem, int count) {
		level.sendParticles(ParticleTypes.HEART, golem.getX(), golem.getY() + golem.getBbHeight() + 0.3, golem.getZ(),
			count, golem.getBbWidth() * 0.4, 0.3, golem.getBbWidth() * 0.4, 0.0);
	}
}
