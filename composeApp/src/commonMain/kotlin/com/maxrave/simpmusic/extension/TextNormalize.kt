package com.maxrave.simpmusic.extension

/** Canonical decomposition (NFD), so accents become separate combining marks that a regex can drop. */
expect fun String.normalizeNfd(): String
