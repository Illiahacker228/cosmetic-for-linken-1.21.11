package hornsmod;

import net.minecraft.client.render.*;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("hornsmod", "textures/white.png");
    private static final int FULL = LightmapTextureManager.MAX_LIGHT_COORDINATE;

    private MatrixStack m;
    private VertexConsumer vc;
    private int light;

    public CosmeticFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx) {
        super(ctx);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int worldLight,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (state.invisible) return;
        float age = state.age;
        float speed = Math.min(state.limbSwingAmplitude, 1f);
        float flap = (float) Math.sin(age * 0.15f) * 8f + speed * 15f;

        matrices.push();
        getContextModel().head.applyTransform(matrices);
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f); // пиксели модели: вверх = -Y, лицо = -Z
        boolean horns = Config.is("horns"), hat = Config.is("hat");
        draw(queue, matrices, RenderLayers.entityCutoutNoCull(WHITE), worldLight, () -> {
            if (Config.is("hood") && !Config.is("headless")) hood();
            if (horns) { horn(1); horn(-1); }
            if (Config.is("crown")) crown();
            if (hat) hat();
            if (Config.is("feathers")) feathers(age);
        });
        if (horns) draw(queue, matrices, RenderLayers.entityTranslucentEmissive(WHITE), FULL,
                () -> flame(age, speed, -10.5f, 0xFFFFF27A, 0xFFFF9A10, 0x70FFA000));
        if (hat) draw(queue, matrices, RenderLayers.entityTranslucentEmissive(WHITE), FULL,
                () -> flame(age, speed, -11.5f, 0xFFE0FFFA, 0xFF20E8D8, 0x7000D8C8));
        matrices.pop();

        if (Config.is("wings")) {
            matrices.push();
            getContextModel().body.applyTransform(matrices);
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            draw(queue, matrices, RenderLayers.entityCutoutNoCull(WHITE), worldLight, () -> {
                wing(1, flap);
                wing(-1, flap);
            });
            matrices.pop();
        }
    }

    private void draw(OrderedRenderCommandQueue queue, MatrixStack matrices, RenderLayer layer, int lightValue, Runnable shape) {
        queue.submitCustom(matrices, layer, (entry, consumer) -> {
            MatrixStack local = new MatrixStack();
            local.peek().getPositionMatrix().set(entry.getPositionMatrix());
            local.peek().getNormalMatrix().set(entry.getNormalMatrix());
            m = local;
            vc = consumer;
            light = lightValue;
            shape.run();
        });
    }

    private void hood() {
        int white = 0xFFF2F2F2, shade = 0xFFD8D8DC, black = 0xFF050505;
        box(-5, -9.6f, -4.6f, 5, -8.4f, 5, white);   // верх
        box(-5, -8.4f, -4.6f, -4.3f, 1, 5, white);   // бока
        box(4.3f, -8.4f, -4.6f, 5, 1, 5, white);
        box(-4.3f, -8.4f, 4.3f, 4.3f, 1, 5, shade);  // затылок
        box(-3.5f, -10.4f, -2, 3.5f, -9.6f, 5, white); // купол
        box(-1.5f, -9.8f, 5, 1.5f, -4, 6.2f, shade);   // хвостик капюшона
        // рамка лица
        box(-4.3f, -8.4f, -4.9f, 4.3f, -7, -4.3f, white);
        box(-4.3f, -7, -4.9f, -3.2f, 0, -4.3f, white);
        box(3.2f, -7, -4.9f, 4.3f, 0, -4.3f, white);
        box(-4.3f, -1, -4.9f, 4.3f, 0.5f, -4.3f, white);
        box(-3.2f, -7, -4.45f, 3.2f, -1, -4.25f, black); // тёмное лицо
    }

    /** side: 1 или -1. Изогнутый рог из сужающихся сегментов с шипами. */
    private void horn(int side) {
        float[][] p = {{4.5f, -6}, {7.2f, -7.2f}, {8.8f, -9.6f}, {9.2f, -12.4f}, {8.6f, -15}, {7.2f, -17.4f}};
        int[] colors = {0xFF1A0D0D, 0xFF3A0E0A, 0xFF7A150C, 0xFFC4240E, 0xFFFF9A1A};
        for (int i = 0; i < p.length - 1; i++) {
            float dx = (p[i + 1][0] - p[i][0]) * side, dy = p[i + 1][1] - p[i][1];
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float w = 1.25f - i * 0.22f;
            m.push();
            m.translate(p[i][0] * side, p[i][1], 0);
            // поворачиваем локальную ось -Y вдоль сегмента
            m.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.atan2(dx, -dy)));
            box(-w, -len - 0.4f, -w, w, 0.2f, w, colors[i]);
            // шипы на внешней стороне, спереди и сзади
            float a = side > 0 ? -w - 1.1f : w;
            box(a, -len * .6f, -.25f, a + 1.1f, -len * .6f + .5f, .25f, colors[i]);
            box(-.25f, -len * .5f, -w - .9f, .25f, -len * .5f + .5f, -w, colors[i]);
            box(-.25f, -len * .5f, w, .25f, -len * .5f + .5f, w + .9f, colors[i]);
            m.pop();
        }
    }

    private void flame(float age, float speed, float base, int core, int tip, int glow) {
        for (int i = 0; i < 9; i++) {
            float t = i / 9f;
            float w = (float) Math.sin((t * .85f + .15f) * Math.PI) * 2.2f;
            float sway = (float) Math.sin(age * .6f - i * .8f) * t * 1.2f;
            float y = base - i * 1.5f * (1 - speed * .45f);
            float z = speed * i * 1.6f; // на бегу пламя сносит назад
            box(sway - w * .55f, y - 1.6f, z - w * .55f, sway + w * .55f, y, z + w * .55f, i < 5 ? core : tip);
            box(sway - w, y - 1.8f, z - w, sway + w, y + .2f, z + w, glow);
        }
    }

    private void wing(int side, float flap) {
        m.push();
        m.translate(1.5f * side, 2, 2.6f);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * (25 + flap)));
        for (int i = 0; i < 5; i++) { // пять перьев веером
            m.push();
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (-38 + i * 18)));
            float len = 10 - i * 1.2f;
            float z = i * .12f;
            box(side > 0 ? 0 : -len, -1, z, side > 0 ? len : 0, 1, z + .5f, i % 2 == 0 ? 0xFFFFFFFF : 0xFFDADCE2);
            float tip = len + 1.5f;
            box(side > 0 ? len : -tip, -.5f, z, side > 0 ? tip : -len, .5f, z + .5f, 0xFFEDEFF4);
            m.pop();
        }
        m.pop();
    }

    private void crown() {
        int gold = 0xFFFFC928, light2 = 0xFFFFE680;
        box(-4.4f, -10, -4.4f, 4.4f, -8.4f, -3.6f, gold);
        box(-4.4f, -10, 3.6f, 4.4f, -8.4f, 4.4f, gold);
        box(-4.4f, -10, -3.6f, -3.6f, -8.4f, 3.6f, gold);
        box(3.6f, -10, -3.6f, 4.4f, -8.4f, 3.6f, gold);
        for (float x : new float[]{-4.4f, -0.5f, 3.4f}) {
            for (float z : new float[]{-4.4f, 3.4f}) {
                box(x, -12, z, x + 1, -10, z + 1, gold);
                box(x + .2f, -12.8f, z + .2f, x + .8f, -12, z + .8f, light2);
            }
        }
    }

    /** Широкая шляпа с белыми шипами по краю. */
    private void hat() {
        box(-7.5f, -9, -5, 7.5f, -8.2f, 5, 0xFF2A2228);
        box(-5, -9, -7.5f, 5, -8.25f, 7.5f, 0xFF2A2228);
        box(-4, -11.5f, -4, 4, -9, 4, 0xFF6E5A60);
        box(-4.1f, -9.8f, -4.1f, 4.1f, -9, 4.1f, 0xFF18141A);
        for (int side : new int[]{1, -1}) {
            for (int i = 0; i < 4; i++) {
                float x = side * (7 + i * .7f), y = -9 - i * 1.6f;
                float w = .9f - i * .18f;
                box(x - w, y - 2, -w, x + w, y, w, i < 2 ? 0xFFB8C4D0 : 0xFFFFFFFF);
            }
            for (float z : new float[]{-4, 3}) box(side * 7.4f - .4f, -10.4f, z, side * 7.4f + .4f, -9, z + 1, 0xFFE8F0F8);
        }
    }

    /** Парящий венец: тёмный обруч, рожки и белые перья по бокам. */
    private void feathers(float age) {
        m.push();
        m.translate(0, (float) Math.sin(age * .1f) * .6f, 0);
        int dark = 0xFF241018, red = 0xFF8A1420;
        box(-4, -6, -4.5f, 4, -4.5f, -3.5f, red);
        box(-4.5f, -6, -3.5f, -3.5f, -4.5f, 4, dark);
        box(3.5f, -6, -3.5f, 4.5f, -4.5f, 4, dark);
        box(-.6f, -4.5f, -4.5f, .6f, -2.5f, -3.5f, red);
        for (int side : new int[]{1, -1}) {
            m.push();
            m.translate(side * 4.2f, -6, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 20));
            box(-.8f, -5, -.8f, .8f, 0, .8f, dark);
            box(-.4f, -8, -.4f, .4f, -5, .4f, dark);
            m.pop();
            for (int i = 0; i < 3; i++) {
                m.push();
                m.translate(side * 4.5f, -5.5f, i * 1.2f - 1);
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (-35 + i * 25)));
                box(side > 0 ? 0 : -6, -.9f, 0, side > 0 ? 6 : 0, .9f, .5f, 0xFFFFFFFF);
                m.pop();
            }
        }
        m.pop();
    }

    private void box(float x1, float y1, float z1, float x2, float y2, float z2, int c) {
        quad(c, 0, -1, 0, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(c, 0, 1, 0, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
        quad(c, 0, 0, -1, x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1);
        quad(c, 0, 0, 1, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(c, -1, 0, 0, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(c, 1, 0, 0, x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1);
    }

    private void quad(int c, float nx, float ny, float nz, float... v) {
        MatrixStack.Entry e = m.peek();
        for (int i = 0; i < 12; i += 3) {
            vc.vertex(e, v[i], v[i + 1], v[i + 2])
              .color((c >> 16) & 255, (c >> 8) & 255, c & 255, c >>> 24)
              .texture(0.5f, 0.5f)
              .overlay(OverlayTexture.DEFAULT_UV)
              .light(light)
              .normal(e, nx, ny, nz);
        }
    }
}
