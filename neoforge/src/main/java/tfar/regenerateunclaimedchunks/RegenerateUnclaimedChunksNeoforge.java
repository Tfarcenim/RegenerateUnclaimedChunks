package tfar.regenerateunclaimedchunks;


import com.minecolonies.api.colony.IColonyManager;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import tfar.regenerateunclaimedchunks.util.ChunkRegeneration;
import xaero.pac.common.server.api.OpenPACServerAPI;

import java.util.ArrayList;
import java.util.List;

@Mod(Constants.MOD_ID)
public class RegenerateUnclaimedChunksNeoforge {

    public RegenerateUnclaimedChunksNeoforge(IEventBus eventBus) {

        // This method is invoked by the NeoForge mod loader when it is ready
        // to load your mod. You can access NeoForge and Common code in this
        // project.

        // Use NeoForge to bootstrap the Common mod.
        RegenerateUnclaimedChunks.init();

        NeoForge.EVENT_BUS.addListener(this::chunkLoad);
        NeoForge.EVENT_BUS.addListener(this::serverStarted);
        NeoForge.EVENT_BUS.addListener(this::playerJoin);
    }

    static List<ChunkPos> chunks = new ArrayList<>();

    void chunkLoad(ChunkEvent.Load event) {
        ChunkAccess chunk = event.getChunk();
        boolean newChunk = event.isNewChunk();
        Level level = chunk.getLevel();
        if (!newChunk && level instanceof ServerLevel serverLevel) {
            //check for claims
                level.getServer().execute(() -> {
                    //ChunkRegeneration.regenerateChunks(serverLevel, chunk.getPos(), 0);
                    chunks.add(chunk.getPos());
                });
        }
    }

    void playerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        MinecraftServer server = player.getServer();
        ServerLevel overworld = server.overworld();
        for (ChunkPos pos : chunks) {
            if (shouldRegenerate(overworld, pos)) {
                ChunkRegeneration.regenerateChunks(overworld, pos, 0);
            }
        }
        chunks.clear();
    }

    void serverStarted(ServerStartedEvent event) {

    }

    public static boolean isChunkClaimed(ServerLevel level, ResourceKey<Level> dimKey, ChunkPos chunkPos) {
        // Early exit and return true if no chunk claim mod is installed. Because claimed chunks are ignored,
        // this will prevent inadvertently resetting a world when none of the compatible options are included.
        if (!ModIntegration.ANY) return true;

        List<String> claimedBy = new ArrayList<>();

        boolean claimed;

        if (ModIntegration.ftbchunks.loaded) {
            claimed = FTBChunksAPI.api().getManager().getChunk(new ChunkDimPos(dimKey, chunkPos)) != null;
            if (claimed) {
                claimedBy.add("FTB CHUNKS");
            }
        }

        if (ModIntegration.minecolonies.loaded) {
            claimed = IColonyManager.getInstance().getClaimData(dimKey, chunkPos) != null;
            if (claimed) {
                claimedBy.add("MINECOLONIES");
            }
        }

        if (ModIntegration.openpartiesandclaims.loaded) {
            claimed = OpenPACServerAPI
                    .get(level.getServer())
                    .getServerClaimsManager()
                    .get(dimKey.location(), chunkPos.x, chunkPos.z) != null;

            if (claimed) {
                claimedBy.add("OPEN PARTIES AND CLAIMS");
            }
        }

        if (!claimedBy.isEmpty()) {
            // debugMessage(level, chunkPos, claimedBy);
            return true;
        } else {
            return false;
        }
    }

    public static boolean shouldRegenerate(ServerLevel level, ChunkPos chunkPos) {
        ResourceKey<Level> dimKey = level.dimension();

        if (isChunkClaimed(level, dimKey, chunkPos)) return false;

        return true;
    }
}