package org.powo.portal.controller;

import org.powo.site.Site;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Parent controller for HTML pages using the standard layout and design.
 * 
 * Uses @ModelAttribute annotations to add properties used in identifying the
 * current site and rendering the page layout.
 */
public class LayoutController {

  protected final Site site;

  public LayoutController(@Qualifier("currentSite") Site site) {
    this.site = site;
  }

  @ModelAttribute("siteId")
  protected String siteId() {
    return site.siteId();
  }

  @ModelAttribute("canonicalUrl")
  protected String canonicalUrl() {
    return site.canonicalUrl();
  }

  @ModelAttribute("favicon")
  protected String favicon() {
    return site.favicon();
  }

  @ModelAttribute("kewLogo")
  protected String kewLogo() {
    return site.kewLogoPath();
  }
}
