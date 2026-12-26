package dev.actionopt.gui;

import dev.actionopt.anim.FirstPersonFx;
import dev.actionopt.anim.Telemetry;
import dev.actionopt.config.ActionConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;

public final class ActionConfigScreen extends Screen {
    private final ActionConfig cfg = ActionConfig.get();

    public ActionConfigScreen() {
        super(Text.literal("Action Optimize 动作优化"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 82;
        addDrawableChild(ButtonWidget.builder(toggle("总开关", cfg.enabled), b -> {
            cfg.enabled = !cfg.enabled;
            cfg.save();
            b.setMessage(toggle("总开关", cfg.enabled));
        }).dimensions(cx - 120, y, 240, 20).build());
        y += 24;
        addDrawableChild(ButtonWidget.builder(toggle("第一人称手持动效", cfg.firstPerson), b -> {
            cfg.firstPerson = !cfg.firstPerson;
            cfg.save();
            b.setMessage(toggle("第一人称手持动效", cfg.firstPerson));
        }).dimensions(cx - 120, y, 240, 20).build());
        y += 24;
        addDrawableChild(ButtonWidget.builder(toggle("第三人称身姿动效", cfg.thirdPerson), b -> {
            cfg.thirdPerson = !cfg.thirdPerson;
            cfg.save();
            b.setMessage(toggle("第三人称身姿动效", cfg.thirdPerson));
        }).dimensions(cx - 120, y, 240, 20).build());
        y += 24;
        addDrawableChild(ButtonWidget.builder(toggle("四肢肘膝弯曲 + 骨盆桥", cfg.tpLimbBend), b -> {
            cfg.tpLimbBend = !cfg.tpLimbBend;
            cfg.save();
            b.setMessage(toggle("四肢肘膝弯曲 + 骨盆桥", cfg.tpLimbBend));
        }).dimensions(cx - 120, y, 240, 20).build());
        y += 24;
        addDrawableChild(ButtonWidget.builder(toggle("落地尘环粒子", cfg.particles), b -> {
            cfg.particles = !cfg.particles;
            cfg.save();
            b.setMessage(toggle("落地尘环粒子", cfg.particles));
        }).dimensions(cx - 120, y, 240, 20).build());
        y += 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("预览落地尘环"), b -> preview()).dimensions(cx - 120, y, 116, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("完成"), b -> this.close()).dimensions(cx + 4, y, 116, 20).build());
    }

    private void preview() {
        if (this.client != null && this.client.player != null && this.client.world != null) {
            FirstPersonFx.landingImpulse = 1.0f;
            for (int i = 0; i < 14; i++) {
                double a = Math.PI * 2.0 * i / 14.0;
                this.client.world.addParticleClient(net.minecraft.particle.ParticleTypes.CLOUD,
                        this.client.player.getX() + Math.cos(a) * 0.6, this.client.player.getY() + 0.08,
                        this.client.player.getZ() + Math.sin(a) * 0.6, Math.cos(a) * 0.16, 0.05, Math.sin(a) * 0.16);
            }
            FirstPersonFx.landingDust += 14;
        }
    }

    private static Text toggle(String name, boolean on) {
        return Text.literal(name + "：" + (on ? "§a开" : "§c关"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 112, 0xFFFFFF);
        String info = String.format("末影肘 %.2f  膝 %.2f  躯干 %.2f  骨盆可见 %d 帧",
                Telemetry.maxElbow, Telemetry.maxKnee, Telemetry.maxBodyPitch, Telemetry.pelvisVisibleFrames);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(info), this.width / 2, this.height / 2 + 42, 0xBBBBBB);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("按键 K 打开/关闭；仅客户端本地视觉，不修改任何输入"),
                this.width / 2, this.height / 2 + 58, 0x888888);
    }
}
