package pl.fanox.simpleeconomy.api;

import org.jetbrains.annotations.Nullable;

/** Public API entry points for other code to interact with this mod. */
public final class SimpleEconomyAPI {
    @Nullable
    public static IEconomyHook ECONOMY;

    private SimpleEconomyAPI() {}
}
