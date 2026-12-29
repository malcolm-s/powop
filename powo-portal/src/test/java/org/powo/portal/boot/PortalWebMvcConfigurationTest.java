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
		assertNotNull(resolver.resolveViewName("portal/index", Locale.UK));
		assertNotNull(resolver.resolveViewName("portal/results", Locale.UK));
		assertNotNull(resolver.resolveViewName("portal/taxon", Locale.UK));
		assertNotNull(resolver.resolveViewName("portal/pages/about", Locale.UK));
		assertNull(resolver.resolveViewName("index", Locale.UK));
		assertNull(resolver.resolveViewName("results", Locale.UK));
	}

	@Test
	void defaultResolverHandlesRedirectsAndForwards() throws Exception {
		var configuration = new PortalWebMvcConfiguration();
		var jteResolver = configuration.jteViewResolver(configuration.jteTemplateEngine());
		var defaultResolver = configuration.defaultViewResolver();
		var context = new GenericApplicationContext();
		context.refresh();
		jteResolver.setApplicationContext(context);
		defaultResolver.setApplicationContext(context);

		assertEquals(1, defaultResolver.getOrder());
		assertNull(jteResolver.resolveViewName("redirect:/results", Locale.UK));
		assertNotNull(defaultResolver.resolveViewName("redirect:/results", Locale.UK));
		assertNull(jteResolver.resolveViewName("forward:/not-found-error", Locale.UK));
		assertNotNull(defaultResolver.resolveViewName("forward:/not-found-error", Locale.UK));
	}
}
