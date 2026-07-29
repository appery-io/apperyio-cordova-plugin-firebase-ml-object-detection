const fs = require('fs');
const path = require('path');

module.exports = function(context) {

    // HACK: workaround for https://github.com/apache/cordova-ios/issues/659

    const filePath = path.join(context.opts.projectRoot, "platforms", "ios", "cordova", "lib", "build.js");
    console.log("Updating " + filePath);

    let fileContent = fs.readFileSync(filePath, {"encoding": "utf8"});
    fileContent = fileContent.replace(/CONFIGURATION_BUILD_DIR/g, 'BUILD_DIR');

    fs.writeFileSync(filePath, fileContent, {"encoding": "utf8"});
}
