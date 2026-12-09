package com.example.falcontv.data.model

import java.util.UUID

/**
 * Represents a saved repository or playlist URL (e.g. TurkTV M3U, BigBullApp, Domino TV).
 */
data class SavedRepo(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String
)
