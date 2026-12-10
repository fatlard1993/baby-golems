package justfatlard.baby_golems.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.attachment.AttachmentRegistryImpl;
import net.minecraft.resources.Identifier;

/**
 * A baby's fed count and a parent's breeding cooldown are known to the game as soon as the mod has
 * started, before any world is opened. The world a server starts on reads its golems before anything
 * else would load the classes holding them, and an attachment not yet registered is thrown away as
 * unknown: the first babies loaded after a restart stopped being babies.
 *
 * <p>Runs first, before any test opens a world, and names the attachments by id rather than through
 * the mod's classes, since touching those would register them and hide the fault. Cheap enough to
 * run at every level.
 */
public final class AttachmentsRegisteredAtStart implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		for (String path : new String[] {"fed", "ready_at"}) {
			Identifier id = Identifier.fromNamespaceAndPath(Kit.MOD_ID, path);
			Kit.check(AttachmentRegistryImpl.get(id) != null,
				id + " is not registered once the mod has started: a golem read from a save before it is loses it");
		}
		Kit.passed("AttachmentsRegisteredAtStart");
	}
}
