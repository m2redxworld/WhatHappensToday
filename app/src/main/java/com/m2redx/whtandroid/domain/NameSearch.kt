package com.m2redx.whtandroid.domain

import com.m2redx.whtandroid.core.time.TurkishLocale

/** Two spellings of a name with the same key mean the same thing. */
fun nameKey(name: String): String = name.trim().lowercase(TurkishLocale)

/** Whether [query] is the beginning of any word of this name; everything matches an empty one. */
fun String.matchesSearch(query: String): Boolean {
    val key = searchKey(query)
    val name = searchKey(this)
    return key.isEmpty() || name.startsWith(key) || " $key" in name || "-$key" in name || "($key" in name
}

/** English names have to be found whether "incline" is typed with a dotted capital or not. */
private fun searchKey(text: String) = nameKey(text).replace('ı', 'i')
