package com.example.nebula_mobile.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StreamResponse(
    val streamUrl: String?,
    val source: String?,
    val qualityTag: String?,
    val resolution: String?,
    val subtitles: List<SubtitleDto>?,
    val mirrors: List<MirrorDto>?
)

@JsonClass(generateAdapter = true)
data class MirrorDto(
    val url: String,
    val source: String,
    val quality: String?,
    val subtitles: List<SubtitleDto>?
)

@JsonClass(generateAdapter = true)
data class SubtitleDto(
    val url: String,
    val lang: String?,
    val language: String?,
    val label: String?
)
