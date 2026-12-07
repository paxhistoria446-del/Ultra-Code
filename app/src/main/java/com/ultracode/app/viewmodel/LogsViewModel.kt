package com.ultracode.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.ultracode.app.data.ErrorLogStore

class LogsViewModel(app: Application) : AndroidViewModel(app) {
    val store = ErrorLogStore(app)
    val entries = store.entries
    fun allText(): String = store.allAsText()
    fun clear() = store.clear()
}
