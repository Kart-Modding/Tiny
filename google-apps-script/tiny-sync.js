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
  var action = params.action || (body && body.action);

  if (!apiKey || key !== apiKey) {
    return json({ success: false, error: "Invalid or missing API key" });
  }

  if (action === "get") {
    return json(getPlayers(params.requester, params.nocache === "1"));
  }
  if (action === "set") {
    return json(setPlayer(body));
  }
  return json({ success: false, error: "Unknown action" });
}

function getPlayers(requester, skipCache) {
  if (!isValidUuid(requester)) {
    return { success: false, error: "Missing or invalid requester" };
  }
  if (!checkRateLimit("get:" + requester)) {
    return { success: false, error: "Rate limited, try again later" };
  }

  var premiumCheck = isPremiumAccount(requester, skipCache);
  if (!premiumCheck.premium) {
    return { success: false, error: "Premium Minecraft account required", debug: premiumCheck.detail };
  }

  var sheet = getSheet();
  var values = sheet.getDataRange().getValues();
  var players = [];

  for (var i = 1; i < values.length; i++) {
    var row = values[i];
    if (!isValidUuid(row[0])) continue;
    players.push({
      uuid: String(row[0]),
      scale: clampScale(Number(row[1])),
      dwarf: row[2] === true || row[2] === "TRUE"
    });
  }

  return { success: true, players: players };
}

function setPlayer(body) {
  if (!body || !isValidUuid(body.uuid) || body.scale === undefined || body.dwarf === undefined) {
    return { success: false, error: "Missing or invalid fields" };
  }
  if (body.force !== true && !checkRateLimit("set:" + body.uuid)) {
    return { success: false, error: "Rate limited, try again later" };
  }

  var premiumCheck = isPremiumAccount(body.uuid, false);
  if (!premiumCheck.premium) {
    return { success: false, error: "Premium Minecraft account required", debug: premiumCheck.detail };
  }

  var uuid = String(body.uuid).toLowerCase();
  var scale = clampScale(Number(body.scale));
  var dwarf = Boolean(body.dwarf);

  var lock = LockService.getScriptLock();
  try {
    lock.waitLock(10000);
  } catch (err) {
    return { success: false, error: "Server busy, try again" };
  }

  try {
    var sheet = getSheet();
    var values = sheet.getDataRange().getValues();
    var matchingRows = [];

    for (var i = 1; i < values.length; i++) {
      if (String(values[i][0]).toLowerCase() === uuid) {
        matchingRows.push(i + 1);
      }
    }

    for (var j = matchingRows.length - 1; j >= 1; j--) {
      sheet.deleteRow(matchingRows[j]);
    }

    if (matchingRows.length > 0) {
      sheet.getRange(matchingRows[0], 1, 1, 3).setValues([[uuid, scale, dwarf]]);
    } else {
      if (sheet.getLastRow() >= MAX_ROWS + 1) {
        return { success: false, error: "Player directory full" };
      }
      sheet.appendRow([uuid, scale, dwarf]);
    }
  } finally {
    lock.releaseLock();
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

function isPremiumAccount(uuid, skipCache) {
  var cache = CacheService.getScriptCache();
  var cacheKey = "premium:" + uuid;

  if (skipCache) {
    cache.remove(cacheKey);
  } else {
    var cached = cache.get(cacheKey);
    if (cached !== null) {
      return { premium: cached === "1", detail: "cacheHit=" + cached };
    }
  }

  var trimmed = uuid.replace(/-/g, "");
  var url = "https://sessionserver.mojang.com/session/minecraft/profile/" + trimmed;

  try {
    var response = UrlFetchApp.fetch(url, { muteHttpExceptions: true });
    var code = response.getResponseCode();
    var responseBody = response.getContentText();
    var premium = code === 200;
    cache.put(cacheKey, premium ? "1" : "0", 3600);
    return { premium: premium, detail: "http=" + code + " body=" + responseBody.slice(0, 200) };
  } catch (err) {
    return { premium: false, detail: "error=" + err };
  }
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
    sheet.appendRow(["uuid", "scale", "dwarf"]);
  }
  return sheet;
}

function json(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
