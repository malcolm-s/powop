package org.powo.portal.view.helpers;

import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import com.github.jknack.handlebars.Handlebars;

@Component
public class OneTrustHelper {

	private final String environment;
	private final Site site;

	private String typeProd = "prod";
	private String typeUAT = "uat";

	public OneTrustHelper(
			@Value("${environment.type:dev}") String environment,
			@Qualifier("currentSite") Site site) {
		this.environment = environment;
		this.site = site;
	}

	protected String oneTrustID() {
		return site.oneTrustID();
	}

	public CharSequence oneTrustScript() {
		if(environment.equals(typeProd)) {
			return "";
		} else if(environment.equals(typeUAT)) {
			return new Handlebars.SafeString(
				"<script src='https://cdn.cookielaw.org/scripttemplates/otSDKStub.js'  type='text/javascript' "
				+ "charset='UTF-8' data-domain-script='" + oneTrustID() + "-test' ></script>" +
				"<script type='text/javascript'>" +
				"function OptanonWrapper() { }" +
				"</script>");
		} else {
			return "";
		}
	}
}
