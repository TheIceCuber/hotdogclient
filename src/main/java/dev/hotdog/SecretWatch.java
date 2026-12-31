package dev.hotdog;

import dev.hotdog.core.BloodRun;
import dev.hotdog.core.RunClock;
import dev.hotdog.core.SecretTally;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

import java.util.Set;

/** Notices your own secrets the way Odin and NoammAddons do: clicks, pickups and bat deaths. */
public final class SecretWatch {
    private static final String ESSENCE = "2865274b-3097-394e-8149-ec629c72d850";
    private static final String KEY = "fed95410-aba1-39df-9b95-1d4f361eb66e";
    private static final Set<String> ITEMS = Set.of(
        "Health Potion VIII Splash Potion", "Healing Potion 8 Splash Potion", "Healing Potion VIII Splash Potion",
        "Healing VIII Splash Potion", "Healing 8 Splash Potion", "Decoy", "Inflatable Jerry", "Spirit Leap", "Trap",
        "Training Weights", "Defuse Kit", "Dungeon Chest Key", "Treasure Talisman", "Revive Stone",
        "Architect's First Draft", "Secret Dye", "Candycomb");

    private SecretWatch() {}

    /** Only in the clear part of a running dungeon. */
    private static boolean counting() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null && client.level != null
            && HotdogClient.CLOCK.state() == RunClock.State.RUNNING && HotdogClient.inDungeon
            && HotdogClient.RUN.state() != BloodRun.State.BOSS
            && !BloodRun.outsideMap(client.player.getX(), client.player.getZ());
    }

    /** Called from the network thread, before the game removes the item. */
    public static void onTake(int entityId) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        try {
            onItem(client.level.getEntity(entityId));
        } catch (RuntimeException e) {
            // Reading the world off the game thread can rarely fail; never disconnect over it.
            e.printStackTrace();
        }
    }

    /** Also called when an item disappears next to you, in case no pickup packet arrives. */
    public static void onItem(Entity entity) {
        if (!(entity instanceof ItemEntity item)) return;
        String name = item.getItem().getHoverName().getString().replaceAll("§.", "");
        if (!ITEMS.contains(name)) return;
        Minecraft.getInstance().execute(() -> {
            if (counting() && item.distanceToSqr(Minecraft.getInstance().player) <= 36) {
                HotdogClient.SECRETS.add(SecretTally.Type.ITEM, Integer.toString(item.getId()));
            }
        });
    }

    public static void onSound(ClientboundSoundPacket packet) {
        if (packet.getSound().value() != SoundEvents.BAT_DEATH) return;
        double x = packet.getX(), y = packet.getY(), z = packet.getZ();
        Minecraft.getInstance().execute(() -> {
            if (!counting() || Minecraft.getInstance().player.distanceToSqr(x, y, z) > 144) return;
            HotdogClient.SECRETS.add(SecretTally.Type.BAT, BlockPos.containing(x, y, z).toShortString());
        });
    }

    public static void onUse(BlockPos pos) {
        if (!counting()) return;
        Minecraft client = Minecraft.getInstance();
        BlockState state = client.level.getBlockState(pos);
        SecretTally.Type type = null;
        if (state.getBlock() == Blocks.CHEST || state.getBlock() == Blocks.TRAPPED_CHEST) {
            type = SecretTally.Type.CHEST;
        } else if (state.getBlock() instanceof SkullBlock
                && client.level.getBlockEntity(pos) instanceof SkullBlockEntity skull
                && skull.getOwnerProfile() != null) {
            String owner = String.valueOf(skull.getOwnerProfile().partialProfile().id());
            if (owner.equals(ESSENCE)) type = SecretTally.Type.ESSENCE;
            if (owner.equals(KEY)) type = SecretTally.Type.KEY;
        }
        if (type != null) HotdogClient.SECRETS.add(type, pos.toShortString());
    }
}
