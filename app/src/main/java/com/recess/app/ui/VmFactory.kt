package com.recess.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** Manual DI, no framework: each screen builds its own ViewModel from the AppContainer. */
class VmFactory<T : ViewModel>(private val builder: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = builder() as VM
}
