package com.createphotomovement.resources;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Only Fabric names an icon in its metadata; the NeoForge targets have none to check. */
class FabricMetadataTest {

    @Test
    @DisplayName("the icon named in fabric.mod.json exists")
    void iconExists() throws Exception {
        Path resources = Target.FABRIC_1201.resources();
        String metadata = Files.readString(resources.resolve("fabric.mod.json"), StandardCharsets.UTF_8);
        String icon = JsonParser.parseString(metadata).getAsJsonObject().get("icon").getAsString();
        assertTrue(Files.isRegularFile(resources.resolve(icon)), "Missing icon: " + icon);
    }
}
