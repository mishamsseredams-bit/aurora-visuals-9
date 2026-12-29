package com.aurora.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Собственные эффекты: всё рисуется геометрией, без ванильных частиц. */
public class Fx {
    private static class Particle {
        Vec3d pos, vel;
        int shape, color;
        float size, gravity;
        long born, life;
    }

    private record Ring(Vec3d pos, float radius, int color, boolean flat, int style, long born) {
    }

    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final ArrayDeque<Vec3d> TRAIL = new ArrayDeque<>();

    private static BufferBuilder buf;
    private static Matrix4f matrix;
    private static Vec3d cam, right, up;

    static double rnd(double r) {
        return ThreadLocalRandom.current().nextDouble(-r, r);
    }

    static void clear() {
        PARTICLES.clear();
        RINGS.clear();
        TRAIL.clear();
        KillFx.clear();
        Extras.clear();
    }

    static void particle(Vec3d pos, Vec3d vel, int shape, int color, float size, float gravity, long life) {
        if (PARTICLES.size() > 1500) PARTICLES.remove(0);
        Particle p = new Particle();
        p.pos = pos;
        p.vel = vel;
        p.shape = shape;
        p.color = color;
        p.size = size;
        p.gravity = gravity;
        p.born = System.currentTimeMillis();
        p.life = life;
        PARTICLES.add(p);
    }

    static void ring(Vec3d pos, float radius, int color, boolean flat) {
        RINGS.add(new Ring(pos, radius, color, flat, -1, System.currentTimeMillis()));
    }

    static void jumpRing(Vec3d pos, float radius, int color, int style) {
        RINGS.add(new Ring(pos, radius, color, true, style, System.currentTimeMillis()));
    }

    /** Физика, вызывается раз в тик. */
    static void tick(Vec3d player) {
        long now = System.currentTimeMillis();
        for (Iterator<Particle> it = PARTICLES.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            if (now - p.born > p.life) {
                it.remove();
                continue;
            }
            p.pos = p.pos.add(p.vel);
            p.vel = p.shape == 6 ? p.vel : p.vel.multiply(0.9).add(0, -p.gravity, 0);
        }
        RINGS.removeIf(r -> now - r.born > life(r));
        if (Modules.trail.enabled) {
            TRAIL.addFirst(player);
            while (TRAIL.size() > (int) Modules.trail.get("Длина")) TRAIL.removeLast();
        } else {
            TRAIL.clear();
        }
    }

    private static void vertex(Vec3d p, int color) {
        buf.vertex(matrix, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(color);
    }

    static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int ab, int cd) {
        vertex(a, ab);
        vertex(b, ab);
        vertex(c, cd);
        vertex(d, cd);
    }

    /** Линия с мягким свечением, повёрнутая к камере. */
    /** Горизонтальный прямоугольник на земле. */
    static void plane(double x1, double y, double z1, double x2, double z2, int color) {
        quad(new Vec3d(x1, y, z1), new Vec3d(x2, y, z1), new Vec3d(x2, y, z2), new Vec3d(x1, y, z2), color, color);
    }

    /** Горизонтальный круг с переходом цвета от центра к краю. */
    static void disc(Vec3d c, double radius, int center, int edge) {
        Vec3d prev = c.add(radius, 0, 0);
        for (int i = 1; i <= 14; i++) {
            double a = Math.PI * 2 * i / 14;
            Vec3d next = c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            quad(c, c, next, prev, center, edge);
            prev = next;
        }
    }

    static void smooth(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int ca, int cb, int cc, int cd) {
        vertex(a, ca);
        vertex(b, cb);
        vertex(c, cc);
        vertex(d, cd);
    }

    static void line(Vec3d a, Vec3d b, double width, int color) {
        Vec3d side = b.subtract(a).crossProduct(a.subtract(cam));
        if (side.lengthSquared() < 1e-12) return;
        side = side.normalize();
        int clear = color & 0xFFFFFF;
        for (int s = -1; s <= 1; s += 2) {
            Vec3d o = side.multiply(width * 3 * s);
            quad(a, b, b.add(o), a.add(o), Module.alpha(color, (color >>> 24) / 2), clear);
            Vec3d core = side.multiply(width * s);
            quad(a, b, b.add(core), a.add(core), color, color);
        }
    }

    static void circle(Vec3d center, Vec3d u, Vec3d v, double radius, double width, int color) {
        Vec3d prev = center.add(u.multiply(radius));
        for (int i = 1; i <= 40; i++) {
            double a = Math.PI * 2 * i / 40;
            Vec3d next = center.add(u.multiply(Math.cos(a) * radius)).add(v.multiply(Math.sin(a) * radius));
            line(prev, next, width, color);
            prev = next;
        }
    }

    private static Vec3d flatOffset(Vec3d center, double x, double y, double s) {
        return center.add(right.multiply(x * s)).add(up.multiply(y * s));
    }

    private static void glow(Vec3d c, double radius, int color) {
        Vec3d prev = flatOffset(c, 1, 0, radius);
        int edge = color & 0xFFFFFF;
        for (int i = 1; i <= 12; i++) {
            double a = Math.PI * 2 * i / 12;
            Vec3d next = flatOffset(c, Math.cos(a), Math.sin(a), radius);
            quad(c, c, next, prev, color, edge);
            prev = next;
        }
    }

    static void sprite(Vec3d c, int shape, double s, int color) {
        int alpha = color >>> 24;
        if (shape == 6) { // капля дождя
            line(c, c.add(0, s, 0), 0.004, color);
            return;
        }
        glow(c, s * 3, Module.alpha(color, alpha / 3));
        if (shape == 4) {
            glow(c, s * 1.2, Module.alpha(color, alpha));
            glow(c, s * 0.5, Module.alpha(0xFFFFFF, alpha));
            return;
        }
        if (shape == 5) {
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16, b = Math.PI * 2 * (i + 1) / 16;
                line(flatOffset(c, Math.cos(a), Math.sin(a), s), flatOffset(c, Math.cos(b), Math.sin(b), s),
                        s * 0.06, color);
            }
            glow(flatOffset(c, -0.35, 0.35, s), s * 0.4, Module.alpha(0xFFFFFF, alpha));
            return;
        }
        int n = shape == 1 ? 24 : shape == 0 ? 10 : 8;
        Vec3d prev = null;
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * 2 * i / n;
            double x, y;
            if (shape == 1) { // сердце
                x = Math.pow(Math.sin(a), 3);
                y = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16;
            } else {
                double r = shape == 0 ? (i % 2 == 0 ? 1 : 0.45) : shape == 2 ? (i % 2 == 0 ? 1.3 : 0.2) : 1;
                x = Math.sin(a) * r;
                y = Math.cos(a) * r;
            }
            Vec3d next = flatOffset(c, x, y, s);
            if (shape == 3) line(c, next, s * 0.08, color);
            else {
                if (prev != null) line(prev, next, s * 0.08, color);
                quad(c, c, next, prev == null ? next : prev,
                        Module.alpha(color, (color >>> 24) * 2 / 3), Module.alpha(color, (color >>> 24) / 4));
            }
            prev = next;
        }
    }

    static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || ctx.matrixStack() == null) return;
        float delta = ctx.tickCounter().getTickDelta(false);
        cam = ctx.camera().getPos();
        Vec3d look = Vec3d.fromPolar(ctx.camera().getPitch(), ctx.camera().getYaw());
        right = look.crossProduct(Vec3d.fromPolar(ctx.camera().getPitch() - 90, ctx.camera().getYaw())).normalize();
        up = right.crossProduct(look).normalize();
        matrix = ctx.matrixStack().peek().getPositionMatrix();
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        long now = System.currentTimeMillis();
        Vec3d x = new Vec3d(1, 0, 0), z = new Vec3d(0, 0, 1);

        Sky.render(cam, now);
        for (Particle p : PARTICLES) {
            float k = Math.max(0, 1 - (now - p.born) / (float) p.life);
            float age = now - p.born;
            float fade = Math.min(1, age / 250f) * Math.min(1, k * 2.5f);
            Vec3d sway = p.shape == 6 ? Vec3d.ZERO
                    : new Vec3d(Math.sin(age / 500.0 + p.born % 7), 0, Math.cos(age / 600.0 + p.born % 5)).multiply(0.08);
            sprite(p.pos.add(p.vel.multiply(delta)).add(sway), p.shape,
                    p.shape == 6 ? p.size : p.size * (0.5 + 0.5 * k),
                    Module.alpha(p.color, (int) ((p.color >>> 24) * fade)));
        }
        for (Ring r : RINGS) {
            float t = Math.min(1, (now - r.born) / (float) life(r));
            int color = Module.alpha(r.color, (int) (255 * (1 - t)));
            double radius = r.radius * (1 - (1 - t) * (1 - t));
            if (r.style >= 0) {
                jumpShape(r, t, radius, color);
                continue;
            }
            circle(r.pos, r.flat ? x : right, r.flat ? z : up, radius, 0.015, color);
            circle(r.pos, r.flat ? x : right, r.flat ? z : up, radius * 0.75, 0.008, color);
        }
        Ground.render(now);
        KillFx.render(now);
        Extras.renderPrediction(delta);

        boolean third = !mc.options.getPerspective().isFirstPerson();
        PlayerEntity me = mc.player;
        if (third && !me.isInvisible() && !me.isSpectator()) {
            Vec3d top = me.getLerpedPos(delta).add(0, me.getHeight(), 0);
            if (Modules.hat.enabled) {
                int color = Modules.hat.getColor();
                Vec3d tip = top.add(0, 0.3, 0);
                Vec3d prev = top.add(0.6, 0.02, 0);
                for (int i = 1; i <= 36; i++) {
                    double a = Math.PI * 2 * i / 36;
                    Vec3d next = top.add(Math.cos(a) * 0.6, 0.02, Math.sin(a) * 0.6);
                    quad(tip, tip, next, prev, Module.alpha(color, 220), Module.alpha(color, 120));
                    line(prev, next, 0.008, color);
                    prev = next;
                }
            }
            if (Modules.nimbus.enabled) {
                circle(top.add(0, 0.35 + Math.sin(now / 300.0) * 0.04, 0), x, z, 0.32, 0.02, Modules.nimbus.getColor());
            }
        }

        if (Modules.trail.enabled && third) {
            Vec3d prev = mc.player.getLerpedPos(delta);
            int i = 0;
            for (Vec3d p : TRAIL) {
                int a = (int) (170 * (1 - i++ / (float) TRAIL.size()));
                int color = Module.alpha(Modules.trail.getColor(), a);
                quad(prev.add(0, 0.2, 0), p.add(0, 0.2, 0), p.add(0, 1.4, 0), prev.add(0, 1.4, 0), color, color);
                prev = p;
            }
        }

        LivingEntity target = Effects.target;
        if (Modules.targetEsp.enabled && target != null && target.isAlive() && Effects.visible(target)
                && now - Effects.lastHit < 3000) {
            targetMarker(target, delta, now);
        }

        if (Modules.blockOverlay.enabled && mc.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos b = hit.getBlockPos();
            int color = Modules.blockOverlay.getColor();
            for (int i = 0; i < 8; i++) {
                for (int bit = 1; bit <= 4; bit <<= 1) {
                    if ((i & bit) == 0) line(corner(b, i), corner(b, i | bit), 0.006, color);
                }
            }
        }

        BuiltBuffer built = buf.endNullable();
        if (built == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static long life(Ring r) {
        return r.style >= 0 ? (long) (Modules.jump.get("Время") * 1000) : 600;
    }

    private static void jumpShape(Ring r, float t, double radius, int color) {
        Vec3d x = new Vec3d(1, 0, 0), z = new Vec3d(0, 0, 1), p = r.pos;
        double spin = t * 3;
        switch (r.style) {
            case 0 -> circle(p, x, z, radius, 0.02, color);
            case 1 -> {
                circle(p, x, z, radius, 0.018, color);
                circle(p, x, z, radius * 0.6, 0.012, color);
            }
            case 2, 3 -> { // звезда и шестиугольник
                int n = r.style == 2 ? 10 : 6;
                Vec3d prev = null;
                for (int i = 0; i <= n; i++) {
                    double a = spin + Math.PI * 2 * i / n;
                    Vec3d next = around(p, a, r.style == 2 && i % 2 == 1 ? radius * 0.45 : radius, 0);
                    if (prev != null) line(prev, next, 0.018, color);
                    prev = next;
                }
            }
            case 4 -> {
                for (int i = 0; i < 4; i++) {
                    circle(p, x, z, radius * (1 - i * 0.22), 0.01, Module.alpha(color, (color >>> 24) / (i + 1)));
                }
            }
            case 5 -> {
                for (int arm = 0; arm < 3; arm++) {
                    Vec3d prev = p;
                    for (int i = 1; i <= 24; i++) {
                        double k = i / 24.0;
                        Vec3d next = around(p, arm * Math.PI * 2 / 3 + k * 4 + spin, radius * k, 0);
                        line(prev, next, 0.014, color);
                        prev = next;
                    }
                }
            }
            case 6 -> {
                Vec3d prev = null;
                for (int i = 0; i <= 40; i++) {
                    double a = Math.PI * 2 * i / 40;
                    double hx = Math.pow(Math.sin(a), 3);
                    double hz = -(13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16;
                    Vec3d next = p.add(hx * radius, 0, hz * radius);
                    if (prev != null) line(prev, next, 0.018, color);
                    prev = next;
                }
            }
            case 8 -> { // подсветка блоков
                int bx = (int) Math.floor(p.x), bz = (int) Math.floor(p.z), reach = (int) Math.ceil(radius);
                for (int dx = -reach; dx <= reach; dx++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) > reach) continue;
                        double x1 = bx + dx + 0.03, z1 = bz + dz + 0.03;
                        plane(x1, p.y, z1, x1 + 0.94, z1 + 0.94, Module.alpha(color, (color >>> 24) / 4));
                        line(new Vec3d(x1, p.y, z1), new Vec3d(x1 + 0.94, p.y, z1), 0.006, color);
                        line(new Vec3d(x1, p.y, z1), new Vec3d(x1, p.y, z1 + 0.94), 0.006, color);
                    }
                }
            }
            case 9 -> { // рваное электрическое кольцо
                java.util.Random random = new java.util.Random(System.currentTimeMillis() / 70);
                Vec3d first = around(p, 0, radius, 0), prev = first;
                for (int i = 1; i < 44; i++) {
                    Vec3d next = around(p, Math.PI * 2 * i / 44, radius * (0.93 + random.nextDouble() * 0.14), 0);
                    line(prev, next, 0.012, color);
                    prev = next;
                }
                line(prev, first, 0.012, color);
            }
            case 10 -> { // диск с прожилками и осколками
                int alpha = color >>> 24;
                disc(p, radius, Module.alpha(color, alpha / 5), Module.alpha(color, alpha / 2));
                circle(p, x, z, radius, 0.025, color);
                circle(p, x, z, radius * 1.18, 0.01, Module.alpha(color, alpha / 2));
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    Vec3d middle = around(p, a, radius * 0.55, 0);
                    line(p, around(p, a, radius * 0.95, 0), 0.008, color);
                    line(middle, around(p, a + 0.3, radius * 0.85, 0), 0.006, color);
                    Vec3d shard = around(p, a + 0.2, radius * (1.25 + t * 0.6), Math.sin(Math.PI * t) * (0.2 + i % 3 * 0.2));
                    quad(shard.add(0, 0.12, 0), shard.add(0.07, 0, 0), shard.add(0, -0.05, 0), shard.add(-0.07, 0, 0),
                            color, Module.alpha(color, alpha / 3));
                }
            }
            case 11 -> { // цветок
                int alpha = color >>> 24;
                for (int layer = 0; layer < 2; layer++) {
                    for (int i = 0; i < 10; i++) {
                        double a = Math.PI * 2 * i / 10 + layer * 0.31 + spin * 0.2;
                        double length = radius * (1 - layer * 0.4);
                        Vec3d tip = around(p, a, length, 0.05 + layer * 0.25);
                        Vec3d l = around(p, a - 0.28, length * 0.55, 0.03 + layer * 0.12);
                        Vec3d r2 = around(p, a + 0.28, length * 0.55, 0.03 + layer * 0.12);
                        quad(p, l, tip, r2, Module.alpha(0xFFFFFF, alpha), Module.alpha(color, alpha * 2 / 3));
                        line(l, tip, 0.008, color);
                        line(r2, tip, 0.008, color);
                    }
                }
            }
            default -> {
                for (int i = 0; i < 16; i++) {
                    double a = spin + Math.PI * 2 * i / 16;
                    line(around(p, a, radius * 0.45, 0), around(p, a, radius * (i % 2 == 0 ? 1.2 : 0.9), 0), 0.016, color);
                }
                circle(p, x, z, radius * 0.4, 0.012, color);
            }
        }
    }

    private static Vec3d around(Vec3d c, double angle, double radius, double height) {
        return c.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    private static void crystal(Vec3d c, double s, int color) {
        Vec3d top = c.add(0, s * 1.8, 0), bottom = c.add(0, -s * 1.8, 0);
        Vec3d[] side = {c.add(s, 0, 0), c.add(0, 0, s), c.add(-s, 0, 0), c.add(0, 0, -s)};
        for (int i = 0; i < 4; i++) {
            Vec3d a = side[i], b = side[(i + 1) % 4];
            int shade = Module.alpha(color, 90 + i * 35);
            quad(top, top, a, b, shade, shade);
            quad(bottom, bottom, a, b, shade, shade);
            line(top, a, s * 0.07, color);
            line(bottom, a, s * 0.07, color);
            line(a, b, s * 0.07, color);
        }
    }

    /** Маркер на цели. Проверка глубины включена: сквозь стены не видно. */
    private static void targetMarker(LivingEntity target, float delta, long now) {
        Module m = Modules.targetEsp;
        int color = m.getColor();
        double size = m.get("Размер"), t = now / 1000.0 * m.get("Скорость");
        double h = target.getHeight(), r = target.getWidth() * size;
        Vec3d base = target.getLerpedPos(delta);
        Vec3d mid = base.add(0, h / 2, 0);
        // плоские маркеры выносим перед телом, чтобы они не тонули в модели
        Vec3d front = mid.add(cam.subtract(mid).normalize().multiply(target.getWidth()));
        Vec3d x = new Vec3d(1, 0, 0), z = new Vec3d(0, 0, 1), y = new Vec3d(0, 1, 0);
        switch ((int) m.get("Вид")) {
            case 0 -> { // круг вверх-вниз
                double level = (Math.sin(t * 3) + 1) / 2 * h;
                for (int i = 0; i < 4; i++) {
                    double off = Math.cos(t * 3) * i * 0.05;
                    circle(base.add(0, level - off, 0), x, z, r, 0.012, Module.alpha(color, 230 - i * 55));
                }
            }
            case 1 -> { // светящиеся шары с хвостами
                for (int g = 0; g < 3; g++) {
                    for (int i = 0; i < 26; i++) {
                        double time = t * 3 - i * 0.055;
                        double a = time + g * Math.PI * 2 / 3;
                        double level = Math.sin(time * 0.8 + g * 2) * h * 0.38;
                        float k = 1 - i / 26f;
                        sprite(around(mid, a, r * 1.2, level), 4, 0.085 * size * k,
                                Module.alpha(color, (int) (230 * k)));
                    }
                }
            }
            case 2 -> { // вращающийся квадрат
                for (int layer = 0; layer < 2; layer++) {
                    double rot = (layer == 0 ? t : -t) * 2;
                    double s = (0.45 - layer * 0.17) * size * (1 + Math.sin(t * 4) * 0.08);
                    for (int i = 0; i < 4; i++) {
                        double a = rot + i * Math.PI / 2;
                        Vec3d p = flatOffset(front, Math.cos(a), Math.sin(a), s);
                        Vec3d next = flatOffset(front, Math.cos(a + Math.PI / 2), Math.sin(a + Math.PI / 2), s);
                        line(p, p.lerp(next, 0.35), 0.014, color);
                        line(next, next.lerp(p, 0.35), 0.014, color);
                    }
                }
            }
            case 3 -> { // кристаллы по кругу
                for (int i = 0; i < 6; i++) {
                    double a = t * 1.5 + i * Math.PI / 3;
                    crystal(around(mid, a, r * 1.3, (i % 2 == 0 ? 0.3 : -0.3) * h), 0.07 * size, color);
                }
            }
            case 4 -> { // двойная спираль
                for (int strand = 0; strand < 2; strand++) {
                    Vec3d prev = null;
                    for (int i = 0; i <= 60; i++) {
                        double a = i / 60.0 * Math.PI * 4 + t * 3 + strand * Math.PI;
                        Vec3d next = around(base, a, r, i / 60.0 * h);
                        if (prev != null) line(prev, next, 0.012, Module.alpha(color, 60 + i * 3));
                        prev = next;
                    }
                }
            }
            case 5 -> { // наклонные орбиты
                for (int i = 0; i < 3; i++) {
                    double a = t * 1.5 + i * Math.PI / 3;
                    Vec3d u = new Vec3d(Math.cos(a), 0, Math.sin(a));
                    Vec3d side = new Vec3d(-Math.sin(a), 0, Math.cos(a));
                    Vec3d v = side.multiply(0.6).add(y.multiply(0.8));
                    circle(mid, u, v, r * 1.4, 0.01, color);
                }
            }
            case 6 -> { // звёзды
                for (int i = 0; i < 7; i++) {
                    double a = t * 2 + i * Math.PI * 2 / 7;
                    sprite(around(mid, a, r * 1.3, Math.sin(t * 2 + i) * h * 0.4), 0, 0.11 * size, color);
                }
            }
            case 8 -> { // вихрь светящихся лент
                for (int ribbon = 0; ribbon < 3; ribbon++) {
                    Vec3d prev = null;
                    for (int i = 0; i <= 24; i++) {
                        double a = t * 4 + ribbon * Math.PI * 2 / 3 + i * 0.11;
                        Vec3d next = around(mid, a, r * 1.2, Math.sin(a * 0.7 + ribbon) * h * 0.32);
                        int fade = Module.alpha(color, 30 + i * 9);
                        if (prev != null) line(prev, next, 0.005 + 0.04 * size * i / 24, fade);
                        prev = next;
                    }
                }
            }
            case 9 -> { // яркое кольцо у ног
                Vec3d feet = base.add(0, 0.25, 0);
                circle(feet, x, z, r * 1.2, 0.07 * size, Module.alpha(color, 140));
                circle(feet, x, z, r * 1.2, 0.025, 0xE0FFFFFF);
                for (int i = 0; i < 4; i++) {
                    sprite(around(feet, t * 4 + i * Math.PI / 2, r * 1.2, 0), 4, 0.1 * size, color);
                }
            }
            case 10 -> { // нимб над головой
                Vec3d crown = base.add(0, h + 0.05 + Math.sin(t * 3) * 0.05, 0);
                circle(crown, x, z, r * 0.95, 0.06 * size, Module.alpha(color, 150));
                circle(crown, x, z, r * 0.95, 0.018, 0xF0FFFFFF);
                circle(crown.add(0, 0.12, 0), x, z, r * 0.9, 0.012, Module.alpha(color, 120));
            }
            case 11 -> { // вращающиеся дуги
                double s = 0.42 * size;
                for (int part = 0; part < 3; part++) {
                    Vec3d prev = null;
                    for (int i = 0; i <= 10; i++) {
                        double a = t * 3 + part * Math.PI * 2 / 3 + i * 0.15;
                        Vec3d next = flatOffset(front, Math.cos(a), Math.sin(a), s);
                        if (prev != null) line(prev, next, 0.03, color);
                        prev = next;
                    }
                }
            }
            case 12 -> { // разлетающиеся осколки
                for (int i = 0; i < 18; i++) {
                    double k = (t * 0.9 + i / 18.0) % 1;
                    Vec3d p = around(mid, i * 2.4 + t, r * (0.5 + k * 1.6), (i % 7 - 3) * h * 0.13 + k * 0.3);
                    double q = 0.11 * size * (1 - k);
                    quad(flatOffset(p, 0, 1.4, q), flatOffset(p, 1, 0, q), flatOffset(p, 0, -0.6, q),
                            flatOffset(p, -1, 0, q), 0xF0FFFFFF, Module.alpha(color, (int) (220 * (1 - k))));
                    sprite(p, 4, q * 0.4, Module.alpha(color, (int) (160 * (1 - k))));
                }
            }
            default -> { // уголки прицела
                double s = (0.5 + Math.sin(t * 4) * 0.05) * size;
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        Vec3d c = flatOffset(front, sx * 0.8, sy, s);
                        line(c, flatOffset(front, sx * 0.4, sy, s), 0.014, color);
                        line(c, flatOffset(front, sx * 0.8, sy * 0.6, s), 0.014, color);
                    }
                }
            }
        }
    }

    private static Vec3d corner(BlockPos b, int i) {
        return new Vec3d(b.getX() + (i & 1), b.getY() + ((i >> 1) & 1), b.getZ() + ((i >> 2) & 1));
    }
}
