package com.traillog.steps.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

class SupabaseSyncClient {

    suspend fun syncDailyTotals(
        config: CloudConfig,
        entries: List<DailyStepEntry>,
        walks: List<WalkSession>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Supabase URL and anon key are required." }
            val walksByDate = walks.groupBy { it.date }
            val payloadEntries = JSONArray()
            for (entry in entries.take(30)) {
                val mappedMeters = walksByDate[entry.date]?.sumOf { it.distanceMeters } ?: 0.0
                payloadEntries.put(
                    JSONObject().apply {
                        put("date", entry.date)
                        put("steps", entry.steps)
                        put("mapped_meters", mappedMeters)
                    }
                )
            }
            val body = JSONObject().apply {
                put("p_device_id", config.deviceId)
                put("p_display_name", config.athleteName)
                put("p_entries", payloadEntries)
            }
            callRpc(config, "upsert_athlete_and_steps", body)
            Unit
        }
    }

    suspend fun syncTodayRealtime(
        config: CloudConfig,
        todayDate: String,
        todaySteps: Int,
        todayMappedMeters: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Supabase not configured." }
            val payloadEntries = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("date", todayDate)
                        put("steps", todaySteps)
                        put("mapped_meters", todayMappedMeters)
                    }
                )
            }
            val body = JSONObject().apply {
                put("p_device_id", config.deviceId)
                put("p_display_name", config.athleteName)
                put("p_entries", payloadEntries)
            }
            callRpc(config, "upsert_athlete_and_steps", body)
            Unit
        }
    }

    suspend fun createGroup(
        config: CloudConfig,
        groupName: String,
        inviteCode: String
    ): Result<SocialGroup> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Configure Supabase first." }
            val body = JSONObject().apply {
                put("p_name", groupName.trim())
                put("p_invite_code", inviteCode.trim().uppercase())
                put("p_device_id", config.deviceId)
                put("p_display_name", config.athleteName)
            }
            val arr = JSONArray(callRpc(config, "create_group_with_owner", body))
            val obj = arr.getJSONObject(0)
            SocialGroup(
                id = obj.getString("id"),
                name = obj.getString("name"),
                inviteCode = obj.getString("invite_code"),
                memberCount = obj.optInt("member_count", 1)
            )
        }
    }

    suspend fun joinGroupByCode(
        config: CloudConfig,
        rawCodeOrLink: String
    ): Result<SocialGroup> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Configure Supabase first." }
            val code = extractInviteCode(rawCodeOrLink)
            require(code.isNotBlank()) { "Enter a valid invite code or link." }
            val body = JSONObject().apply {
                put("p_invite_code", code)
                put("p_device_id", config.deviceId)
                put("p_display_name", config.athleteName)
            }
            val arr = JSONArray(callRpc(config, "join_group_by_code", body))
            val obj = arr.getJSONObject(0)
            SocialGroup(
                id = obj.getString("id"),
                name = obj.getString("name"),
                inviteCode = obj.getString("invite_code"),
                memberCount = obj.optInt("member_count", 1)
            )
        }
    }

    suspend fun fetchMyGroups(config: CloudConfig): Result<List<SocialGroup>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(config.isConfigured) { "Configure Supabase first." }
                val body = JSONObject().apply {
                    put("p_device_id", config.deviceId)
                }
                val arr = JSONArray(callRpc(config, "get_my_groups", body))
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            SocialGroup(
                                id = obj.getString("id"),
                                name = obj.getString("name"),
                                inviteCode = obj.getString("invite_code"),
                                memberCount = obj.optInt("member_count", 1)
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchLeaderboard(
        config: CloudConfig,
        groupId: String,
        startDate: String,
        endDate: String
    ): Result<List<LeaderboardEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Configure Supabase first." }
            val body = JSONObject().apply {
                put("p_group_id", groupId)
                put("p_start_date", startDate)
                put("p_end_date", endDate)
            }
            val arr = JSONArray(callRpc(config, "get_group_leaderboard", body))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val devId = obj.getString("device_id")
                    add(
                        LeaderboardEntry(
                            deviceId = devId,
                            displayName = obj.getString("display_name"),
                            totalSteps = obj.optInt("total_steps", 0),
                            totalMeters = obj.optDouble("total_meters", 0.0),
                            activeDays = obj.optInt("active_days", 0),
                            isMe = devId == config.deviceId
                        )
                    )
                }
            }
        }
    }

    private fun callRpc(config: CloudConfig, fnName: String, body: JSONObject): String {
        val baseUrl = config.supabaseUrl.trimEnd('/')
        val url = URL("$baseUrl/rest/v1/rpc/$fnName")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("apikey", config.supabaseAnonKey.trim())
            setRequestProperty("Authorization", "Bearer ${config.supabaseAnonKey.trim()}")
        }
        conn.outputStream.use { out ->
            out.write(body.toString().toByteArray(Charsets.UTF_8))
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            val message = runCatching { JSONObject(text).optString("message") }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: "HTTP $code"
            throw IllegalStateException(message)
        }
        return text.ifBlank { "[]" }
    }

    companion object {
        private const val INVITE_WEB_BASE =
            "https://himanshukesarwani-dev.github.io/traillog-android/join/"

        fun extractInviteCode(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.contains("code=")) {
                return trimmed.substringAfter("code=").substringBefore("&").trim().uppercase()
            }
            if (trimmed.contains("/join/")) {
                return trimmed.substringAfter("/join/").substringBefore("?").trim().uppercase()
            }
            return trimmed.uppercase().filter { it.isLetterOrDigit() || it == '-' }
        }

        fun buildShareText(group: SocialGroup): String {
            val webLink = buildQrPayload(group)
            val appLink = "traillog://join/${group.inviteCode}"
            return "Join my TrailLog room \"${group.name}\" and compete on the live step leaderboard!\n\n" +
                "Room Code: ${group.inviteCode}\n" +
                "Download & Join: $webLink\n" +
                "Already have TrailLog? $appLink"
        }

        fun buildQrPayload(group: SocialGroup): String =
            "$INVITE_WEB_BASE?code=${group.inviteCode}"

        fun generateInviteCode(): String {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            return (1..6).map { chars.random() }.joinToString("")
        }
    }
}
