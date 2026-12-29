package com.aurora.visuals;

public class Modules {
    public static Module hitFx, bubble, hitSound, targetEsp, marker;
    public static Module swing, viewModel, hat, nimbus, trail, jump;
    public static Module sky, time, fog, ambient, blockOverlay, fullBright, aspect, crosshair, overlays;
    public static Module watermark, targetHud, potions, cooldowns, totems, info, keys, armor;
    public static Module streamer, alerts, weather, invAnim, mainMenu, totem, background, scoreboard, killFx, predictions, trapTimer, clouds, skyDome;

    static Module visual(String id, String name, boolean on) {
        return new Module(id, name, "Visuals", on);
    }

    static Module hud(String id, String name, boolean on) {
        return new Module(id, name, "HUD", on);
    }

    static void init() {
        hitFx = visual("hitfx", "Hit Particles", true)
                .mode("Форма", 0, "Звёзды", "Сердца", "Искры", "Снежинки").num("Количество", 18, 4, 60, 2).color(2);
        bubble = visual("bubble", "Hit Bubble", true).num("Радиус", 1, 0.4f, 2.5f, 0.1f).color(6);
        hitSound = visual("sound", "Hit Sound", false).mode("Звук", 0, "Клик", "Звон", "Поп");
        targetEsp = visual("esp", "Target ESP", true)
                .mode("Вид", 1, "Круг", "Призраки", "Маркер", "Кристаллы", "Спираль", "Орбиты", "Звёзды", "Уголки",
                        "Вихрь", "Кольцо у ног", "Нимб", "Дуги", "Осколки")
                .num("Размер", 1, 0.5f, 2, 0.1f).num("Скорость", 1, 0.2f, 3, 0.2f).color(0);
        marker = visual("marker", "Хитмаркер", true).num("Размер", 6, 3, 14, 1).color(6);
        swing = visual("swing", "Animations", true)
                .mode("Стиль", 1, "Обычная", "Рубящая", "Выпад", "Вращение", "Плавная").num("Сила", 1, 0.2f, 2, 0.1f);
        viewModel = visual("viewmodel", "Custom Hand", false)
                .num("X", 0, -1, 1, 0.05f).num("Y", 0, -1, 1, 0.05f).num("Z", 0, -1, 1, 0.05f)
                .num("Размер", 1, 0.3f, 2, 0.05f).num("Поворот", 0, -180, 180, 5);
        hat = visual("hat", "China Hat", false).color(3);
        nimbus = visual("nimbus", "Nimbus", false).color(5);
        trail = visual("trail", "Trails", false).num("Длина", 20, 5, 50, 5).color(7);
        jump = visual("jump", "Jump Circles", true)
                .mode("Вид", 0, "Кольцо", "Двойное", "Звезда", "Шестиугольник", "Волны", "Спираль", "Сердце", "Лучи",
                        "Блоки", "Молния", "Ледяной диск", "Цветок")
                .num("Время", 0.8f, 0.4f, 2.5f, 0.1f).num("Радиус", 1, 0.4f, 2.5f, 0.1f).color(6);
        sky = visual("sky", "World Color", false).color(2);
        time = visual("time", "Time Changer", false).num("Час", 18, 0, 23, 1).mode("Без дождя", 1, "Нет", "Да");
        fog = visual("fog", "Custom Fog", false).num("Дальность", 0.7f, 0.2f, 2, 0.1f).color(2);
        ambient = visual("ambient", "World Particles", true)
                .mode("Форма", 4, "Звёзды", "Сердца", "Искры", "Снежинки", "Свечение", "Орбы").num("Плотность", 2, 1, 10, 1).color(0);
        blockOverlay = visual("block", "Block Overlay", true).color(0);
        fullBright = visual("bright", "Full Bright", false);
        aspect = visual("aspect", "Aspect Ratio", false).num("Растяжение", 1.2f, 0.6f, 1.8f, 0.05f);
        crosshair = visual("cross", "Crosshair", false)
                .mode("Форма", 0, "Крест", "Точка", "Круг").num("Размер", 4, 2, 10, 1).color(6);
        overlays = visual("overlays", "Чистый экран", false);

        watermark = hud("watermark", "Watermark", true).color(0).at(-1, 4);
        targetHud = hud("target", "Target HUD", true).color(0).at(300, 150);
        potions = hud("potions", "Potions", true).color(0).at(6, 40);
        cooldowns = hud("cooldowns", "Cooldowns", true).color(0).at(6, 120);
        totems = hud("totems", "Totem Tracker", true).color(5).at(6, 180);
        info = hud("info", "Координаты", true).color(0).at(6, 6);
        keys = hud("keys", "Клавиши", false).color(0).at(90, 180);
        armor = hud("armor", "Броня", true).mode("Вид", 0, "Строка", "Столбик").color(6).at(6, 205);

        weather = visual("weather", "3D Погода", false).mode("Тип", 0, "Дождь", "Снег", "Гроза").num("Сила", 3, 1, 8, 1)
                .mode("На земле", 1, "Нет", "Да");
        clouds = visual("clouds", "Свои облака", false).num("Количество", 14, 4, 30, 2).color(6);
        invAnim = visual("invanim", "Inventory Anim", true);
        mainMenu = new Module("mainmenu", "Своё главное меню", "Utilities", true);
        totem = visual("totem", "Totem в руке", false)
                .num("X", 0, -1, 1, 0.05f).num("Y", 0, -1, 1, 0.05f).num("Размер", 1, 0.3f, 2, 0.05f);
        background = new Module("background", "Фоны меню", "Utilities", true)
                .mode("Фон", 0, Backdrop.NAMES);
        scoreboard = new Module("scoreboard", "Скрыть табло", "Utilities", false);
        killFx = visual("killfx", "Kill Effects", true).mode("Вид", 0, KillFx.NAMES).color(1);
        predictions = visual("predict", "Predictions", false).color(4);
        trapTimer = visual("trap", "Таймер трапки", true).num("Секунды", 15, 3, 60, 1).color(5);
        skyDome = visual("skydome", "Sky Shaders", false).mode("Небо", 2, Sky.NAMES);
        streamer = new Module("streamer", "Streamer Mode", "Utilities", false);
        alerts = new Module("alerts", "Уведомления", "Utilities", true)
                .num("Зач. яблоко HP", 6, 2, 20, 1).num("Гэпл HP", 10, 2, 20, 1).num("Зелье HP", 14, 2, 20, 1)
                .mode("Звук", 1, "Нет", "Да").color(5);
    }
}
