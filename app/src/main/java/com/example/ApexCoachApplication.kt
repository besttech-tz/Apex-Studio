package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.data.media.ExerciseMediaRepository
import com.example.domain.HomeWorkoutCatalog
import com.example.system.GifImageLoader
import com.example.ui.components.FastDrawableImageLoader

class ApexCoachApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        ExerciseMediaRepository.warmUpCatalogAsync(this)
        HomeWorkoutCatalog.warmUpAllCatalogsAsync()
        FastDrawableImageLoader.warmUpHeroBannersAsync(this)
    }

    override fun newImageLoader(): ImageLoader = GifImageLoader.get(this)
}
