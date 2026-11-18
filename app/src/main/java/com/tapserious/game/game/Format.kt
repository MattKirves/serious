package com.tapserious.game.game

import java.util.Locale

/** Números estilo arcade: 12,482 */
fun Long.fmt(): String = String.format(Locale.US, "%,d", this)
fun Int.fmt(): String = toLong().fmt()
