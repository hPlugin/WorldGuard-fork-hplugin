package com.sk89q.worldguard.protection.flags;

import com.sk89q.worldguard.util.RevisionedConcurrentMap;

public final class LimitFlag extends IntegerFlag implements RevisionedConcurrentMap.ObservedKey {
    private static volatile Runnable listener;

    public static void observe(Runnable callback) {
        listener = callback;
    }

    @Override
    public void onChange() {
        Runnable callback = listener;
        if (callback != null) callback.run();
    }

    LimitFlag(String name) {
        super(name, null);
        setSuggestedValues(new Number[]{0, 5, 10, 25, 50, 100});
    }

    @Override
    public Integer parseInput(FlagContext context) throws InvalidFlagFormat {
        int value = super.parseInput(context);
        if (value < 0) throw new InvalidFlagFormat(getName() + " >= 0");
        return value;
    }

    @Override
    public Integer unmarshal(Object input) {
        if (!(input instanceof Number number)) return null;
        int value = number.intValue();
        return value >= 0 && value == number.doubleValue() ? value : null;
    }
}
