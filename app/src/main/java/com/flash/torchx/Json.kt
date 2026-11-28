package com.flash.torchx

import org.json.JSONObject

fun JSONObject.str(key: String, def: String = ""): String =
    if (isNull(key)) def else optString(key, def)

fun JSONObject.int(key: String, def: Int = 0): Int = optInt(key, def)

fun JSONObject.bool(key: String, def: Boolean = false): Boolean = optBoolean(key, def)

fun ok(id: String, extra: JSONObject? = null): JSONObject =
    JSONObject().put("t", "res").put("id", id).put("ok", true).put("data", extra ?: JSONObject())

fun err(id: String, message: String): JSONObject =
    JSONObject().put("t", "res").put("id", id).put("ok", false).put("error", message)
