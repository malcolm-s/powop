package org.powo.acceptance.portal;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import org.junit.jupiter.api.Test;
import org.powo.acceptance.support.BrowserTest;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

class PortalTaxonIT extends BrowserTest {

	@Test
	void featuredPlantOpensTheTaxonPage() {
		page.navigate(url("/"));
		page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Passiflora lindeniana")).click();
		page.waitForURL("**/taxon/urn:lsid:ipni.org:names:164286-1");

		assertThat(page).hasTitle(
				"Passiflora lindeniana Triana & Planch. | Plants of the World Online | Kew Science");
		assertThat(page.getByRole(AriaRole.HEADING,
				new Page.GetByRoleOptions().setName("Passiflora lindeniana Triana & Planch.").setExact(true)))
				.isVisible();
		assertThat(page.locator(".c-summary")).containsText("This species is accepted.");
		assertThat(page.locator("#sources")).containsText("Royal Botanic Gardens, Kew");
	}
}
