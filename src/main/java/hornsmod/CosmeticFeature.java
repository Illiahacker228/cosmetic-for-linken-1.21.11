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

import org.joml.Vector3f;

public class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("hornsmod", "textures/white.png");
    private static final Identifier SOFT = Identifier.of("hornsmod", "textures/soft.png");
    private static final int FULL = LightmapTextureManager.MAX_LIGHT_COORDINATE;

    private MatrixStack m;
    private VertexConsumer vc;
    private int light;
    private float crownAge;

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
        var head = getContextModel().head;
        float sx = head.xScale, sy = head.yScale, sz = head.zScale;
        head.xScale = head.yScale = head.zScale = 1; // косметика не сжимается вместе со скрытой головой
        head.applyTransform(matrices);
        head.xScale = sx;
        head.yScale = sy;
        head.zScale = sz;
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        draw(queue, matrices, RenderLayers.entityCutoutNoCull(WHITE), worldLight, () -> {
            if (Config.is("hood") && !Config.is("headless") && !Config.is("pumpkin")) hood();
            if (Config.is("horns")) { horn(1); horn(-1); }
            if (Config.is("crown")) { crownAge = age; crown(); }
            if (Config.is("hat")) hat();
            if (Config.is("feathers")) feathers(age);
            if (Config.is("pumpkin")) pumpkin();
        });
        if (Config.is("fire")) draw(queue, matrices, RenderLayers.entityTranslucentEmissive(SOFT), FULL,
                () -> flame(age, speed, 0xFFF4B0, 0xFFA418, 0xE04000));
        if (Config.is("bluefire")) draw(queue, matrices, RenderLayers.entityTranslucentEmissive(SOFT), FULL,
                () -> flame(age, speed, 0xE8FFFF, 0x30F0E0, 0x0080C0));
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

    /** Гладкий остроконечный капюшон с золотой каймой и светящимися глазами. */
    private void hood() {
        int cloth = 0xFFF4F4F6, shade = 0xFFE2E2EA, gold = 0xFFE9B840;
        // {y, радиус, сдвиг назад}: много колец дают плавную форму
        float[][] p = {{2.5f, 6.6f, 0}, {.5f, 5.9f, 0}, {-2, 5.8f, 0}, {-4.5f, 5.95f, 0}, {-7, 5.85f, 0},
                {-8.8f, 5.35f, .2f}, {-10.2f, 4.4f, .7f}, {-11.5f, 3.1f, 1.6f}, {-12.7f, 1.7f, 2.9f}, {-14, .08f, 4.8f}};
        int n = 40;
        for (int r = 0; r < p.length - 1; r++) {
            float open = p[r][0] > -8 ? 46 : 0; // проём для лица
            for (int q = 0; q < n; q++) {
                float a = open + (360 - 2 * open) * q / n, b = open + (360 - 2 * open) * (q + 1) / n;
                int c = (q / 4) % 2 == 0 ? cloth : shade; // мягкие складки
                ring(c, hoodPoint(p[r], a), hoodPoint(p[r], b), hoodPoint(p[r + 1], b), hoodPoint(p[r + 1], a));
            }
            if (open > 0) for (float a : new float[]{open, 360 - open}) {
                Vector3f from = hoodPoint(p[r], a), to = hoodPoint(p[r + 1], a);
                tube(from.x, from.y, from.z, .4f, to.x, to.y, to.z, .4f, gold);
            }
        }
        box(-4.3f, -8.2f, -4.25f, 4.3f, .2f, -4.1f, 0xFF050508);
        for (int side : new int[]{1, -1}) box(side * 2 - .9f, -4.4f, -4.4f, side * 2 + .9f, -3.7f, -4.26f, 0xFF60E0FF);
    }

    private Vector3f hoodPoint(float[] p, float degrees) {
        double a = Math.toRadians(degrees);
        return new Vector3f(p[1] * (float) Math.sin(a), p[0], -p[1] * (float) Math.cos(a) + p[2]);
    }

    /** Цельный рог без щелей: соседние кольца общие, поверх идёт спираль. */
    private void horn(int side) {
        int n = 40, sides = 14;
        Vector3f[][] v = new Vector3f[n + 1][sides + 1];
        Vector3f[] spiral = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n, u = 1 - t;
            float x = side * (u * u * u * 3.6f + 3 * u * u * t * 11 + 3 * u * t * t * 12 + t * t * t * 6);
            float y = u * u * u * -6 + 3 * u * u * t * -6 + 3 * u * t * t * -15 + t * t * t * -19;
            // касательная кривой, по ней разворачиваем кольцо
            float dx = side * (3 * u * u * 7.4f + 6 * u * t * 1 + 3 * t * t * -6);
            float dy = 6 * u * t * -9 + 3 * t * t * -4;
            Vector3f center = new Vector3f(x, y, 0);
            Vector3f normal = new Vector3f(-dy, dx, 0).normalize();
            float r = 1.6f * u + .04f;
            for (int q = 0; q <= sides; q++) {
                double a = 2 * Math.PI * q / sides;
                v[i][q] = new Vector3f(normal).mul(r * (float) Math.cos(a)).add(0, 0, r * (float) Math.sin(a)).add(center);
            }
            double a = t * Math.PI * 9 * side;
            float out = r + .08f;
            spiral[i] = new Vector3f(normal).mul(out * (float) Math.cos(a)).add(0, 0, out * (float) Math.sin(a)).add(center);
        }
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            int base = t < .55f ? mix(0x17121A, 0x7A0F18, t / .55f) : mix(0x7A0F18, 0xFFB52E, (t - .55f) / .45f);
            for (int q = 0; q < sides; q++) {
                int c = 0xFF000000 | mix(base, 0x000000, (q + i / 2) % 3 * .09f); // фактура чешуек
                ring(c, v[i][q], v[i][q + 1], v[i + 1][q + 1], v[i + 1][q]);
            }
            Vector3f a = spiral[i], b = spiral[i + 1];
            float w = .28f * (1 - t) + .04f;
            tube(a.x, a.y, a.z, w, b.x, b.y, b.z, w, 0xFFE9B840);
        }
    }

    /** Пламя из мягких клубов: широкое яркое основание, вытянутый язык, искры и дым. */
    private void flame(float age, float speed, int core, int mid, int edge) {
        float lift = 1 - speed * .35f;
        for (int i = 0; i < 56; i++) {
            float t = (age * .045f + i * .618f) % 1f; // жизнь клуба от 0 до 1
            float spread = (i % 7 - 3) * .55f * (1 - t);
            float x = spread + (float) Math.sin(age * .3f + t * 7) * t * 1.3f;
            float y = -10.5f - t * 17 * lift;
            float z = (i % 5 - 2) * .45f * (1 - t) + speed * t * t * 14;
            float size = (3.8f * (1 - t) + .7f) * (t < .12f ? .6f + t * 3.3f : 1);
            int rgb = t < .35f ? mix(core, mid, t / .35f) : mix(mid, edge, (t - .35f) / .65f);
            int alpha = (int) (200 * Math.min(1, (1 - t) * 1.6f));
            puff(x, y, z, size, size * 1.35f, alpha << 24 | rgb);
        }
        for (int i = 0; i < 18; i++) { // искры
            float t = (age * .03f + i * .381f) % 1f;
            float x = (float) Math.sin(i * 12.9f) * (1 + t * 3);
            float z = (float) Math.cos(i * 7.3f) * (1 + t * 2) + speed * t * t * 16;
            puff(x, -15 - t * 17 * lift, z, .35f, .45f, (int) (255 * (1 - t)) << 24 | mid);
        }
        for (int i = 0; i < 6; i++) { // дымок
            float t = (age * .018f + i / 6f) % 1f;
            puff((float) Math.sin(age * .1f + i) * 1.5f, -25 - t * 10 * lift, speed * 14, 1.5f + t * 2, 2 + t * 2,
                    (int) (55 * (1 - t)) << 24 | 0x707070);
        }
    }

    private static int mix(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }

    /** Три скрещенные плоскости с мягкой текстурой: объёмный клуб с любой стороны. */
    private void puff(float x, float y, float z, float w, float h, int c) {
        MatrixStack.Entry e = m.peek();
        for (int k = 0; k < 3; k++) {
            float dx = (float) Math.cos(k * Math.PI / 3) * w, dz = (float) Math.sin(k * Math.PI / 3) * w;
            corner(e, x - dx, y - h, z - dz, 0, 0, c);
            corner(e, x + dx, y - h, z + dz, 1, 0, c);
            corner(e, x + dx, y + h, z + dz, 1, 1, c);
            corner(e, x - dx, y + h, z - dz, 0, 1, c);
        }
    }

    private void corner(MatrixStack.Entry e, float x, float y, float z, float u, float v, int c) {
        vc.vertex(e, x, y, z).color((c >> 16) & 255, (c >> 8) & 255, c & 255, c >>> 24).texture(u, v)
          .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, 0, -1, 0);
    }

    private void wing(int side, float flap) {
        m.push();
        m.translate(1.5f * side, 2, Config.is("hood") ? 3.6f : 2.6f);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * (25 + flap)));
        for (int i = 0; i < 5; i++) {
            float angle = (float) Math.toRadians(-38 + i * 18), len = 10 - i * 1.2f;
            float x = side * len * (float) Math.cos(angle), y = len * (float) Math.sin(angle);
            tube(0, 0, i * .12f, .5f, x * .6f, y * .6f, i * .12f, 1.1f, 0xFF18181C);
            tube(x * .6f, y * .6f, i * .12f, 1.1f, x, y, i * .12f, .02f, 0xFF0A0A0C);
        }
        m.pop();
    }

    /** Фетровая шляпа: круглые поля, белая лента, продавленный верх. */
    private void hat() {
        int felt = 0xFF17171A;
        lathe(new float[][]{{-7.4f, 8.6f}, {-7.9f, 8.7f}, {-8.1f, 5}}, 0, 360, felt, 0);
        lathe(new float[][]{{-7.9f, 5.1f}, {-9.6f, 5}}, 0, 360, 0xFFEDEDED, 0);
        lathe(new float[][]{{-9.6f, 4.95f}, {-12, 4.3f}, {-13.2f, 3.4f}, {-12.4f, 1.6f}, {-12.2f, .1f}}, 0, 360, felt, 0);
    }

    private void pumpkin() {
        int orange = 0xFFE87410, glow = 0xFFFFE060;
        lathe(new float[][]{{1, 2.5f}, {0, 5.4f}, {-2, 6.7f}, {-4, 7}, {-6, 6.7f}, {-8, 5.6f}, {-9.6f, 3.4f}, {-9.2f, .1f}}, 0, 360, orange, .45f);
        tube(0, -9, 0, 1, .4f, -11, 0, .7f, 0xFF4C6A1E);
        tube(.4f, -11, 0, .7f, 2, -12, 0, .35f, 0xFF4C6A1E);
        for (int side : new int[]{1, -1}) {
            for (int i = 0; i < 4; i++) {
                box(side * 3 - 1.6f + i * .4f, -5 - i * .55f, -7.6f, side * 3 + 1.6f - i * .4f, -4.45f - i * .55f, -6.5f, glow);
            }
        }
        box(-3.5f, -2, -7.5f, 3.5f, -.9f, -6.4f, glow);
        for (float x : new float[]{-2.4f, .2f, 2}) box(x, -2, -7.65f, x + .7f, -1.4f, -7.4f, orange);
    }

    /** Тело вращения. profile: {y, радиус}; углы считаются от лица; rib: дольки. */
    private void lathe(float[][] profile, float from, float to, int color, float rib) {
        int n = 32;
        for (int j = 0; j < profile.length - 1; j++) {
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(from + (to - from) * i / n), b = Math.toRadians(from + (to - from) * (i + 1) / n);
                ring(color, ringPoint(profile[j], a, rib), ringPoint(profile[j], b, rib),
                        ringPoint(profile[j + 1], b, rib), ringPoint(profile[j + 1], a, rib));
            }
        }
    }

    private Vector3f ringPoint(float[] p, double a, float rib) {
        float r = p[1] * (1 + rib * .25f * (float) (Math.abs(Math.sin(a * 5)) - .5));
        return new Vector3f(r * (float) Math.sin(a), p[0], -r * (float) Math.cos(a));
    }

    private void tube(float x1, float y1, float z1, float r1, float x2, float y2, float z2, float r2, int color) {
        Vector3f p = new Vector3f(x1, y1, z1), q = new Vector3f(x2, y2, z2);
        Vector3f d = new Vector3f(q).sub(p).normalize();
        Vector3f axis = Math.abs(d.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f u = new Vector3f(d).cross(axis).normalize(), v = new Vector3f(d).cross(u);
        int n = 12;
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n, b = 2 * Math.PI * (i + 1) / n;
            ring(color, around(p, u, v, a, r1), around(p, u, v, b, r1), around(q, u, v, b, r2), around(q, u, v, a, r2));
        }
    }

    private Vector3f around(Vector3f c, Vector3f u, Vector3f v, double a, float r) {
        return new Vector3f(c).add(new Vector3f(u).mul(r * (float) Math.cos(a))).add(new Vector3f(v).mul(r * (float) Math.sin(a)));
    }

    private void ring(int color, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if (n.lengthSquared() < 1e-6f) n.set(0, -1, 0); else n.normalize();
        quad(color, n.x, n.y, n.z, a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z);
    }

    /** Круглая парящая корона, медленно вращается. */
    private void crown() {
        float age = crownAge;
        m.push();
        m.translate(0, -2.5f + (float) Math.sin(age * .1f) * .7f, 0);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(age * 1.8f));
        int gold = 0xFFFFC52E, shine = 0xFFFFE58A;
        lathe(new float[][]{{-9.3f, 4.6f}, {-10.9f, 4.8f}}, 0, 360, gold, 0);
        lathe(new float[][]{{-9.2f, 4.8f}, {-9.6f, 4.85f}}, 0, 360, shine, 0);
        for (int i = 0; i < 8; i++) {
            float a = (float) (i * Math.PI / 4), x = (float) Math.sin(a) * 4.7f, z = (float) Math.cos(a) * 4.7f;
            float top = i % 2 == 0 ? -14 : -12.6f;
            tube(x, -10.8f, z, 1, x * 1.06f, top, z * 1.06f, .05f, gold);
            box(x * 1.06f - .35f, top - .6f, z * 1.06f - .35f, x * 1.06f + .35f, top + .1f, z * 1.06f + .35f, shine);
            box(x * 1.03f - .45f, -10.5f, z * 1.03f - .45f, x * 1.03f + .45f, -9.7f, z * 1.03f + .45f,
                    i % 2 == 0 ? 0xFFD8203A : 0xFF2A70E8);
        }
        m.pop();
    }


    /** Венец: золотой обруч с камнем и два веера слоёных перьев. */
    private void feathers(float age) {
        m.push();
        m.translate(0, (float) Math.sin(age * .1f) * .4f, 0);
        int gold = 0xFFE9B840;
        lathe(new float[][]{{-6.2f, 5.9f}, {-7.2f, 5.9f}}, 0, 360, gold, 0);
        tube(0, -6.7f, -5.9f, 1.3f, 0, -6.7f, -6.7f, .1f, 0xFF30C8FF);
        tube(0, -7.5f, -6, .5f, 0, -10, -6.2f, .02f, gold);
        for (int side : new int[]{1, -1}) {
            tube(side * 5.6f, -6.7f, 0, 1.9f, side * 6.8f, -6.7f, 0, 1.3f, gold);
            for (int layer = 0; layer < 2; layer++) {
                for (int i = 0; i < 7 - layer * 2; i++) {
                    m.push();
                    m.translate(side * (6.2f + layer * .6f), -6.7f, -.4f + i * .35f);
                    m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -28));
                    m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (-75 + i * 22 + layer * 10)));
                    m.scale(1, 1, .25f); // плоское перо
                    float len = (9 - i * .6f) * (layer == 0 ? 1 : .6f);
                    int c = layer == 0 ? 0xFFDDE6F2 : 0xFFFFFFFF;
                    tube(0, 0, 0, .4f, side * len * .65f, 0, 0, 1.25f, c);
                    tube(side * len * .65f, 0, 0, 1.25f, side * len, 0, 0, .02f, c);
                    m.pop();
                }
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
