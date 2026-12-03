package justfatlard.baby_golems.gametest;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.baby_golems.Shapes;
import justfatlard.pandorical.gametest.Models;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import static justfatlard.baby_golems.gametest.Kit.check;

/**
 * A baby is drawn baby shaped on a client with Pandorical: told the model for how far it has grown,
 * a step on with each ingot, the model there to read, and nothing once it is grown.
 */
public final class BabiesLookLikeBabies implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			for (Kind kind : Kit.kinds()) {
				String name = Kit.name(kind);
				int last = kind.ingotsToGrow() - 1;
				int id = Kit.ask(session, server -> {
					ServerLevel level = server.overworld();
					BlockPos yard = Kit.yard(level, session.player().blockPosition().offset(0, 0, 12), 4, 3);
					Mob baby = Kit.spawn(level, kind, yard, 0, 0, false);
					Babies.born(baby);
					return baby.getId();
				});
				session.waitTicks(10);
				expect(context, id, Shapes.modelId(kind, 0), "a newborn " + name);
				readable(context, Shapes.modelId(kind, 0), name);
				readable(context, Shapes.modelId(kind, last), name);

				Kit.ask(session, server -> {
					Mob baby = (Mob) server.overworld().getEntity(id);
					check(Kit.give(session.player(), baby, new ItemStack(kind.ingot())).consumesAction(), name + " took no ingot");
					return null;
				});
				session.waitTicks(10);
				expect(context, id, Shapes.modelId(kind, 1), "a " + name + " fed once");

				Kit.ask(session, server -> {
					Mob baby = (Mob) server.overworld().getEntity(id);
					baby.setAttached(Babies.FED, last);
					Babies.applySize(baby);
					check(Kit.give(session.player(), baby, new ItemStack(kind.ingot())).consumesAction(), name + " took no last ingot");
					check(!Babies.is(baby), name + " did not grow up");
					baby.discard();
					return null;
				});
				session.waitTicks(10);
				expect(context, id, null, "a grown " + name);
				System.out.println("[baby-golems test] " + name + " drawn baby shaped, then its own shape");
			}
		});
		Kit.passed("BabiesLookLikeBabies");
	}

	private static void expect(ClientGameTestContext context, int id, Identifier model, String what) {
		Identifier drawn = context.computeOnClient(client -> Models.assigned(id));
		check(java.util.Objects.equals(drawn, model), what + " is drawn with " + drawn + ", not " + model);
	}

	private static void readable(ClientGameTestContext context, Identifier model, String name) {
		Identifier path = Identifier.fromNamespaceAndPath(model.getNamespace(), "pandorical/entity_models/" + model.getPath() + ".json");
		check(context.computeOnClient(client -> client.getResourceManager().getResource(path).isPresent()),
			name + "'s model " + path + " is not on the client");
	}
}
