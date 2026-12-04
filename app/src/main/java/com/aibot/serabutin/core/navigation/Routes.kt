package com.aibot.serabutin.core.navigation

/** Nama rute layar. Dipakai NavHost setelah Navigation Compose dipasang. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val COMPLETE_PROFILE = "complete_profile"

    // Bottom bar pengguna
    const val HOME = "home"            // S-06 Beranda Tugas
    const val MY_TASKS = "my_tasks"    // S-09 Tugas Saya
    const val WALLET = "wallet"        // S-14 Dompet
    const val PROFILE = "profile"

    const val TASK_DETAIL = "task/{taskId}"   // S-07
    const val POST_TASK = "post_task"           // S-16
    const val SAFE_MODE = "safe_mode/{taskId}" // S-11

    // Admin
    const val ADMIN_HOME = "admin"     // S-21
}
