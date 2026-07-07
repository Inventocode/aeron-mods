package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicReference;

public class AdvancedPlayerData {
    private PlaybackMode playbackMode;
    private final IOMode ioMode;
    private final RedstoneMode redstoneMode;
    private VolumeData volumeData;

    public IOMode getIoMode() {
        return ioMode;
    }

    public RedstoneMode getRedstoneMode() {
        return redstoneMode;
    }

    public VolumeData getVolumeData() {
        return volumeData;
    }

    public void setVolumeData(VolumeData volumeData) {
        this.volumeData = volumeData;
    }

    public void setVolumeData(float volume, boolean isEnder) {
        this.volumeData = new VolumeData(volume, isEnder, volumeData.hasParticle(), volumeData.hasLyric());
    }

    public void setVolumeData(float volume) {
        this.volumeData = new VolumeData(volume, volumeData.isEnder(), volumeData.hasParticle(), volumeData.hasLyric());
    }

    public void setVolumeData(boolean isEnder) {
        this.volumeData = new VolumeData(volumeData.volume(), isEnder, volumeData.hasParticle(), volumeData.hasLyric());
    }

    public void setParticle(boolean hasParticle){
        this.volumeData = new VolumeData(volumeData.volume(), volumeData.isEnder(), hasParticle, volumeData.hasLyric());
    }

    public void setLyric(boolean hasLyric){
        this.volumeData = new VolumeData(volumeData.volume(), volumeData.isEnder(), volumeData.hasParticle(), hasLyric);
    }

    public PlaybackMode getPlaybackMode() {
        return playbackMode;
    }

    public void setPlaybackMode(PlaybackMode playbackMode) {
        this.playbackMode = playbackMode;
    }

    private AdvancedPlayerData(PlaybackMode playbackMode, IOMode ioMode, RedstoneMode redstoneMode, VolumeData volumeData){
        this.playbackMode = playbackMode;
        this.ioMode = ioMode;
        this.redstoneMode = redstoneMode;
        this.volumeData = volumeData;
    }

    public AdvancedPlayerData(){
        this.playbackMode = PlaybackMode.LIST_REPEAT;
        this.ioMode = new IOMode();
        this.redstoneMode = new RedstoneMode();
        this.volumeData = VolumeData.INSTANCE;
    }

    public static void save(@NotNull CompoundTag tag, @NotNull AdvancedPlayerData data){
        CODEC.encodeStart(NbtOps.INSTANCE, data)
                .result()
                .ifPresent(dataTag -> tag.put("advanced_player_data", dataTag));
    }

    @NotNull
    public static AdvancedPlayerData load(@NotNull CompoundTag tag){
        AtomicReference<AdvancedPlayerData> instance = new AtomicReference<>();
        if(tag.contains("advanced_player_data", Tag.TAG_COMPOUND)){
            CODEC.parse(NbtOps.INSTANCE, tag.get("advanced_player_data"))
                    .result()
                    .ifPresent(instance::set);
        }else{
            instance.set(new AdvancedPlayerData());
        }
        return instance.get();
    }

    public static final Codec<AdvancedPlayerData> CODEC = RecordCodecBuilder.create(advancedPlayerDataInstance -> advancedPlayerDataInstance.group(
            PlaybackMode.CODEC.fieldOf("playback_mode").forGetter(AdvancedPlayerData::getPlaybackMode),
            IOMode.CODEC.fieldOf("io_mode").forGetter(AdvancedPlayerData::getIoMode),
            RedstoneMode.CODEC.fieldOf("redstone_mode").forGetter(AdvancedPlayerData::getRedstoneMode),
            VolumeData.CODEC.fieldOf("volume_data").forGetter(AdvancedPlayerData::getVolumeData)
    ).apply(advancedPlayerDataInstance, AdvancedPlayerData::new));
    // Codec，轻而易举啊！
}
