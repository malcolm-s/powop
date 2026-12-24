package org.powo.acceptance.harvest;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.powo.acceptance.support.BrowserTest;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Shared steps for the Harvester admin pages.
 */
public abstract class HarvestAdminTest extends BrowserTest {

	protected static final String USERNAME = "admin";
	protected static final String PASSWORD = "password";

	protected void login() {
		page.navigate(url("/harvester/admin/login"));
		page.getByLabel("Username").fill(USERNAME);
		page.getByLabel("Password").fill(PASSWORD);
		page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Log in")).click();
		page.waitForURL("**/harvester/admin/resources");
	}

	protected void clickNav(final String name) {
		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName(name)).click();
	}

	protected void clickButton(final String name) {
		page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(name)).click();
	}

	protected void expectHeading(final String name) {
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(name))).isVisible();
	}

	protected void expectMessage(final String text) {
		assertThat(page.locator(".message")).hasText(text);
	}
}
