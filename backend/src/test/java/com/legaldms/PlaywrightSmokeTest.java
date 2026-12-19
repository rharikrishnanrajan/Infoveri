package com.legaldms;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlaywrightSmokeTest {

    @Test
    void playwrightLaunchesAndRendersPage() {
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch()) {
            Page page = browser.newPage();
            page.setContent("<h1>Playwright OK</h1>");
            assertEquals("Playwright OK", page.locator("h1").textContent());
        }
    }
}
