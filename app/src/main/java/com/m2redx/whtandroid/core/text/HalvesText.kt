package com.m2redx.whtandroid.core.text

/** Writes a number that is counted in halves, for example "1,5". */
fun halvesText(halves: Int): String = if (halves % 2 == 0) "${halves / 2}" else "${halves / 2},5"
