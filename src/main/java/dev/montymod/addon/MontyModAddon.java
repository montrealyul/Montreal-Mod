package dev.montymod.addon;

import dev.montymod.addon.chat.MontyChat;
import dev.montymod.addon.modules.Atmospherics;
import dev.montymod.addon.modules.AntiArmor;
import dev.montymod.addon.modules.Compliments;
import dev.montymod.addon.modules.ElytraPounce;
import dev.montymod.addon.modules.Footsteps;
import dev.montymod.addon.modules.Kush;
import dev.montymod.addon.modules.NoTotem;
import dev.montymod.addon.modules.Retard;
import dev.montymod.addon.modules.SonicRainboom;
import dev.montymod.addon.render.MontyPipelines;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class MontyModAddon extends MeteorAddon {
    public static final Category CATEGORY = new Category("Monty Mod");

    @Override
    public void onInitialize() {
        MontyPipelines.init();
        MeteorClient.EVENT_BUS.subscribe(new MontyChat());

        Modules.get().add(new Atmospherics());
        Modules.get().add(new SonicRainboom());
        Modules.get().add(new Footsteps());
        Modules.get().add(new Compliments());
        Modules.get().add(new NoTotem());
        Modules.get().add(new AntiArmor());
        Modules.get().add(new ElytraPounce());
        Modules.get().add(new Retard());
        Modules.get().add(new Kush());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "dev.montymod.addon";
    }
}
