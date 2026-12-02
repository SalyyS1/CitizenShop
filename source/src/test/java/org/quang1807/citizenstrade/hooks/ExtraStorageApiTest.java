package org.quang1807.citizenstrade.hooks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtraStorageApiTest {
    @Test
    void bindsOnlyTheTwoVerifiedVendorBuilds() {
        String vendor = "me.hsgamer.extrastorage.ExtraStorage";
        assertTrue(ExtraStorageApi.supportsBuild("3.16.1", vendor));
        assertTrue(ExtraStorageApi.supportsBuild("3.16.2", vendor));
        assertFalse(ExtraStorageApi.supportsBuild("3.16.0", vendor));
        assertFalse(ExtraStorageApi.supportsBuild("3.16.2-SNAPSHOT", vendor));
        assertFalse(ExtraStorageApi.supportsBuild("3.16.1", "com.example.ExtraStorage"));
    }
}
