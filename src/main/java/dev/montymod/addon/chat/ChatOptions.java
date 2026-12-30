package dev.montymod.addon.chat;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

/** The settings added to Meteor's better-chat module. */
public class ChatOptions {
    public final Setting<Boolean> senderColors, persistent, border, killFeed, whispers;
    public final Setting<Integer> persistLines;
    public final Setting<SettingColor> borderColor;

    /** 0 = chat, 1 = whispers. */
    public int activeTab;

    public ChatOptions(SettingGroup group) {
        senderColors = group.add(toggle("sender-colors", "Gives each player's name its own color."));
        persistent = group.add(toggle("persistent", "Keeps chat visible instead of fading out."));
        persistLines = group.add(new IntSetting.Builder()
            .name("persist-lines")
            .description("Lines shown while chat is closed.")
            .defaultValue(10)
            .range(3, 20)
            .sliderRange(3, 20)
            .visible(persistent::get)
            .build()
        );
        border = group.add(new BoolSetting.Builder()
            .name("border")
            .description("Outlines the persistent chat box.")
            .defaultValue(true)
            .visible(persistent::get)
            .build()
        );
        borderColor = group.add(new ColorSetting.Builder()
            .name("border-color")
            .description("Color of the outline.")
            .defaultValue(new SettingColor(244, 143, 177, 255))
            .visible(() -> persistent.get() && border.get())
            .build()
        );
        killFeed = group.add(toggle("kill-feed", "Moves death messages out of chat into a popup feed."));
        whispers = group.add(toggle("whispers-tab", "Collects whispers in a separate tab, shown when chat is open."));
    }

    private static BoolSetting toggle(String name, String description) {
        return new BoolSetting.Builder().name(name).description(description).defaultValue(true).build();
    }
}
