package org.powo.job.dwc.pipeline;

import org.joda.time.DateTime;

import lombok.Getter;
import lombok.Setter;

/**
 * Common Darwin Core fields shared by every imported record.
 */
@Getter
@Setter
public class CommonFields {

	private String accessRights;

	private DateTime created;

	private String license;

	private DateTime modified;

	private String rights;

	private String rightsHolder;

}
