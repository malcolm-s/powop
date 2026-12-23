package org.powo.acceptance.harvest;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

class AdminLoginIT extends HarvestAdminTest {

	@Test
	void adminUrlGoesToLoginAndLogoutEndsTheSession() {
		// The ingress redirects /admin to the login page of the harvester.
		page.navigate(url("/admin"));
		assertThat(page).hasURL(Pattern.compile(".*/admin/login$"));
		expectHeading("POWO Harvester");

		page.getByLabel("Username").fill(USERNAME);
		page.getByLabel("Password").fill("wrong-password");
		clickButton("Log in");
		assertThat(page.locator(".error")).hasText("Login unsuccessful. Check your username and password.");

		login();
		expectHeading("Resources");
		clickNav("Runs");
		expectHeading("Runs");
		assertThat(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Harvest all"))).isVisible();
		assertThat(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Reindex taxa"))).isVisible();
		assertThat(page.getByText("No runs yet.")).isVisible();

		clickNav("Config");
		expectHeading("Configuration");
		assertThat(page.locator("main")).containsText("Signed in as admin.");
		clickButton("Log out");
		page.waitForURL("**/harvester/admin/login?logout");
		assertThat(page.locator(".message")).hasText("You are now logged out.");

		page.navigate(url("/admin/resources"));
		assertThat(page).hasURL(Pattern.compile(".*/admin/login$"));
	}
}
