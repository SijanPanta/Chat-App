package com.chatapp.android.data.socket

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatRoomsTest {
    @Test
    fun `dm room id is the same from both sides`() {
        assertEquals(ChatRooms.dm("bob", "alice"), ChatRooms.dm("alice", "bob"))
        assertEquals("dm_alice_bob", ChatRooms.dm("bob", "alice"))
    }

    @Test
    fun `general room is stable`() {
        assertEquals("general", ChatRooms.GENERAL)
    }
}
