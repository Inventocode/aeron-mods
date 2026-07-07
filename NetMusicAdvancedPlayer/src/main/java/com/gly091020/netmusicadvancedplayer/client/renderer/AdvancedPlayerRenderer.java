package com.gly091020.netmusicadvancedplayer.client.renderer;

import com.github.tartaricacid.netmusic.api.lyric.LyricRecord;
import com.github.tartaricacid.netmusic.client.model.ModelMusicPlayer;
import com.github.tartaricacid.netmusic.config.GeneralConfig;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

public class AdvancedPlayerRenderer implements BlockEntityRenderer<AdvancedPlayerBlockEntity> {
    public static ModelAdvancedPlayer MODEL;
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID,
            "textures/block/advanced_music_player.png");
    public static AdvancedPlayerRenderer instance;
    private final Font font;
    private final BlockEntityRenderDispatcher dispatcher;

    public AdvancedPlayerRenderer(BlockEntityRendererProvider.Context context) {
        MODEL = new ModelAdvancedPlayer(context.bakeLayer(ModelAdvancedPlayer.LAYER));
        instance = this;
        this.font = context.getFont();
        this.dispatcher = context.getBlockEntityRenderDispatcher();
    }

    public void render(AdvancedPlayerBlockEntity te, float pPartialTicks, @NotNull PoseStack matrixStack, @NotNull MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
        Direction facing = te.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        ItemStack cd = te.getItem(te.getAdvancedPlayerPlayingData().index);
        ModelPart disc = MODEL.getDiscBone();
        disc.visible = !cd.isEmpty();
        if (!cd.isEmpty() && te.getAdvancedPlayerPlayingData().isPlay) {
            disc.yRot = (float)(0.15707963267948966 * ((double)System.currentTimeMillis() / (double)50.0F % (double)40.0F));
        }
        this.renderMusicPlayer(matrixStack, buffer, combinedLight, facing);
        this.renderLyric(te, matrixStack, buffer, combinedLight);
        this.renderItem(te, pPartialTicks, matrixStack, buffer, combinedLight, combinedOverlay);
    }

    public void renderItem(AdvancedPlayerBlockEntity te, float pPartialTicks, @NotNull PoseStack matrixStack, @NotNull MultiBufferSource buffer, int combinedLight, int combinedOverlay){
        var isPlay = te.getAdvancedPlayerPlayingData().isPlay;
        matrixStack.translate(0.5, 0.5, 0.5);
        matrixStack.scale(0.5f, 0.5f, 0.5f);
        if(isPlay)
            matrixStack.mulPose(Axis.YP.rotationDegrees((float)((System.currentTimeMillis() / 2) % 360)));
    }

    public void renderMusicPlayer(PoseStack matrixStack, MultiBufferSource buffer, int combinedLight, Direction facing) {
        matrixStack.pushPose();
        matrixStack.scale(0.75F, 0.75F, 0.75F);
        matrixStack.translate(2 / 3f, 1.5F, 2 / 3f);
        switch (facing) {
            case SOUTH:
                matrixStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                break;
            case EAST:
                matrixStack.mulPose(Axis.YP.rotationDegrees(270.0F));
                break;
            case WEST:
                matrixStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case NORTH:
        }

        matrixStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        VertexConsumer vertexBuilder = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        MODEL.renderToBuffer(matrixStack, vertexBuilder, combinedLight, OverlayTexture.NO_OVERLAY, -1);
        matrixStack.popPose();
    }

    private void renderLyric(AdvancedPlayerBlockEntity te, PoseStack poseStack, MultiBufferSource bufferIn, int combinedLightIn) {
        if (GeneralConfig.ENABLE_PLAYER_LYRICS.get() && te.getAdvancedPlayerData().getVolumeData().hasLyric()) {
            LyricRecord lyricRecord = te.lyricRecord;
            if (lyricRecord != null) {
                Int2ObjectSortedMap<String> lyrics = lyricRecord.getLyrics();
                if (lyrics != null && !lyrics.isEmpty()) {
                    if (!te.getAdvancedPlayerPlayingData().isPlay) {
                        te.lyricRecord = null;
                    } else {
                        Camera camera = this.dispatcher.camera;
                        ChatFormatting currentLyricColor = ChatFormatting.GRAY;
                        ChatFormatting transLyricColor = ChatFormatting.WHITE;
                        float y = 0.5F;
                        String lyric = lyrics.get(lyrics.firstIntKey());
                        MutableComponent currentLine;
                        if (StringUtils.isNotBlank(lyric)) {
                            currentLine = Component.literal(lyric);
                        } else {
                            currentLine = Component.empty();
                        }

                        MutableComponent translatedLine = null;
                        Int2ObjectSortedMap<String> transLyrics = lyricRecord.getTransLyrics();
                        if (transLyrics != null && !transLyrics.isEmpty()) {
                            String transLyric = transLyrics.get(transLyrics.firstIntKey());
                            if (StringUtils.isNotBlank(transLyric)) {
                                translatedLine = Component.literal(transLyric);
                            }

                            y += 0.5F;
                        } else {
                            currentLyricColor = ChatFormatting.WHITE;
                        }

                        currentLine = currentLine.withStyle(currentLyricColor);
                        poseStack.pushPose();
                        poseStack.translate(0.5F, 1.625F, 0.5F);
                        poseStack.mulPose(Axis.YN.rotationDegrees(camera.getYRot()));
                        poseStack.mulPose(Axis.XN.rotationDegrees(-camera.getXRot()));
                        poseStack.scale(-0.025F, -0.025F, 0.025F);
                        float opacity = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
                        int bgColor = (int)(opacity * 255.0F) << 24;
                        if (!currentLine.getContents().equals(PlainTextContents.EMPTY)) {
                            float currentLineWidth = (float)(-this.font.width(currentLine) / 2);
                            this.font.drawInBatch(currentLine, currentLineWidth, -y, -1, false, poseStack.last().pose(), bufferIn, DisplayMode.NORMAL, bgColor, combinedLightIn);
                        }

                        if (translatedLine != null) {
                            float translatedLineWidth = (float)(-this.font.width(translatedLine) / 2);
                            translatedLine = translatedLine.withStyle(transLyricColor);
                            this.font.drawInBatch(translatedLine, translatedLineWidth, -y - 12.0F, -1, false, poseStack.last().pose(), bufferIn, DisplayMode.NORMAL, bgColor, combinedLightIn);
                        }

                        poseStack.popPose();
                    }
                }
            }
        }
    }

    public boolean shouldRenderOffScreen(@NotNull AdvancedPlayerBlockEntity musicPlayer) {
        return true;
    }

    public @NotNull AABB getRenderBoundingBox(AdvancedPlayerBlockEntity blockEntity) {
        BlockPos worldPosition = blockEntity.getBlockPos();
        return getAABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(1, 2, 1));
    }

    public static AABB getAABB(BlockPos pStart, BlockPos pEnd) {
        return new AABB(pStart.getX(), pStart.getY(), pStart.getZ(), pEnd.getX(), pEnd.getY(), pEnd.getZ());
    }
}
