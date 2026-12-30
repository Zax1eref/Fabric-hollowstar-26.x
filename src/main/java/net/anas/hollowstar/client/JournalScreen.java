package net.anas.hollowstar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ibm.icu.text.BreakIterator;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Chrysalis;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.journal.Journal;
import net.anas.hollowstar.journal.Learning;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.mind.HiveMind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The parasite journal. It shows what its reader has found out, and it rots while the world does. */
public class JournalScreen extends Screen {
    private static final Identifier BOOK = HollowStar.id("textures/gui/journal.png");
    private static final Identifier RIBBON = HollowStar.id("textures/gui/journal_ribbon.png");
    private static final int WIDTH = 312, HEIGHT = 204;
    /** Where the writing begins on both pages, how wide it is and where it has to end. */
    private static final int LEFT = 18, RIGHT = 167, LINE = 127, TOP = 14, BOTTOM = 184;
    private static final int INK = 0xFF2B1A14, FADED = 0xFF7D6647, BLOOD = 0xFF7A1C1C, SMEAR = 0xFF3B2A20;
    private static final int ROW = 9;
    private static final int TURN = 28;
    /** Set for a body the reader has never seen. */
    public static final RenderStateDataKey<Boolean> SHADOW = RenderStateDataKey.create(() -> "hollowstar:shadow");
    private static final Map<String, Reach> REACH = new HashMap<>();
    private static final int[] VEINS = {4, 7, 10};

    /**
     * @param name  with a dot and a number behind it for one of the Hollow: which of the three of its kin it is
     * @param first the first stage it has, 0 for something that does not grow
     */
    private record Mob(String name, int first, int last, List<String[]> does, List<String[]> counter) {
        int stages() {
            return this.last == 0 ? 0 : this.last - this.first + 1;
        }

        /** The highest stage that was seen, or the first one. */
        int known(int seen) {
            return seen == 0 ? this.first : Mth.clamp(31 - Integer.numberOfLeadingZeros(seen), this.first, this.last);
        }

        /** Which of the three it is, or 0 for everything that is not one of the Hollow. */
        int form() {
            int dot = this.name.indexOf('.');
            return dot < 0 ? 0 : Integer.parseInt(this.name.substring(dot + 1));
        }

        Component title() {
            return this.form() > 0 ? Component.translatable(this.type().getDescriptionId() + "." + this.form()) : Learning.title(this.type());
        }

        Component text(String part, List<String[]> numbers) {
            return words("mob." + this.name + "." + part, at(numbers));
        }

        EntityType<?> type() {
            String kind = this.name.split("\\.")[0];
            for (String id : new String[]{"hollowstar:infected_" + kind, "hollowstar:" + kind}) {
                Identifier key = Identifier.parse(id);
                if (BuiltInRegistries.ENTITY_TYPE.containsKey(key) && !ModEntities.TAKEN.containsKey(BuiltInRegistries.ENTITY_TYPE.getValue(key))) {
                    return BuiltInRegistries.ENTITY_TYPE.getValue(key);
                }
            }
            return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(kind));
        }
    }

    private record Group(String name, List<Mob> mobs) {
    }

    private record Note(ItemStack icon, Component title, List<String> text) {
        int height() {
            return 18 + this.text.size() * ROW + 7;
        }
    }

    private static List<Group> groups;
    private static List<ItemStack> icons;
    private static JsonObject chapters;
    // it opens where it was closed
    private static Chapter chapter = Chapter.WORLD;
    private static int page;
    private static @Nullable Mob chosen;
    private static int stage = 1;

    public enum Chapter {
        WORLD, PARASITES, HIVES, BODY, TOOLS;

        String key() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    private final List<List<Note>> pages = new ArrayList<>();
    /** In whole steps, so that the pixels stay square. Everything below is measured in pixels of the book. */
    private int zoom = 1;
    private int left, top;
    private int shownPhase = -1;
    private @Nullable LivingEntity body;
    private int lowest;
    private int ticks;
    private String whisper = "";
    private int whisperAt = 40;
    private int whisperX, whisperY;
    private float whisperTilt;

    public JournalScreen() {
        super(Component.translatable("item.hollowstar.parasite_journal"));
    }

    static void open() {
        Minecraft.getInstance().gui.setScreen(new JournalScreen());
    }

    // ------------------------------------------------------------ what is in it

    @Override
    protected void init() {
        this.zoom = Math.max(1, (int) Math.min(this.width * 0.97 / (WIDTH + 52), this.height * 0.97 / HEIGHT));
        this.left = (this.width / this.zoom - WIDTH) / 2;
        this.top = (this.height / this.zoom - HEIGHT) / 2;
        if (groups == null) {
            read();
        }
        this.layOut();
        if (this.body == null) {
            this.pose();
        }
    }

    private static void read() {
        JsonObject book;
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(HollowStar.id("journal.json")).openAsReader()) {
            book = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        icons = new ArrayList<>();
        for (Chapter each : Chapter.values()) {
            icons.add(item(book.getAsJsonObject("ribbons").get(each.key()).getAsString()));
        }
        chapters = book.getAsJsonObject("chapters");
        groups = new ArrayList<>();
        for (JsonElement group : book.getAsJsonArray("groups")) {
            List<Mob> mobs = new ArrayList<>();
            for (JsonElement mob : group.getAsJsonObject().getAsJsonArray("mobs")) {
                JsonObject entry = mob.getAsJsonObject();
                int first = entry.has("first") ? entry.get("first").getAsInt() : 1;
                int last = entry.has("last") ? entry.get("last").getAsInt() : Infection.MAX_STAGE;
                mobs.add(new Mob(entry.get("name").getAsString(), first, last, numbers(entry.getAsJsonArray("does")), numbers(entry.getAsJsonArray("counter"))));
            }
            groups.add(new Group(group.getAsJsonObject().get("name").getAsString(), mobs));
        }
    }

    private static List<String[]> numbers(@Nullable JsonArray given) {
        List<String[]> numbers = new ArrayList<>();
        if (given != null) {
            given.forEach(one -> numbers.add(one.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toArray(String[]::new)));
        }
        return numbers;
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    private static Component words(String key, Object... with) {
        return Component.translatable("journal.hollowstar." + key, with);
    }

    /** Breaks lines the way the language does it. The game itself only knows spaces. */
    private List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        BreakIterator words = BreakIterator.getLineInstance(Locale.forLanguageTag(this.minecraft.getLanguageManager().getSelected().replace('_', '-')));
        words.setText(text);
        int start = 0;
        int fits = 0;
        for (int end = words.next(); end != BreakIterator.DONE; end = words.next()) {
            if (this.wide(text.substring(start, end).stripTrailing()) > width && fits > start) {
                lines.add(text.substring(start, fits).strip());
                start = fits;
            }
            fits = end;
        }
        if (start < text.length()) {
            lines.add(text.substring(start).strip());
        }
        return lines;
    }

    /** Fills the pages of a chapter of notes, as many on each as there is room for. */
    private void layOut() {
        this.pages.clear();
        if (!chapters.has(chapter.key())) {
            return;
        }
        List<Note> current = new ArrayList<>();
        int y = TOP + (chapter == Chapter.BODY ? 32 : 20);
        for (JsonElement each : chapters.getAsJsonArray(chapter.key())) {
            JsonObject entry = each.getAsJsonObject();
            String key = chapter.key() + "." + entry.get("key").getAsString();
            ItemStack icon = item(entry.get("icon").getAsString());
            Note note = new Note(icon, entry.has("titled") ? words(key + ".title") : icon.getHoverName(), this.wrap(words(key).getString(), LINE));
            if (y + note.height() - 7 > BOTTOM && !current.isEmpty()) {
                this.pages.add(current);
                current = new ArrayList<>();
                y = TOP;
            }
            current.add(note);
            y += note.height();
        }
        this.pages.add(current);
    }

    public int spreads() {
        return switch (chapter) {
            case WORLD -> 1;
            case PARASITES -> groups.size();
            default -> (this.pages.size() + 1) / 2;
        };
    }

    // ------------------------------------------------------------ turning pages

    private void turn(int by) {
        int next = Mth.clamp(page + by, 0, this.spreads() - 1);
        if (next != page) {
            page = next;
            if (chapter == Chapter.PARASITES) {
                chosen = null;
                this.pose();
            }
            this.rustle(1);
        }
    }

    /** Opens a chapter. Also used by the tests. */
    public void open(Chapter next, int spread) {
        chapter = next;
        page = 0;
        this.layOut();
        page = Mth.clamp(spread, 0, this.spreads() - 1);
        chosen = null;
        this.shownPhase = -1;
        this.pose();
        this.rustle(0.9F);
    }

    /** Opens the page of one parasite. */
    public void open(String name, int atStage) {
        for (int i = 0; i < groups.size(); i++) {
            for (Mob mob : groups.get(i).mobs) {
                if (mob.name.equals(name)) {
                    this.open(Chapter.PARASITES, i);
                    chosen = mob;
                    stage = Mth.clamp(atStage, mob.first, mob.last);
                    this.pose();
                    return;
                }
            }
        }
        throw new IllegalArgumentException(name);
    }

    /** Everything that has a page, as it is called in the book. */
    public static List<String> titles() {
        if (groups == null) {
            read();
        }
        return groups.stream().flatMap(group -> group.mobs.stream()).map(mob -> mob.title().getString()).toList();
    }

    /** Everything that has a page, in the order of the book. */
    public static List<String> parasites() {
        if (groups == null) {
            read();
        }
        return groups.stream().flatMap(group -> group.mobs.stream()).map(Mob::name).toList();
    }

    private void rustle(float pitch) {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.PAGE, pitch, 0.7F));
    }

    private Journal journal() {
        return Learning.of(this.minecraft.player);
    }

    private static Mob mob() {
        Group group = groups.get(Mth.clamp(page, 0, groups.size() - 1));
        return chosen != null && group.mobs.contains(chosen) ? chosen : group.mobs.getFirst();
    }

    private void choose(Mob mob) {
        chosen = mob;
        stage = mob.known(this.journal().of(mob.name).seen());
        this.pose();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WRITE, 1.1F, 0.35F));
    }

    /** Makes a body for the picture. It never enters the world. */
    private void pose() {
        this.body = null;
        if (chapter != Chapter.PARASITES || this.minecraft.level == null) {
            return;
        }
        if (chosen == null) {
            chosen = mob();
            stage = chosen.known(this.journal().of(chosen.name).seen());
        }
        Entity made = mob().type().create(this.minecraft.level, EntitySpawnReason.LOAD);
        if (made instanceof LivingEntity living) {
            living.setId(-2 - (mob().name.hashCode() & 0xFFFF)); // only the world gives out numbers, and drawing needs one
            if (living instanceof Parasite parasite) {
                parasite.setStage(stage);
            } else if (living instanceof HiveHeart heart) {
                heart.setAge(stage);
            } else if (living instanceof Apex apex) {
                apex.setStage(mob().form());
            } else if (!(living instanceof Chrysalis) && !(living instanceof Brood) && !(living instanceof HiveMind)) {
                living.setAttached(ModAttachments.STAGE, stage);
            }
            living.setYRot(0);
            living.setYBodyRot(0);
            living.setYHeadRot(0);
            living.tickCount = 200;
            this.body = living;
        }
    }

    // ------------------------------------------------------------ reading

    @Override
    public void tick() {
        this.ticks++;
        if (this.body != null) {
            this.body.tickCount++;
        }
        if (this.minecraft.player != null && PlayerInfection.get(this.minecraft.player) >= PlayerInfection.RISES && --this.whisperAt < -70) {
            var random = this.minecraft.level.getRandom();
            this.whisper = words("whisper." + (1 + random.nextInt(6))).getString();
            this.whisperAt = 30 + random.nextInt(90);
            this.whisperX = (random.nextBoolean() ? LEFT : RIGHT) + random.nextInt(30);
            this.whisperY = 30 + random.nextInt(130);
            this.whisperTilt = (random.nextFloat() - 0.5F) * 0.5F;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isLeft() || event.isRight()) {
            this.turn(event.isLeft() ? -1 : 1);
            return true;
        }
        if (this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.turn(scrollY > 0 ? -1 : 1);
        return true;
    }

    private int ribbonX(boolean pulled) {
        return Math.max(0, this.left - (pulled ? 25 : 20));
    }

    private boolean over(double x, double y, int x0, int y0, int w, int h) {
        x -= this.left;
        y -= this.top;
        return x >= x0 && y >= y0 && x < x0 + w && y < y0 + h;
    }

    private @Nullable Chapter ribbonAt(double x, double y) {
        for (Chapter each : Chapter.values()) {
            if (x >= this.ribbonX(each == chapter) && x < this.left + 4 && y >= this.top + 14 + each.ordinal() * 25 && y < this.top + 34 + each.ordinal() * 25) {
                return each;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x() / this.zoom;
        double y = event.y() / this.zoom;
        Chapter ribbon = this.ribbonAt(x, y);
        if (ribbon != null) {
            if (ribbon != chapter) {
                this.open(ribbon, 0);
            }
            return true;
        }
        if (this.over(x, y, LEFT - 6, BOTTOM + 1, 24, 14)) {
            this.turn(-1);
            return true;
        }
        if (this.over(x, y, RIGHT + LINE - 18, BOTTOM + 1, 24, 14)) {
            this.turn(1);
            return true;
        }
        if (chapter == Chapter.PARASITES) {
            List<Mob> mobs = groups.get(page).mobs;
            for (int i = 0; i < mobs.size(); i++) {
                if (this.over(x, y, LEFT, TOP + 15 + i * ROW, LINE, ROW)) {
                    this.choose(mobs.get(i));
                    return true;
                }
            }
            for (int i = 0; i < mob().stages(); i++) {
                if (this.over(x, y, this.stageX(i), 97, 20, 11)) {
                    stage = mob().first + i;
                    this.pose();
                    return true;
                }
            }
        }
        if (chapter == Chapter.WORLD) {
            for (int i = 1; i <= this.phase(); i++) {
                if (this.over(x, y, RIGHT, TOP + 18 + (i - 1) * 15, LINE, 13)) {
                    this.shownPhase = i;
                    this.rustle(1.2F);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        mouseX /= this.zoom;
        mouseY /= this.zoom;
        graphics.pose().pushMatrix();
        graphics.pose().scale(this.zoom);
        for (Chapter each : Chapter.values()) {
            boolean pulled = each == chapter || each == this.ribbonAt(mouseX, mouseY);
            int x = this.ribbonX(pulled);
            int y = this.top + 14 + each.ordinal() * 25;
            graphics.blit(RenderPipelines.GUI_TEXTURED, RIBBON, x, y, 0, pulled ? 24 : 0, pulled ? 30 : 24, 20, 64, 64);
            graphics.item(icons.get(each.ordinal()), x + 4, y + 2);
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK, this.left, this.top, 0, 0, WIDTH, HEIGHT, 512, 256);
        int rot = 0;
        for (int from : VEINS) {
            rot += this.phase() >= from ? 1 : 0;
        }
        if (rot > 0) {
            float breath = 0.86F + 0.14F * Mth.sin((this.ticks + a) * 0.07F);
            graphics.blit(RenderPipelines.GUI_TEXTURED, HollowStar.id("textures/gui/journal_veins_" + rot + ".png"), this.left, this.top, 0, 0, WIDTH, HEIGHT, 512, 256, Mth.floor(breath * 255) << 24 | 0xFFFFFF);
        }
        graphics.pose().popMatrix();
    }

    private int phase() {
        return this.minecraft.level == null ? 0 : Outbreak.phase(this.minecraft.level).number();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        Chapter ribbon = this.ribbonAt(mouseX / this.zoom, mouseY / this.zoom);
        if (ribbon != null) {
            graphics.setTooltipForNextFrame(words("chapter." + ribbon.key()), mouseX, mouseY);
        }
        mouseX /= this.zoom;
        mouseY /= this.zoom;
        graphics.pose().pushMatrix();
        graphics.pose().scale(this.zoom);
        graphics.pose().translate(this.left, this.top);
        this.lowest = 0;
        switch (chapter) {
            case WORLD -> this.world(graphics, mouseX, mouseY);
            case PARASITES -> this.parasites(graphics, mouseX, mouseY, a);
            default -> this.notes(graphics);
        }
        if (this.spreads() > 1) {
            this.centered(graphics, words("page", page + 1, this.spreads()).getString(), RIGHT, BOTTOM + 3, FADED);
            if (page > 0) {
                this.write(graphics, "<", LEFT, BOTTOM + 3, this.over(mouseX, mouseY, LEFT - 6, BOTTOM + 1, 24, 14) ? BLOOD : INK);
            }
            if (page < this.spreads() - 1) {
                this.write(graphics, ">", RIGHT + LINE - 5, BOTTOM + 3, this.over(mouseX, mouseY, RIGHT + LINE - 18, BOTTOM + 1, 24, 14) ? BLOOD : INK);
            }
        }
        if (this.whisperAt <= 0 && !this.whisper.isEmpty()) { // it is gone before one is sure of it
            float t = (a - this.whisperAt) / 70F;
            int alpha = Mth.clamp(Mth.floor(150 * Mth.sin(Mth.clamp(t, 0, 1) * Mth.PI)), 0, 255);
            if (alpha > 8) {
                graphics.pose().pushMatrix();
                graphics.pose().translate(this.whisperX, this.whisperY);
                graphics.pose().rotate(this.whisperTilt);
                this.write(graphics, this.whisper, 0, 0, alpha << 24 | 0x8A1010);
                graphics.pose().popMatrix();
            }
        }
        graphics.pose().popMatrix();
    }

    /** Vowels and tone marks above and below a letter. */
    private static boolean isMark(int c) {
        return Character.getType(c) == Character.NON_SPACING_MARK;
    }

    private static String bare(String text) {
        return text.chars().anyMatch(JournalScreen::isMark) ? text.codePoints().filter(c -> !isMark(c)).collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString() : text;
    }

    private int wide(String text) {
        return this.font.width(bare(text));
    }

    private int wide(Component text) {
        return this.wide(text.getString());
    }

    private void write(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        this.write(graphics, text.getString(), x, y, color);
    }

    /** The game writes the marks of Thai beside their letter. Here they go where they belong: over it, and flush with its right side. */
    private void write(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        String letters = bare(text);
        graphics.text(this.font, letters, x, y, color, false);
        if (letters.length() == text.length()) {
            return;
        }
        int before = 0;
        for (int i = 0; i < text.length(); i++) {
            if (!isMark(text.charAt(i))) {
                before++;
                continue;
            }
            String mark = text.substring(i, i + 1);
            float at = this.font.getSplitter().stringWidth(letters.substring(0, before)) - this.font.getSplitter().stringWidth(mark);
            graphics.pose().pushMatrix();
            graphics.pose().translate(at, 0);
            graphics.text(this.font, mark, x, y, color, false);
            graphics.pose().popMatrix();
        }
    }

    private void centered(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        this.write(graphics, text, x + (LINE - this.wide(text)) / 2, y, color);
    }

    private int lines(GuiGraphicsExtractor graphics, List<String> lines, int x, int y, int color) {
        for (String line : lines) {
            this.write(graphics, line, x, y, color);
            y += ROW;
        }
        this.lowest = Math.max(this.lowest, y);
        return y;
    }

    /** Whether nothing on these pages runs into what stands at the bottom, or off the paper where nothing does. Used by the tests. */
    public boolean fits() {
        return this.lowest <= BOTTOM + (chapter == Chapter.WORLD ? 12 : 2);
    }

    private void rule(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x + 8, y, x + LINE - 8, y + 1, 0x60402A1C);
        graphics.fill(x + 30, y + 1, x + LINE - 40, y + 2, 0x30402A1C);
    }

    /** Somebody has crossed it out, or nobody has written it yet. */
    private void smear(GuiGraphicsExtractor graphics, int x, int y, int seed, int color) {
        int length = 34 + Math.floorMod(seed * 31, 38);
        for (int i = 0; i < length; i += 3) {
            int wobble = Math.floorMod(seed * 7 + i * i * 13, 3) - 1;
            graphics.fill(x + i, y + 2 + wobble, x + Math.min(length, i + 4), y + 6 + Math.floorMod(seed + i, 2), color);
        }
    }

    private void world(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int now = this.phase();
        int shown = this.shownPhase < 0 ? now : this.shownPhase;
        Phase phase = Phase.of(shown);
        this.centered(graphics, words("chapter.world").getString(), LEFT, TOP, FADED);
        int size = 74;
        int x = LEFT + (LINE - size) / 2;
        int y = TOP + 13;
        graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF4A3524);
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF8A7048);
        graphics.fillGradient(x, y, x + size, y + size, shown >= 7 ? 0xFF14050B : 0xFF070A16, shown >= 7 ? 0xFF4A1A24 : 0xFF1C2036);
        for (int i = 0; i < 26; i++) { // ordinary stars. There are fewer of them each time.
            if (i >= shown * 2) {
                int sx = Math.floorMod(i * 47 + 11, size - 2);
                int sy = Math.floorMod(i * i * 29 + 5, size - 8);
                graphics.fill(x + sx, y + sy, x + sx + 1, y + sy + 1, i % 3 == 0 ? 0xFFE8E4D0 : 0xFF8C8C9C);
            }
        }
        if (shown > 0) {
            int star = 14 + shown * 6;
            int at = (size - star) / 2;
            this.star(graphics, "star_" + shown, x + at, y + at, star);
            if (shown >= Phase.HIVE_LORDS.number()) {
                this.star(graphics, "iris_" + shown, x + at, y + at, star);
                boolean blinks = this.ticks % 130 > 124;
                this.star(graphics, "lids_" + shown + "_" + (blinks ? 2 : 0), x + at, y + at, star);
            }
        }
        y += size + 8;
        this.centered(graphics, shown == 0 ? phase.title().getString() : words("phase", shown).getString(), LEFT, y, BLOOD);
        if (shown > 0) {
            y += ROW + 1;
            this.centered(graphics, phase.title().getString(), LEFT, y, INK);
        }
        y += ROW + 3;
        this.rule(graphics, LEFT, y);
        y += 5;
        for (String line : this.wrap((shown == 0 ? words(Descent.isOver(this.minecraft.level) ? "over" : "quiet") : words("world." + phase.name().toLowerCase(Locale.ROOT))).getString(), LINE)) {
            this.write(graphics, line, LEFT, y, INK);
            y += ROW;
        }
        this.lines(graphics, this.wrap("\"" + phase.omen().getString() + "\"", LINE), LEFT, y + 3, FADED);

        for (int i = 1; i <= Phase.LAST; i++) {
            int row = TOP + 18 + (i - 1) * 15;
            boolean known = i <= now;
            this.write(graphics, String.valueOf(i), RIGHT + 10 - this.wide(String.valueOf(i)), row + 2, known ? BLOOD : FADED);
            if (known) {
                boolean marked = i == shown || this.over(mouseX, mouseY, RIGHT, row, LINE, 13);
                this.write(graphics, Phase.of(i).title(), RIGHT + 17, row + 2, marked ? BLOOD : INK);
                if (i == now) {
                    graphics.fill(RIGHT + 15, row + 11, RIGHT + 19 + this.wide(Phase.of(i).title()), row + 12, 0xA07A1C1C);
                }
            } else {
                this.smear(graphics, RIGHT + 17, row + 1, i + 3, 0x503B2A20);
            }
        }
    }

    private void star(GuiGraphicsExtractor graphics, String name, int x, int y, int size) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, HollowStar.id("textures/environment/" + name + ".png"), x, y, 0, 0, size, size, 1, 1, 1, 1);
    }

    private int stageX(int number) {
        return RIGHT + LINE / 2 - mob().stages() * 11 + number * 22;
    }

    private void parasites(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        Group group = groups.get(page);
        Journal journal = this.journal();
        Mob mob = mob();
        this.centered(graphics, words("group." + group.name).getString(), LEFT, TOP - 1, BLOOD);
        this.rule(graphics, LEFT, TOP + 10);
        int found = 0;
        for (int i = 0; i < group.mobs.size(); i++) {
            Mob each = group.mobs.get(i);
            Journal.Entry entry = journal.of(each.name);
            int y = TOP + 15 + i * ROW;
            boolean marked = each == mob || this.over(mouseX, mouseY, LEFT, y, LINE, ROW);
            if (each == mob) {
                graphics.fill(LEFT - 3, y - 1, LEFT + LINE + 1, y + ROW - 1, 0x30402010);
            }
            if (entry.seen() == 0) {
                this.smear(graphics, LEFT, y - 1, each.name.hashCode(), marked ? SMEAR : 0x903B2A20);
                continue;
            }
            found++;
            float narrow = Math.min(1, (LINE - each.stages() * 4 - 2F) / this.wide(each.title())); // the longest names would run into the scratches
            graphics.pose().pushMatrix();
            graphics.pose().translate(LEFT, y);
            graphics.pose().scale(narrow, 1);
            this.write(graphics, each.title(), 0, 0, marked ? BLOOD : entry.known() ? INK : FADED);
            graphics.pose().popMatrix();
            for (int s = 0; s < each.stages(); s++) { // one scratch for each stage
                int x = LEFT + LINE - (each.stages() - s) * 4;
                graphics.fill(x, y + 1, x + 2, y + 6, entry.hasSeen(each.first + s) ? BLOOD : 0x40402A1C);
            }
        }
        this.centered(graphics, words("seen", found, group.mobs.size()).getString(), LEFT, BOTTOM + 3, FADED);

        Journal.Entry entry = journal.of(mob.name);
        boolean met = entry.seen() != 0;
        boolean seen = entry.hasSeen(stage);
        this.centered(graphics, (met ? mob.title() : words("unseen")).getString(), RIGHT, TOP - 1, met ? BLOOD : FADED);
        this.picture(graphics, mouseX, mouseY, a, seen);
        for (int i = mob.first; i <= mob.last && mob.stages() > 0; i++) {
            int x = this.stageX(i - mob.first);
            String numeral = new String[]{"I", "II", "III", "IV"}[i - 1];
            boolean marked = i == stage || this.over(mouseX, mouseY, x, 97, 20, 11);
            if (i == stage) {
                graphics.fill(x, 97, x + 20, 108, 0x38501414);
            }
            this.write(graphics, numeral, x + 10 - this.wide(numeral) / 2, 99, marked ? BLOOD : entry.hasSeen(i) ? INK : 0xFFA08C68);
        }
        int y = 111;
        if (!met) {
            this.lines(graphics, this.wrap(words("unseen.text").getString(), LINE), RIGHT, y + 6, FADED);
            return;
        }
        if (!entry.known()) {
            this.centered(graphics, words("killed", entry.killed()).getString(), RIGHT, y, FADED);
            this.lines(graphics, this.wrap(words("unknown", Learning.kills(mob.type())).getString(), LINE), RIGHT, y + 13, INK);
            return;
        }
        if (this.body != null) {
            double power = this.body.hasAttached(ModAttachments.STAGE) ? ParasiteKind.power(stage) : 1;
            boolean hardens = stage == Infection.MAX_STAGE && mob.form() == 0 && !(this.body instanceof HiveHeart) && !(this.body instanceof net.minecraft.world.entity.Mob boss && Infection.isBoss(boss));
            Phase now = Outbreak.phase(this.minecraft.level);
            double health = Attributes.MAX_HEALTH.value().sanitizeValue(this.body.getMaxHealth() * power * (hardens ? now.toughness() : 1));
            power *= hardens ? now.strength() : 1;
            String numbers = words("health", Mth.floor(health)).getString();
            if (this.body.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
                numbers += "   " + words("damage", number(this.body.getAttributeValue(Attributes.ATTACK_DAMAGE) * power)).getString();
            }
            this.centered(graphics, numbers, RIGHT, y, FADED);
        }
        y += 12;
        List<String> does;
        List<String> counter = new ArrayList<>();
        if (stage == 1 && !group.name.equals("own")) {
            does = this.wrap(words("early").getString(), LINE);
        } else {
            does = this.wrap(mob.text("does", mob.does).getString(), LINE);
            counter = this.wrap(mob.text("counter", mob.counter).getString(), LINE);
        }
        boolean room = y + (does.size() + counter.size() + 2) * ROW <= BOTTOM + 1;
        if (room && !counter.isEmpty()) {
            this.write(graphics, words("does"), RIGHT, y, FADED);
            y += ROW;
        }
        y = this.lines(graphics, does, RIGHT, y, INK);
        if (room && !counter.isEmpty()) {
            this.write(graphics, words("counter"), RIGHT, y + 1, FADED);
            y += ROW + 1;
        }
        this.lines(graphics, counter, RIGHT, y, BLOOD);
    }

    private static Object[] at(List<String[]> numbers) {
        return numbers.stream().map(each -> each[Mth.clamp(stage - 2, 0, each.length - 1)]).toArray();
    }

    private static String number(double value) {
        return value == Math.floor(value) ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    /** What was never seen is only a shape with eyes. */
    private void picture(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, boolean seen) {
        if (this.body == null) {
            return;
        }
        int x0 = RIGHT - 6, y0 = TOP + 9, x1 = RIGHT + LINE + 5, y1 = 96;
        Reach reach = REACH.computeIfAbsent(mob().name + stage, name -> {
            Reach measured = new Reach();
            for (int turned = -TURN; turned <= TURN; turned += TURN) {
                measured.add(still(this.body, 0, turned, 0, 0));
            }
            return measured;
        });
        if (reach.isEmpty()) {
            return;
        }
        float turned = TURN * Mth.sin((this.ticks + a) * 0.02F);
        float look = Mth.clamp((this.left + (x0 + x1) / 2F - mouseX) * 0.35F, -40, 40);
        EntityRenderState state = still(this.body, this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), turned, look, Mth.clamp((mouseY - this.top - (y0 + y1) / 2F) * 0.2F, -25, 25));
        state.setData(SHADOW, !seen);
        float size = 0.93F * Math.min((y1 - y0) / (reach.top - reach.bottom), (x1 - x0) / (2 * reach.side));
        graphics.entity(state, size * this.zoom, new Vector3f(0, (reach.top + reach.bottom) / 2, 0), new Quaternionf().rotateZ(Mth.PI).rotateX(-0.12F), new Quaternionf().rotateX(-0.12F),
                (this.left + x0) * this.zoom, (this.top + y0) * this.zoom, (this.left + x1) * this.zoom, (this.top + y1) * this.zoom); // it does not follow the pose
    }

    /** It stands with its side half turned to the reader, and looks at the hand that holds the page. */
    private static EntityRenderState still(LivingEntity body, float partialTick, float turned, float look, float up) {
        EntityRenderState state = state(body, partialTick);
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180 + 24 + turned;
            living.yRot = Mth.clamp(look - 24 - turned, -45, 45);
            living.xRot = up;
            living.isInWater = true; // or the fish would lie on their sides
            living.walkAnimationSpeed = 0;
            living.boundingBoxHeight /= living.scale;
            living.boundingBoxWidth /= living.scale;
            living.scale = 1;
        }
        return state;
    }

    private static EntityRenderState state(LivingEntity body, float partialTick) {
        EntityRenderer<? super LivingEntity, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        EntityRenderState state = renderer.createRenderState(body, partialTick);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        return state;
    }

    private void notes(GuiGraphicsExtractor graphics) {
        for (int side = 0; side < 2; side++) {
            int index = page * 2 + side;
            if (index >= this.pages.size()) {
                return;
            }
            int x = side == 0 ? LEFT : RIGHT;
            int y = TOP;
            if (index == 0) {
                this.centered(graphics, words("chapter." + chapter.key()).getString(), x, y - 1, FADED);
                this.rule(graphics, x, y + 10);
                y += 20;
                if (chapter == Chapter.BODY) {
                    float infection = PlayerInfection.get(this.minecraft.player);
                    this.centered(graphics, (infection > 0 ? words("infection", Mth.ceil(infection)) : words("clean")).getString(), x, y - 4, infection > 0 ? BLOOD : INK);
                    y += 12;
                }
            }
            for (Note note : this.pages.get(index)) {
                graphics.fakeItem(note.icon, x, y);
                this.write(graphics, note.title, x + 20, y + 4, BLOOD);
                this.lines(graphics, note.text, x, y + 18, INK);
                y += note.height();
            }
        }
    }
}
