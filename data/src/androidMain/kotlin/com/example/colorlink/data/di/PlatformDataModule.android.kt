package com.example.colorlink.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.colorlink.data.datastore.DATA_STORE_FILE_NAME
import com.example.colorlink.data.datastore.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDataModule: Module = module {
    single<DataStore<Preferences>> {
        createDataStore {
            androidContext().filesDir.resolve("datastore/$DATA_STORE_FILE_NAME").absolutePath
        }
    }
}
