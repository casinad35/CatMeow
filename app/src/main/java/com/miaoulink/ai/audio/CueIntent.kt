package com.miaoulink.ai.audio

import java.text.Normalizer

fun inferCue(phrase: String): String? {
    val words = Normalizer.normalize(phrase.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").split(Regex("[^a-z]+")).toSet()
    fun has(list: String) = list.split(" ").any { it in words }
    return when {
        has("ne pas non stop pause arrete arreter don not leave") -> "pause"
        has("manger mange repas faim croquettes eat food dinner") -> "food"
        has("jouer joue jouons jeu play") -> "play"
        has("viens ici regarde come here look") -> "attention"
        has("calme doucement tranquille calm relax gentle") -> "calm"
        else -> null
    }
}
