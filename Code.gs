/**
 * Koshur Calendar - Google Apps Script Engine
 * Connects Google Sheets to the Koshur Calendar Android App and Web Admin Panel.
 */

function doGet(e) {
  var action = e.parameter.action;

  if (action === "getConfig") {
    var config = getSheetConfig();
    return ContentService.createTextOutput(JSON.stringify(config))
      .setMimeType(ContentService.MimeType.JSON);
  }

  return ContentService.createTextOutput(JSON.stringify({ status: "Koshur Calendar API Live" }))
    .setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  try {
    var payload = JSON.parse(e.postData.contents);
    var configData = payload.config ? payload.config : payload;
    saveConfigToSheet(configData);

    return ContentService.createTextOutput(JSON.stringify({ status: "success", message: "Config Updated" }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({ status: "error", message: error.toString() }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}

function getSheetConfig() {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName("Config");
  if (!sheet) {
    return { lastUpdated: new Date().toISOString(), festivals: [] };
  }
  var jsonCell = sheet.getRange("A1").getValue();
  if (!jsonCell || jsonCell.trim() === "") {
    return { lastUpdated: new Date().toISOString(), festivals: [] };
  }
  return JSON.parse(jsonCell);
}

function saveConfigToSheet(configData) {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName("Config");
  if (!sheet) {
    sheet = SpreadsheetApp.getActiveSpreadsheet().insertSheet("Config");
  }
  sheet.getRange("A1").setValue(JSON.stringify(configData));
}
