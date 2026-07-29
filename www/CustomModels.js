var argscheck = require('cordova/argscheck');
var exec = require('cordova/exec');
var PLUGIN_NAME = 'ApperyioMLCordovaPluginObjectDetection';

module.exports = {

    execute: function (modelMeta, imagePath, successCallback, errorCallback, options) {
        argscheck.checkArgs('OSFFO', 'CustomModels.run', arguments);
        exec(successCallback, errorCallback, PLUGIN_NAME, 'CustomModels.run', [modelMeta, imagePath]);
    }

};
