package hellfirepvp.astralsorcery.common.event;

public final class EventFlags {
    private EventFlags() {}

    public static final BooleanFlag SWEEP_ATTACK = new BooleanFlag();
    public static final BooleanFlag LIGHTNING_ARC = new BooleanFlag();
    public static final BooleanFlag MANTLE_DISCIDIA_ADDED = new BooleanFlag();
    public static final BooleanFlag CHAIN_MINING = new BooleanFlag();
    public static final BooleanFlag MINING_SIZE_BREAK = new BooleanFlag();
    public static final BooleanFlag CHECK_BREAK_SPEED = new BooleanFlag();
    public static final BooleanFlag CHECK_UNDERWATER_BREAK_SPEED = new BooleanFlag();
    public static final BooleanFlag PLAY_BLOCK_BREAK_EFFECTS = new BooleanFlag();
    public static final BooleanFlag SKY_RENDERING = new BooleanFlag();
    public static final BooleanFlag GUI_CLOSING = new BooleanFlag();
    public static final BooleanFlag CAN_HAVE_DYN_ENCHANTMENTS = new BooleanFlag();

    /** Is only set in the thread that set it, as client and server share these in singleplayer. */
    public static class BooleanFlag {
        private final ThreadLocal<Boolean> flag = ThreadLocal.withInitial(() -> false);

        public boolean isSet() {
            return this.flag.get();
        }

        /** Runs the action with the flag, unless that is already done. */
        public void executeWithFlag(Runnable run) {
            if (isSet()) {
                return;
            }
            this.flag.set(true);
            try {
                run.run();
            } finally {
                this.flag.remove();
            }
        }
    }
}
