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
public class TvBlockEntity extends BlockEntity {
    private String mediaType = "youtube";
    private String url = "";

    public TvBlockEntity(BlockPos pos, BlockState state) {
        super(BunkerMod.tvEntity, pos, state);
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
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        url = input.getStringOr("url", "");
        mediaType = input.getStringOr("media_type", "youtube");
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
