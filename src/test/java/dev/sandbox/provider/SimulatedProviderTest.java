package dev.sandbox.provider;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SimulatedProviderTest {
    @Test
    void replaysDoNotConsumeAdditionalCapacity() throws Exception {
        var provider = new SimulatedProvider(1);
        var allocation = Allocation.request("preview");
        provider.reserve(allocation);
        provider.reserve(allocation);
        assertEquals(1, provider.activeCount());

        var other = Allocation.request("preview");
        var failure = assertThrows(ProviderException.class, () -> provider.reserve(other));
        assertEquals(ProviderException.Reason.UNAVAILABLE, failure.reason());
        provider.release(allocation.token());
        provider.release(allocation.token());
        provider.reserve(other);
        assertEquals(1, provider.activeCount());
    }
}
