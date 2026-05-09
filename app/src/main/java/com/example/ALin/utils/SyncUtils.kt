package com.example.ALin.utils


import java.net.URLDecoder
import java.net.URLEncoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SyncUtils {
    // 🚨 务必与 Python 后端的 SECRET_KEY 保持完全一致！
    private const val SECRET_KEY = "aialin_super_secret_key_888"

    fun generateSignature(userId: String, timestampSec: String): String {
        val dataToSign = "$userId$timestampSec"
        val mac = Mac.getInstance("HmacSHA256")
        val secretKeySpec = SecretKeySpec(SECRET_KEY.toByteArray(Charsets.UTF_8), "HmacSHA256")
        mac.init(secretKeySpec)
        return mac.doFinal(dataToSign.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun encodeContent(content: String): String {
        return URLEncoder.encode(content, "UTF-8")
    }

    fun decodeContent(encodedContent: String): String {
        return URLDecoder.decode(encodedContent, "UTF-8")
    }
}