package org.powo.acceptance.harvest;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

class AdminConfigImportIT extends HarvestAdminTest {

	@Test
	void importConfigurationFileThroughTheAdminPage() {
		login();
		clickNav("Config");
		expectHeading("Configuration");
		page.locator("input[type=file]").setInputFiles(Path.of("src/test/resources/import-config.json"));
		clickButton("Import configuration");
		page.waitForURL("**/harvester/admin/config");
		expectMessage("Loaded configuration");

		clickNav("Organisations");
		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Acceptance Imported Org")).click();
		expectHeading("Edit organisation");
		var row = page.locator("tbody tr", new Page.LocatorOptions().setHasText("Acceptance Imported Resource"));
		assertThat(row).containsText("https://example.org/imported.zip");
		assertThat(row).containsText("Import taxonomy");

		clickNav("Resources");
		var resourceRow = page.locator("tbody tr", new Page.LocatorOptions().setHasText("Acceptance Imported Resource"));
		resourceRow.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Delete")).click();
		expectHeading("Delete Acceptance Imported Resource?");
		clickButton("Delete");
		page.waitForURL("**/harvester/admin/resources");
		expectMessage("Deleted Acceptance Imported Resource");

		clickNav("Organisations");
		var organisationRow = page.locator("tbody tr", new Page.LocatorOptions().setHasText("Acceptance Imported Org"));
		organisationRow.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Delete")).click();
		expectHeading("Delete Acceptance Imported Org?");
		clickButton("Delete");
		page.waitForURL("**/harvester/admin/organisations");
		expectMessage("Deleted Acceptance Imported Org");
	}
}
