package com.gly091020.netmusicadvancedplayer.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class AdvancedPlayerDataComponent {
    private final AdvancedPlayerData data;

    private AdvancedPlayerDataComponent(AdvancedPlayerData data){
        this.data = data;
    }

    public AdvancedPlayerData getData() {
        return data;
    }

    public static AdvancedPlayerDataComponent of(AdvancedPlayerData data){
        return new AdvancedPlayerDataComponent(data);
    }

    public static final Codec<AdvancedPlayerDataComponent> CODEC = RecordCodecBuilder.create(advancedPlayerDataComponentInstance -> advancedPlayerDataComponentInstance.group(
            AdvancedPlayerData.CODEC.fieldOf("data").forGetter(AdvancedPlayerDataComponent::getData)
    ).apply(advancedPlayerDataComponentInstance, AdvancedPlayerDataComponent::new));

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AdvancedPlayerDataComponent component && component.data.equals(this.data);
    }

    @Override
    public int hashCode() {
        return data.hashCode();
    }
}
