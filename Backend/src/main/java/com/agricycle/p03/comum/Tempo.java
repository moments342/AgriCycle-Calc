package com.agricycle.p03.comum;

import java.time.LocalDateTime;

public final class Tempo {

    private Tempo() {
    }

    public static LocalDateTime agora() {
        return LocalDateTime.now().withNano(0);
    }
}
