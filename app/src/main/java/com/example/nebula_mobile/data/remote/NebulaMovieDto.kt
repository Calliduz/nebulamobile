package com.example.nebula_mobile.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class NebulaMovieDto(
    val id: Any, // Can be String or Number
    val title: String,
    val description: String?,
    val image: String?,
    val backdrop: String?,
    val genre: String?,
    val year: Int?,
    val release_date: String?,
    val vote_count: Int?,
    val duration: String?,
    val imdb: Double?,
    val type: String,
    val clearLogo: String?,
    val fanartBackground: String?,
    val quality: String?
)
