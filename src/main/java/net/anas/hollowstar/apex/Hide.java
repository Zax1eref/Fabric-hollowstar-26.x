package net.anas.hollowstar.apex;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Hollow flesh learns. It gets used to whatever hurts it again and again, and forgets it when something else does. It also closes its own wounds,
 * even in the middle of a fight. Nobody gets used to fire, and what was burnt does not close for a while.
 */
public final class Hide {
    private static final float MOST = 0.6F;
    /** After losing this share of its health to one kind of blow it knows it by heart. */
    private static final float LEARNS = 0.4F;
    private static final float FORGETS = 0.7F;
    private static final float TOLD = 0.4F;

    /** Seconds for which a burn keeps the wounds open. */
    private static final int SORE = 5;

    private final float[] known = new float[4];
    private int sore;

    private static int kind(DamageSource source) {
        return source.is(DamageTypeTags.IS_EXPLOSION) ? 2 : source.is(DamageTypeTags.IS_PROJECTILE) ? 1 : source.getDirectEntity() == null || source.getDirectEntity() != source.getEntity() ? 3 : 0;
    }

    private static boolean isRaw(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** What is left of a blow. */
    public float soften(DamageSource source, float damage) {
        return isRaw(source) ? damage : damage * (1 - this.known[kind(source)]);
    }

    /** After a blow that went in. */
    public void learn(DamageSource source, float left, float health) {
        if (isRaw(source)) {
            this.sore = SORE;
            return;
        }
        int kind = kind(source);
        float learnt = MOST * left / (LEARNS * health);
        for (int i = 0; i < this.known.length; i++) {
            this.known[i] = i == kind ? Math.min(MOST, this.known[i] + learnt) : Math.max(0, this.known[i] - learnt * FORGETS);
        }
    }

    /** How much closes again, asked once a second. */
    public float mend(float health, double share) {
        return this.sore > 0 && this.sore-- > 0 ? 0 : (float) (health * share);
    }

    /** Whether this kind of blow has become noticeably weaker. */
    public boolean knows(DamageSource source) {
        return !source.is(DamageTypeTags.IS_FIRE) && this.known[kind(source)] >= TOLD;
    }
}
