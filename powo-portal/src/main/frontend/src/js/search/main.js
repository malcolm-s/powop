define(function(require) {
  var $ = require('jquery');
  var filters = require('./filters');
  require('libs/bootstrap-tokenfield.js');
  require('libs/bootstrap-cookie-consent.js');

  function initFocusBehaviour() {
    $(".tokenfield input")
      .on("focus", function () {
        $("#search_box").addClass("focused");
      })
      .on("blur", function () {
        $("#search_box").removeClass("focused");
      });
  }

  function currentQuery(tokens) {
    return tokens.map(function(token) {
      return token.value;
    }).join(",");
  }

  function searchFor(query) {
    window.location = "/results?q=" + encodeURIComponent(query);
  }

  function populateFromUrl() {
    var query = new URLSearchParams(window.location.search).get("q");
    if (query) {
      filters.tokenfield().tokenfield('setTokens', query.split(/\s*,\s*/), false, false);
    }
  }

  return {
    /**
     * Setup the search box so that choosing a search term goes to the results page.
     */
    initSearch: function () {
      filters.initialize();
      populateFromUrl();
      filters.refresh();

      filters.tokenfield()
        .on('tokenfield:createdtoken', function() {
          searchFor(currentQuery(filters.filters()));
        })
        .on('tokenfield:removedtoken', function() {
          searchFor(currentQuery(filters.filters()));
        });

      $(document).on("click", "#search-button", function (e) {
        e.preventDefault();
        var input = $(".token-input").val();
        if (input) {
          searchFor(currentQuery(filters.filters().concat([{ value: input }])));
        }
      });

      initFocusBehaviour();
    },
  };
});
