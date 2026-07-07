package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public enum PlaybackMode implements StringRepresentable {
    SINGLE_REPEAT, LIST_REPEAT, SEQUENTIAL, RANDOM;

    public static final Codec<PlaybackMode> CODEC = StringRepresentable.fromEnum(PlaybackMode::values);

    @Override
    public @NotNull String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
