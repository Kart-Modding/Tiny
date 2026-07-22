var SHEET_NAME = "Players";
var MAX_ROWS = 500;
var RATE_LIMIT_SECONDS = 30;

function doGet(e) {
  return handle(e.parameter || {}, null);
}

function doPost(e) {
  var body = {};
  if (e.postData && e.postData.contents) {
    try {
      body = JSON.parse(e.postData.contents);
    } catch (err) {
      return json({ success: false, error: "Malformed JSON body" });
    }
  }
  return handle(e.parameter || {}, body);
}

function handle(params, body) {
  var props = PropertiesService.getScriptProperties();
  var apiKey = props.getProperty("API_KEY");
  var key = params.key || (body && body.key);

  if (!apiKey || key !== apiKey) {
    return json({ success: false, error: "Invalid or missing API key" });
  }

  var action = params.action || (body && body.action);

  if (action === "get") {
    return json(getPlayers(params.requester));
  }
  if (action === "set") {
    return json(setPlayer(body));
  }
  return json({ success: false, error: "Unknown action" });
}

function getPlayers(requester) {
  if (!isValidUuid(requester)) {
    return { success: false, error: "Missing or invalid requester" };
  }
  if (!checkRateLimit("get:" + requester)) {
    return { success: false, error: "Rate limited, try again later" };
  }
  if (!isPremiumAccount(requester)) {
    return { success: false, error: "Premium Minecraft account required" };
  }

  var sheet = getSheet();
  var values = sheet.getDataRange().getValues();
  var players = [];

  for (var i = 1; i < values.length; i++) {
    var row = values[i];
    if (!isValidUuid(row[1])) continue;
    players.push({
      playerName: String(row[0]).slice(0, 32),
      uuid: String(row[1]),
      scale: clampScale(Number(row[2])),
      dwarf: row[3] === true || row[3] === "TRUE"
    });
  }

  return { success: true, players: players };
}

function setPlayer(body) {
  if (!body || !isValidUuid(body.uuid) || !body.playerName || body.scale === undefined || body.dwarf === undefined) {
    return { success: false, error: "Missing or invalid fields" };
  }
  if (!checkRateLimit("set:" + body.uuid)) {
    return { success: false, error: "Rate limited, try again later" };
  }
  if (!isPremiumAccount(body.uuid)) {
    return { success: false, error: "Premium Minecraft account required" };
  }

  var playerName = String(body.playerName).slice(0, 32);
  var scale = clampScale(Number(body.scale));
  var dwarf = Boolean(body.dwarf);

  var sheet = getSheet();
  var values = sheet.getDataRange().getValues();
  var foundRow = -1;

  for (var i = 1; i < values.length; i++) {
    if (values[i][1] === body.uuid) {
      foundRow = i + 1;
      break;
    }
  }

  if (foundRow !== -1) {
    sheet.getRange(foundRow, 1, 1, 4).setValues([[playerName, body.uuid, scale, dwarf]]);
  } else {
    if (sheet.getLastRow() >= MAX_ROWS + 1) {
      return { success: false, error: "Player directory full" };
    }
    sheet.appendRow([playerName, body.uuid, scale, dwarf]);
  }

  return { success: true };
}

function checkRateLimit(bucket) {
  var cache = CacheService.getScriptCache();
  var lockKey = "rl:" + bucket;
  if (cache.get(lockKey)) return false;
  cache.put(lockKey, "1", RATE_LIMIT_SECONDS);
  return true;
}

function isValidUuid(uuid) {
  return typeof uuid === "string" && /^[0-9a-fA-F-]{32,36}$/.test(uuid);
}

function isPremiumAccount(uuid) {
  var cache = CacheService.getScriptCache();
  var cacheKey = "premium:" + uuid;
  var cached = cache.get(cacheKey);
  if (cached !== null) return cached === "1";

  var trimmed = uuid.replace(/-/g, "");
  var url = "https://sessionserver.mojang.com/session/minecraft/profile/" + trimmed;
  var premium = false;

  try {
    var response = UrlFetchApp.fetch(url, { muteHttpExceptions: true });
    premium = response.getResponseCode() === 200;
  } catch (err) {
    premium = false;
  }

  cache.put(cacheKey, premium ? "1" : "0", 3600);
  return premium;
}

function clampScale(scale) {
  if (isNaN(scale)) return 1;
  return Math.max(0.5, Math.min(2, scale));
}

function getSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(SHEET_NAME);
    sheet.appendRow(["playerName", "uuid", "scale", "dwarf"]);
  }
  return sheet;
}

function json(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
