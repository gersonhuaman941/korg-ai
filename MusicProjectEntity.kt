package com.musicstyleai.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "music_projects")
data class MusicProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long
)
