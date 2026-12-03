package justfatlard.baby_golems.gametest;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static justfatlard.baby_golems.gametest.Kit.check;

/**
 * A baby golem does not fight and keeps away from monsters; a grown one beside it, in the same spot,
 * goes for the zombie. A baby gold golem has no gilt: a hurt villager beside it is not mended, where
 * one beside a grown gold golem is, and it refuses a nugget.
 */
public final class BabiesAreGentle implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kind[] kinds = Kit.kinds();
			// Zombies are taken away on peaceful.
			Kit.command(session, "difficulty easy");
			session.waitTicks(2);
			int[] ids = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos babies = Kit.yard(level, player.blockPosition().offset(0, 0, -10), 8, 3);
				BlockPos grown = Kit.yard(level, player.blockPosition().offset(0, 0, 10), 8, 3);

				Mob baby = Kit.spawn(level, Kind.IRON, babies, 0, 0, true);
				Babies.born(baby);
				Zombie babysZombie = zombie(level, babies, 3);
				Mob adult = Kit.spawn(level, Kind.IRON, grown, 0, 0, true);
				Zombie adultsZombie = zombie(level, grown, 3);
				// Struck by the zombie, which a grown one would answer.
				baby.hurtServer(level, level.damageSources().mobAttack(babysZombie), 1F);

				Mob goldBaby = Kit.spawn(level, Kind.GOLD, babies, -6, 0, true);
				Babies.born(goldBaby);
				Villager nearBaby = villager(level, babies, -6, 2);
				Mob goldAdult = Kit.spawn(level, Kind.GOLD, grown, -6, 0, false);
				Villager nearAdult = villager(level, grown, -6, 2);

				check(Kit.give(player, goldBaby, new ItemStack(Items.GOLD_NUGGET)) == InteractionResult.FAIL,
					"a baby gold golem took a nugget");
				check(player.getMainHandItem().getCount() == 1, "a baby gold golem used up a nugget");
				return new int[] {baby.getId(), babysZombie.getId(), adult.getId(), adultsZombie.getId(),
					goldBaby.getId(), nearBaby.getId(), goldAdult.getId(), nearAdult.getId()};
			});
			// The furthest it gets, not where it is at the end: it flees to a random spot, and in a yard
			// three wide a spot can lie back past the zombie once it has run.
			double start = Kit.ask(session, server -> distance(server.overworld(), ids[0], ids[1]));
			double furthest = start;
			for (int i = 0; i < 12; i++) {
				session.waitTicks(10);
				furthest = Math.max(furthest, Kit.ask(session, server -> distance(server.overworld(), ids[0], ids[1])));
			}
			double fled = furthest;

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				Mob baby = (Mob) level.getEntity(ids[0]);
				Mob adult = (Mob) level.getEntity(ids[2]);
				check(adult.getTarget() == level.getEntity(ids[3]), "the grown iron golem did not go for its zombie: " + adult.getTarget());
				check(baby.getTarget() == null, "a baby iron golem took a target: " + baby.getTarget());
				System.out.println("[baby-golems test] baby kept from the zombie: " + start + " -> " + fled + " blocks at most");
				check(fled > start + 1, "a baby iron golem did not keep away from a zombie: " + start + " -> " + fled + " at most");

				Mob goldBaby = (Mob) level.getEntity(ids[4]);
				check(gilt(goldBaby) == 0, "a baby gold golem has " + gilt(goldBaby) + " gilt");
				check(goldBaby.getTarget() == null, "a baby gold golem took a target");
				Villager nearAdult = (Villager) level.getEntity(ids[7]);
				check(nearAdult.hasEffect(MobEffects.REGENERATION), "the grown gold golem did not mend its villager");
				Villager nearBaby = (Villager) level.getEntity(ids[5]);
				check(!nearBaby.hasEffect(MobEffects.REGENERATION), "a baby gold golem mended a villager");
				return null;
			});
		});
		Kit.passed("BabiesAreGentle");
	}

	/** A zombie that stands still and cannot be hurt, so whatever moves is the golem. */
	private static Zombie zombie(ServerLevel level, BlockPos at, double dx) {
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		zombie.snapTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5, 0F, 0F);
		zombie.setNoAi(true);
		zombie.setPersistenceRequired();
		// Resistance V: nothing hurts it, so a grown golem still has it as a target at the end.
		zombie.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 4));
		level.addFreshEntity(zombie);
		return zombie;
	}

	private static Villager villager(ServerLevel level, BlockPos at, double dx, double dz) {
		Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		villager.snapTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5 + dz, 0F, 0F);
		villager.setNoAi(true);
		villager.setPersistenceRequired();
		level.addFreshEntity(villager);
		villager.setHealth(5F);
		return villager;
	}

	private static double distance(ServerLevel level, int a, int b) {
		return level.getEntity(a).distanceTo(level.getEntity(b));
	}

	/** gold-golem's own reading, by name: the tests do not compile against it. */
	private static int gilt(Mob golem) {
		try {
			return (int) golem.getClass().getMethod("getGilt").invoke(golem);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("no getGilt on " + golem.getClass(), e);
		}
	}
}
