package io.github.r3pentless.stashwise.platform;

import java.util.ServiceLoader;

/** Laduje implementacje {@link Platform} wlasciwa dla loadera. */
public final class Services {

    public static final Platform PLATFORM = load(Platform.class);

    private Services() {
    }

    private static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, Services.class.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("Brak implementacji " + type.getName()));
    }
}
