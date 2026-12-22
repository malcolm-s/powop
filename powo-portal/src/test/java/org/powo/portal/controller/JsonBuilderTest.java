package org.powo.portal.controller;

import org.junit.jupiter.api.Test;
import org.powo.portal.json.SearchResponse;
import org.powo.portal.json.SearchResult;

public class JsonBuilderTest {

	@Test
	public void resultBuilderTest() {
		var resultBuilder = SearchResult.builder();
		resultBuilder.url("http://fakeurl.org/10");
		resultBuilder.author("Blaaaarg");
		resultBuilder.rank("Family");
		resultBuilder.name("Blaaaargacea");
	}

	@Test
	public void resultBuilderWithImagesTest() {
		var resultBuilder = SearchResult.builder();
		resultBuilder.url("http://fakeurl.org/100");
		resultBuilder.author("Blaaaarg");
		resultBuilder.rank("Species");
		resultBuilder.name("Blaaaarga blaaarg");
		resultBuilder.addImage("http://fakeurl.org/image/1000_thumb.jpg", "http://fakeurl.org/image/1000_fullsize.jpg", "bear eating plant");
	}

	@Test
	public void mainBuilderTest() {
		var resultBuilder = SearchResult.builder();
		resultBuilder.url("http://fakeurl.org/100");
		resultBuilder.author("Blaaaarg");
		resultBuilder.rank("Species");
		resultBuilder.name("Blaaaarga blaaarg");
		resultBuilder.addImage("http://fakeurl.org/image/1000_thumb.jpg", "http://fakeurl.org/image/1000_fullsize.jpg", "bear eating plant");

		var mainJsonBuilder = SearchResponse.builder();
		mainJsonBuilder.result(resultBuilder.build());
		mainJsonBuilder.sort("relevance_asc");
		mainJsonBuilder.page(0);
		mainJsonBuilder.perPage(10);
		mainJsonBuilder.totalResults(1000);
	}
}
