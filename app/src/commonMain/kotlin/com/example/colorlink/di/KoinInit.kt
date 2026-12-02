package com.example.colorlink.di

import com.example.colorlink.core.di.coreModule
import com.example.colorlink.data.di.dataModule
import com.example.colorlink.domain.di.domainModule
import com.example.colorlink.feature.gameplay.di.gameplayModule
import com.example.colorlink.feature.home.di.homeModule
import com.example.colorlink.feature.levelselection.di.levelSelectionModule
import com.example.colorlink.feature.onboarding.di.onboardingModule
import com.example.colorlink.feature.settings.di.settingsModule
import com.example.colorlink.feature.splash.di.splashModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

fun initKoin(platformConfig: KoinAppDeclaration = {}) {
    startKoin {
        platformConfig()
        modules(
            coreModule,
            domainModule,
            dataModule,
            platformAppModule,
            splashModule,
            onboardingModule,
            homeModule,
            levelSelectionModule,
            gameplayModule,
            settingsModule
        )
    }
}
