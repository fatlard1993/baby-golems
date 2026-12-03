package justfatlard.baby_golems.gametest;

import java.util.List;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import static justfatlard.baby_golems.gametest.Kit.check;

/**
 * A spawn egg used on a golem of its kind hatches a newborn beside it, as an egg used on an animal
 * does, and is used up; a name on the egg goes to the baby. Another kind's egg hatches nothing there.
 */
public final class EggsHatchBabies implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			Kind[] kinds = Kit.kinds();
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				for (int i = 0; i < kinds.length; i++) {
					Kind kind = kinds[i];
					String name = Kit.name(kind);
					BlockPos yard = Kit.yard(level, player.blockPosition().offset(0, 0, i * 10 - 10), 4, 3);
					Mob adult = Kit.spawn(level, kind, yard, 0, 0, false);

					Kind other = kind == Kind.IRON ? Kind.COPPER : Kind.IRON;
					check(!Kit.give(player, adult, new ItemStack(egg(other))).consumesAction(), name + " hatched from a " + Kit.name(other) + " egg");
					check(babies(level, yard).isEmpty(), "a " + Kit.name(other) + " egg hatched a baby beside a " + name);

					ItemStack egg = new ItemStack(egg(kind));
					egg.set(DataComponents.CUSTOM_NAME, Component.literal("Pip"));
					check(Kit.give(player, adult, egg).consumesAction(), name + "'s egg did nothing on a grown one");
					check(player.getMainHandItem().isEmpty(), name + "'s egg was not used up");
					List<Mob> babies = babies(level, yard);
					check(babies.size() == 1, name + "'s egg hatched " + babies.size() + " babies");
					Mob baby = babies.getFirst();
					check(baby.getType() == adult.getType(), name + "'s egg hatched a " + baby.getType());
					check(Babies.fed(baby) == 0, name + "'s hatchling has been fed");
					check(Kit.near(baby.getAttributeValue(Attributes.SCALE), baby.getAttributeBaseValue(Attributes.SCALE) * Babies.NEWBORN),
						name + "'s hatchling is scale " + baby.getAttributeValue(Attributes.SCALE));
					check(Kit.near(baby.getHealth(), baby.getMaxHealth()), name + "'s hatchling is not at full health");
					check("Pip".equals(baby.getCustomName() == null ? null : baby.getCustomName().getString()),
						name + "'s hatchling did not take the egg's name");
					if (baby instanceof IronGolem golem) check(golem.isPlayerCreated(), name + "'s hatchling is not player made");
					check(!Babies.is(adult), "the grown " + name + " became a baby");
				}
				return null;
			});
		});
		Kit.passed("EggsHatchBabies");
	}

	private static Item egg(Kind kind) {
		if (kind == Kind.IRON) return Items.IRON_GOLEM_SPAWN_EGG;
		if (kind == Kind.COPPER) return Items.COPPER_GOLEM_SPAWN_EGG;
		return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("gold-golem-justfatlard", "gold_golem_spawn_egg"))
			.orElseThrow(() -> new AssertionError("no gold golem spawn egg"));
	}

	private static List<Mob> babies(ServerLevel level, BlockPos yard) {
		return level.getEntitiesOfClass(Mob.class, new AABB(yard).inflate(6, 4, 4), Babies::is);
	}
}
