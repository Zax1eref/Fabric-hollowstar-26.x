package net.anas.hollowstar.item;

import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.journal.Learning;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** Tells how sick somebody is. Used in the air it reads the holder and counts the parasites around. */
public class ScannerItem extends Item {
    public static final int RANGE = 32;
    private static final int COOLDOWN = 15;
    /** In seconds. */
    private static final double DAY = Outbreak.DAY / 20.0;
    private static final int SMELLS_HIVE = 200;
    /** Ahead, and on clockwise. */
    private static final String ARROWS = "\u2191\u2197\u2192\u2198\u2193\u2199\u2190\u2196";

    public ScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            Phase phase = Outbreak.phase(level);
            int near = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE), other -> other.isAlive() && Infection.isParasite(other)).size();
            MutableComponent hive = level instanceof ServerLevel server ? hive(server, player) : Component.empty();
            this.show(player, hand, self(player).append(Component.literal("  |  ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("message.hollowstar.scan.near", near, RANGE).withStyle(near == 0 ? ChatFormatting.GREEN : ChatFormatting.RED))
                    .append(Component.literal("  |  ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("message.hollowstar.scan.phase", phase.number(), phase.title()).withStyle(ChatFormatting.LIGHT_PURPLE)).append(hive), PlayerInfection.level(PlayerInfection.get(player)));
        }
        return InteractionResult.SUCCESS;
    }

    /** Called for every living thing it is pointed at, also for those that nobody can use anything on. */
    public InteractionResult scan(Player player, InteractionHand hand, LivingEntity target) {
        if (!player.level().isClientSide()) {
            int stage = Infection.stage(target);
            if (player instanceof ServerPlayer reader && Infection.isParasite(target)) {
                Learning.study(reader, target);
            }
            boolean larva = Infection.isLarva(target);
            boolean turning = Infection.isTurning(target);
            MutableComponent text = target instanceof HiveHeart heart ? Component.translatable(heart.tied() > 0 ? "message.hollowstar.scan.heart.tied" : "message.hollowstar.scan.heart", heart.age(), heart.tied()).withStyle(ChatFormatting.RED)
                    : target instanceof HiveMind mind ? Component.translatable("message.hollowstar.scan.mind", mind.arms()).withStyle(ChatFormatting.RED)
                    : target instanceof Player other ? body(other)
                    : larva ? Component.translatable("message.hollowstar.scan.larva").withStyle(ChatFormatting.RED)
                    : target instanceof Apex || target instanceof Brood ? Component.translatable("message.hollowstar.scan.hollow").withStyle(ChatFormatting.DARK_PURPLE)
                    : stage > 0 ? Component.translatable("message.hollowstar.scan.stage", stage).withStyle(ChatFormatting.RED)
                    : turning ? (Infection.secondsToTurn(target) < DAY ? Component.translatable("message.hollowstar.scan.turning", Infection.secondsToTurn(target))
                            : Component.translatable("message.hollowstar.scan.sleeping", String.format(Locale.ROOT, "%.1f", Infection.secondsToTurn(target) / DAY))).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("message.hollowstar.scan.clean").withStyle(ChatFormatting.GREEN);
            this.show(player, hand, Component.empty().append(target.getDisplayName()).append(": ").append(text),
                    target instanceof Player other ? PlayerInfection.level(PlayerInfection.get(other)) : Infection.isParasite(target) ? 5 : turning ? 3 : 0);
        }
        return InteractionResult.SUCCESS;
    }

    private void show(Player player, InteractionHand hand, Component text, int danger) {
        player.sendOverlayMessage(text);
        player.getCooldowns().addCooldown(player.getItemInHand(hand), COOLDOWN);
        Infection.sound(player, ModSounds.SCAN, 0.9F + 0.12F * danger);
    }

    /** How far the next hive is, and in which direction as the player looks. */
    private static MutableComponent hive(ServerLevel level, Player player) {
        Hives.Hive hive = Hives.nearest(level, player.blockPosition());
        double x = hive == null ? 0 : hive.pos().getX() + 0.5 - player.getX();
        double z = hive == null ? 0 : hive.pos().getZ() + 0.5 - player.getZ();
        double distance = Math.sqrt(x * x + z * z);
        if (hive == null || distance > SMELLS_HIVE) {
            return Component.empty();
        }
        double angle = Math.toDegrees(Math.atan2(-x, z)) - player.getYRot();
        return Component.literal("  |  ").withStyle(ChatFormatting.DARK_GRAY).append(Component.translatable("message.hollowstar.scan.hive", Mth.ceil(distance), String.valueOf(ARROWS.charAt(Math.floorMod(Math.round(angle / 45), 8)))).withStyle(ChatFormatting.RED));
    }

    private static MutableComponent self(Player player) {
        float infection = PlayerInfection.get(player);
        MutableComponent text = body(player);
        if (infection >= PlayerInfection.TAKES_HOLD && PlayerInfection.growth(player) > 0) {
            int minutes = Mth.ceil((PlayerInfection.DEADLY - infection) / PlayerInfection.growth(player) / 60);
            text.append(" ").append(Component.translatable("message.hollowstar.scan.left", minutes));
        }
        return text;
    }

    private static MutableComponent body(Player player) {
        float infection = PlayerInfection.get(player);
        int level = PlayerInfection.level(infection);
        MutableComponent text = infection <= 0 ? Component.translatable("message.hollowstar.scan.clean")
                : Component.translatable("message.hollowstar.scan.infected", Mth.ceil(infection));
        text.withStyle(infection <= 0 ? ChatFormatting.GREEN : level < 2 ? ChatFormatting.YELLOW : level < 4 ? ChatFormatting.GOLD : ChatFormatting.RED);
        return player.hasEffect(ModEffects.VACCINATED) ? text.append(" ").append(Component.translatable("message.hollowstar.scan.vaccinated").withStyle(ChatFormatting.AQUA)) : text;
    }
}
