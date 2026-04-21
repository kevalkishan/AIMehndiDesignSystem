package com.example.MehdiDemoApplication.controller;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RootControllerUnitTest {

    @Test
    void home_returnsExpectedResponseMap() {
        RootController controller = new RootController();

        Map<String, String> response = controller.home();

        assertEquals("Mehdi AI Generator API", response.get("app"));
        assertEquals("running", response.get("status"));
        assertTrue(response.containsKey("frontend"));
        assertTrue(response.containsKey("docs_hint"));
    }
}
