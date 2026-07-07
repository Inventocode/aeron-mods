package com.gly091020.netmusicadvancedplayer.client;

import com.github.tartaricacid.netmusic.item.ItemMusicCD;
import com.gly091020.netmusicadvancedplayer.NetMusicAdvancedPlayer;
import com.gly091020.netmusicadvancedplayer.block.AdvancedPlayerBlock;
import com.gly091020.netmusicadvancedplayer.client.renderer.AdvancedPlayerRenderer;
import com.gly091020.netmusicadvancedplayer.menu.AdvancedPlayerMenu;
import com.gly091020.netmusicadvancedplayer.network.pack.NextMusicCTSPacket;
import com.gly091020.netmusicadvancedplayer.network.pack.UpdatePlayModePack;
import com.gly091020.netmusicadvancedplayer.network.pack.UpdatePlayingPack;
import com.gly091020.netmusicadvancedplayer.util.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.neoforged.neoforge.client.gui.widget.ExtendedSlider;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static com.gly091020.netmusicadvancedplayer.client.renderer.AdvancedPlayerRenderer.MODEL;

public class AdvancedPlayerScreen extends AbstractContainerScreen<AdvancedPlayerMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(NetMusicAdvancedPlayer.MODID, "textures/gui/advanced_player.png");

    private static final Direction[] DIRECTIONS = {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private final Map<Mode, List<AbstractWidget>> allWidgets = new HashMap<>();

    @NotNull
    private AdvancedPlayerData data;

    private AdvancedPlayerPlayingData playingData;

    public AdvancedPlayerScreen(AdvancedPlayerMenu menu, Inventory inventory, Component component) {
        super(menu, inventory, component);
        imageWidth = 256;
        imageHeight = 222;
        this.data = menu.getBlockEntity().getAdvancedPlayerData();
        this.playingData = menu.getBlockEntity().getAdvancedPlayerPlayingData();
        this.inventoryLabelY = 75;
    }

    @Override
    protected void init() {
        super.init();
        addSettingWidget();
    }

    private void addSettingWidget(){
        addRenderableWidget(new EnumButton.Builder(button -> {
            if(!(button instanceof EnumButton enumButton))return;
            allWidgets.values().forEach(l -> l.forEach(w -> w.visible = false));
            var v = allWidgets.get(Mode.values()[enumButton.index]);
            if(v != null)v.forEach(w -> w.visible = true);
        }, Mode.class).pos(leftPos + 120, topPos + 10)
                .size(50, 20).build());

        playBackModeWidget();
        IOModeWidget();
        redstoneModeWidget();
        volumeWidget();
        controlWidget();

        allWidgets.values().forEach(l -> l.forEach(w -> w.visible = false));
        allWidgets.get(Mode.PLAYBACK).forEach(w -> w.visible = true);
    }

    private void playBackModeWidget(){
        var widgets = new ArrayList<AbstractWidget>();

        var button = (EnumButton)new EnumButton.Builder(
                button1 -> {
                    data.setPlaybackMode((PlaybackMode) ((EnumButton)button1).getValue());
                    setSettingChanged();
                }, PlaybackMode.class
        ).pos(leftPos + 173 + 3, topPos + 5 + 3).size(70, 20).build();
        button.setEnum(data.getPlaybackMode());
        widgets.add(button);

        widgets.forEach(this::addRenderableWidget);
        allWidgets.put(Mode.PLAYBACK, widgets);
    }

    private void IOModeWidget(){
        var widgets = new ArrayList<AbstractWidget>();
        var startX = leftPos + 173 + 3;

        var y = topPos + 5 + 3;
        for (Direction direction: DIRECTIONS){
            var text = new StringWidget(Component.translatable(String.format(
                    "text.netmusicadvancedplayer.option.%s",
                    direction.name().toLowerCase(Locale.ROOT))), font);
            text.setColor(0x00555555);
            text.setPosition(startX, y);
            text.alignCenter();
            widgets.add(text);
            y += font.lineHeight + 1;

            var button = (EnumButton)new EnumButton.Builder(
                    button1 -> {
                        data.getIoMode().setExecute(direction, (IOMode.Execute) ((EnumButton)button1).getValue());
                        setSettingChanged();
                    }, IOMode.Execute.class
            ).size(77 - 6, 13).pos(startX, y).build();
            button.setEnum(data.getIoMode().getExecute(direction));
            widgets.add(button);
            y += 13 + 2;
        }

        widgets.forEach(this::addRenderableWidget);
        allWidgets.put(Mode.IO, widgets);
    }

    private void redstoneModeWidget(){
        var widgets = new ArrayList<AbstractWidget>();
        var startX = leftPos + 173 + 3;

        var y = topPos + 5 + 3;
        for (Direction direction: DIRECTIONS){
            Component text = Component.translatable(String.format(
                    "text.netmusicadvancedplayer.option.%s",
                    direction.name().toLowerCase(Locale.ROOT)));
            if(!(data.getRedstoneMode().getExecute(direction).type == RedstoneMode.Execute.Type.NONE))
                text = Component.translatable("text.netmusicadvancedplayer.text.colon", text,
                        Component.translatable(String.format(
                                "text.netmusicadvancedplayer.option.%s",
                                data.getRedstoneMode().getExecute(direction).type.name().toLowerCase(Locale.ROOT))));
            var textWidget = new StringWidget(text, font);
            textWidget.setColor(0x00555555);
            textWidget.setPosition(startX, y);
            textWidget.alignLeft();
            widgets.add(textWidget);
            textWidget.setWidth(font.width(text));
            y += font.lineHeight + 1;

            var button = (EnumButton)new EnumButton.Builder(
                    button1 -> {
                        data.getRedstoneMode().setExecute(direction, (RedstoneMode.Execute) ((EnumButton)button1).getValue());
                        setSettingChanged();
                        Component text1 = Component.translatable(String.format(
                                "text.netmusicadvancedplayer.option.%s",
                                direction.name().toLowerCase(Locale.ROOT)));
                        if(!(data.getRedstoneMode().getExecute(direction).type == RedstoneMode.Execute.Type.NONE))
                            text1 = Component.translatable("text.netmusicadvancedplayer.text.colon", text1,
                                    Component.translatable(String.format(
                                            "text.netmusicadvancedplayer.option.%s",
                                            data.getRedstoneMode().getExecute(direction).type.name().toLowerCase(Locale.ROOT))));
                        textWidget.setMessage(text1);
                        textWidget.setWidth(font.width(text1));
                    }, RedstoneMode.Execute.class
            ).size(77 - 6, 13).pos(startX, y).build();
            button.setEnum(data.getRedstoneMode().getExecute(direction));
            widgets.add(button);
            y += 13 + 2;
        }

        widgets.forEach(this::addRenderableWidget);
        allWidgets.put(Mode.REDSTONE, widgets);
    }

    private void volumeWidget(){
        var widgets = new ArrayList<AbstractWidget>();
        var startX = leftPos + 173 + 3;
        var staryY = topPos + 5 + 3;

        var slider = new ExtendedSlider(startX, staryY, 77 - 6, 20,
                Component.translatable("text.netmusicadvancedplayer.option.volume.slider"),
                Component.literal("%"), 0, 500, data.getVolumeData().volume() * 100, true){
            @Override
            protected void applyValue() {
                data.setVolumeData((float) (getValue() / 100));
                setSettingChanged();
            }

            @Override
            public void onRelease(double p_93609_, double p_93610_) {
                super.onRelease(p_93609_, p_93610_);
                setFocused(false);
            }
        };
        widgets.add(slider);
        widgets.add(Checkbox.builder(Component.translatable("text.netmusicadvancedplayer.option.is_ender"), font)
                        .selected(data.getVolumeData().isEnder())
                        .pos(startX, staryY + 23)
                        .onValueChange((checkbox, b) -> {
                            data.setVolumeData(b);
                            playingData.isPlay = false;
                            setPlayingChanged();
                            setSettingChanged();
                        })
                .build());

        widgets.add(Checkbox.builder(Component.translatable("text.netmusicadvancedplayer.option.has_lyric"), font)
                        .selected(data.getVolumeData().hasLyric())
                        .pos(startX, staryY + 23 + 18)
                        .onValueChange((checkbox, b) -> {
                            data.setLyric(b);
                            setSettingChanged();
                        })
                .build());

        widgets.add(Checkbox.builder(Component.translatable("text.netmusicadvancedplayer.option.has_particle"), font)
                        .selected(data.getVolumeData().hasParticle())
                        .pos(startX, staryY + 23 + 18 + 18)
                        .onValueChange((checkbox, b) -> {
                            data.setParticle(b);
                            setSettingChanged();
                        })
                .build());

        widgets.forEach(this::addRenderableWidget);
        allWidgets.put(Mode.VOLUME, widgets);
    }

    private Button playButton;

    private void controlWidget(){
        playButton = Button.builder(Component.translatable(playingData.isPlay ? "text.netmusicadvancedplayer.button.stop" : "text.netmusicadvancedplayer.button.start"), button -> {
            playingData.isPlay = !playingData.isPlay;
            setPlayingChanged();
            button.setMessage(Component.translatable(playingData.isPlay ? "text.netmusicadvancedplayer.button.stop" : "text.netmusicadvancedplayer.button.start"));
        }).pos(leftPos + 7, topPos + 17).size(30, 15).build();
        var nextButton = Button.builder(Component.translatable("text.netmusicadvancedplayer.button.next"), button -> {
            PacketDistributor.sendToServer(new NextMusicCTSPacket(menu.getBlockEntity().getBlockPos()));
            playButton.setMessage(Component.translatable(playingData.isPlay ? "text.netmusicadvancedplayer.button.stop" : "text.netmusicadvancedplayer.button.start"));
        }).pos(leftPos + 40, topPos + 17).size(30, 15).build();

        addRenderableWidget(playButton);
        addRenderableWidget(nextButton);
    }

    private static class EnumButton extends Button {
        private final Class<? extends Enum<?>> anEnum;
        private int index = 0;
        protected EnumButton(Builder builder) {
            super(builder);
            this.anEnum = builder.anEnum;
            if(anEnum.getEnumConstants().length == 0)
                throw new IllegalArgumentException("enum");
            setMessage(Component.translatable(String.format("text.netmusicadvancedplayer.option.%s",
                    getValue().name().toLowerCase(Locale.ROOT))));
        }

        public void next(){
            var values = anEnum.getEnumConstants();
            index++;
            if(index > values.length - 1)index = 0;
            setMessage(Component.translatable(String.format("text.netmusicadvancedplayer.option.%s",
                    getValue().name().toLowerCase(Locale.ROOT))));
        }

        public void setEnum(Object item){
            Enum<?>[] enumConstants = anEnum.getEnumConstants();
            for (int i = 0; i < enumConstants.length; i++) {
                Object ite = enumConstants[i];
                if(ite == item){
                    index = i;
                    break;
                }
            }
            setMessage(Component.translatable(String.format("text.netmusicadvancedplayer.option.%s",
                    getValue().name().toLowerCase(Locale.ROOT))));
        }

        public Enum<?> getValue(){
            var values = anEnum.getEnumConstants();
            return Arrays.stream(values).toList().get(index);
        }

        public static class Builder extends Button.Builder{
            private final Class<? extends Enum<?>> anEnum;
            public Builder(OnPress onPress, Class<? extends Enum<?>> anEnum) {
                super(Component.empty(), button -> {
                    if(button instanceof EnumButton enumButton){
                        enumButton.next();
                        onPress.onPress(enumButton);
                    }
                });
                this.anEnum = anEnum;
            }

            @Override
            public @NotNull EnumButton build() {
                return new EnumButton(this);
            }
        }
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics guiGraphics, float v, int i, int i1) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderPlayer(guiGraphics);
        renderSongInfo(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0, 0, 10);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        guiGraphics.pose().popPose();

        if(playingData != menu.getBlockEntity().getAdvancedPlayerPlayingData()) {
            playingData = menu.getBlockEntity().getAdvancedPlayerPlayingData();
            playButton.setMessage(Component.translatable(playingData.isPlay ? "text.netmusicadvancedplayer.button.stop" : "text.netmusicadvancedplayer.button.start"));
        }
    }

    public void renderPlayer(@NotNull GuiGraphics guiGraphics){
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(leftPos + 30, topPos + imageHeight - 48, 50);
        pose.scale(-20, -20, -20);
        pose.mulPose(Axis.XP.rotationDegrees(150));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        VertexConsumer vertexBuilder = guiGraphics.bufferSource().getBuffer(RenderType.entityTranslucent(AdvancedPlayerRenderer.TEXTURE));
        ModelPart disc = MODEL.getDiscBone();
        disc.visible = menu.getBlockEntity().getAdvancedPlayerPlayingData().isPlay;
        MODEL.renderToBuffer(pose, vertexBuilder, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();

        var d = menu.getBlockEntity().getBlockState().getValue(AdvancedPlayerBlock.FACING);
        pose.pushPose();
        pose.translate(0, 0, 100);
        renderCenterDirectionText(guiGraphics, leftPos + 30, topPos + imageHeight - 10, d);
        renderCenterDirectionText(guiGraphics, leftPos + 11, topPos + imageHeight - 30, d.getClockWise());
        renderCenterDirectionText(guiGraphics, leftPos + 50, topPos + imageHeight - 30, d.getCounterClockWise());
        renderCenterDirectionText(guiGraphics, leftPos + 30, topPos + imageHeight - 45, d.getOpposite(), 0xFFFFFFFF);
        pose.popPose();
    }

    public void renderSongInfo(@NotNull GuiGraphics guiGraphics){
        var texts1 = new ArrayList<Component>();
        var be = menu.getBlockEntity();
        var info = menu.getBlockEntity().getInfo();
        texts1.add(Component.translatable("text.netmusicadvancedplayer.now_index", be.getAdvancedPlayerPlayingData().index + 1));
        if(info != null)
            getSongTooltip(info, texts1);
        guiGraphics.renderTooltip(font, texts1, Optional.empty(), leftPos + 50, topPos + imageHeight - 40);
    }

    private void getSongTooltip(ItemMusicCD.SongInfo info, List<Component> tooltip){
        if (info != null) {
            String var10000 = I18n.get("tooltips.netmusic.cd.trans_name");
            String text1 = "§a▍ §7" + var10000 + ": §6" + (StringUtils.isNoneBlank(info.transName) ?
                    info.transName : info.songName);
            tooltip.add(Component.literal(text1));
            if (info.artists != null && !info.artists.isEmpty()) {
                String artistNames = StringUtils.join(info.artists, " | ");
                String var12 = I18n.get("tooltips.netmusic.cd.artists", new Object[0]);
                String text = "§a▍ §7" + var12 + ": §3" + artistNames;
                tooltip.add(Component.literal(text));
            }
            String var13 = I18n.get("tooltips.netmusic.cd.time", new Object[0]);
            String text = "§a▍ §7" + var13 + ": §5" + this.getSongTime(info.songTime);
            tooltip.add(Component.literal(text));
        } else {
            tooltip.add(Component.translatable("tooltips.netmusic.cd.empty").withStyle(ChatFormatting.RED));
        }
    }

    private String getSongTime(int songTime) {
        int min = songTime / 60;
        int sec = songTime % 60;
        String minStr = min <= 9 ? "0" + min : "" + min;
        String secStr = sec <= 9 ? "0" + sec : "" + sec;
        return I18n.get("tooltips.netmusic.cd.time.format", minStr, secStr);
    }

    private void renderCenterDirectionText(GuiGraphics guiGraphics, int x, int y, Direction direction){
        renderCenterDirectionText(guiGraphics, x, y, direction, 0x404040);
    }

    private void renderCenterDirectionText(GuiGraphics guiGraphics, int x, int y, Direction direction, int color){
        var text = Component.translatable(String.format("text.netmusicadvancedplayer.option.%s", direction.name().toLowerCase(Locale.ROOT)));
        var width = font.width(text);
        guiGraphics.drawString(font, text, x - width / 2, y - font.lineHeight / 2, color, false);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title,
                this.titleLabelX, this.titleLabelY, 0x404040, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle,
                this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }

    @Override
    public boolean mouseDragged(double p_97752_, double p_97753_, int p_97754_, double p_97755_, double p_97756_) {
        super.mouseDragged(p_97752_, p_97753_, p_97754_, p_97755_, p_97756_);
        children().forEach(w -> {
            if(w.isFocused())w.mouseDragged(p_97752_, p_97753_, p_97754_, p_97755_, p_97756_);
        });
        return true;
    }

    public void setSettingChanged(){
        PacketDistributor.sendToServer(new UpdatePlayModePack(menu.getBlockEntity().getBlockPos(), data));
    }

    public void setPlayingChanged(){
        PacketDistributor.sendToServer(new UpdatePlayingPack(menu.getBlockEntity().getBlockPos(), playingData));
    }

    private enum Mode{
        PLAYBACK, REDSTONE, IO, VOLUME;
    }
}
