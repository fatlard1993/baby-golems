package justfatlard.baby_golems.gametest;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import justfatlard.baby_golems.Kind;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** What the tests share: a walled yard in the sky, golems of each kind, and a hand to give them things. */
final class Kit {
	private Kit() {}

	static final String MOD_ID = "baby-golems-justfatlard";

	/** Every kind there is to test. The gold golem is gold-golem's, on the tests' runtime by build.gradle. */
	static Kind[] kinds() {
		check(FabricLoader.getInstance().isModLoaded("gold-golem-justfatlard"),
			"gold-golem is not on the test runtime: build it (mc-build gold-golem) so the gold golem is tested too");
		return new Kind[] {Kind.IRON, Kind.COPPER, Kind.GOLD};
	}

	/** Peaceful, so no monster walks in, and the player in survival, so what is given is used up. */
	static void prepare(Smoke.Session session) {
		command(session, "difficulty peaceful");
		command(session, "gamemode survival @a");
		command(session, "time set day");
		session.waitTicks(2);
	}

	static void command(Smoke.Session session, String command) {
		session.onServer(server -> server.getCommands().performPrefixedCommand(
			server.createCommandSourceStack().withPosition(session.player().position()), command));
	}

	static <T> T ask(Smoke.Session session, Function<MinecraftServer, T> question) {
		AtomicReference<T> answer = new AtomicReference<>();
		session.onServer(server -> answer.set(question.apply(server)));
		return answer.get();
	}

	/**
	 * A floating stone floor walled in four high, open to the sky above, clear of whatever the world
	 * generated, its long side running east. Returns the block a mob standing on the floor's centre
	 * occupies.
	 */
	static BlockPos yard(ServerLevel level, BlockPos near, int halfLength, int halfWidth) {
		BlockPos ground = near.offset(0, 16, 0);
		for (int dx = -halfLength - 1; dx <= halfLength + 1; dx++) {
			for (int dz = -halfWidth - 1; dz <= halfWidth + 1; dz++) {
				BlockPos at = ground.offset(dx, 0, dz);
				boolean edge = Math.abs(dx) > halfLength || Math.abs(dz) > halfWidth;
				level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
				for (int dy = 1; dy <= 6; dy++) {
					level.setBlockAndUpdate(at.above(dy), (edge && dy <= 4 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
				}
			}
		}
		return ground.above();
	}

	static EntityType<?> typeOf(Kind kind) {
		return BuiltInRegistries.ENTITY_TYPE.getOptional(kind.type())
			.orElseThrow(() -> new AssertionError("no entity type " + kind.type()));
	}

	static Mob spawn(ServerLevel level, Kind kind, BlockPos at, double dx, double dz, boolean thinking) {
		Entity created = typeOf(kind).create(level, EntitySpawnReason.COMMAND);
		if (!(created instanceof Mob mob)) throw new AssertionError("could not create " + kind.type());
		mob.snapTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5 + dz, 0F, 0F);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.COMMAND, null);
		mob.setPersistenceRequired();
		mob.setNoAi(!thinking);
		level.addFreshEntity(mob);
		return mob;
	}

	/** The player uses {@code stack} on {@code golem}, as a right click would. */
	static InteractionResult give(ServerPlayer player, Mob golem, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return UseEntityCallback.EVENT.invoker().interact(player, golem.level(), InteractionHand.MAIN_HAND, golem, null);
	}

	static String name(Kind kind) {
		return kind.type().getPath();
	}

	static boolean near(double actual, double expected) {
		return Math.abs(actual - expected) < 1.0E-4;
	}

	static void passed(String test) {
		System.out.println("[baby-golems test] PASSED " + test);
	}

	static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
