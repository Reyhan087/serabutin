package com.aibot.serabutin.di

/**
 * Tempat menyimpan instance repository (pengganti sederhana Hilt).
 * Contoh nanti: val taskRepository by lazy { TaskRepository(Firebase.firestore) }
 * Kalau Hilt dipasang, isi file ini dipindah ke FirebaseModule/RepositoryModule.
 */
object AppContainer
