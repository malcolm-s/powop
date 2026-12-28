package org.powo.acceptance.portal;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.Test;
import org.powo.acceptance.support.BrowserTest;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

class PortalHomeIT extends BrowserTest {

	@Test
	void homePageShowsCountsAndFeaturedPlants() {
		page.navigate(url("/"));

		assertThat(page).hasTitle("Plants of the World Online | Kew Science");
		assertThat(page.getByRole(AriaRole.HEADING,
				new Page.GetByRoleOptions().setName("Welcome to Plants of the World Online"))).isVisible();
		assertThat(page.locator(".c-intro"))
				.containsText("Browse 1,000 global plant names, 0 detailed descriptions, and 0 images");
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Featured plants")))
				.isVisible();

		var featured = page.locator(".featured-taxa");
		assertThat(featured).containsText("Passiflora lindeniana Triana & Planch.");
		assertThat(featured).containsText("Delonix regia (Bojer ex Hook.) Raf.");
		assertThat(featured).containsText("Digitalis purpurea L.");
		assertThat(page.locator(".featured-taxa-section__header")).containsText("View all plants");
	}
}
