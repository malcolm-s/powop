/*
 * Available tasks
 * -----------------
 * js - Run requirejs to create a single all.min.js file
 */

/**
 * We have to use a function here because the object is modified in place by the RequireJS plugin
 */
function requireJsConfig() {
  return {
    baseUrl: "src/js/",
    name: "main",
    out: "all.js",
    include: ["libs/require", "main"],
    mainConfigFile: "src/js/main.js",
  };
}

module.exports = function (gulp, $) {
  function compileDev() {
    return $.requirejs(requireJsConfig())
      .on("error", e => console.error(e))
      .pipe($.sourcemaps.init({ loadMaps: true }))
      .pipe($.rename({ extname: ".min.js" }))
      .pipe($.sourcemaps.write("maps", { sourceMappingURLPrefix: "/js" }))
      .pipe(gulp.dest("dist/js"));
  }

  function compile() {
    return $.requirejs(requireJsConfig())
      .pipe($.sourcemaps.init({ loadMaps: true }))
      .pipe($.uglify())
      .pipe($.rename({ extname: ".min.js" }))
      .pipe($.sourcemaps.write("maps", { sourceMappingURLPrefix: "/js" }))
      .pipe(gulp.dest("dist/js"));
  }

  gulp.task("js:dev", compileDev);
  gulp.task("js", compile);
};
