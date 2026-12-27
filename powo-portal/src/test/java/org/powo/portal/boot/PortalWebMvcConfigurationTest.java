package org.powo.portal.boot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

class PortalWebMvcConfigurationTest {

	@Test
	void jteResolverHandlesOnlyPortalViews() throws Exception {
		var configuration = new PortalWebMvcConfiguration();
		var resolver = configuration.jteViewResolver(configuration.jteTemplateEngine());
		var context = new GenericApplicationContext();
		context.refresh();
		resolver.setApplicationContext(context);

		assertEquals(0, resolver.getOrder());
		assertNotNull(resolver.resolveViewName("portal/browse", Locale.UK));
		assertNull(resolver.resolveViewName("index", Locale.UK));
		assertNull(resolver.resolveViewName("results", Locale.UK));
	}
}
