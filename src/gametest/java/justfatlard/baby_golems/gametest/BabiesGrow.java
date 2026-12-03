package justfatlard.baby_golems.gametest;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.block_tip.api.BlockTipApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static justfatlard.baby_golems.gametest.Kit.check;

/**
 * A baby grows by the ingot and by nothing else: a step of size, health and strength for each one
 * of its own metal, mending a quarter of its health as it goes, until the last makes it a grown one
 * at its kind's full size (nine for copper, twenty-four for iron and gold). It refuses another metal,
 * and an ingot it has no room to grow into. The block-tip card calls it a baby and shows how far it
 * has grown.
 */
public final class BabiesGrow implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kind[] kinds = Kit.kinds();
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos yard = Kit.yard(level, player.blockPosition(), 8, 4);
				for (int i = 0; i < kinds.length; i++) grows(level, player, kinds[i], yard.offset(i * 5 - 5, 0, 0));
				refusesWithoutRoom(level, player, yard.offset(0, 0, 3));
				return null;
			});
		});
		Kit.passed("BabiesGrow");
	}

	private static void grows(ServerLevel level, ServerPlayer player, Kind kind, BlockPos at) {
		String name = Kit.name(kind);
		Mob baby = Kit.spawn(level, kind, at, 0, 0, false);
		double fullScale = baby.getAttributeValue(Attributes.SCALE);
		double fullHealth = baby.getMaxHealth();
		Babies.born(baby);
		card(player, baby, kind, 0);

		ItemStack wrong = new ItemStack(kind == Kind.IRON ? Items.GOLD_INGOT : Items.IRON_INGOT);
		check(!Kit.give(player, baby, wrong).consumesAction(), name + "'s baby grew on " + wrong.getItem());
		check(player.getMainHandItem().getCount() == 1, name + "'s baby used up " + wrong.getItem());

		baby.setHealth(1F);
		check(Kit.give(player, baby, new ItemStack(kind.ingot())).consumesAction(), name + "'s baby did not take its ingot");
		check(player.getMainHandItem().isEmpty(), name + "'s ingot was not used up");
		check(Babies.fed(baby) == 1, name + "'s baby has been fed " + Babies.fed(baby) + " after one ingot");
		double step = Babies.sizeAt(1F / kind.ingotsToGrow());
		check(Kit.near(baby.getAttributeValue(Attributes.SCALE), fullScale * step),
			name + "'s baby is scale " + baby.getAttributeValue(Attributes.SCALE) + " after one ingot, not " + fullScale * step);
		check(Kit.near(baby.getHealth(), 1 + baby.getMaxHealth() / 4), name + "'s ingot mended " + (baby.getHealth() - 1));

		double before = baby.getAttributeValue(Attributes.SCALE);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(kind.ingot(), 64));
		for (int fed = 2; fed < kind.ingotsToGrow(); fed++) {
			check(Kit.give(player, baby, player.getMainHandItem()).consumesAction(), name + "'s baby refused ingot " + fed);
			check(baby.getAttributeValue(Attributes.SCALE) > before, name + "'s baby did not grow on ingot " + fed);
			before = baby.getAttributeValue(Attributes.SCALE);
			check(Babies.is(baby), name + "'s baby grew up after " + fed + " of " + kind.ingotsToGrow());
		}
		card(player, baby, kind, kind.ingotsToGrow() - 1);
		check(Kit.give(player, baby, player.getMainHandItem()).consumesAction(), name + "'s baby refused its last ingot");
		check(player.getMainHandItem().getCount() == 64 - (kind.ingotsToGrow() - 1), name + " ate the wrong number of ingots");

		check(!Babies.is(baby) && !baby.hasAttached(Babies.FED), name + "'s baby is still a baby after " + kind.ingotsToGrow() + " ingots");
		check(Kit.near(baby.getAttributeValue(Attributes.SCALE), fullScale), name + " grew up to scale " + baby.getAttributeValue(Attributes.SCALE));
		check(Kit.near(baby.getMaxHealth(), fullHealth), name + " grew up to max health " + baby.getMaxHealth());
		Holder<Attribute> attack = Attributes.ATTACK_DAMAGE;
		if (baby.getAttribute(attack) != null) {
			check(Kit.near(baby.getAttributeValue(attack), baby.getAttributeBaseValue(attack)), name + " grew up still weak");
		}
		InteractionResult grownUp = Kit.give(player, baby, new ItemStack(kind.ingot()));
		check(!grownUp.consumesAction(), name + " grown took an ingot as growth");
		if (FabricLoader.getInstance().isModLoaded("block-tip")) {
			check(BlockTipApi.nameForEntity(baby, player) == null, name + " grown is still called " + BlockTipApi.nameForEntity(baby, player));
		}
	}

	/**
	 * A baby iron golem eleven ingots in stands just under two blocks tall; the twelfth would make it
	 * just over. Under a two-block ceiling it refuses the twelfth, keeping both the ingot and its size,
	 * and takes it once the ceiling is gone.
	 */
	private static void refusesWithoutRoom(ServerLevel level, ServerPlayer player, BlockPos at) {
		Mob baby = Kit.spawn(level, Kind.IRON, at, 0, 0, false);
		Babies.born(baby);
		baby.setAttached(Babies.FED, 11);
		Babies.applySize(baby);
		check(baby.getBbHeight() < 2F, "an eleven-ingot baby is " + baby.getBbHeight() + " tall");
		BlockPos ceiling = baby.blockPosition().above(2);
		level.setBlockAndUpdate(ceiling, Blocks.STONE.defaultBlockState());

		check(Kit.give(player, baby, new ItemStack(Items.IRON_INGOT)) == InteractionResult.FAIL,
			"a baby with no room to grow did not refuse the ingot");
		check(player.getMainHandItem().getCount() == 1, "a baby with no room to grow used up the ingot");
		check(Babies.fed(baby) == 11, "a baby with no room to grow was fed");

		level.setBlockAndUpdate(ceiling, Blocks.AIR.defaultBlockState());
		check(Kit.give(player, baby, new ItemStack(Items.IRON_INGOT)).consumesAction(), "a baby given room did not take the ingot");
		check(Babies.fed(baby) == 12, "a baby given room was not fed");
	}

	/** What the card says about a baby this many ingots in, where block-tip is installed. */
	private static void card(ServerPlayer player, Mob baby, Kind kind, int fed) {
		if (!FabricLoader.getInstance().isModLoaded("block-tip")) return;
		String name = Kit.name(kind);
		String called = BlockTipApi.nameForEntity(baby, player);
		check(("Baby " + baby.getName().getString()).equals(called), name + "'s baby is called " + called + " on the card");
		String detail = BlockTipApi.detailForEntity(baby, player);
		String expected = "Fed " + fed + "/" + kind.ingotsToGrow() + " " + new ItemStack(kind.ingot()).getHoverName().getString() + "s";
		check(expected.equals(detail), name + "'s baby's card says " + detail + ", not " + expected);
		BlockTipApi.Meter meter = BlockTipApi.meterFor(baby, player);
		check(meter != null && Kit.near(meter.fill(), Babies.grown(baby)), name + "'s card bar is " + meter);
		System.out.println("[baby-golems test] card: " + called + " | " + detail + " | " + meter);
	}
}
