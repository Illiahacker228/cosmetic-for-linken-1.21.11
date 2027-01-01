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
        var self = net.minecraft.client.MinecraftClient.getInstance().player;
        if (state.invisible || self == null || state.id != self.getId()) return; // только на мне
        float age = state.age;
        float speed = Math.min(state.limbSwingAmplitude, 1f);
        float flap = (float) Math.sin(age * 0.15f) * 8f + speed * 15f;

        matrices.push();
        getContextModel().head.applyTransform(matrices);
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f); // пиксели модели: вверх = -Y, лицо = -Z
        boolean horns = Config.is("horns"), hat = Config.is("hat");
        draw(queue, matrices, RenderLayers.entityCutoutNoCull(WHITE), worldLight, () -> {
            if (Config.is("hood") && !Config.is("headless") && !Config.is("pumpkin")) hood();
            if (Config.is("pumpkin")) pumpkin();
            if (horns) { horn(1); horn(-1); }
            if (Config.is("crown")) crown();
            if (hat) hat();
            if (Config.is("feathers")) feathers(age);
        });
        if (Config.is("fire")) draw(queue, matrices, RenderLayers.entityTranslucentEmissive(WHITE), FULL,
                () -> flame(age, speed, -11.5f, 0xFFFFF27A, 0xFFFF9A10, 0x70FFA000));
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
        int white = 0xFFF2F2F2, shade = 0xFFF2F2F2, black = 0xFF050505;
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
            box(side > 0 ? 0 : -len, -1, z, side > 0 ? len : 0, 1, z + .5f, i % 2 == 0 ? 0xFF111114 : 0xFF222228);
            float tip = len + 1.5f;
            box(side > 0 ? len : -tip, -.5f, z, side > 0 ? tip : -len, .5f, z + .5f, 0xFF08080A);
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

    /** Классическая федора: круглые поля, тулья с вмятиной, белая лента. */
    private void hat() {
        int felt = 0xFF17171A;
        lathe(8.2f, -8.4f, 7.9f, -9.0f, felt, 0);   // край полей
        lathe(7.9f, -9.0f, 4.6f, -8.7f, felt, 0);   // поля сверху
        lathe(8.2f, -8.4f, 4.4f, -8.2f, felt, 0);   // поля снизу
        lathe(4.7f, -8.7f, 4.55f, -10.2f, 0xFFF4F4F4, 0); // лента
        lathe(4.55f, -10.2f, 4.0f, -13.0f, felt, 0);
        lathe(4.0f, -13.0f, 2.6f, -13.8f, felt, 0);
        lathe(2.6f, -13.8f, 0f, -12.9f, felt, 0);   // вмятина
    }

    /** Своя тыква на голову: рёбра, светящиеся глаза и рот. */
    private void pumpkin() {
        float[][] p = {{2.5f, 0.8f}, {4.9f, -0.5f}, {5.9f, -2.8f}, {6.1f, -5f}, {5.6f, -7.4f}, {4f, -9.2f}, {1f, -9.6f}};
        for (int i = 0; i < p.length - 1; i++)
            lathe(p[i][0], p[i][1], p[i + 1][0], p[i + 1][1], 0xFFE8720C, .07f);
        box(-.8f, -11.6f, -.8f, .8f, -9.4f, .8f, 0xFF3E6B1F);
        int glow = 0xFFFFE04A;
        for (int side : new int[]{1, -1}) {
            for (int i = 0; i < 3; i++) // треугольный глаз
                box(side * 2.4f - .4f - i * .45f, -6.8f + i * .6f, -6.7f, side * 2.4f + .4f + i * .45f, -6.2f + i * .6f, -5.6f, glow);
        }
        for (int i = -3; i <= 3; i++) {
            float y = -2.4f - Math.abs(i) * .3f + (i % 2 == 0 ? 0 : .5f);
            box(i - .5f, y, -6.6f, i + .5f, y + .8f, -5.4f, glow);
        }
    }

    /** Гладкое кольцо из 32 граней; ribs добавляет рёбра. */
    private void lathe(float r0, float y0, float r1, float y1, int color, float ribs) {
        int n = 32;
        float dr = y1 - y0, dy = r0 - r1;
        float len = (float) Math.sqrt(dr * dr + dy * dy);
        float out = dr > 0 ? -1 : 1;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
            float ka = 1 + ribs * (float) Math.abs(Math.sin(a * 4)), kb = 1 + ribs * (float) Math.abs(Math.sin(b * 4));
            float ca = (float) Math.cos(a) * ka, sa = (float) Math.sin(a) * ka;
            float cb = (float) Math.cos(b) * kb, sb = (float) Math.sin(b) * kb;
            float nx = out * -dr / len, ny = out * dy / len;
            quad(color, nx * (float) Math.cos(a), ny, nx * (float) Math.sin(a),
                    r0 * ca, y0, r0 * sa, r0 * cb, y0, r0 * sb, r1 * cb, y1, r1 * sb, r1 * ca, y1, r1 * sa);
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
