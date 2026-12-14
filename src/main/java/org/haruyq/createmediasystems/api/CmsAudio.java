package org.haruyq.createmediasystems.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Create: Media Systems' audio API, for other mods. Players put audio files (16-bit PCM WAV or Ogg Vorbis, up to
 * {@link AudioStore#MAX_FILE_BYTES}) into the world; CMS keeps them, hands every client a copy, and plays them as
 * <em>clips</em> where a mod says: at a point, all around the listener, or inside moving carriages.
 *
 * <p>Server side: {@link #clips}, {@link #play}, {@link #playAt}, {@link #stop}. Client side (screens): see
 * {@link ClientAudio}. A clip is named by its {@code key}; playing a key again replaces the clip of that key.
 */
public final class CmsAudio {
    private CmsAudio() {
    }

    /** Called by CMS itself. */
    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new AudioPackets.Catalog(AudioStore.list(player.server)));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                AudioPackets.left(player);
            }
        });
    }

    /** The audio files of the world. */
    public static List<AudioClip> clips(MinecraftServer server) {
        return AudioStore.list(server);
    }

    public static Optional<AudioClip> clip(MinecraftServer server, String id) {
        return AudioStore.list(server).stream().filter(c -> c.id().equals(id)).findFirst();
    }

    /** Tells every player the world's files, which their clients then fetch. */
    public static void sendCatalog(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(new AudioPackets.Catalog(AudioStore.list(server)));
    }

    /**
     * Plays the file {@code fileId} to {@code players} as the clip {@code key}. {@code volume} is 0 to 1;
     * {@code range} (blocks) matters to a {@link Anchor.Fixed} anchor, whose sound fades out towards it.
     * Does nothing if the file isn't stored.
     */
    public static void play(Collection<ServerPlayer> players, String key, String fileId, float volume, float range,
                            Anchor anchor) {
        if (players.isEmpty() || !AudioStore.isId(fileId)) {
            return;
        }
        var packet = new AudioPackets.PlayClip(key, fileId, Math.max(0, Math.min(1, volume)), Math.max(1, range), anchor);
        players.forEach(player -> PacketDistributor.sendToPlayer(player, packet));
    }

    /** Plays the file at {@code at} to the players of {@code level} within {@code range} blocks of it. */
    public static void playAt(ServerLevel level, Vec3 at, String key, String fileId, float volume, float range) {
        List<ServerPlayer> near = level.players().stream()
                .filter(player -> player.position().distanceToSqr(at) <= (double) range * range).toList();
        play(near, key, fileId, volume, range, new Anchor.Fixed(at));
    }

    /** Stops the clip {@code key} for {@code players}. */
    public static void stop(Collection<ServerPlayer> players, String key) {
        var packet = new AudioPackets.StopClip(key);
        players.forEach(player -> PacketDistributor.sendToPlayer(player, packet));
    }
}
