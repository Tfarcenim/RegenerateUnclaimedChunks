package tfar.regenerateunclaimedchunks;

import tfar.regenerateunclaimedchunks.platform.Services;import java.util.Arrays;
public enum ModIntegration {
    ftbchunks,
    minecolonies,
    openpartiesandclaims;
    public final boolean loaded = Services.PLATFORM.isModLoaded(name());

    public static final boolean ANY;

    static {
        ANY = Arrays.stream(ModIntegration.values()).anyMatch(v -> v.loaded);
    }
}
