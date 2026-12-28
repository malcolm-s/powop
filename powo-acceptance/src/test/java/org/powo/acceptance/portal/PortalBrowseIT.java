package org.powo.acceptance.portal;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.powo.acceptance.support.BrowserTest;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

class PortalBrowseIT extends BrowserTest {

	private static final List<String> FAMILIES = List.of("Fabaceae", "Passifloraceae", "Plantaginaceae", "Poaceae");
	private static final List<String> GENERA = List.of("Delonix", "Digitalis", "Passiflora");

	@Test
	void headerBrowseLinkShowsTheBrowsePage() {
		page.navigate(url("/"));

		var browseLink = page.getByRole(AriaRole.LINK,
				new Page.GetByRoleOptions().setName("Browse").setExact(true));
		assertThat(browseLink).isVisible();
		takeScreenshot("home-browse-link");

		browseLink.click();
		page.waitForURL("**/browse");

		assertThat(page).hasTitle("Browse families | Plants of the World Online | Kew Science");
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Browse families")))
				.isVisible();
	}

	@Test
	void browsePageListsAcceptedFamiliesInAlphabeticalOrder() {
		page.navigate(url("/browse"));

		assertThat(page).hasTitle("Browse families | Plants of the World Online | Kew Science");
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Browse families")))
				.isVisible();
		assertThat(page.locator(".browse")).containsText("4 families");

		var links = page.locator(".browse-links a");
		assertEquals(FAMILIES.size(), links.count());
		for (var index = 0; index < FAMILIES.size(); index++) {
			var family = FAMILIES.get(index);
			assertEquals(family, links.nth(index).textContent());
			assertEquals("/results?q=family%3A" + family, links.nth(index).getAttribute("href"));
		}
		assertEquals("/browse/genus", page.getByRole(AriaRole.LINK,
				new Page.GetByRoleOptions().setName("Genera").setExact(true)).getAttribute("href"));

		takeScreenshot("browse-families");
	}

	@Test
	void genusLinkShowsAcceptedGeneraInAlphabeticalOrder() {
		page.navigate(url("/browse"));

		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Genera").setExact(true)).click();
		page.waitForURL("**/browse/genus");

		assertThat(page).hasTitle("Browse genera | Plants of the World Online | Kew Science");
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Browse genera")))
				.isVisible();
		assertThat(page.locator(".browse")).containsText("3 genera");

		var links = page.locator(".browse-links a");
		assertEquals(GENERA.size(), links.count());
		for (var index = 0; index < GENERA.size(); index++) {
			var genus = GENERA.get(index);
			assertEquals(genus, links.nth(index).textContent());
			assertEquals("/results?q=genus%3A" + genus, links.nth(index).getAttribute("href"));
		}

		takeScreenshot("browse-genera");
	}
}
