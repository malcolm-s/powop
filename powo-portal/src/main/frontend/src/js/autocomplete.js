/*
 * Drop-in search autocomplete for the search box.
 *
 * Uses the existing /api/1/suggest endpoint and standard ARIA combobox roles.
 * No dependencies and no build step.
 */
(function () {
  'use strict';

  function createList(input) {
    var container = input.closest('.input-group') || input.parentNode;
    var list = document.createElement('ul');
    list.className = 'search-suggestions';
    list.hidden = true;
    list.setAttribute('role', 'listbox');
    list.id = 'search-suggestions';
    container.appendChild(list);
    return list;
  }

  function initSearchBox(form) {
    var input = form.querySelector('input[name="q"]');
    if (!input) {
      return;
    }

    var list = createList(input);
    var suggestions = [];
    var active = -1;
    var controller = null;
    var timer = null;

    input.setAttribute('role', 'combobox');
    input.setAttribute('aria-autocomplete', 'list');
    input.setAttribute('aria-expanded', 'false');
    input.setAttribute('aria-controls', list.id);
    input.setAttribute('autocomplete', 'off');

    function close() {
      list.hidden = true;
      input.setAttribute('aria-expanded', 'false');
      input.removeAttribute('aria-activedescendant');
      active = -1;
    }

    function choose(index) {
      if (index < 0 || index >= suggestions.length) {
        return;
      }
      input.value = suggestions[index].display;
      close();
      input.focus();
    }

    function highlight() {
      var items = list.querySelectorAll('[role="option"]');
      for (var i = 0; i < items.length; i++) {
        var selected = i === active;
        items[i].setAttribute('aria-selected', selected ? 'true' : 'false');
        if (selected) {
          input.setAttribute('aria-activedescendant', items[i].id);
        }
      }
    }

    function render() {
      list.textContent = '';
      if (!suggestions.length) {
        close();
        return;
      }
      for (var i = 0; i < suggestions.length; i++) {
        var suggestion = suggestions[i];
        var item = document.createElement('li');
        item.id = 'search-suggestion-' + i;
        item.setAttribute('role', 'option');
        item.setAttribute('aria-selected', 'false');

        var label = document.createElement('span');
        label.textContent = suggestion.display;
        item.appendChild(label);

        if (suggestion.category) {
          var category = document.createElement('span');
          category.className = 'suggestion-category';
          category.textContent = suggestion.category;
          item.appendChild(category);
        }

        item.addEventListener('mousedown', function (event) {
          event.preventDefault();
          choose(Array.prototype.indexOf.call(list.children, this));
        });
        list.appendChild(item);
      }
      list.hidden = false;
      input.setAttribute('aria-expanded', 'true');
      highlight();
    }

    function search(term) {
      if (controller) {
        controller.abort();
      }
      controller = new AbortController();
      fetch('/api/1/suggest?query=' + encodeURIComponent(term), { signal: controller.signal })
        .then(function (response) {
          return response.ok ? response.json() : [];
        })
        .then(function (data) {
          suggestions = Array.isArray(data) ? data : [];
          active = -1;
          render();
        })
        .catch(function (error) {
          if (error.name !== 'AbortError') {
            suggestions = [];
            render();
          }
        });
    }

    input.addEventListener('input', function () {
      var term = input.value.trim();
      window.clearTimeout(timer);
      if (term.length < 2) {
        suggestions = [];
        render();
        return;
      }
      timer = window.setTimeout(function () {
        search(term);
      }, 200);
    });

    input.addEventListener('keydown', function (event) {
      if (list.hidden) {
        return;
      }
      if (event.key === 'ArrowDown') {
        event.preventDefault();
        active = Math.min(active + 1, suggestions.length - 1);
        highlight();
      } else if (event.key === 'ArrowUp') {
        event.preventDefault();
        active = Math.max(active - 1, 0);
        highlight();
      } else if (event.key === 'Enter' && active >= 0) {
        event.preventDefault();
        choose(active);
      } else if (event.key === 'Escape') {
        close();
      }
    });

    input.addEventListener('blur', function () {
      window.setTimeout(close, 100);
    });
  }

  function init() {
    var forms = document.querySelectorAll('#search_box');
    for (var i = 0; i < forms.length; i++) {
      initSearchBox(forms[i]);
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
