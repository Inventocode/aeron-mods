package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class IOMode {
    public enum Execute implements StringRepresentable {
        INPUT(true, false),
        OUTPUT(false, true),
        INPUT_AND_OUTPUT(true, true),
        NONE(false, false);

        public static final Codec<Execute> CODEC = StringRepresentable.fromEnum(Execute::values);
        @Override
        public @NotNull String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        final boolean inp;
        final boolean out;
        Execute(boolean inp, boolean out){
            this.inp = inp;
            this.out = out;
        }

        public boolean canInput() {
            return inp;
        }

        public boolean canOutput() {
            return out;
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

    private IOMode(Map<Direction, Execute> parts){
        this.parts = new HashMap<>(parts);
    }

    public IOMode(){
        this.parts = new HashMap<>();
    }

    public static final Codec<IOMode> CODEC = RecordCodecBuilder.create(IOModeIns ->IOModeIns.group(
                    Codec.unboundedMap(Direction.CODEC, IOMode.Execute.CODEC).fieldOf("parts").forGetter(IOMode::getParts)
            ).apply(IOModeIns, IOMode::new)
    );
}
