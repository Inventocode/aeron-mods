package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicReference;

public class AdvancedPlayerPlayingData {
    public boolean isPlay;
    public int index;

    private AdvancedPlayerPlayingData(boolean isPlay, int index){
        this.isPlay = isPlay;
        this.index = index;
    }

    public AdvancedPlayerPlayingData(){
        this.isPlay = false;
        this.index = 0;
    }

    private boolean isPlay() {
        return isPlay;
    }

    private int getIndex() {
        return index;
    }

    public static void save(@NotNull CompoundTag tag, @NotNull AdvancedPlayerPlayingData data){
        CODEC.encodeStart(NbtOps.INSTANCE, data)
                .result()
                .ifPresent(dataTag -> tag.put("advanced_player_playing_data", dataTag));
    }

    @NotNull
    public static AdvancedPlayerPlayingData load(@NotNull CompoundTag tag){
        AtomicReference<AdvancedPlayerPlayingData> instance = new AtomicReference<>();
        if(tag.contains("advanced_player_data", Tag.TAG_COMPOUND)){
            CODEC.parse(NbtOps.INSTANCE, tag.get("advanced_player_playing_data"))
                    .result()
                    .ifPresent(instance::set);
        }else{
            instance.set(new AdvancedPlayerPlayingData());
        }
        return instance.get();
    }

    public static final Codec<AdvancedPlayerPlayingData> CODEC = RecordCodecBuilder.create(i ->
            i.group(
                    Codec.BOOL.fieldOf("is_play").forGetter(AdvancedPlayerPlayingData::isPlay),
                    Codec.INT.fieldOf("index").forGetter(AdvancedPlayerPlayingData::getIndex)
            ).apply(i, AdvancedPlayerPlayingData::new));
}
