package com.zarbestan.app

/** تبدیل ارقام انگلیسی به فارسی برای نمایش */
fun String.faDigits(): String = buildString {
    for (c in this@faDigits) append(if (c in '0'..'9') '۰' + (c - '0') else c)
}

fun Int.fa(): String = toString().faDigits()
