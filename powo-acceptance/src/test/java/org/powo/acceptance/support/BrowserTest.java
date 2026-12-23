package org.powo.acceptance.support;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Starts one Chromium browser per test class and gives each test a fresh
 * browser context. Tests talk to the running stack through its public URL.
 */
public abstract class BrowserTest {

	private static final String DEFAULT_BASE_URL = "http://localhost:10081";

	protected static Playwright playwright;
	protected static Browser browser;
	protected BrowserContext context;
	protected Page page;

	@BeforeAll
	static void startBrowser() {
		playwright = Playwright.create();
		browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
	}

	@AfterAll
	static void stopBrowser() {
		if (browser != null) {
			browser.close();
		}
		if (playwright != null) {
			playwright.close();
		}
	}

	@BeforeEach
	void openPage() {
		context = browser.newContext();
		page = context.newPage();
		page.setDefaultTimeout(15_000);
	}

	@AfterEach
	void closePage() {
		if (context != null) {
			context.close();
		}
	}

	protected static String baseUrl() {
		var url = System.getProperty("acceptance.baseUrl");
		if (url == null || url.isBlank()) {
			url = System.getenv("ACCEPTANCE_BASE_URL");
		}
		return url == null || url.isBlank() ? DEFAULT_BASE_URL : url;
	}

	protected static String url(final String path) {
		return baseUrl() + path;
	}
}
