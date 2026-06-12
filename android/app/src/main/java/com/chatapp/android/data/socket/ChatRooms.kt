package com.chatapp.android.data.socket

object ChatRooms {
    const val GENERAL = "general"

    // Mirrors the web client: JS Array.sort() compares ids as strings,
    // so both clients must produce the same order or they land in different rooms.
    fun dm(a: String, b: String): String = "dm_" + listOf(a, b).sorted().joinToString("_")
}
