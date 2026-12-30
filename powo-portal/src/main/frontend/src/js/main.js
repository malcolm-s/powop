require.config({
  baseUrl: "/src/js",
  packages: ["search", "taxon", "static", "nav"],
});

require(["search", "taxon", "static", "nav"]);

console.log(
  "If you want to use POWO data programmatically, please check out our client libraries:\n" +
    "\tPython https://github.com/RBGKew/pykew\n" +
    "\tR https://barnabywalker.github.io/kewr"
);
