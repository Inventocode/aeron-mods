package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record VolumeData(float volume, boolean isEnder, boolean hasParticle, boolean hasLyric) {
    public static final Codec<VolumeData> CODEC = RecordCodecBuilder.create(
            volumeDataInstance -> volumeDataInstance.group(
                    Codec.FLOAT.fieldOf("volume").forGetter(VolumeData::volume),
                    Codec.BOOL.fieldOf("is_ender").forGetter(VolumeData::isEnder),
                    Codec.BOOL.fieldOf("has_particle").forGetter(VolumeData::hasParticle),
                    Codec.BOOL.fieldOf("has_lyric").forGetter(VolumeData::hasLyric))
                    .apply(volumeDataInstance, VolumeData::new)
    );

    public static final VolumeData INSTANCE = new VolumeData(1, false, true, true);
}
