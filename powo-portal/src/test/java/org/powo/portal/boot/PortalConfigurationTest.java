package org.powo.portal.boot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;

import org.junit.jupiter.api.Test;

public class PortalConfigurationTest {

	@Test
	public void messageBundlesAreLoadedFromTheClasspath() {
		var messageSource = new PortalConfiguration().messageSource();
		assertEquals("Plants of the World Online", messageSource.getMessage("site.title", null, Locale.UK));
		assertEquals("Home", messageSource.getMessage("header_home", null, new Locale("en", "UK", "powo")));
		var colplanta = new Locale("en", "UK", "colplanta");
		assertEquals("Useful Plants of Colombia", messageSource.getMessage("site.title", null, colplanta));
	}
}
