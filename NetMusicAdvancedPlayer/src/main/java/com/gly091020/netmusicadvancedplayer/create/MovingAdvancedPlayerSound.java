package com.gly091020.netmusicadvancedplayer.create;

import com.github.tartaricacid.netmusic.api.lyric.LyricRecord;
import com.github.tartaricacid.netmusic.client.audio.NetMusicAudioStream;
import com.github.tartaricacid.netmusic.init.InitSounds;
import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class MovingAdvancedPlayerSound extends AbstractTickableSoundInstance {
    BlockPos localPos;
    final URL url;
    final int countTick;
    int tick = 0;
    final LyricRecord lyricRecord;
    final ItemMusicCD.SongInfo songInfo;
    final AbstractContraptionEntity entity;
    final AdvancedPlayerBlockEntity fakeEntity = new AdvancedPlayerBlockEntity(BlockPos.ZERO, NetMusicAdvancedPlayer.ADVANCED_PLAYER_BLOCK.get().defaultBlockState()){
        @Override
        public void setChanged() {

        }
    };

    public AdvancedPlayerBlockEntity getFakeEntity(){
        var a = entity.getContraption().getActorAt(localPos);
        if(a == null){
            stop();
            return fakeEntity;
        }
        if(a.right.disabled){
            stop();
            return fakeEntity;
        }
        if (Minecraft.getInstance().level != null) {
            fakeEntity.loadCustomOnly(a.getRight().blockEntityData, Minecraft.getInstance().level.registryAccess());
        }
        return fakeEntity;
    }

    public Vec3 getReallyPos(){
        var a = entity.getContraption().getActorAt(localPos);
        if(a == null){
            stop();
            return null;
        }
        return a.right.position;
    }

    public MovingAdvancedPlayerSound(BlockPos localPos, URL songUrl, ItemMusicCD.SongInfo songInfo, @Nullable LyricRecord record, AbstractContraptionEntity entity) {
        super(InitSounds.NET_MUSIC.get(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.lyricRecord = record;
        this.localPos = localPos;
        this.url = songUrl;
        this.countTick = songInfo.songTime * 20;
        this.volume = 4.0F;
        this.entity = entity;
        var r = getReallyPos();
        if(r == null)r = Vec3.ZERO;
        this.x = (float) r.x;
        this.y = (float) r.y;
        this.z = (float) r.z;
        this.songInfo = songInfo;

        Level world = Minecraft.getInstance().level;
        if(world != null){
            var blockEntity = getFakeEntity();
            volume = blockEntity.getAdvancedPlayerData().getVolumeData().volume();

            if(blockEntity.getAdvancedPlayerData().getVolumeData().isEnder()){
                this.x = 0;
                this.y = 0;
                this.z = 0;
                this.relative = true;
                this.attenuation = Attenuation.NONE;
            }else {
                r = getReallyPos();
                if(r == null)r = Vec3.ZERO;
                this.x = (float) r.x;
                this.y = (float) r.y;
                this.z = (float) r.z;
                this.relative = false;
                this.attenuation = Attenuation.LINEAR;
            }
        }
    }

    public void tick() {
        if(!entity.isAlive()){
            this.stop();
            return;
        }
        Level world = Minecraft.getInstance().level;
        if (world == null) {
            this.stop();
        } else {
            ++this.tick;
            if(lyricRecord != null)
                lyricRecord.updateCurrentLine(tick);

            BlockEntity te = getFakeEntity();
            if (te instanceof AdvancedPlayerBlockEntity blockEntity) {
                if (this.tick > this.countTick + 50) {
                    this.stop();
                } else if (!this.isStopped() && blockEntity.getAdvancedPlayerData().getVolumeData().hasParticle() && world.getGameTime() % 4L == 0L) {
                    var reallyPos = getReallyPos();
                    for (int i = 0; i < 2; ++i) {
                        world.addParticle(ParticleTypes.NOTE, reallyPos.x + world.random.nextDouble(), reallyPos.y + world.random.nextDouble() + (double) 0.5F, reallyPos.z - (double) 0.5F + world.random.nextDouble(), world.random.nextGaussian(), world.random.nextGaussian(), world.random.nextInt(3));
                    }
                }
            }

            if (this.tick > 40) {
                if (te instanceof AdvancedPlayerBlockEntity musicPlay) {
                    if (!musicPlay.getAdvancedPlayerPlayingData().isPlay) {
                        this.stop();
                    }
                } else {
                    this.stop();
                }
            }

            if (te instanceof AdvancedPlayerBlockEntity blockEntity) {
                volume = blockEntity.getAdvancedPlayerData().getVolumeData().volume();

                if(blockEntity.getAdvancedPlayerData().getVolumeData().isEnder()){
                    this.x = 0;
                    this.y = 0;
                    this.z = 0;
                    this.relative = true;
                    this.attenuation = Attenuation.NONE;
                }else {
                    var r = getReallyPos();
                    if(r == null)r = Vec3.ZERO;
                    this.x = (float) r.x;
                    this.y = (float) r.y;
                    this.z = (float) r.z;
                    this.relative = false;
                    this.attenuation = Attenuation.LINEAR;
                }

                var data = blockEntity.getAdvancedPlayerPlayingData();
                if (!data.isPlay) {
                    blockEntity.lyricRecord = null;
                    this.stop();
                } else {
                    blockEntity.lyricRecord = this.lyricRecord;
                }
                var info = blockEntity.getInfo();
                if(info == null)stop();
                else if(!Objects.equals(blockEntity.getInfo().songUrl, songInfo.songUrl))stop();
            } else {
                this.stop();
            }
        }
    }

    public @NotNull CompletableFuture<AudioStream> getStream(@NotNull SoundBufferLibrary soundBuffers, @NotNull Sound sound, boolean looping) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return new NetMusicAudioStream(this.url);
            } catch (IOException | UnsupportedAudioFileException e) {
                NetMusicAdvancedPlayer.LOGGER.error("出现错误：", e);
                return null;
            }
        }, Util.backgroundExecutor());
    }
}
