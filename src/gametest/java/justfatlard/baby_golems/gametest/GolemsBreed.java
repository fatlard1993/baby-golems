package justfatlard.baby_golems.gametest;

import java.util.List;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.baby_golems.Love;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import static justfatlard.baby_golems.gametest.Kit.check;

/**
 * Two grown golems of a kind, each given a block of their metal, walk together and make a baby: for
 * the iron golem (goals), the copper golem (a brain) and the gold golem. Copper golems make twins or
 * triplets. A weathered, waxed block
 * of copper works as well as a plain one. The baby is a newborn at half size; the parents are on
 * their cooldown and take no second block. An iron golem and a gold golem in love side by side make
 * nothing, and a baby given a block does not fall in love.
 */
public final class GolemsBreed implements FabricClientGameTest {

	/** Thirty seconds of love: long enough for any pair six blocks apart to have met. */
	private static final int GIVE_UP = 600;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kind[] kinds = Kit.kinds();
			BlockPos[] yards = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos[] at = new BlockPos[kinds.length + 1];
				for (int i = 0; i < kinds.length; i++) {
					Kind kind = kinds[i];
					at[i] = Kit.yard(level, player.blockPosition().offset(0, 0, i * 12 - 12), 6, 3);
					Mob mother = Kit.spawn(level, kind, at[i], -3, 0, true);
					Mob father = Kit.spawn(level, kind, at[i], 3, 0, true);
					ItemStack block = kind == Kind.COPPER
						? new ItemStack(Items.COPPER_BLOCK.waxed().weathered()) : blockOf(kind);
					check(Kit.give(player, mother, block).consumesAction(), Kit.name(kind) + " did not take its block");
					check(player.getMainHandItem().isEmpty(), Kit.name(kind) + "'s block was not used up");
					check(Kit.give(player, father, blockOf(kind)).consumesAction(), Kit.name(kind) + " did not take its block");
					check(Love.inLove(mother) && Love.inLove(father), Kit.name(kind) + " given blocks is not in love");
					check(!Kit.give(player, mother, blockOf(kind)).consumesAction(), Kit.name(kind) + " in love took a second block");
					check(player.getMainHandItem().getCount() == 1, Kit.name(kind) + "'s second block was used up");
				}

				// An iron golem and a gold golem: both golems, both in love, not one kind.
				at[kinds.length] = Kit.yard(level, player.blockPosition().offset(0, 0, 24), 6, 3);
				Mob iron = Kit.spawn(level, Kind.IRON, at[kinds.length], -1, 0, false);
				Mob gold = Kit.spawn(level, Kind.GOLD, at[kinds.length], 1.5, 0, false);
				Kit.give(player, iron, blockOf(Kind.IRON));
				Kit.give(player, gold, blockOf(Kind.GOLD));
				check(Love.inLove(iron) && Love.inLove(gold), "the iron and gold golems are not in love");
				return at;
			});

			long[] bornAfter = new long[kinds.length];
			for (int waited = 0; waited < GIVE_UP; waited += 20) {
				session.waitTicks(20);
				int done = 0;
				for (int i = 0; i < kinds.length; i++) {
					if (bornAfter[i] == 0 && !babies(session, yards[i]).isEmpty()) bornAfter[i] = waited + 20;
					if (bornAfter[i] != 0) done++;
				}
				if (done == kinds.length) break;
			}

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				for (int i = 0; i < kinds.length; i++) {
					Kind kind = kinds[i];
					String name = Kit.name(kind);
					List<Mob> babies = babies(level, yards[i]);
					boolean litter = kind == Kind.COPPER ? babies.size() == 2 || babies.size() == 3 : babies.size() == 1;
					check(litter, name + "s in love made " + babies.size() + " babies in " + GIVE_UP + " ticks");
					System.out.println("[baby-golems test] " + name + "s bred within " + bornAfter[i] + " ticks");
					for (Mob baby : babies) {
						check(baby.entityTags().contains(Babies.TAG), name + "'s newborn is not tagged " + Babies.TAG);
						check(baby.getType() == Kit.typeOf(kind), name + "s made a " + baby.getType());
						check(Babies.fed(baby) == 0, name + "'s newborn has been fed " + Babies.fed(baby));
						double grown = baby.getAttributeBaseValue(Attributes.SCALE);
						check(Kit.near(baby.getAttributeValue(Attributes.SCALE), grown * Babies.NEWBORN),
							name + "'s newborn is scale " + baby.getAttributeValue(Attributes.SCALE) + ", not half of " + grown);
						check(Kit.near(baby.getHealth(), baby.getMaxHealth()), name + "'s newborn is not at full health");
						check(Kit.near(baby.getMaxHealth(), baby.getAttributeBaseValue(Attributes.MAX_HEALTH) * Babies.NEWBORN),
							name + "'s newborn has max health " + baby.getMaxHealth());
						if (baby instanceof IronGolem golem) check(golem.isPlayerCreated(), name + "'s newborn is not player made");

						check(!Kit.give(player, baby, blockOf(kind)).consumesAction(), name + "'s baby took a block");
						check(!Love.inLove(baby), name + "'s baby fell in love");
					}

					for (Mob parent : grownIn(level, yards[i])) {
						check(!Love.inLove(parent), name + " is still in love after breeding");
						check(!Love.canFallInLove(parent), name + " can breed again straight away");
						check(!Kit.give(player, parent, blockOf(kind)).consumesAction(), name + " took a block on its cooldown");
					}
				}
				check(babies(level, yards[kinds.length]).isEmpty(), "an iron golem and a gold golem bred");
				return null;
			});
		});
		Kit.passed("GolemsBreed");
	}

	private static ItemStack blockOf(Kind kind) {
		if (kind == Kind.IRON) return new ItemStack(Items.IRON_BLOCK);
		if (kind == Kind.GOLD) return new ItemStack(Items.GOLD_BLOCK);
		return new ItemStack(Items.COPPER_BLOCK.weathering().unaffected());
	}

	private static List<Mob> babies(Smoke.Session session, BlockPos yard) {
		return Kit.ask(session, server -> babies(server.overworld(), yard));
	}

	private static List<Mob> babies(ServerLevel level, BlockPos yard) {
		return level.getEntitiesOfClass(Mob.class, new AABB(yard).inflate(8, 4, 5), Babies::is);
	}

	private static List<Mob> grownIn(ServerLevel level, BlockPos yard) {
		return level.getEntitiesOfClass(Mob.class, new AABB(yard).inflate(8, 4, 5),
			mob -> !Babies.is(mob) && Kind.of(mob) != null);
	}
}
