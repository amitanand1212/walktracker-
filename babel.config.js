module.exports = function (api) {
  api.cache(true);
  // babel-preset-expo (SDK 57) auto-applies react-native-worklets/plugin when
  // the package is installed, so listing it here would apply it twice.
  return {
    presets: ["babel-preset-expo"],
  };
};
