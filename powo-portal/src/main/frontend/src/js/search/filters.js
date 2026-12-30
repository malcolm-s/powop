/**
 * Search box autocomplete with Bloodhound and typeahead.
 */
define(function(require) {

  var $ = require('jquery');
  var Bloodhound = require('libs/bloodhound');
  var typeahead = require('libs/typeahead');
  var tokenfieldAccessibility = require("./tokenfield-accessibility");

  var tokenfield;

  function suggestionTemplate(suggestion) {
    return $('<div>')
      .text(suggestion.display)
      .append($('<span>', { 'class': 'suggestion-category', text: suggestion.category }));
  }

  var initialize = function() {
    var engine = new Bloodhound({
      datumTokenizer: Bloodhound.tokenizers.whitespace,
      queryTokenizer: Bloodhound.tokenizers.whitespace,
      remote: {
        url: '/api/1/suggest?query=%q',
        wildcard: '%q',
      }
    });
    engine.initialize();

    tokenfield = $('input.refine').tokenfield({
      allowPasting: false,
      typeahead: [
        {
          hint: false,
          highlight: true,
        },
        {
          display: 'value',
          limit: 8,
          source: engine.ttAdapter(),
          templates: { suggestion: suggestionTemplate }
        }
      ]
    })
      .on('tokenfield:createtoken', customizeTokenLabels)
      .on('tokenfield:createdtoken', tokenChanged)
      .on('tokenfield:removedtoken', tokenChanged);

    tokenfieldAccessibility.updateCopyHelper(tokenfield);
  };

  var overrides = {'source:Kew-Species-Profiles': 'Kew Species Profiles'};
  function customizeTokenLabels(e) {
    if(e.attrs.label in overrides) {
      e.attrs.label = overrides[e.attrs.label];
    }
  }

  function tokenChanged() {
    tokenfieldAccessibility.updateTokenRemoveButtons(tokenfield);
  }

  var getFilters = function() {
    if (tokenfield) {
      return tokenfield.tokenfield('getTokens');
    }
    return [];
  };

  var refresh = function() {
    if (tokenfield) {
      tokenfieldAccessibility.updateTokenRemoveButtons(tokenfield);
      tokenfield.tokenfield('update');
    }
  };

  var getTokenfield = function() {
    return tokenfield;
  };

  return {
    filters: getFilters,
    initialize: initialize,
    refresh: refresh,
    tokenfield: getTokenfield,
  };
});
