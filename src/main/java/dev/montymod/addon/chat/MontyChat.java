package dev.montymod.addon.chat;

import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.ChatComponentAccessor;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.BetterChat;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;

import java.awt.Color;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class MontyChat {
    private static final Pattern SENDER = Pattern.compile("^<([A-Za-z0-9_]{1,16})> ");
    private static final Pattern[] WHISPERS = {
        Pattern.compile("^([A-Za-z0-9_]{1,16}) whispers(?: to you)?:? (.*)$", Pattern.DOTALL),
        Pattern.compile("^From ([A-Za-z0-9_]{1,16})[:>] ?(.*)$", Pattern.DOTALL),
        Pattern.compile("^\\[([A-Za-z0-9_]{1,16}) -> me\\]:? ?(.*)$", Pattern.DOTALL)
    };
    private static final Pattern WHISPER_COMMAND = Pattern.compile("(?i)^(?:w|whisper|msg|message|tell|m)\\s+([A-Za-z0-9_]{1,16})\\s+(.+)$", Pattern.DOTALL);
    private static final Pattern REPLY_COMMAND = Pattern.compile("(?i)^(?:r|reply)\\s+(.+)$", Pattern.DOTALL);
    private static final Pattern[] OUTGOING_ECHOES = {
        Pattern.compile("(?i)^You (?:whisper|whispers|tell|tells|message|messages)(?: to)? ([A-Za-z0-9_]{1,16})[:>] ?(.*)$", Pattern.DOTALL),
        Pattern.compile("(?i)^To ([A-Za-z0-9_]{1,16})[:>] ?(.*)$", Pattern.DOTALL)
    };
    private static final Pattern ROUTED_WHISPER = Pattern.compile("^\\[?([A-Za-z0-9_]{1,16}) -> ([A-Za-z0-9_]{1,16})\\]?:? ?(.*)$", Pattern.DOTALL);
    private static final Pattern NAME_START = Pattern.compile("^[A-Za-z0-9_]{3,16}\\s");
    private static final Pattern COLON_CHAT = Pattern.compile("^[A-Za-z0-9_]{1,16}: ");
    private static final Pattern DEATH = Pattern.compile("(?i)\\b(died|death|dead|dying|kill\\w*|slain|slew|slay\\w*|gave up|their life|murder\\w*|assassinat\\w*|execut\\w*|destroy\\w*|annihilat\\w*|obliterat\\w*|eliminat\\w*|exterminat\\w*|vaporiz\\w*|disintegrat\\w*|decimat\\w*|demolish\\w*|pulveriz\\w*|perish\\w*|expir\\w*|deceas\\w*|defeat\\w*|terminat\\w*|delet\\w*|erased|wiped|remov\\w*|fell|fall\\w*|plummet\\w*|plunge\\w*|drown\\w*|suffocat\\w*|chok\\w*|starv\\w*|dehydrat\\w*|burn\\w*|burnt|incinerat\\w*|cremat\\w*|roast\\w*|toast\\w*|melt\\w*|scorch\\w*|explod\\w*|detonat\\w*|blew|blown|shot|snip\\w*|impal\\w*|skewer\\w*|stab\\w*|slic\\w*|ripped|torn|shred\\w*|maul\\w*|mangl\\w*|crush\\w*|squash\\w*|squish\\w*|flatten\\w*|splatter\\w*|pummel\\w*|bludgeon\\w*|hammer\\w*|smash\\w*|wither\\w*|froze\\w*|frozen|poison\\w*|stung|gored|trampl\\w*|yeet\\w*|launch\\w*|pricked|doomed|broke|broken|neck|reduc\\w*|sprain\\w*|tripp\\w*|swam|swim|breath\\w*|gib\\w*|sever\\w*|messed|drank|beaten|beat|fisted|jitter\\w*|flesh|pulp|boneless|meaty|lava|magma|void|separat\\w*|seperat\\w*|consum\\w*|stomp\\w*|mince|eaten|devour\\w*|dust|explos\\w*|forgot to eat|thrown|cliff|suicide|bomb\\w*|combust\\w*|deconstruct\\w*|ash(?:es)?|nest|own life|abus\\w*|unmade|unmak\\w*|maim\\w*|swarm\\w*|buri\\w*|push\\w*|eras\\w*|bloody rain|butcher\\w*|themsel\\w*|committed|hit the ground|couldn't swim|reduced into|to death)\\b", Pattern.CASE_INSENSITIVE);

    private static final int FEED_TICKS = 200, FEED_MAX = 6, WHISPER_MAX = 32;

    private static final Deque<Death> feed = new ArrayDeque<>();
    private static final Deque<Component> whisperLog = new ArrayDeque<>();
    private static final Deque<PendingWhisper> pendingSentWhispers = new ArrayDeque<>();
    private static final List<Tab> tabHitboxes = new ArrayList<>();
    private static long tick;
    private static int unread;
    private static String lastWhisperPartner;

    // Messages

    @EventHandler(priority = EventPriority.HIGH)
    private void onMessage(ReceiveMessageEvent event) {
        ChatOptions options = options();
        if (options == null) return;

        Component message = event.getMessage();
        String text = message.getString();

        if (options.killFeed.get() && isDeath(message, text)) {
            feed.addLast(new Death(text, tick));
            while (feed.size() > FEED_MAX) feed.removeFirst();
            event.cancel();
            return;
        }

        if (options.whispers.get()) {
            String ownName = mc.player == null ? "you" : mc.player.getName().getString();
            if (!handleWhisperEcho(text, ownName)) {
                for (Pattern pattern : WHISPERS) {
                    Matcher matcher = pattern.matcher(text);
                    if (!matcher.matches()) continue;

                    recordWhisper(matcher.group(1), ownName, matcher.group(2));
                    lastWhisperPartner = matcher.group(1);
                    break;
                }
            }
        }

        if (options.senderColors.get()) {
            Matcher matcher = SENDER.matcher(text);
            if (matcher.find()) event.setMessage(colorRange(message, matcher.start(1), matcher.end(1), hue(matcher.group(1))));
        }
    }

    /** Recolors one range of characters, keeping every other style, click and hover event. */
    private static Component colorRange(Component message, int start, int end, int color) {
        MutableComponent result = Component.empty();
        int[] index = { 0 };

        message.visit((style, part) -> {
            int from = Math.clamp(start - index[0], 0, part.length());
            int to = Math.clamp(end - index[0], 0, part.length());

            if (from > 0) result.append(Component.literal(part.substring(0, from)).setStyle(style));
            if (to > from) result.append(Component.literal(part.substring(from, to)).setStyle(style.withColor(color)));
            if (part.length() > to) result.append(Component.literal(part.substring(to)).setStyle(style));

            index[0] += part.length();
            return Optional.empty();
        }, Style.EMPTY);

        return result;
    }

    private static int hue(String name) {
        float hue = Math.floorMod(name.hashCode(), 360) / 360f;
        return Color.getHSBColor(hue, 0.5f, 0.95f).getRGB() & 0xFFFFFF;
    }

    public static void recordOutgoingWhisper(String input) {
        ChatOptions options = options();
        if (options == null || !options.whispers.get() || mc.player == null || input == null) return;

        String command = input.trim().replaceAll("\\s+", " ");
        if (command.startsWith("/")) command = command.substring(1);

        String recipient;
        String message;
        Matcher whisper = WHISPER_COMMAND.matcher(command);
        if (whisper.matches()) {
            recipient = whisper.group(1);
            message = whisper.group(2);
        } else {
            Matcher reply = REPLY_COMMAND.matcher(command);
            if (!reply.matches() || lastWhisperPartner == null) return;
            recipient = lastWhisperPartner;
            message = reply.group(1);
        }

        String sender = mc.player.getName().getString();
        recordWhisper(sender, recipient, message);
        lastWhisperPartner = recipient;
        pendingSentWhispers.addLast(new PendingWhisper(recipient, message));
        while (pendingSentWhispers.size() > WHISPER_MAX) pendingSentWhispers.removeFirst();
    }

    private static boolean handleWhisperEcho(String text, String ownName) {
        for (Pattern pattern : OUTGOING_ECHOES) {
            Matcher matcher = pattern.matcher(text);
            if (!matcher.matches()) continue;
            recordOutgoingEcho(ownName, matcher.group(1), matcher.group(2));
            return true;
        }

        Matcher routed = ROUTED_WHISPER.matcher(text);
        if (!routed.matches()) return false;

        String sender = routed.group(1);
        String recipient = routed.group(2);
        String message = routed.group(3);
        if (sender.equalsIgnoreCase(ownName) || sender.equalsIgnoreCase("you")) {
            recordOutgoingEcho(ownName, recipient, message);
            return true;
        }
        if (recipient.equalsIgnoreCase("me") || recipient.equalsIgnoreCase(ownName)) {
            recordWhisper(sender, ownName, message);
            lastWhisperPartner = sender;
            return true;
        }
        return false;
    }

    private static void recordOutgoingEcho(String sender, String recipient, String message) {
        if (consumePendingWhisper(recipient, message)) return;
        recordWhisper(sender, recipient, message);
        lastWhisperPartner = recipient;
    }

    private static boolean consumePendingWhisper(String recipient, String message) {
        Iterator<PendingWhisper> iterator = pendingSentWhispers.iterator();
        while (iterator.hasNext()) {
            PendingWhisper pending = iterator.next();
            if (!pending.recipient.equalsIgnoreCase(recipient) || !pending.message.equals(message)) continue;
            iterator.remove();
            return true;
        }
        return false;
    }

    private static void recordWhisper(String sender, String recipient, String message) {
        whisperLog.addLast(Component.literal("§d" + sender + "§7 → §d" + recipient + "§7: §f" + message));
        while (whisperLog.size() > WHISPER_MAX) whisperLog.removeFirst();
        unread++;
    }

    private static boolean isDeath(Component message, String text) {
        if (hasDeathKey(message)) return true;
        if (text.isEmpty() || text.startsWith("<") || COLON_CHAT.matcher(text).find()) return false;

        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("joined the game") || lower.contains("left the game") || lower.contains(" advancement")
            || lower.contains(" challenge") || lower.contains(" goal") || lower.contains("whispers")) return false;
        // Client messages from mods are never deaths
        if (text.startsWith("[")) return false;
        if (!DEATH.matcher(text).find()) return false;

        return NAME_START.matcher(text).find() || mentionsOnlinePlayer(text);
    }

    private static boolean hasDeathKey(Component message) {
        if (message.getContents() instanceof TranslatableContents contents && contents.getKey().startsWith("death.")) return true;

        for (Component sibling : message.getSiblings()) {
            if (hasDeathKey(sibling)) return true;
        }
        return false;
    }

    private static boolean mentionsOnlinePlayer(String text) {
        if (mc.getConnection() == null) return false;

        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            String name = info.getProfile().name();
            if (name != null && name.length() >= 3 && text.contains(name)) return true;
        }
        return false;
    }

    // State

    @EventHandler
    private void onTick(TickEvent.Post event) {
        tick++;
        feed.removeIf(death -> tick - death.born > FEED_TICKS);
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        feed.clear();
        whisperLog.clear();
        pendingSentWhispers.clear();
        unread = 0;
        lastWhisperPartner = null;
        ChatOptions options = options();
        if (options != null) options.activeTab = 0;
    }

    private static BetterChat module() {
        return Modules.get() == null ? null : Modules.get().get(BetterChat.class);
    }

    /** Null while better-chat is off. */
    private static ChatOptions options() {
        BetterChat module = module();
        if (module == null || !module.isActive()) return null;
        return ((ChatOptionsHolder) module).montymod$options();
    }

    public static boolean hidesVanillaChat() {
        ChatOptions options = options();
        if (options == null) return false;

        if (mc.gui.screen() instanceof ChatScreen) return options.whispers.get() && options.activeTab == 1;
        return options.persistent.get();
    }

    public static boolean clickTab(double x, double y) {
        ChatOptions options = options();
        if (options == null || !options.whispers.get()) return false;

        for (Tab tab : tabHitboxes) {
            if (x < tab.x1 || x > tab.x2 || y < tab.y1 || y > tab.y2) continue;

            options.activeTab = tab.index;
            if (tab.index == 1) unread = 0;
            return true;
        }
        return false;
    }

    // Rendering

    @EventHandler
    private void onRender(Render2DEvent event) {
        ChatOptions options = options();
        tabHitboxes.clear();
        if (options == null || mc.player == null || mc.gui.hud.isHidden()) return;
        if (!options.whispers.get()) options.activeTab = 0;

        boolean open = mc.gui.screen() instanceof ChatScreen;
        float scale = mc.options.chatScale().get().floatValue();
        if (scale <= 0) return;

        GuiGraphicsExtractor graphics = event.graphics;
        int lineHeight = (int) (9 * (mc.options.chatLineSpacing().get() + 1));
        int width = (int) ((mc.options.chatWidth().get() * 280 + 40) / scale);
        int pageLines = (int) (mc.options.chatHeightFocused().get() * 160 + 20) / lineHeight;
        int bottom = (int) ((event.screenHeight - 40) / scale);
        int maxLines = open ? pageLines : options.persistLines.get();

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);

        List<GuiMessage.Line> lines = ((ChatComponentAccessor) mc.gui.hud.getChat()).meteor$getTrimmedMessages();
        int shown = Math.min(maxLines, lines.size());
        int top = bottom - Math.max(1, shown) * lineHeight;

        if (open) {
            if (options.whispers.get()) {
                if (options.activeTab == 1) top = drawWhispers(graphics, width, bottom, lineHeight, pageLines);
                drawTabs(graphics, options, top - 2, scale);
            }
        } else if (options.persistent.get()) {
            drawPersistent(graphics, options, lines, shown, width, top, bottom, lineHeight);
        }

        if (options.killFeed.get()) {
            int feedBottom = !open && options.persistent.get() ? top - 8 : bottom - pageLines * lineHeight - 24;
            drawFeed(graphics, feedBottom);
        }

        graphics.pose().popMatrix();
    }

    private static void drawPersistent(GuiGraphicsExtractor graphics, ChatOptions options, List<GuiMessage.Line> lines, int shown, int width, int top, int bottom, int lineHeight) {
        if (shown == 0) return;

        int left = 2, right = 4 + width + 6;
        graphics.fill(left, top - 2, right, bottom + 2, 0x90000000);

        if (options.border.get()) {
            int color = options.borderColor.get().getPacked();
            graphics.fill(left, top - 3, right, top - 2, color);
            graphics.fill(left, bottom + 2, right, bottom + 3, color);
            graphics.fill(left - 1, top - 3, left, bottom + 3, color);
            graphics.fill(right, top - 3, right + 1, bottom + 3, color);
        }

        BetterChat module = module();
        int x = 4 + module.modifyChatWidth(0); // leaves room for player heads

        for (int i = 0; i < shown; i++) {
            GuiMessage.Line line = lines.get(i);
            int y = bottom - (i + 1) * lineHeight + (lineHeight - 9) / 2;

            // Meteor's own head drawing draws at x = 0
            graphics.pose().pushMatrix();
            graphics.pose().translate(4, 0);
            module.line = line;
            module.beforeDrawMessage(graphics, y, 0xFFFFFFFF);
            module.afterDrawMessage();
            graphics.pose().popMatrix();

            graphics.text(mc.font, line.content(), x, y, 0xFFFFFFFF);
        }
    }

    /** Returns the top of the list. */
    private static int drawWhispers(GuiGraphicsExtractor graphics, int width, int bottom, int lineHeight, int maxLines) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        Iterator<Component> newest = whisperLog.descendingIterator();

        while (newest.hasNext() && lines.size() < maxLines) {
            List<FormattedCharSequence> split = mc.font.split(newest.next(), width);
            for (int i = split.size() - 1; i >= 0 && lines.size() < maxLines; i--) lines.add(split.get(i));
        }

        int top = bottom - Math.max(1, lines.size()) * lineHeight;
        graphics.fill(2, top - 2, 4 + width + 6, bottom + 2, 0x90000000);

        for (int i = 0; i < lines.size(); i++) {
            graphics.text(mc.font, lines.get(i), 4, bottom - (i + 1) * lineHeight + (lineHeight - 9) / 2, 0xFFFFFFFF);
        }
        return top;
    }

    private static void drawTabs(GuiGraphicsExtractor graphics, ChatOptions options, int bottom, float scale) {
        String[] labels = { "Chat", unread > 0 ? "Whispers §c(" + unread + ")" : "Whispers" };
        int x = 2, y = bottom - 13;

        for (int i = 0; i < labels.length; i++) {
            int width = mc.font.width(labels[i]) + 8;
            boolean active = options.activeTab == i;
            graphics.fill(x, y, x + width, y + 12, active ? 0xD0202028 : 0x88101014);
            graphics.text(mc.font, labels[i], x + 4, y + 2, active ? 0xFFFFFFFF : 0xFF9A9AA6);

            tabHitboxes.add(new Tab(i, x * scale, y * scale, (x + width) * scale, (y + 12) * scale));
            x += width + 2;
        }
    }

    private static void drawFeed(GuiGraphicsExtractor graphics, int bottom) {
        Iterator<Death> newest = feed.descendingIterator();

        for (int i = 0; newest.hasNext(); i++) {
            Death death = newest.next();
            float life = 1 - (float) (tick - death.born) / FEED_TICKS;
            int alpha = Math.clamp((int) (life * 4 * 255), 0, 255);
            if (alpha < 8) continue;

            String text = "☠ " + death.text;
            int width = mc.font.width(text) + 10;
            int y = bottom - (i + 1) * 14;

            graphics.fill(4, y, 4 + width, y + 12, (alpha * 150 / 255) << 24);
            graphics.fill(4, y, 6, y + 12, alpha << 24 | 0x5BCEFA);
            graphics.text(mc.font, text, 10, y + 2, alpha << 24 | 0xE9B1B0);
        }
    }

    private record Death(String text, long born) {
    }

    private record PendingWhisper(String recipient, String message) {
    }

    private record Tab(int index, float x1, float y1, float x2, float y2) {
    }
}
