package org.powo.acceptance.harvest;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

class AdminResourcesIT extends HarvestAdminTest {

	@Test
	void createEditAndDeleteAnOrganisationAndResource() {
		login();

		clickNav("Organisations");
		expectHeading("Organisations");
		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add organisation")).click();
		expectHeading("New organisation");
		page.getByLabel("Title").fill("Acceptance Org");
		page.getByLabel("Abbreviation").fill("AO");
		page.getByLabel("Description").fill("Created by the acceptance test");
		clickButton("Save");
		page.waitForURL("**/harvester/admin/organisations");
		expectMessage("Created Acceptance Org");

		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Acceptance Org")).click();
		expectHeading("Edit organisation");
		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Add resource")).click();
		expectHeading("New resource");
		page.getByLabel("Title").fill("Acceptance Resource");
		page.getByLabel("Organisation").selectOption("Acceptance-Org");
		page.getByLabel("URL").fill("https://example.org/acceptance.zip");
		page.getByLabel("Taxon handling").selectOption("TAXONOMY");
		page.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Image")).check();
		clickButton("Save");
		page.waitForURL("**/harvester/admin/resources");
		expectMessage("Created Acceptance Resource");

		var row = page.locator("tbody tr", new Page.LocatorOptions().setHasText("Acceptance Resource"));
		assertThat(row).containsText("Acceptance Org");
		assertThat(row).containsText("Import taxonomy");
		assertThat(row).containsText("Image");
		assertThat(row).containsText("Never");

		row.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Acceptance Resource")).click();
		expectHeading("Edit resource");
		page.getByLabel("Title").fill("Acceptance Resource Updated");
		clickButton("Save");
		page.waitForURL("**/harvester/admin/resources/Acceptance-Resource");
		expectMessage("Updated Acceptance Resource Updated");
		assertThat(page.getByLabel("Title")).hasValue("Acceptance Resource Updated");

		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Delete")).click();
		expectHeading("Delete Acceptance Resource Updated?");
		clickButton("Delete");
		page.waitForURL("**/harvester/admin/resources");
		expectMessage("Deleted Acceptance Resource Updated");

		clickNav("Organisations");
		var organisationRow = page.locator("tbody tr", new Page.LocatorOptions().setHasText("Acceptance Org"));
		organisationRow.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Delete")).click();
		expectHeading("Delete Acceptance Org?");
		clickButton("Delete");
		page.waitForURL("**/harvester/admin/organisations");
		expectMessage("Deleted Acceptance Org");
	}
}
