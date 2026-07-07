package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RedstoneMode {
    public enum Execute implements StringRepresentable {
        NONE(Type.NONE),
        NEXT_MUSIC(Type.INPUT),
        STOP_MUSIC(Type.INPUT),
        IS_PLAYING(Type.OUTPUT);

        public static final Codec<Execute> CODEC = StringRepresentable.fromEnum(Execute::values);
        @Override
        public @NotNull String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public final Type type;
        Execute(Type type){
            this.type = type;
        }

        public enum Type{
            INPUT, OUTPUT, NONE
        }
    }

    private final Map<Direction, Execute> parts;

    public Execute getExecute(Direction direction){
        return parts.getOrDefault(direction, Execute.NONE);
    }

    public void setExecute(Direction direction, Execute execute) {
        parts.put(direction, execute);
    }

    private Map<Direction, Execute> getParts() {
        return parts;
    }

    private RedstoneMode(Map<Direction, Execute> parts){
        this.parts = new HashMap<>(parts);
    }

    public RedstoneMode(){
        this.parts = new HashMap<>();
    }

    public static final Codec<RedstoneMode> CODEC = RecordCodecBuilder.create(redstoneModeInstance -> redstoneModeInstance.group(
                    Codec.unboundedMap(Direction.CODEC, Execute.CODEC).fieldOf("parts").forGetter(RedstoneMode::getParts)
            ).apply(redstoneModeInstance, RedstoneMode::new)
    );
}
