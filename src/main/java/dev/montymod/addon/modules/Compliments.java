package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import java.util.concurrent.ThreadLocalRandom;

public class Compliments extends Module {
    private static final String[] LINES = {
        "You’re amazing",
        "You’re wonderful",
        "You’re lovely",
        "You’re great",
        "You’re awesome",
        "You’re fantastic",
        "You’re incredible",
        "You’re brilliant",
        "You’re genuinely cool",
        "You’re such a good person",
        "You’re really sweet",
        "You’re so kind",
        "You’re thoughtful",
        "You’re charming",
        "You’re delightful",
        "You’re a joy to be around",
        "You’re a really good friend",
        "You’re a wonderful person",
        "You’re genuinely special",
        "You’re one of a kind",
        "You’re unforgettable",
        "You’re a breath of fresh air",
        "You make things better",
        "You’re effortlessly cool",
        "You have a great vibe",
        "You’re just really likeable",
        "You’re incredibly endearing",
        "You’re an absolute gem",
        "You’re a treasure",
        "You’re a sweetheart",
        "You’re just the best",
        "You’re pretty damn great",
        "You’re honestly fantastic",
        "You’re seriously wonderful",
        "You’re an absolute delight",
        "You’re so easy to appreciate",
        "You’re genuinely lovely",
        "You deserve so much praise",
        "You’re someone people are lucky to know"
    };

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> interval = sgGeneral.add(new IntSetting.Builder()
        .name("interval")
        .description("Seconds between compliments.")
        .defaultValue(30)
        .range(5, 300)
        .sliderRange(5, 300)
        .build()
    );

    private final Setting<Boolean> greetOnEnable = sgGeneral.add(new BoolSetting.Builder()
        .name("greet-on-enable")
        .description("Say something as soon as the module is turned on.")
        .defaultValue(true)
        .build()
    );

    private int ticks;
    private int lastLine = -1;

    public Compliments() {
        super(MontyModAddon.CATEGORY, "compliments", "Pays you a kind word every so often. Originally from Frogware by Spoop");
    }

    @Override
    public void onActivate() {
        ticks = 0;
        if (greetOnEnable.get() && mc.player != null) say();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || ++ticks < interval.get() * 20) return;

        ticks = 0;
        say();
    }

    private void say() {
        int pick = ThreadLocalRandom.current().nextInt(LINES.length);
        if (pick == lastLine) pick = (pick + 1) % LINES.length;

        lastLine = pick;
        info(LINES[pick]);
    }
}
