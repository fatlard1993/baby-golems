package justfatlard.baby_golems.gametest;

import justfatlard.baby_golems.Babies;
import justfatlard.baby_golems.Kind;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Pictures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * The README's pictures, taken with {@code -Ppictures}: every kind grown, half grown and newborn,
 * side by side (`baby-golems`), and the block-tip card on a half-grown baby iron golem
 * (`baby-golem-card`).
 */
public final class GolemsPictured implements FabricClientGameTest {

	/** Between golems of one kind, and the extra between kinds. */
	private static final double STEP = 2.2;
	private static final double GAP = 1.6;

	@Override
	public void runTest(ClientGameTestContext context) {
		// Only a picture comes of this, so without -Ppictures its world is not built at all.
		if (!Pictures.wanted()) return;
		Kind[] kinds = Kit.kinds();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.waitFor(s -> PandoricalApi.isContentReady(connection.getServerPlayer()));
			Pictures.stage(context, server, Pictures.MORNING);

			Vec3[] scene = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				BlockPos ground = Pictures.ground(level, connection.getServerPlayer().getBlockX(),
					connection.getServerPlayer().getBlockZ());
				Pictures.clearAround(level, ground, 14, 6);
				Vec3 at = Vec3.atBottomCenterOf(ground);
				double width = kinds.length * 3 * STEP + (kinds.length - 1) * GAP - STEP;
				double x = at.x - width / 2;
				Vec3 cardSubject = null;
				// The camera looks along +z, which puts low x on the right of the frame: laid out
				// from the last kind, each kind grown on the right, they read iron, copper, gold, and
				// newborn to grown, left to right.
				for (int k = kinds.length - 1; k >= 0; k--) {
					Kind kind = kinds[k];
					for (int stage = 0; stage < 3; stage++) {
						Mob golem = pose(level, kind, new Vec3(x, at.y, at.z));
						if (stage > 0) Babies.born(golem);
						if (stage == 1) {
							golem.setAttached(Babies.FED, kind.ingotsToGrow() / 2);
							Babies.applySize(golem);
							if (kind == Kind.IRON) cardSubject = golem.position();
						}
						x += STEP;
					}
					x += GAP;
				}
				return new Vec3[] {at, cardSubject};
			});
			Vec3 centre = scene[0];
			context.waitTicks(20);

			Pictures.look(server, centre.add(0, 1.6, -10), centre.add(0, 1.0, 0));
			Pictures.settle(context, connection);
			System.out.println("[baby-golems test] picture " + Pictures.shoot(context, connection, "baby-golems").toAbsolutePath());

			// The card is part of the HUD the stage hid, and is not drawn for a spectator's look. The
			// ingot in hand is what the card is counting. Pandorical's badge for its welcome notice
			// would sit in the corner: it is drawn again only when the notices change, so hiding it
			// once keeps it out of the frame.
			Vec3 baby = scene[1];
			server.runCommand("gamemode creative @a");
			server.runCommand("item replace entity @a weapon.mainhand with minecraft:iron_ingot");
			server.runOnServer(s -> PandoricalApi.hud().hide(connection.getServerPlayer(), "pandorical:notices_badge"));
			context.runOnClient(client -> {
				if (client.gui.hud.isHidden()) client.gui.hud.toggle();
			});
			Pictures.look(server, baby.add(0.6, 0, -3.2), baby.add(0, 0.7, 0));
			context.waitTicks(40);
			System.out.println("[baby-golems test] picture " + Pictures.shoot(context, connection, "baby-golem-card").toAbsolutePath());
		}
		Kit.passed("GolemsPictured");
	}

	/** Still, facing -z, toward the camera. */
	private static Mob pose(ServerLevel level, Kind kind, Vec3 at) {
		Entity created = Kit.typeOf(kind).create(level, EntitySpawnReason.COMMAND);
		if (!(created instanceof Mob mob)) throw new AssertionError("could not create " + kind.type());
		mob.snapTo(at.x, at.y, at.z, 180F, 0F);
		mob.setYHeadRot(180F);
		mob.setYBodyRot(180F);
		mob.setNoAi(true);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}
}
