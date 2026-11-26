package com.dealer.stockhouse.util

/**
 * IMEI Validation — GSMA নিয়ম
 * - IMEI = 15 ডিজিট (TAC 8 + Serial 6 + Check Digit 1)
 * - শুধু সংখ্যা হতে হবে, স্পেস/হাইফেন থাকলে সরিয়ে নেওয়া হয়
 * - Check Digit Luhn অ্যালগরিদমে মিলতে হবে
 * - 14 ডিজিট দিলে Check Digit হিসাব করে দেওয়া যায়
 * - MEID (14 হেক্স) IMEI নয় — আলাদা করে জানানো হয়
 */
object ImeiValidator {

    enum class Result {
        VALID,              // 15 ডিজিট, Luhn ঠিক
        INVALID_CHECK_DIGIT, // 15 ডিজিট কিন্তু Luhn মেলে না — ভুল টাইপ / নকল হতে পারে
        TOO_SHORT,          // 15-এর কম
        TOO_LONG,           // 15-এর বেশি
        NOT_NUMERIC,        // সংখ্যা নয়
        EMPTY
    }

    fun normalize(raw: String): String = raw.filter { it.isDigit() }

    fun validate(raw: String): Result {
        if (raw.isBlank()) return Result.EMPTY
        val digits = normalize(raw)
        if (digits.isEmpty()) return Result.NOT_NUMERIC
        // মূল ইনপুটে সংখ্যা ছাড়া অন্য কিছু থাকলে (যেমন অক্ষর) — সেটা IMEI নয়
        if (raw.trim().any { !it.isDigit() && it != ' ' && it != '-' }) return Result.NOT_NUMERIC
        if (digits.length < 15) return Result.TOO_SHORT
        if (digits.length > 15) return Result.TOO_LONG
        return if (luhnValid(digits)) Result.VALID else Result.INVALID_CHECK_DIGIT
    }

    fun isValid(raw: String): Boolean = validate(raw) == Result.VALID

    fun messageFor(result: Result): String = when (result) {
        Result.VALID -> "সঠিক IMEI — Luhn চেক পাস করেছে"
        Result.INVALID_CHECK_DIGIT -> "ভুল IMEI — Check Digit মিলছে না, আবার স্ক্যান করুন"
        Result.TOO_SHORT -> "IMEI ১৫ ডিজিটের হতে হবে — কম ডিজিট পাওয়া গেছে"
        Result.TOO_LONG -> "IMEI ১৫ ডিজিটের হতে হবে — বেশি ডিজিট পাওয়া গেছে"
        Result.NOT_NUMERIC -> "IMEI-তে শুধু সংখ্যা থাকবে"
        Result.EMPTY -> "কিছু স্ক্যান হয়নি"
    }

    // Luhn: ডানদিক থেকে প্রতি ২য় ডিজিটকে ২ দিয়ে গুণ, ৯-এর বেশি হলে অঙ্ক যোগ
    fun luhnValid(imei15: String): Boolean {
        var sum = 0
        var doubleIt = false
        for (i in imei15.length - 1 downTo 0) {
            var d = imei15[i] - '0'
            if (doubleIt) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleIt = !doubleIt
        }
        return sum % 10 == 0
    }

    // 14 ডিজিট থেকে 15তম Check Digit বের করা
    fun checkDigitFor(first14: String): Int? {
        if (first14.length != 14 || first14.any { !it.isDigit() }) return null
        var sum = 0
        var doubleIt = true // 15তম ঘর বাদ দিয়ে হিসাব — প্রথম 14-এর শেষ ঘর থেকে ডাবল শুরু
        for (i in first14.length - 1 downTo 0) {
            var d = first14[i] - '0'
            if (doubleIt) { d *= 2; if (d > 9) d -= 9 }
            sum += d
            doubleIt = !doubleIt
        }
        return (10 - (sum % 10)) % 10
    }

    fun format(raw: String): String {
        val d = normalize(raw)
        // 15 ডিজিট: 8-6-1 গ্রুপে দেখানো — যেমন 35 123456 789012 3
        return when {
            d.length == 15 -> "${d.substring(0, 8)} ${d.substring(8, 14)} ${d.substring(14)}"
            else -> d
        }
    }

    val tac: (String) -> String = { normalize(it).take(8) } // Type Allocation Code — কোন মডেল/ব্র্যান্ডের ব্যাচ
    val serial: (String) -> String = { normalize(it).drop(8).take(6) }
}
