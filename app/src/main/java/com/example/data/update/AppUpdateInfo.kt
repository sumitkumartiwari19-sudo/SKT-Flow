package com.example.data.update

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releaseUrl: String,
    val isUpdateAvailable: Boolean,
    val currentVersion: String
)
