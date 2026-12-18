package org.powo.portal.view.helpers;

import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import com.github.jknack.handlebars.Handlebars;

@Component
public class AnalyticsHelper {

	private final String code;
	private final String environment;
	private final Site site;

	private String typeProd = "prod";
	private String typeUAT = "uat";

	public AnalyticsHelper(
			@Value("${google.analytics.code:#{null}}") String code,
			@Value("${environment.type:dev}") String environment,
			@Qualifier("currentSite") Site site) {
		this.code = code;
		this.environment = environment;
		this.site = site;
	}

	public CharSequence gaNoScript() {
		if(environment.equals(typeProd) || environment.equals(typeUAT)) {
			return new Handlebars.SafeString(
				"<noscript><iframe src='//www.googletagmanager.com/ns.html?id=" + code + "' " +
				"height='0' width='0' style='display:none;visibility:hidden'></iframe></noscript>");
		} else	{
			return "";
		}
	}

	public CharSequence gaTracking() {
		if(environment.equals(typeProd) || environment.equals(typeUAT)) {
			return new Handlebars.SafeString(
				"<script>(function(w,d,s,l,i){w[l]=w[l]||[];w[l].push({'gtm.start':" +
				"new Date().getTime(),event:'gtm.js'});var f=d.getElementsByTagName(s)[0]," +
				"j=d.createElement(s),dl=l!='dataLayer'?'&l='+l:'';j.async=true;j.src=" +
				"'//www.googletagmanager.com/gtm.js?id='+i+dl;f.parentNode.insertBefore(j,f);" +
				"})(window,document,'script','dataLayer','" + code + "');</script>");
		} else	{
			return "";
		}
	}
}
