package org.powo.portal.view.helpers;

import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import com.github.jknack.handlebars.Handlebars;

@Component
public class SeoHelper {

	private final String environment;
	private final Site site;

	private String typeProd = "prod";
	private String typeUAT = "uat";

	public SeoHelper(
			@Value("${environment.type:dev}") String environment,
			@Qualifier("currentSite") Site site) {
		this.environment = environment;
		this.site = site;
	}

	public CharSequence seoNoIndexTag() {
		  if(environment.equals(typeProd)) {
          return "";
      } else if(environment.equals(typeUAT)) {
        return new Handlebars.SafeString(
          "<meta name='robots' content='noindex'>");
      } else	{
        return "";
      }
    }
  }
