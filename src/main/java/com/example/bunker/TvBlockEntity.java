package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Persists the selected TV source and synchronizes it to nearby clients. */
public class TvBlockEntity extends BlockEntity implements SpeakerHost {
    private String mediaType = "youtube";
    private String url = "";
    private final java.util.List<BlockPos> speakers = new java.util.ArrayList<>();

    public TvBlockEntity(BlockPos pos, BlockState state) {
        super(BunkerMod.tvEntity, pos, state);
    }

    @Override
    public BlockEntity entity() {
        return this;
    }

    @Override
    public java.util.List<BlockPos> speakers() {
        return speakers;
    }

    @Override
    public void addSpeaker(BlockPos pos) {
        if (speakers.size() < MAX_SPEAKERS && !speakers.contains(pos)) speakers.add(pos.immutable());
        changed();
    }

    @Override
    public boolean removeSpeaker(BlockPos pos) {
        boolean removed = speakers.remove(pos);
        if (removed) changed();
        return removed;
    }

    @Override
    public void clearSpeakers() {
        speakers.clear();
        changed();
    }

    /** Forgets speakers that were broken since they were wired. */
    @Override
    public void pruneSpeakers() {
        if (level == null) return;
        if (speakers.removeIf(p -> level.isLoaded(p) && !(level.getBlockState(p).getBlock() instanceof SpeakerBlock))) changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public String mediaType() {
        return mediaType;
    }

    public String url() {
        return url;
    }

    public void setUrl(String newUrl) {
        setMedia("youtube", newUrl);
    }

    public void setMedia(String type, String newUrl) {
        mediaType = type;
        url = newUrl;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("url", url);
        output.putString("media_type", mediaType);
        StringBuilder list = new StringBuilder();
        for (BlockPos p : speakers) list.append(p.getX()).append(',').append(p.getY()).append(',').append(p.getZ()).append(';');
        output.putString("speakers", list.toString());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        url = input.getStringOr("url", "");
        mediaType = input.getStringOr("media_type", "youtube");
        speakers.clear();
        for (String part : input.getStringOr("speakers", "").split(";")) {
            String[] xyz = part.split(",");
            if (xyz.length != 3) continue;
            try {
                speakers.add(new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
            } catch (NumberFormatException ignored) {
                // skip a damaged entry
            }
        }
        if (!mediaType.equals("youtube") && !mediaType.equals("twitch") && !mediaType.equals("picture")) {
            mediaType = "youtube";
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
