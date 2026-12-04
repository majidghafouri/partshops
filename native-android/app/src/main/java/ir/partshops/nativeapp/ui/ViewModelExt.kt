package ir.partshops.nativeapp.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import ir.partshops.nativeapp.AppContainer
import ir.partshops.nativeapp.PartshopApplication

val CreationExtras.appContainer: AppContainer
    get() = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PartshopApplication)
        .container
