// Minify the Kotlin/JS bundle with esbuild instead of terser, which took most of the web build on it.
// Not the Wasm one: its JS glue is small, and esbuild returns nothing for it through minimizer-webpack-plugin.
if (!config.experiments?.asyncWebAssembly) {
    const MinimizerPlugin = require("minimizer-webpack-plugin");

    config.optimization = config.optimization || {};
    config.optimization.minimizer = [new MinimizerPlugin({ minify: MinimizerPlugin.esbuildMinify })];
}
